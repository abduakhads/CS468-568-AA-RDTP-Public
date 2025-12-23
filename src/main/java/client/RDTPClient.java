package client;

import java.io.File;
import java.util.ArrayList;
import java.util.List;
import model.FileDescriptor;
import model.FileListResponseType;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import util.ConsoleUI;
import util.MD5Calculator;

public class RDTPClient {
	private static final Logger logger = LoggerFactory.getLogger(RDTPClient.class);
	private final List<Connection> connections = new ArrayList();
	private final String outputDir = "downloads";
	private FileDownloadManager.DownloadStats lastDownloadStats;
    private List<String> serverAddresses;

	public RDTPClient(List<String> serverAddresses) throws Exception {
        this.serverAddresses = serverAddresses;
	}

	private boolean downloadFile(int fileId, long fileSize, String outputPath) {
		FileDownloadManager manager = new FileDownloadManager(this.connections, fileId, fileSize, outputPath);
		Thread downloadThread = new Thread(() -> manager.download());
		downloadThread.start();

		try {
			while(!manager.isCompleted() && downloadThread.isAlive()) {
				ConsoleUI.displayProgress(manager, this.connections);
				Thread.sleep(500L);
			}

			downloadThread.join();
			ConsoleUI.displayProgress(manager, this.connections);
			this.lastDownloadStats = manager.getStats();
			return manager.isCompleted();
		} catch (InterruptedException e) {
			logger.error("Download interrupted", e);
			Thread.currentThread().interrupt();
			return false;
		}
	}

	private void shutdown() {
		logger.info("Shutting down RDTP client");

		for(Connection conn : this.connections) {
			conn.stop();
		}

	}

	public void run() {
		try {
			while(true) {

                this.connections.clear();
                int connNumber = 1;
                for(String address : this.serverAddresses) {
                    String[] parts = address.split(":");
                    String ip = parts[0];
                    int port = Integer.parseInt(parts[1]);
                    // Set window size to 100 in Connection constructor if you haven't already!
                    Connection conn = new Connection("Connection-" + connNumber, ip, port);
                    this.connections.add(conn);
                    connNumber++;
                }

				ConsoleUI.displayInfo("\nFetching file list from server...");
				FileListResponseType fileListResponse = ((Connection)this.connections.get(0)).getFileList();
				FileDescriptor[] files = fileListResponse.getFileDescriptors();
				int selection = ConsoleUI.selectFile(files);
				if (selection != 0) {
					if (selection >= 1 && selection <= files.length) {
						FileDescriptor selectedFile = files[selection - 1];
						int fileId = selectedFile.getFile_id();
						ConsoleUI.displayInfo(String.format("\nFile %d selected: %s", fileId, selectedFile.getFile_name()));
						ConsoleUI.displayInfo("Getting file size...");
						long fileSize = ((Connection)this.connections.get(0)).getFileSize(fileId);
						ConsoleUI.displayInfo(String.format("File size: %,d bytes (%.2f MB)", fileSize, (double)fileSize / (double)1048576.0F));
						String var10000 = this.outputDir;
						String outputPath = var10000 + "/" + selectedFile.getFile_name();
						ConsoleUI.displayInfo(String.format("\nStarting download to: %s\n", outputPath));
						boolean success = this.downloadFile(fileId, fileSize, outputPath);
						if (success) {
							ConsoleUI.displayInfo("\nCalculating MD5 checksum...");
							String md5 = MD5Calculator.calculateMD5(outputPath);
							FileDownloadManager.DownloadStats stats = this.lastDownloadStats;
							ConsoleUI.displaySummary(stats, this.connections, md5);
							//this.shutdown(); //makes quit immidealty after donwload
						} else {
							ConsoleUI.displayError("Download failed!");
						}
                        for(Connection conn : this.connections) {
                            conn.stop(); // Stops threads and closes sockets
                        }

					} else {
						ConsoleUI.displayError("Invalid selection");
					}
				} else {
					ConsoleUI.displayInfo("Exiting...");
					break;
				}
			}
		} catch (Exception e) {
			logger.error("Error in client run loop", e);
			ConsoleUI.displayError("Fatal error: " + e.getMessage());
		} finally {
			this.shutdown();
		}

	}

	public static void main(String[] args) {
		System.out.println("\n" + "=".repeat(70));
		System.out.println("  RDTP Client");
		System.out.println("=".repeat(70) + "\n");
		if (args.length < 2) {
			System.err.println("Usage:   java -jar rdtp-client-deps.jar <server:port1> <server:port2>");
			System.err.println("Example: java -jar rdtp-client-deps.jar 127.0.0.1:5000 127.0.0.1:5001");
			System.exit(1);
		}

		try {
			List<String> serverAddresses = new ArrayList();

			for(String arg : args) {
				serverAddresses.add(arg);
				logger.info("Adding server: {}", arg);
			}

			RDTPClient client = new RDTPClient(serverAddresses);
			client.run();
		} catch (Exception e) {
			logger.error("Failed to start client", e);
			ConsoleUI.displayError("Failed to start client: " + e.getMessage());
			System.exit(1);
		}

	}
}
