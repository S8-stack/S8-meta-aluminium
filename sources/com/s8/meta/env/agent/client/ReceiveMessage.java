package com.s8.meta.env.agent.client;

import java.io.IOException;
import java.nio.ByteBuffer;
import java.nio.charset.StandardCharsets;

import com.s8.meta.env.agent.Head;

public class ReceiveMessage extends Response {
	
	public final static byte CODE = 0x62;
	
	
	public ReceiveMessage(Head head){
		super(head);
	}
	

	@Override
	public void onBodyReceived(ByteBuffer buffer) throws IOException {
		byte[] bytes = new byte[head.bodyLength];
		buffer.get(bytes);
		String str = new String(bytes, StandardCharsets.UTF_8);
		System.out.println(str);
	}

}
