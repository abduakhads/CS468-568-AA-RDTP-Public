package util;

import java.io.File;
import java.io.FileInputStream;
import java.io.IOException;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;

public class MD5Calculator {

	/**
	 * Calculates the MD5 checksum of a file.
	 *
	 * @param filePath the path to the file
	 * @return the MD5 checksum as a hexadecimal string
	 * @throws IOException if an I/O error occurs
	 * @throws NoSuchAlgorithmException if MD5 algorithm is not available
	 */
	public static String calculateMD5(String filePath)
			throws IOException, NoSuchAlgorithmException {
		MessageDigest md = MessageDigest.getInstance("MD5");
		
		try (FileInputStream fis = new FileInputStream(new File(filePath))) {
			byte[] buffer = new byte[8192];
			int bytesRead;
			
			while ((bytesRead = fis.read(buffer)) != -1) {
				md.update(buffer, 0, bytesRead);
			}
		}
		byte[] digest = md.digest();
		return bytesToHex(digest);
	}

	private static String bytesToHex(byte[] bytes) {
		StringBuilder sb = new StringBuilder();
		for (byte b : bytes) {
			sb.append(String.format("%02x", b));
		}
		return sb.toString();
	}
}
