package com.s8.meta.env.agent.client;

import java.io.IOException;
import java.nio.ByteBuffer;
import java.nio.channels.SelectionKey;
import java.nio.channels.SocketChannel;
import java.util.LinkedList;
import java.util.Queue;

import com.s8.meta.env.agent.Head;
import com.s8.meta.env.agent.Mode;
import com.s8.meta.env.agent.Status;

public class Connection {
	
public final SelectionKey key;
	
	public final SocketChannel clientSocket;
	
	private Mode mode;
	
	/** current request */
	private Request request;
	
	
	/**
	 * current response
	 */
	private Response response;
	
	private ByteBuffer readBuffer = null;
	
	private ByteBuffer writeBuffer = null;
	
	private boolean isClosed = false;

	private Queue<Request> queue = new LinkedList<Request>();

	
	public Connection(SelectionKey key ,SocketChannel clientSocket) {
		super();
		this.key = key;
		this.clientSocket = clientSocket;
		
		
	}
	
	
	public void addRequest(Request request) {
		queue.add(request);
	}

	
	public void setup(Request[] requests) throws IOException {
		for(Request request : requests) { queue.add(request); }
		loadNextRequest();
	}
	
	public void loadNextRequest() throws IOException {
		
		request = queue.poll();
		
		if(request != null) {
			mode = Mode.SEND_HEAD;
			writeBuffer = request.onHeadSending().write();
			writeBuffer.flip();
			key.interestOps(SelectionKey.OP_WRITE);     // Register for reading	
		}
		else {
			close();
		}
	}
	
	

	public void write() throws IOException {
		if(mode.isWriting()) {
			
			int nBytesWritten = clientSocket.write(writeBuffer);
			
			if (nBytesWritten > 0 && !writeBuffer.hasRemaining()) {
				
				if(mode == Mode.SEND_HEAD) {
					
					mode = Mode.SEND_BODY;
					writeBuffer = request.onBodySending();
					writeBuffer.flip();
					key.interestOps(SelectionKey.OP_WRITE);     // Register for writing
					
				}
				else if(mode == Mode.SEND_BODY) {
					
					mode = Mode.RECEIVE_HEAD;
					readBuffer = ByteBuffer.allocate(Head.HEAD_LENGTH);
					key.interestOps(SelectionKey.OP_READ);     // Register for writing
				}

			} else if (nBytesWritten == -1) {
				System.out.println("Client disconnected");
				close();
			}
		}
	}
	
	public void read() throws IOException {
		if(mode.isReading()) {
			
			int bytesRead = clientSocket.read(readBuffer);
			
			if (bytesRead > 0 && !readBuffer.hasRemaining()) {
				readBuffer.flip();
				
				if(mode == Mode.RECEIVE_HEAD) {
					response = readResponse(readBuffer);
					
					mode = Mode.RECEIVE_BODY;
					readBuffer =  ByteBuffer.allocate(response.head.bodyLength);
					key.interestOps(SelectionKey.OP_READ);     // Register for reading
					
				}
				else if(mode == Mode.RECEIVE_BODY) {
					
					response.onBodyReceived(readBuffer);
					
					if(response.head.status == Status.OK) {
						loadNextRequest();
					}
					else {
						close();
					}
					
				}

			} else if (bytesRead == -1) {
				System.out.println("Client disconnected");
				close();
			}
		}
	}
	
	
	private void close() throws IOException {
		clientSocket.close();
		isClosed = true;
	}

	
	public boolean isClosed() {
		return isClosed;
	}
	

	private static Response readResponse(ByteBuffer buffer) throws IOException {
		
		Head head = Head.read(buffer);
		
		/*
		int properties = readBuffer.get();
		if(properties == 1) { System.out.print("hello"); }
		*/
		int code = head.bodyType;
		
		switch(code) {
		
		case ReceiveMessage.CODE : return new ReceiveMessage(head);
		
		default : throw new IOException("Unknown request code : 0x"+ Integer.toHexString(code));
		
		}
	}
}
