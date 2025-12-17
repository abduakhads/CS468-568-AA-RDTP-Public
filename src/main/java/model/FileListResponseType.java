package model;

import java.security.InvalidParameterException;

/**
 * response file list request.
 * Structure: [response_type:1][file_id:1][start_byte:4][end_byte:4][data: byte[]]
 * file_id: number of files
 * data: list of file descriptors
 */
public class FileListResponseType extends ResponseType {
	private FileDescriptor[] files = null;
	
	public FileListResponseType(int responseType, int file_id, long start_byte, long end_byte, byte[] data) {
		super(responseType, file_id, start_byte, end_byte, data);
		setFileDescriptors();
	}
	
	public FileListResponseType(byte[] rawData) {
		super(rawData);
		setFileDescriptors();
	}
	
	private void setFileDescriptors() {
		files = new FileDescriptor[this.getFile_id()];
		byte[] data = this.getData();
		
		int foundFiles = 0;
		int dataIndex = 0;
		while (foundFiles < files.length && dataIndex < data.length) {
			int file_id = ((int) data[dataIndex] & 0xFF);
			dataIndex++;
			StringBuilder file_name = new StringBuilder();
			while (dataIndex < data.length && data[dataIndex] != '\0') {
				file_name.append((char) data[dataIndex]);
				dataIndex++;
			}
			files[foundFiles] = new FileDescriptor(file_id, file_name.toString());
			foundFiles++;
			dataIndex++;
		}
		
		if (foundFiles != files.length) {
			throw new InvalidParameterException("Number of files does not match found files");
		}
	}
	
	public FileDescriptor[] getFileDescriptors() {
		return files;
	}
	
	@Override
	public String toString() {
		StringBuilder sb = new StringBuilder("\nFile List Response:\n");
		for (FileDescriptor file : getFileDescriptors()) {
			sb.append("  ").append(file.toString()).append("\n");
		}
		return sb.toString();
	}
}
