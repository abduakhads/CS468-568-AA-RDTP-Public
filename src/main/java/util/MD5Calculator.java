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


	public static void main(String[] args) {
		if (args.length != 2) {
			System.err.println("Usage: java util.MD5Calculator <file1> <file2>");
			System.exit(2);
		}

		String path1 = args[0];
		String path2 = args[1];
		File file1 = new File(path1);
		File file2 = new File(path2);

		if (!file1.isFile() || !file2.isFile()) {
			System.err.println("Both arguments must be existing files.");
			System.exit(3);
		}

		try {
			String md5_1 = calculateMD5(path1);
			String md5_2 = calculateMD5(path2);

			System.out.println("MD5(" + file1.getPath() + ") = " + md5_1);
			System.out.println("MD5(" + file2.getPath() + ") = " + md5_2);

			if (md5_1.equals(md5_2)) {
				System.out.println("Files are identical (same MD5).");
				System.exit(0);
			} else {
				System.out.println("Files differ (different MD5).");
				System.exit(1);
			}
		} catch (IOException | NoSuchAlgorithmException e) {
			System.err.println("Error calculating MD5: " + e.getMessage());
			System.exit(4);
		}
	}

}
