package com.s8.meta.env.agent.server;

import java.io.IOException;
import java.nio.ByteBuffer;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardOpenOption;

import com.s8.meta.env.agent.BufferUtilities;

/**
 * 
 */
public class LoadFiles extends State {


	public final static byte CODE = 0x32;


	public final static byte[] MESSAGE = "All files written".getBytes(StandardCharsets.UTF_8);


	private int statusCode;

	private String statusMessage;

	private String output;


	public LoadFiles(int bytecount) {
		super(bytecount);
	}


	public static void writeFileToDisk( Path path, byte[] data) {

		try {
			// Create parent directories if they don't exist
			if (path.getParent() != null) {
				Files.createDirectories(path.getParent());
			}

			// Write the byte array to file
			Files.write(path, data, 
					StandardOpenOption.CREATE,           // Create file if not exists
					StandardOpenOption.TRUNCATE_EXISTING // Overwrite if exists
					);


		} catch (IOException e) {
			e.printStackTrace();
		}
	}


	@Override
	public void onBodyReceived(ByteBuffer buffer) {
		try {
			int nFiles = buffer.getInt();

			for(int iFile = 0; iFile < nFiles; iFile++) {
				if(buffer.get() != 0x64) { throw new IOException("Error in format"); }
				Path path = Path.of(BufferUtilities.readUTF8String(buffer));
				byte[] file = BufferUtilities.readBytes(buffer);
				writeFileToDisk(path, file);
			}
			
			statusCode = 0x20;
		}
		catch(IOException e) {
			statusCode = 0x47;
		}
	}


	@Override
	public int onHeadSending(ByteBuffer buffer) throws IOException {
		return 1024;
	}


	@Override
	public ByteBuffer onBodySending() throws IOException {
		ByteBuffer
	}

}
