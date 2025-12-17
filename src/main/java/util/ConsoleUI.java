package util;

import client.Connection;
import client.FileDownloadManager;
import client.FileDownloadManager.DownloadStats;
import model.FileDescriptor;

import java.util.List;
import java.util.Scanner;


public class ConsoleUI {
	
	private static final String RESET = "\u001B[0m";
	private static final String GREEN = "\u001B[32m";
	private static final String YELLOW = "\u001B[33m";
	private static final String CYAN = "\u001B[36m";
	private static final String BOLD = "\u001B[1m";

	public static int selectFile(FileDescriptor[] files) {
		System.out.println("\n" + BOLD + CYAN + "=".repeat(50) + RESET);
		System.out.println(BOLD + "Available Files:" + RESET);
		System.out.println(CYAN + "=".repeat(50) + RESET);
		
		for (FileDescriptor file : files) {
			System.out.println("  " + file.toString());
		}
		
		System.out.println(CYAN + "=".repeat(50) + RESET);
		System.out.print("\n" + BOLD + "Enter file number (or 0 to exit): " + RESET);
		
		Scanner scanner = new Scanner(System.in);
		int selection = scanner.nextInt();
		
		return selection;
	}
	
	/**
	 * download progress
	 */
	public static void displayProgress(FileDownloadManager manager, List<Connection> connections) {
		double progress = manager.getProgress();
		long elapsed = manager.getDownloadTime();
		
		// Progress bar
		int barLength = 40;
		int filled = (int) (progress * barLength);
		StringBuilder bar = new StringBuilder("[");
		for (int i = 0; i < barLength; i++) {
			if (i < filled) {
				bar.append("=");
			} else if (i == filled) {
				bar.append(">");
			} else {
				bar.append(" ");
			}
		}
		bar.append("]");
		
		// Clear line and print progress
		System.out.print("\r" + BOLD + GREEN + String.format("Progress: %.1f%% %s", progress * 100, bar) + RESET);
		System.out.printf("  Elapsed: %.1fs", elapsed / 1000.0);
		
		// Connection stats
		for (Connection conn : connections) {
			System.out.printf("  | %s: %.2f MB/s", conn.getName(), conn.getStats().getThroughputMBps());
		}
		
		System.out.flush();
	}
	
	/**
	 * summary
	 */
	public static void displaySummary(DownloadStats stats, List<Connection> connections, String md5Hash) {
		System.out.println("\n\n" + BOLD + CYAN + "=".repeat(70) + RESET);
		System.out.println(BOLD + "Download Complete!" + RESET);
		System.out.println(CYAN + "=".repeat(70) + RESET);
		
		System.out.printf("\n%sDownload Time:%s %.2f seconds%n", BOLD, RESET, stats.downloadTimeMs / 1000.0);
		System.out.printf("%sMD5 Hash:%s %s%n", BOLD, RESET, md5Hash);
		
		System.out.println("\n" + BOLD + "File Information:" + RESET);
		System.out.printf("  File Size:         %,d bytes (%.2f MB)%n", stats.fileSize, stats.fileSize / (1024.0 * 1024.0));
		System.out.printf("  Total Downloaded:  %,d bytes%n", stats.totalBytesReceived);
		System.out.printf("  Total Requested:   %,d bytes%n", stats.totalBytesRequested);
		System.out.printf("  Efficiency:        %.2f%%%n", stats.getEfficiency() * 100);
		
		System.out.println("\n" + BOLD + "Performance:" + RESET);
		System.out.printf("  Total Requests:    %,d%n",stats.totalPacketsSent);
		System.out.printf("  Average Throughput: %.2f MB/s%n",stats.getThroughputMBps());
		
		System.out.println("\n" + BOLD + "Connection Statistics:" + RESET);
		for (Connection conn : connections) {
			System.out.printf("\n  %s%s:%s%n", BOLD, conn.getName(), RESET);
			System.out.printf("    Throughput:    %.2f MB/s%n", conn.getStats().getThroughputMBps());
			System.out.printf("    Avg RTT:       %d ms%n", conn.getStats().getSmoothedRTT());
			System.out.printf("    Packet Loss:   %.2f%%%n", conn.getStats().getPacketLossRate() * 100);
			System.out.printf("    Packets Sent:  %,d%n", conn.getStats().getTotalPacketsSent());
			System.out.printf("    Packets Rcvd:  %,d%n", conn.getStats().getTotalPacketsReceived());
			System.out.printf("    Bytes:         %,d / %,d%n", conn.getStats().getTotalBytesReceived(), conn.getStats().getTotalBytesRequested());
		}
		
		System.out.println("\n" + CYAN + "=".repeat(70) + RESET + "\n");
	}

	public static void displayError(String message) {
		System.err.println("\n" + BOLD + "\u001B[31m" + "ERROR: " + message + RESET + "\n");
	}
	public static void displayInfo(String message) {
		System.out.println(YELLOW + message + RESET);
	}
}
