package com.s8.meta.env.agent.responses;

import java.io.IOException;
import java.nio.ByteBuffer;
import java.nio.charset.StandardCharsets;

import com.s8.meta.env.agent.Head;
import com.s8.meta.env.agent.Status;

public class SendOutput extends Response {
	
	public final static byte CODE = 0x62;
	
	
	private final Status status;
	
	private final byte[] bytes;
	
	
	public SendOutput(Status status, String text){
		super();
		this.status = status;
		this.bytes = text.getBytes(StandardCharsets.UTF_8);
	}


	@Override
	public Head onHeadSending() {
		return new Head(status, CODE, bytes.length + 4);
	}


	@Override
	public ByteBuffer onBodySending() throws IOException {
		ByteBuffer buffer = ByteBuffer.allocate(bytes.length + 4);
		buffer.putInt(bytes.length);
		buffer.put(bytes);
		return buffer;
	}
	
}
