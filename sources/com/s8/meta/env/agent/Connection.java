package com.s8.meta.env.agent;

import java.io.IOException;
import java.nio.ByteBuffer;
import java.nio.channels.SelectionKey;
import java.nio.channels.SocketChannel;


/**
 * 
 */
public class Connection {
	
	public final SelectionKey key;
	
	public final SocketChannel clientSocket;
	
	public State state;
	
	private ByteBuffer readBuffer = null;
	
	private ByteBuffer writeBuffer = null;
	
	public Connection(SelectionKey key ,SocketChannel clientSocket) {
		super();
		this.key = key;
		this.clientSocket = clientSocket;
		
		setState(new SwitchTask());
	}
	
	
	
	public void setState(State state) {
		
		if(state.hasBytesToRead()) {
			readBuffer = ByteBuffer.allocate(state.nBytesToRead());
			key.interestOps(SelectionKey.OP_READ);     // Register for reading
		}
		
		if(state.hasBytesToWrite()) {
			writeBuffer = state.bytesToWrite();
			key.interestOps(SelectionKey.OP_WRITE);     // Register for reading
		}
	}
	
	
	
	public void read() throws IOException {
		if(state.hasBytesToRead()) {
			
			int bytesRead = clientSocket.read(readBuffer);
			
			if (bytesRead > 0 && !readBuffer.hasRemaining()) {
				
				readBuffer.flip();
				State nextState = state.onRead(readBuffer);
				readBuffer.clear();
				
				setState(nextState);

			} else if (bytesRead == -1) {
				System.out.println("Client disconnected");
				clientSocket.close();
			}
		}
	}
	
	

	public void write() throws IOException {
		if(state.hasBytesToWrite()) {
			
			int bytesRead = clientSocket.write(writeBuffer);
			
			if (bytesRead > 0 && !writeBuffer.hasRemaining()) {
				
				State nextState = state.onWritten();
				
				setState(nextState);

			} else if (bytesRead == -1) {
				System.out.println("Client disconnected");
				clientSocket.close();
			}
		}
	}
	
}
