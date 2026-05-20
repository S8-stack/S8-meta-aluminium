package com.s8.meta.env.agent.server;

import java.io.IOException;
import java.nio.ByteBuffer;

import com.s8.meta.env.agent.Agent;

public class ReceiveHead extends State {


	@Override
	public boolean hasBytesToRead() {
		return true;
	}


	@Override
	public int nBytesToRead() {
		return Agent.REQUEST_HEAD_LENGTH;
	}


	@Override
	public State onRead(ByteBuffer buffer) {
		int taskCode = buffer.get(0);
		/*
		int properties = readBuffer.get();
		if(properties == 1) { System.out.print("hello"); }
		*/
		switch(taskCode) {
		
		case LoadFiles.CODE : return new LoadFiles(buffer.getInt(2));
		
		
		}
		return null;
	}


	@Override
	public boolean hasBytesToWrite() {
		return false;
	}


	@Override
	public ByteBuffer bytesToWrite() {
		return null;
	}


	@Override
	public State onWritten() throws IOException {
		throw new IOException("Nothing to write");
	}

}
