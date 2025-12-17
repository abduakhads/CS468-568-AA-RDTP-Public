package model;

/**
 * response file data request.
 * Structure: [response_type:1][file_id:1][start_byte:4][end_byte:4][data: byte[]]
 * data: file data bytes
 */
public class FileDataResponseType extends ResponseType {
	
	public FileDataResponseType(int responseType, int file_id, long start_byte, long end_byte, byte[] data) {
		super(responseType, file_id, start_byte, end_byte, data);
	}
	
	public FileDataResponseType(byte[] rawData) {
		super(rawData);
	}
	public void setStartByte(long start_byte) {
		this.start_byte = start_byte;
	}
	public void setEndByte(long end_byte) {
		this.end_byte = end_byte;
	}
	public void setData(byte[] data) {
		this.data = data;
	}
	
	@Override
	public String toString() {
		return String.format("FileDataResponse[file=%d, range=%d-%d, bytes=%d]", 
			this.getFile_id(), this.getStart_byte(), this.getEnd_byte(), 
			getData() != null ? getData().length : 0);
	}
}
