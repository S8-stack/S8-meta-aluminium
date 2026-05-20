package com.s8.meta.env.agent.client;

import java.io.IOException;
import java.nio.ByteBuffer;
import java.nio.charset.StandardCharsets;

import com.s8.meta.env.agent.server.ReceiveMessage;

public class SendMessage extends Task {
	
	public final byte[] bytes;
	
	
	

	public SendMessage(String message) {
		super();
		this.bytes = message.getBytes(StandardCharsets.UTF_8);
	}

	@Override
	public int onHeadSending(ByteBuffer buffer) throws IOException {
		buffer.put(ReceiveMessage.CODE);
		buffer.putInt(bytes.length);
		return bytes.length;
	}

	@Override
	public void onBodySending(ByteBuffer buffer) throws IOException {
		buffer.put(bytes);
	}

	@Override
	public int onHeadReceived(ByteBuffer buffer) {
		return 0;
	}

	@Override
	public void onBodyReceived(ByteBuffer buffer) throws IOException {
		
	}
	
	
}
