package com.s8.meta.env.agent;

import java.io.IOException;
import java.nio.ByteBuffer;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardOpenOption;

/**
 * 
 */
public class LoadFiles extends State {
	
	
	public final static int CODE = 0x32;

	public final int bytecount;
	
	
	public LoadFiles(int bytecount) {
		super();
		this.bytecount = bytecount;
	}
	

	@Override
	public boolean hasBytesToRead() {
		return true;
	}

	@Override
	public int nBytesToRead() {
		return bytecount;
	}

	@Override
	public State onRead(ByteBuffer buffer) throws IOException {
		int nFiles = buffer.getInt();
		
		for(int iFile = 0; iFile < nFiles; iFile++) {
			if(buffer.get() != 0x64) { throw new IOException("Error in format"); }
			Path path = Path.of(readUTF8String(buffer));
			byte[] file = readBytes(buffer);
			writeFileToDisk(path, file);
		}
		return new SwitchTask();
	}

	@Override
	public boolean hasBytesToWrite() {
		return false;
	}

	@Override
	public ByteBuffer bytesToWrite() {
		return null;
	}

	@Override
	public State onWritten() throws IOException {
		throw new IOException("Nothing to write");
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
