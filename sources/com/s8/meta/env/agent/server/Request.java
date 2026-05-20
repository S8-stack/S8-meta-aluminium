package com.s8.meta.env.agent.server;

import java.io.IOException;
import java.nio.ByteBuffer;

public abstract class Request {


	public int bodyLength;
	
	
	public Request(int bodyLength) {
		super();
		this.bodyLength = bodyLength;
	}


	public abstract Response onBodyReceived(ByteBuffer buffer) throws IOException;
	
}
