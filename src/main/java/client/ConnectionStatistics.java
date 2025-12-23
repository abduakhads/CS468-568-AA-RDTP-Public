package client;

/**
 * ConnectionStatistics tracks statistics for a single connection.
 * total bytes sent/received, packet loss,
 * RTT, RTO, and throughput.
 */
public class ConnectionStatistics {
	private long totalBytesReceived;
	private long totalBytesRequested;
	private int totalPacketsSent;
	private int totalPacketsReceived;
	private int packetsLost;
	private double smoothedRTT;  // SRTT
	private double rttVariance;   // RTTVAR
	private double rto;           // Retransmission Timeout
	private long lastUpdateTime;
	private double currentThroughput;  // bytes per second

    //for sliding window calculation
    private int recentPacketsSent = 0;
    private int recentPacketsLost = 0;
    private static final int RESET_THRESHOLD = 50; // calc loss every 50 packets
	
	// RTT calculation
	private static final double ALPHA = 0.125;
	private static final double BETA = 0.25;
	private static final double K = 4.0;
	private static final long MIN_RTO = 200;   // 200ms
	private static final long MAX_RTO = 3000;  // 3 seconds
	private static final long INITIAL_RTO = 1000; // 1 second
	
	public ConnectionStatistics() {
		this.totalBytesReceived = 0;
		this.totalBytesRequested = 0;
		this.totalPacketsSent = 0;
		this.totalPacketsReceived = 0;
		this.packetsLost = 0;
		this.smoothedRTT = 0;
		this.rttVariance = 0;
		this.rto = INITIAL_RTO;
		this.lastUpdateTime = System.currentTimeMillis();
		this.currentThroughput = 0;
	}

	public synchronized void updateRTT(long measuredRTT) {
		if (smoothedRTT == 0) {
			// First measurement
			smoothedRTT = measuredRTT;
			rttVariance = measuredRTT / 2.0;
		} else {
			// Subsequent measurements
			double error = measuredRTT - smoothedRTT;
			rttVariance = (1 - BETA) * rttVariance + BETA * Math.abs(error);
			smoothedRTT = (1 - ALPHA) * smoothedRTT + ALPHA * measuredRTT;
		}
		
		// Calculate RTO
		rto = smoothedRTT + K * rttVariance;
		rto = Math.max(MIN_RTO, Math.min(MAX_RTO, rto));
	}
	
	public synchronized void recordPacketSent() {
		totalPacketsSent++;
        recentPacketsSent++;
	}
	
	public synchronized void recordPacketReceived(int bytes) {
		totalPacketsReceived++;
		totalBytesReceived += bytes;
		
		// Update throughput
		long now = System.currentTimeMillis();
		long elapsed = now - lastUpdateTime;
		if (elapsed > 0) {
			currentThroughput = (bytes * 1000.0) / elapsed;  // bytes/sec
		}
		lastUpdateTime = now;
	}
	
	public synchronized void recordPacketLost() {
		packetsLost++;
        recentPacketsLost++;
	}
	public synchronized void recordBytesRequested(long bytes) {
		totalBytesRequested += bytes;
	}
	
	public synchronized double getPacketLossRate() {
		int total = totalPacketsSent;
		if (total == 0) return 0.0;
		return (double) packetsLost / total;
	}
	
	public synchronized double getEfficiency() {
		if (totalBytesRequested == 0) return 1.0;
		return (double) totalBytesReceived / totalBytesRequested;
	}

    // New method for decision making
    public synchronized double getRecentPacketLossRate() {
        if (recentPacketsSent == 0) return 0.0;
        double rate = (double) recentPacketsLost / recentPacketsSent;

        // Reset counters if we have enough data sample
        if (recentPacketsSent > RESET_THRESHOLD) {
            recentPacketsSent = 0;
            recentPacketsLost = 0;
        }
        return rate;
    }
	
	public synchronized double getThroughput() {
		return currentThroughput;
	}
	public synchronized double getThroughputMBps() {
		return currentThroughput / (1024.0 * 1024.0);
	}
	public synchronized long getRTO() {
		return (long) rto;
	}
	public synchronized long getSmoothedRTT() {
		return (long) smoothedRTT;
	}
	public synchronized long getTotalBytesReceived() {
		return totalBytesReceived;
	}
	public synchronized long getTotalBytesRequested() {
		return totalBytesRequested;
	}
	public synchronized int getTotalPacketsSent() {
		return totalPacketsSent;
	}
	public synchronized int getTotalPacketsReceived() {
		return totalPacketsReceived;
	}
	public synchronized int getPacketsLost() {
		return packetsLost;
	}
	

	public synchronized double getScore() {
//		double lossRate = getPacketLossRate();
		double lossRate = getRecentPacketLossRate();
		double throughput = getThroughputMBps();
		double rtt = getSmoothedRTT();

		// Higher throughput = better, lower loss = better, lower RTT = better
		double score = throughput * 100.0 - (lossRate * 50.0) - (rtt / 100.0);
		return Math.max(0, score);
	}
	
	@Override
	public synchronized String toString() {
		return String.format("Stats[throughput=%.2f MB/s, RTT=%dms, loss=%.1f%%, efficiency=%.2f%%]",
			getThroughputMBps(), getSmoothedRTT(), getPacketLossRate() * 100, getEfficiency() * 100);
	}
}
