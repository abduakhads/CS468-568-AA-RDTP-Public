//
// Source code recreated from a .class file by IntelliJ IDEA
// (powered by Fernflower decompiler)
//

package client;

import java.io.IOException;
import java.net.DatagramPacket;
import java.net.DatagramSocket;
import java.net.InetAddress;
import java.net.SocketException;
import java.net.SocketTimeoutException;
import java.net.UnknownHostException;
import java.util.Arrays;
import java.util.Map;
import java.util.concurrent.BlockingQueue;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.LinkedBlockingQueue;
import model.FileDataResponseType;
import model.FileListResponseType;
import model.FileSizeResponseType;
import model.RequestType;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class Connection {
	private static final Logger logger = LoggerFactory.getLogger(Connection.class);
	private final String name;
	private final InetAddress serverAddress;
	private final int serverPort;
	private DatagramSocket socket;
	private final ConnectionStatistics stats;
	private final Map<Long, FileChunk> pendingChunks;
	private final BlockingQueue<FileChunk> receivedChunks;
	private final int maxWindowSize;
	private int currentWindowSize;
	private Thread receiverThread;
	private volatile boolean running;

	public Connection(String name, String serverIp, int serverPort) throws UnknownHostException, SocketException {
		this.name = name;
		this.serverAddress = InetAddress.getByName(serverIp);
		this.serverPort = serverPort;
		this.socket = new DatagramSocket();
		this.socket.setSoTimeout(100);
		this.stats = new ConnectionStatistics();
		this.pendingChunks = new ConcurrentHashMap();
		this.receivedChunks = new LinkedBlockingQueue();
		this.maxWindowSize = 100; //was 20 and increased to fill bandwidth-delay product.
		this.currentWindowSize = 10; // Start slightly more aggressive
		this.running = false;
		logger.info("{} created - connecting to {}:{}", new Object[]{name, serverIp, serverPort});
	}

	public void start() {
		this.running = true;
		this.receiverThread = new Thread(this::receiveLoop, this.name + "-Receiver");
		this.receiverThread.setDaemon(true);
		this.receiverThread.start();
		logger.info("{} started", this.name);
	}

	public void stop() {
		this.running = false;
		if (this.receiverThread != null) {
			try {
				this.receiverThread.join(1000L);
			} catch (InterruptedException var2) {
				Thread.currentThread().interrupt();
			}
		}

		if (this.socket != null && !this.socket.isClosed()) {
			this.socket.close();
		}

		logger.info("{} stopped", this.name);
	}

	public FileListResponseType getFileList() throws IOException {
		RequestType request = new RequestType(1, 0, 0L, 0L, (byte[]) null);
		byte[] sendData = request.toByteArray();
		DatagramPacket sendPacket = new DatagramPacket(sendData, sendData.length, this.serverAddress, this.serverPort);
		this.socket.send(sendPacket);
		this.stats.recordPacketSent();
		byte[] receiveData = new byte[1010];
		DatagramPacket receivePacket = new DatagramPacket(receiveData, receiveData.length);
		this.socket.setSoTimeout(5000);
		this.socket.receive(receivePacket);
		this.socket.setSoTimeout(100);
		FileListResponseType response = new FileListResponseType(receivePacket.getData());
		logger.info("{} received file list with {} files", this.name, response.getFileDescriptors().length);
		return response;
	}

	public long getFileSize(int fileId) throws IOException {
		RequestType request = new RequestType(2, fileId, 0L, 0L, (byte[]) null);
		byte[] sendData = request.toByteArray();
		DatagramPacket sendPacket = new DatagramPacket(sendData, sendData.length, this.serverAddress, this.serverPort);
		this.socket.send(sendPacket);
		this.stats.recordPacketSent();
		byte[] receiveData = new byte[1010];
		DatagramPacket receivePacket = new DatagramPacket(receiveData, receiveData.length);
		this.socket.setSoTimeout(5000);
		this.socket.receive(receivePacket);
		this.socket.setSoTimeout(100);
		FileSizeResponseType response = new FileSizeResponseType(receivePacket.getData());
		logger.info("{} received file size: {} bytes", this.name, response.getFileSize());
		return response.getFileSize();
	}

	public void requestChunk(FileChunk chunk, int fileId) throws IOException {
		RequestType request = new RequestType(3, fileId, chunk.getStartByte(), chunk.getEndByte(), (byte[]) null);
		byte[] sendData = request.toByteArray();
		DatagramPacket sendPacket = new DatagramPacket(sendData, sendData.length, this.serverAddress, this.serverPort);
		chunk.setRequestTime(System.currentTimeMillis());
		this.pendingChunks.put(chunk.getStartByte(), chunk);
		this.stats.recordBytesRequested(chunk.getSize());
		this.socket.send(sendPacket);
		this.stats.recordPacketSent();
		logger.debug("{} requested chunk {}", this.name, chunk);
	}

	private void receiveLoop() {
		for (byte[] buffer = new byte[1010]; this.running; this.checkTimeouts()) {
			try {
				DatagramPacket packet = new DatagramPacket(buffer, buffer.length);
				this.socket.receive(packet);
				this.handleReceivedPacket(packet.getData(), packet.getLength());
			} catch (SocketTimeoutException var3) {
			} catch (IOException e) {
				if (this.running) {
					logger.error("{} error receiving packet: {}", this.name, e.getMessage());
				}
			}
		}

	}

	private void handleReceivedPacket(byte[] data, int length) {
		try {
			FileDataResponseType response = new FileDataResponseType(Arrays.copyOf(data, length));
			long startByte = response.getStart_byte();
			FileChunk chunk = (FileChunk) this.pendingChunks.get(startByte);
			if (response.getResponseType() != 3) {
				logger.warn("{} received error response: {} for chunk at byte {}", new Object[]{this.name, response.getResponseType(), startByte});
				if (chunk != null) {
					this.pendingChunks.remove(startByte);
					this.receivedChunks.offer(chunk);
				}

				return;
			}

			if (chunk != null && !chunk.isReceived()) {
				long rtt = System.currentTimeMillis() - chunk.getRequestTime();
				this.stats.updateRTT(rtt);
				chunk.setData(response.getData());
				this.pendingChunks.remove(startByte);
				this.receivedChunks.offer(chunk);
				this.stats.recordPacketReceived(response.getData().length);
				this.adjustWindowSize();
				logger.debug("{} received chunk {} (RTT: {}ms)", new Object[]{this.name, chunk, rtt});
			}
		} catch (Exception e) {
			logger.error("{} error processing packet: {}", this.name, e.getMessage());
		}

	}

	private void checkTimeouts() {
		long now = System.currentTimeMillis();
		long rto = this.stats.getRTO();

		for (FileChunk chunk : this.pendingChunks.values()) {
			if (now - chunk.getRequestTime() > rto) {
				this.pendingChunks.remove(chunk.getStartByte());
				this.stats.recordPacketLost();
				logger.debug("{} timeout for chunk {} (RTO: {}ms)", new Object[]{this.name, chunk, rto});
				this.receivedChunks.offer(chunk);
			}
		}

	}

	private void adjustWindowSize() {
		double lossRate = this.stats.getPacketLossRate();
		double throughput = this.stats.getThroughput();
		double rtt = this.stats.getSmoothedRTT();

		long idealWindowSize = 10; // Default min
		if (rtt > 0) {
			// (Bytes/Sec * Seconds) / ChunkSize
			idealWindowSize = (long) ((throughput * (rtt / 1000.0)) / 950) + 5;
		}

		// 2. Adjust based on Congestion (Loss)
		if (lossRate > 0.05) {
			// CRITICAL: High loss means we are breaking the network.
			// Cut window in half.
			this.currentWindowSize = Math.max(1, this.currentWindowSize / 2);

		} else if (lossRate > 0.01) {

		} else {
			// GREEN LIGHT: No loss.
			// Grow towards the BDP (Physics Limit).
			if (this.currentWindowSize < idealWindowSize) {
				this.currentWindowSize++;
			} else {
				// We are at capacity. Only probe occasionally.
				if (Math.random() < 0.1) this.currentWindowSize++;
			}
//			System.out.println("[DEBUG] adjustWindowSize: throughput=" + String.format("%.2f", throughput) + " Bps, rtt=" + String.format("%.2f", rtt) + " ms, idealWindowSize=" + idealWindowSize + " currentWindowSize=" + this.currentWindowSize);
		}

		// 3. Safety Cap
		this.currentWindowSize = Math.min(this.maxWindowSize, this.currentWindowSize);
	}



	public String getName() {
		return this.name;
	}

	public ConnectionStatistics getStats() {
		return this.stats;
	}

	public int getCurrentWindowSize() {
		return this.currentWindowSize;
	}

	public int getPendingCount() {
		return this.pendingChunks.size();
	}

	public BlockingQueue<FileChunk> getReceivedChunks() {
		return this.receivedChunks;
	}

	public boolean canAcceptMore() {
		return this.pendingChunks.size() < this.currentWindowSize;
	}

	public String toString() {
		return String.format("%s[%s:%d, pending=%d/%d, %s]", this.name, this.serverAddress.getHostAddress(), this.serverPort, this.getPendingCount(), this.currentWindowSize, this.stats);
	}
}
