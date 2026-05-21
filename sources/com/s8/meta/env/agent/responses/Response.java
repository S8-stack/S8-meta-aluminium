package com.s8.meta.env.agent.responses;

import java.io.IOException;
import java.nio.ByteBuffer;

import com.s8.meta.env.agent.Head;

public abstract class Response {
	
	public abstract Head onHeadSending();
	
	
	public abstract ByteBuffer onBodySending() throws IOException;

}
