package com.s8.meta.env.agent.server;

import java.io.IOException;
import java.nio.ByteBuffer;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardOpenOption;

import com.s8.meta.env.agent.BufferUtilities;
import com.s8.meta.env.agent.Status;

/**
 * 
 */
public class LoadFiles extends Request {


	public final static byte CODE = 0x32;



	public LoadFiles(int bytecount) {
		super(bytecount);
	}




	@Override
	public Response onBodyReceived(ByteBuffer buffer) {
		try {
			int nFiles = buffer.getInt();

			for(int iFile = 0; iFile < nFiles; iFile++) {
				if(buffer.get() != 0x64) { throw new IOException("Error in format"); }
				Path path = Path.of(BufferUtilities.readUTF8String(buffer));
				byte[] file = BufferUtilities.readBytes(buffer);
				writeFileToDisk(path, file);
			}
			
			return new SendOutput(Status.OK, "All files copied");
		}
		catch(IOException e) {
			return new SendException(Status.ERROR, e);
		}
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

}
