package com.s8.meta.aluminium.log.v1;

import java.io.IOException;
import java.nio.ByteBuffer;
import java.nio.channels.FileChannel;
import java.nio.file.Path;
import java.nio.file.StandardOpenOption;
import java.util.ArrayList;
import java.util.List;

public class S8LogBatch {

	public final static byte BATCH_HEADER = 0x64;

	
	/**
	 * btach header (1 byte) and properties (1bytes), nb of entries(4 bytes), bytecount (4 bytes)
	 */
	public final static byte HEADER_LENGTH = 10;

	
	
	public final List<S8LogEntry> entries;


	public S8LogBatch() {
		super();
		this.entries = new ArrayList<>();
	}
	
	public S8LogBatch(List<S8LogEntry> entries) {
		super();
		this.entries = entries;
	}


	public void write(Path logPath) throws IOException {

		
		int byteCount = HEADER_LENGTH;

		List<S8LogEntry.Writable> writables = new ArrayList<>();
		for(S8LogEntry entry : entries) {
			S8LogEntry.Writable writable = entry.toWritable();
			byteCount += writable.getByteCount();
			writables.add(writable);
		};

		ByteBuffer buffer = ByteBuffer.allocateDirect(byteCount);

		buffer.put(BATCH_HEADER);
		buffer.put((byte) 0x00); /* properties (not used) */
		buffer.putInt(entries.size());
		buffer.putInt(byteCount);

		writables.forEach(w -> w.write(buffer));



		FileChannel channel = FileChannel.open(logPath,
				StandardOpenOption.CREATE,
				StandardOpenOption.WRITE,
				StandardOpenOption.APPEND);

		buffer.flip();
		channel.write(buffer);
		buffer.clear();

		channel.force(false);   // fast durability (data only, no metadata)


		channel.close();
	}

	
	public static S8LogBatch read(Path logPath) throws IOException {
	
		FileChannel channel = FileChannel.open(logPath, StandardOpenOption.READ);
		
		ByteBuffer buffer = ByteBuffer.allocateDirect(HEADER_LENGTH);
		channel.read(buffer);
		buffer.flip();
		
		if(buffer.get() != BATCH_HEADER) { throw new IOException("Buffer data corrupted"); }
		
		int properties = buffer.get();
		if(properties != 0x00) { throw new IOException("Buffer data corrupted"); }
		

		int nEntries = buffer.getInt();
		int bytecount = buffer.getInt();
		
		buffer = ByteBuffer.allocateDirect(bytecount);
		
		List<S8LogEntry> entries = new ArrayList<>();
		for(int i = 0; i < nEntries; i++) {
			entries.add(S8LogEntry.read(buffer));
		}
		
		channel.close();
		
		return new S8LogBatch(entries);
	}

}
