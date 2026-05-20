package com.s8.meta.env.agent.server;

import java.io.IOException;
import java.nio.ByteBuffer;

import com.s8.meta.env.agent.BufferUtilities;

public class ReceiveMessage extends State {
	
	public final static byte CODE = 0x12;
	
	
	public final static int MESSAGE_CAPACITY = 256;
	

	@Override
	public boolean hasBytesToRead() {
		return true;
	}

	@Override
	public int nBytesToRead() {
		return MESSAGE_CAPACITY;
	}

	@Override
	public State onRead(ByteBuffer buffer) throws IOException {
		String message = BufferUtilities.readUTF8String(buffer);
		System.out.println(message);
		return new ReceiveHead();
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

}
