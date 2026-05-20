package com.s8.meta.env.agent.client;

import java.io.IOException;
import java.nio.ByteBuffer;

public abstract class Task {


	/*
	 * return the next state
	 */
	public abstract int onHeadSending(ByteBuffer buffer) throws IOException;
	
	
	/**
	 * 
	 * @param buffer
	 * @return
	 * @throws IOException
	 */
	public abstract void onBodySending(ByteBuffer buffer) throws IOException;
	

	
	
	
	/**
	 * Return the next state
	 * @param readBuffer
	 * @return
	 */
	public abstract int onHeadReceived(ByteBuffer buffer);
	
	
	/**
	 * Return the next state
	 * @param readBuffer
	 * @return
	 */
	public abstract void onBodyReceived(ByteBuffer buffer) throws IOException;
	
	

	


}
