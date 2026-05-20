package com.s8.meta.env.agent.server;

import java.io.IOException;
import java.nio.ByteBuffer;
import java.nio.channels.SelectionKey;
import java.nio.channels.SocketChannel;

import com.s8.meta.env.agent.Agent;
import com.s8.meta.env.agent.Mode;


/**
 * 
 */
public class Connection {
	
	public final SelectionKey key;
	
	public final SocketChannel clientSocket;
	
	public Mode mode;
	
	public State state;
	
	private ByteBuffer readBuffer = null;
	
	private ByteBuffer writeBuffer = null;
	
	public Connection(SelectionKey key ,SocketChannel clientSocket) {
		super();
		this.key = key;
		this.clientSocket = clientSocket;
		
		mode = Mode.RECEIVE_HEAD;
		readBuffer =  ByteBuffer.allocate(Agent.REQUEST_HEAD_LENGTH);
		key.interestOps(SelectionKey.OP_READ);     // Register for reading
		
	}
	

	
	
	public void read() throws IOException {
		if(mode.isReading()) {
			
			int bytesRead = clientSocket.read(readBuffer);
			
			if (bytesRead > 0 && !readBuffer.hasRemaining()) {
				readBuffer.flip();
				
				if(mode == Mode.RECEIVE_HEAD) {
					state = receiveHead(readBuffer);
					

					mode = Mode.RECEIVE_BODY;
					readBuffer =  ByteBuffer.allocate(state.requestBodyLength);
					key.interestOps(SelectionKey.OP_READ);     // Register for reading
					
				}
				else if(mode == Mode.RECEIVE_BODY) {
					
					state.onBodyReceived(readBuffer);
					
					mode = Mode.SEND_HEAD;
					writeBuffer =  ByteBuffer.allocate(Agent.RESPONSE_HEAD_LENGTH);
					state.onHeadSending(writeBuffer);
					key.interestOps(SelectionKey.OP_WRITE);     // Register for writing
				}

			} else if (bytesRead == -1) {
				System.out.println("Client disconnected");
				clientSocket.close();
			}
		}
	}
	
	

	public void write() throws IOException {
		if(mode.isWriting()) {
			
			int nBytesWritten = clientSocket.write(writeBuffer);
			
			if (nBytesWritten > 0 && !writeBuffer.hasRemaining()) {
				
				if(mode == Mode.SEND_HEAD) {
					
					mode = Mode.SEND_BODY;
					writeBuffer = state.onBodySending();
					key.interestOps(SelectionKey.OP_WRITE);     // Register for writing
					
				}
				else if(mode == Mode.SEND_BODY) {
					
					mode = Mode.RECEIVE_HEAD;
					readBuffer = ByteBuffer.allocate(Agent.REQUEST_HEAD_LENGTH);
					key.interestOps(SelectionKey.OP_READ);     // Register for writing
				}

			} else if (nBytesWritten == -1) {
				System.out.println("Client disconnected");
				clientSocket.close();
			}
		}
	}
	
	
	public static State receiveHead(ByteBuffer buffer) {
		
		int taskCode = buffer.get(0);
		
		int requestBodyLength = buffer.getInt(2);
		/*
		int properties = readBuffer.get();
		if(properties == 1) { System.out.print("hello"); }
		*/
		switch(taskCode) {
		
		case LoadFiles.CODE : return new LoadFiles(requestBodyLength);
		
		
		}
		return null;
	}
	
}
