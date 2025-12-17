package model;

import java.security.InvalidParameterException;
import java.util.Arrays;

/**
 * request from client to server.
 * Structure: [request_type:1][file_id:1][start_byte:4][end_byte:4][data: byte[]]
 * s
 */
public class RequestType {
	
	public static class REQUEST_TYPES {
		public static final int GET_FILE_LIST = 1;
		public static final int GET_FILE_SIZE = 2;
		public static final int GET_FILE_DATA = 3;
	}

	private int requestType;
	private int file_id;
	private long start_byte;
	private long end_byte;
	private byte[] data;
	
	public RequestType(int requestType, int file_id, long start_byte, long end_byte, byte[] data) {
		this.requestType = requestType;
		this.file_id = file_id;
		this.start_byte = start_byte;
		this.end_byte = end_byte;
		this.data = data;
	}
	
	public RequestType(byte[] rawData) {
		if (rawData.length < 10) {
			throw new InvalidParameterException("Invalid Header - minimum 10 bytes required");
		}
		requestType = (int) rawData[0] & 0xFF;
		file_id = (int) rawData[1] & 0xFF;
		start_byte = 0;
		for (int i = 2; i < 6; i++) {
			start_byte = (start_byte << 8) | ((int) rawData[i] & 0xFF);
		}
		end_byte = 0;
		for (int i = 6; i < 10; i++) {
			end_byte = (end_byte << 8) | ((int) rawData[i] & 0xFF);
		}
		data = Arrays.copyOfRange(rawData, 10, rawData.length);
	}
	
	public byte[] toByteArray() {
		int dataLength = 0;
		if (data != null) {
			dataLength = data.length;
		}
		byte[] rawData = new byte[10 + dataLength];
		rawData[0] = (byte) (requestType & 0xFF);
		rawData[1] = (byte) (file_id & 0xFF);
		long tmp = start_byte;
		for (int i = 5; i > 1; i--) {
			rawData[i] = (byte) (tmp & 0xFF);
			tmp >>= 8;
		}
		tmp = end_byte;
		for (int i = 9; i > 5; i--) {
			rawData[i] = (byte) (tmp & 0xFF);
			tmp >>= 8;
		}
		if (data != null) {System.arraycopy(data, 0, rawData, 10, dataLength);}
		return rawData;
	}
	
	public int getRequestType() {
		return requestType;
	}
	public int getFile_id() {
		return file_id;
	}
	public long getStart_byte() {
		return start_byte;
	}
	public long getEnd_byte() {
		return end_byte;
	}
	public byte[] getData() {
		return data;
	}
	
	@Override
	public String toString() {
		return String.format("Request[type=%d, file=%d, range=%d-%d]", 
			requestType, file_id, start_byte, end_byte);
	}
}
