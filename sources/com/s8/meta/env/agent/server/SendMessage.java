package com.s8.meta.env.agent.server;

import java.io.IOException;
import java.nio.ByteBuffer;

import com.s8.meta.env.agent.BufferUtilities;

public class SendMessage extends State {
	
	public final static byte CODE = 0x62;
	
	
	public final static int CAPACITY = 256;
	
	
	public final ByteBuffer buffer;
	
	
	public SendMessage(String text){
		this.buffer = ByteBuffer.allocate(CAPACITY);
		this.buffer.put(CODE);
		BufferUtilities.writeUTF8String(text, buffer);
		
	}
	

	@Override
	public boolean hasBytesToRead() {
		return false;
	}

	@Override
	public int nBytesToRead() {
		return 0;
	}

	@Override
	public State onRead(ByteBuffer buffer) throws IOException {
		throw new IOException("Nothing to read");
	}

	@Override
	public boolean hasBytesToWrite() {
		return true;
	}

	@Override
	public ByteBuffer bytesToWrite() {
		return buffer;
	}

	@Override
	public State onWritten() throws IOException {
		return new ReceiveHead();
	}

}
