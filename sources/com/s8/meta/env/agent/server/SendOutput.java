package com.s8.meta.env.agent.server;

import java.io.IOException;
import java.nio.ByteBuffer;

import com.s8.meta.env.agent.Agent;
import com.s8.meta.env.agent.BufferUtilities;

public class SendOutput extends State {
	
	public final static byte CODE = 0x62;
	
	
	
	
	public final ByteBuffer buffer;
	
	
	public SendOutput(String text){
		this.buffer = ByteBuffer.allocate(Agent.RESPONSE_HEAD_LENGTH);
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
