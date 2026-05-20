package com.s8.meta.env.agent.client;

import java.io.IOException;
import java.nio.ByteBuffer;

import com.s8.meta.env.agent.Head;

public abstract class Request {
	
	public abstract Head onHeadSending();
	
	
	public abstract ByteBuffer onBodySending() throws IOException;

}
