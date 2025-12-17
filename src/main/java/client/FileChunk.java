package client;

/**
 * Chunk  of file to be downloaded.
 * Represents a byte range [startByte, endByte].
 * data, status, request time, retry count.
 */
public class FileChunk implements Comparable<FileChunk> {
	private final long startByte;
	private final long endByte;
	private byte[] data;
	private boolean received;
	private long requestTime;
	private int retryCount;
	
	public FileChunk(long startByte, long endByte) {
		this.startByte = startByte;
		this.endByte = endByte;
		this.received = false;
		this.retryCount = 0;
	}
	public void setData(byte[] data) {
		this.data = data;
		this.received = true;
	}

	public long getStartByte() {
		return startByte;
	}
	public long getEndByte() {
		return endByte;
	}
	public byte[] getData() {
		return data;
	}
	public boolean isReceived() {
		return received;
	}
	public long getRequestTime() {
		return requestTime;
	}
	public void setRequestTime(long requestTime) {
		this.requestTime = requestTime;
	}
	public int getRetryCount() {
		return retryCount;
	}
	public void incrementRetryCount() {
		this.retryCount++;
	}
	public long getSize() {
		return endByte - startByte + 1;
	}
	
	@Override
	public int compareTo(FileChunk other) {
		return Long.compare(this.startByte, other.startByte);
	}
	
	@Override
	public String toString() {
		return String.format("Chunk[%d-%d, size=%d, received=%s, retries=%d]", startByte, endByte, getSize(), received, retryCount);
	}
}
