package com.s8.meta.env.agent;

import java.io.IOException;
import java.nio.ByteBuffer;
import java.nio.charset.StandardCharsets;

public abstract class State {

	public abstract boolean hasBytesToRead();

	public abstract int nBytesToRead();

	
	/**
	 * Return the next state
	 * @param readBuffer
	 * @return
	 */
	public abstract State onRead(ByteBuffer buffer) throws IOException;

	
	public abstract boolean hasBytesToWrite();

	public abstract ByteBuffer bytesToWrite();

	
	/*
	 * return the next state
	 */
	public abstract State onWritten() throws IOException;
	
	
	
	
	/**
	 * 
	 * @param buffer
	 * @return
	 */
	public String readUTF8String(ByteBuffer buffer) {
		return new String(readBytes(buffer), StandardCharsets.UTF_8);
	}
	
	
	
	
	/**
	 * 
	 * @param buffer
	 * @return
	 */
	public byte[] readBytes(ByteBuffer buffer) {
		int nBytes = buffer.getInt();
		byte[] bytes = new byte[nBytes];
		buffer.get(bytes);
		return bytes;
	}
	
	
	public void writeUTF8String(String str, ByteBuffer buffer) {
		writeBytes(str.getBytes(StandardCharsets.UTF_8), buffer);
	}
	
	
	
	
	/**
	 * 
	 * @param buffer
	 * @return
	 */
	public void writeBytes(byte[] bytes, ByteBuffer buffer) {
		int nBytes = bytes.length;
		buffer.putInt(nBytes);
		buffer.get(bytes);
	}

}
