package com.s8.meta.env.agent.server;

import java.io.IOException;
import java.nio.ByteBuffer;

public abstract class State {

	public final int requestBodyLength;
	
	
	public State(int requestBodyLength) {
		super();
		this.requestBodyLength = requestBodyLength;
	}


	public abstract void onBodyReceived(ByteBuffer buffer) throws IOException;

	
	
	public abstract int onHeadSending(ByteBuffer buffer) throws IOException;

	
	public abstract ByteBuffer onBodySending() throws IOException;

	
}
