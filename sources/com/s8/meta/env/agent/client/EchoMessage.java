package com.s8.meta.env.agent.client;

import java.io.IOException;
import java.nio.ByteBuffer;
import java.nio.charset.StandardCharsets;

import com.s8.meta.env.agent.Head;
import com.s8.meta.env.agent.Status;

public class EchoMessage extends Request {
	
	public final static byte CODE = (byte) 0x23;
	
	
	public final byte[] bytes;
	
	
	public EchoMessage(String str) {
		super();
		this.bytes = str.getBytes(StandardCharsets.UTF_8);
	}

	@Override
	public Head onHeadSending() {
		return new Head(Status.OK, CODE, bytes.length);
	}

	@Override
	public ByteBuffer onBodySending() throws IOException {
		ByteBuffer buffer = ByteBuffer.allocate(bytes.length);
		buffer.put(bytes);
		return buffer;
	}

}
