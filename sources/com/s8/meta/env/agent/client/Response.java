package com.s8.meta.env.agent.client;

import java.io.IOException;
import java.nio.ByteBuffer;

import com.s8.meta.env.agent.Head;

public abstract class Response {


	public final Head head;
	
	
	public Response(Head head) {
		super();
		this.head = head;
	}


	public abstract void onBodyReceived(ByteBuffer buffer) throws IOException;
	
}
