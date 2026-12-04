package com.s8.meta.aluminium.log.v1;

import java.io.IOException;
import java.nio.ByteBuffer;
import java.nio.charset.StandardCharsets;

/*
 * 
 */
public class S8LogEntry {

	public final static byte TYPE_KEYWORD = 0x32;

	public final String type;

	public final static byte MESSAGE_KEYWORD = 0x32;

	public final String message;

	/**
	 * 
	 * @param type
	 * @param message
	 */
	public S8LogEntry(String type, String message) {
		super();
		this.type = type;
		this.message = message;
	}


	public Writable toWritable() {
		return new Writable(type.getBytes(StandardCharsets.UTF_8), message.getBytes(StandardCharsets.UTF_8));
	}
	
	
	
	/**
	 * 
	 * @param buffer
	 * @return
	 * @throws IOException
	 */
	public static S8LogEntry read(ByteBuffer buffer) throws IOException {
		
		/* type */
		if(buffer.get() != TYPE_KEYWORD) { throw new IOException("[S8Log] Expecting the type header at this point"); }
		int typeLength = buffer.get();
		byte[] typeBytes = new byte[typeLength];
		String type = new String(typeBytes, StandardCharsets.UTF_8);
		
		/* type */
		if(buffer.get() != MESSAGE_KEYWORD) { throw new IOException("[S8Log] Expecting the message header at this point"); }
		int messageLength = buffer.get();
		byte[] messageBytes = new byte[messageLength];
		String message = new String(messageBytes, StandardCharsets.UTF_8);
		
		return new S8LogEntry(type, message);
	}


	public static class Writable {

		private final byte[] type;
		
		private final byte[] message;
		
		
		public Writable(byte[] type, byte[] message) {
			super();
			this.type = type;
			this.message = message;
		}

		
		public int getByteCount() {
			return 2 + type.length + 5 + message.length;
		}
		
		public void write(ByteBuffer buffer) {
			
			/* type */
			buffer.put(TYPE_KEYWORD);
			buffer.put((byte) (type.length));
			buffer.put(type);
			
			/* message */
			buffer.put(MESSAGE_KEYWORD);
			buffer.put((byte) (message.length));
			buffer.put(message);
			
		}
	}



}
