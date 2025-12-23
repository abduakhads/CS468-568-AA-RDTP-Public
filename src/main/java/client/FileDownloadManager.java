package client;

import java.io.FileOutputStream;
import java.io.IOException;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.Queue;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ConcurrentLinkedQueue;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class FileDownloadManager {
	private static final Logger logger = LoggerFactory.getLogger(FileDownloadManager.class);

    private static final int CHUNK_SIZE = 1000; // Leave 50 bytes safety margin for headers
	private static final int MAX_RETRIES = 10;
	
	private final List<Connection> connections;
	private final int fileId;
	private final long fileSize;
	private final String outputPath;

	private final Map<Long, FileChunk> allChunks;  // All chunks to download
	private final Queue<FileChunk> pendingQueue;   // Chunks waiting to be requested
	private final Map<Long, FileChunk> completedChunks;  // Chunks received
	private final Set<Long> failedChunks;  // Chunks that failed after max retries
	
	private long startTime;
	private long endTime;
	private boolean completed;
	
	public FileDownloadManager(List<Connection> connections, int fileId, long fileSize, String outputPath) {
		this.connections = connections;
		this.fileId = fileId;
		this.fileSize = fileSize;
		this.outputPath = outputPath;
		this.allChunks = new ConcurrentHashMap<>();
		this.pendingQueue = new ConcurrentLinkedQueue<>();
		this.completedChunks = new ConcurrentHashMap<>();
		this.failedChunks = ConcurrentHashMap.newKeySet();
		this.completed = false;
	}
	

	public boolean download() {
		logger.info("Starting download of file {} ({} bytes) using {} connections", fileId, fileSize, connections.size());
		startTime = System.currentTimeMillis();
		
		// Create chunks
		createChunks();
		
		// Start all connections
		for (Connection conn : connections) {
			conn.start();
		}
		
		try {
			ExecutorService executor = Executors.newFixedThreadPool(connections.size() + 1);
			executor.submit(this::requestLoop);
			executor.submit(this::collectLoop);
			
			// Wait for completion
			while (!completed && failedChunks.isEmpty()) {
				Thread.sleep(100);
			}
			
			executor.shutdownNow();
			executor.awaitTermination(5, TimeUnit.SECONDS);
			
		} catch (InterruptedException e) {
			logger.error("Download interrupted", e);
			Thread.currentThread().interrupt();
			return false;
		}
		
		endTime = System.currentTimeMillis();
		
		// Write file
		if (completed) {
			try {
				writeFile();
				logger.info("Download completed successfully in {}ms", getDownloadTime());
				return true;
			} catch (IOException e) {
				logger.error("Failed to write file", e);
				return false;
			}
		}
		
		logger.error("Download failed - {} chunks failed after max retries", failedChunks.size());
		return false;
	}
	

	private void createChunks() {
		long currentByte = 1;
		int chunkCount = 0;
		
		while (currentByte <= fileSize) {
			long endByte = Math.min(currentByte + CHUNK_SIZE - 1, fileSize);
			FileChunk chunk = new FileChunk(currentByte, endByte);
			allChunks.put(currentByte, chunk);
			pendingQueue.offer(chunk);
			currentByte = endByte + 1;
			chunkCount++;
		}
		
		logger.info("Created {} chunks for file of {} bytes", chunkCount, fileSize);
	}

	private void requestLoop() {
		logger.info("Request loop started");

        while (!Thread.interrupted() && !completed) {
            try {
                boolean workDone = false; // Track if we did anything
                for (Connection conn : connections) {
                    while (conn.canAcceptMore() && !pendingQueue.isEmpty()) {
                        FileChunk chunk = pendingQueue.poll();
                        if (chunk != null && !chunk.isReceived()) {
                            try {
                                conn.requestChunk(chunk, fileId);
                                workDone = true; // We sent something!
                            } catch (IOException e) {
                                logger.error("{} failed to request chunk: {}", conn.getName(), e.getMessage());
                                pendingQueue.offer(chunk);
                            }
                        }
                    }
                }

                if (!workDone) {
                    Thread.sleep(1);
                }

            } catch (InterruptedException e) {
                break;
            }
        }
		
		logger.info("Request loop stopped");
	}

	private void collectLoop() {
		logger.info("Collect loop started");
		
		while (!Thread.interrupted() && !completed) {
			try {
				for (Connection conn : connections) {
					FileChunk chunk = conn.getReceivedChunks().poll(10, TimeUnit.MILLISECONDS);
					if (chunk != null) {
						if (chunk.isReceived()) {
							// Chunk successfully received
							completedChunks.put(chunk.getStartByte(), chunk);
							logger.debug("Chunk {} completed ({}/{})", chunk, completedChunks.size(), allChunks.size());
						} else {
							// Timeout or error - retry
							chunk.incrementRetryCount();
							if (chunk.getRetryCount() <= MAX_RETRIES) {
								logger.debug("Retrying chunk {} (attempt {}/{})", chunk, chunk.getRetryCount(), MAX_RETRIES);
								pendingQueue.offer(chunk);
							} else {
								logger.error("Chunk {} failed after {} retries", chunk, MAX_RETRIES);
								failedChunks.add(chunk.getStartByte());
							}
						}
					}
				}
				
				// Check completion
				if (completedChunks.size() == allChunks.size()) {
					completed = true;
					logger.info("All chunks received!");
				}
				
			} catch (InterruptedException e) {
				break;
			}
		}
		
		logger.info("Collect loop stopped");
	}
	

	private void writeFile() throws IOException {
		logger.info("Writing file to {}", outputPath);
		
		try (FileOutputStream fos = new FileOutputStream(outputPath)) {
			// Sort chunks by start byte
			List<FileChunk> sortedChunks = new ArrayList<>(completedChunks.values());
			Collections.sort(sortedChunks);
			
			long expectedByte = 1;
			for (FileChunk chunk : sortedChunks) {
				if (chunk.getStartByte() != expectedByte) {
					throw new IOException("Missing chunk at byte " + expectedByte);
				}
				fos.write(chunk.getData());
				expectedByte = chunk.getEndByte() + 1;
			}
			
			if (expectedByte != fileSize + 1 ) {
				throw new IOException("File size mismatch: expected " + fileSize + ", got " + expectedByte);
			}
		}
		
		logger.info("File written successfully");
	}
	

	public DownloadStats getStats() {
		long totalBytesReceived = connections.stream()
			.mapToLong(c -> c.getStats().getTotalBytesReceived())
			.sum();
		
		long totalBytesRequested = connections.stream()
			.mapToLong(c -> c.getStats().getTotalBytesRequested())
			.sum();
		
		int totalPacketsSent = connections.stream()
			.mapToInt(c -> c.getStats().getTotalPacketsSent())
			.sum();
		
		return new DownloadStats(
			fileSize,
			totalBytesReceived,
			totalBytesRequested,
			totalPacketsSent,
			getDownloadTime(),
			completed
		);
	}
	
	public long getDownloadTime() {
        if (startTime == 0) return 0;
		if (endTime > 0) {
			return endTime - startTime;
		}
		return System.currentTimeMillis() - startTime;
	}
	
	public double getProgress() {
		if (allChunks.isEmpty()) {
			return 0.0;
		}
		return (double) completedChunks.size() / allChunks.size();
	}
	
	public boolean isCompleted() {
		return completed;
	}
	

	public static class DownloadStats {
		public final long fileSize;
		public final long totalBytesReceived;
		public final long totalBytesRequested;
		public final int totalPacketsSent;
		public final long downloadTimeMs;
		public final boolean completed;
		
		public DownloadStats(long fileSize, long totalBytesReceived, long totalBytesRequested,
		                     int totalPacketsSent, long downloadTimeMs, boolean completed) {
			this.fileSize = fileSize;
			this.totalBytesReceived = totalBytesReceived;
			this.totalBytesRequested = totalBytesRequested;
			this.totalPacketsSent = totalPacketsSent;
			this.downloadTimeMs = downloadTimeMs;
			this.completed = completed;
		}
		
		public double getEfficiency() {
			if (totalBytesRequested == 0) return 0;
			return (double) totalBytesReceived / totalBytesRequested;
		}
		
		public double getThroughputMBps() {
			if (downloadTimeMs == 0) return 0;
			return (totalBytesReceived / (1024.0 * 1024.0)) / (downloadTimeMs / 1000.0);
		}
	}
}
