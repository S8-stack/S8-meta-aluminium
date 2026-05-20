package com.s8.meta.env.agent.client;

import java.io.IOException;
import java.net.InetSocketAddress;
import java.nio.ByteBuffer;
import java.nio.channels.SelectionKey;
import java.nio.channels.Selector;
import java.nio.channels.SocketChannel;
import java.util.Iterator;
import java.util.LinkedList;
import java.util.Queue;

import com.s8.meta.env.agent.Agent;
import com.s8.meta.env.agent.Mode;

public class AgentClient {


	private final String host;

	private final int port;

	private boolean isVerbose;

	private Queue<Task> queue = new LinkedList<Task>();


	


	private Mode receptionMode = Mode.SEND_HEAD;


	public AgentClient(String host, int port, boolean isVerbose, Task... tasks) {
		super();
		this.host = host;
		this.port = port;
		this.isVerbose = isVerbose;

		for(Task task : tasks) { queue.add(task); }
	}


	public void run() throws IOException {
		Selector selector = Selector.open();
		SocketChannel clientSocket = SocketChannel.open();
		clientSocket.configureBlocking(false);

		// Start non-blocking connection
		clientSocket.connect(new InetSocketAddress(host, port));
		clientSocket.register(selector, SelectionKey.OP_CONNECT);

		if(isVerbose) {
			System.out.println("Connecting to " + host + ":" + port + "...");        	
		}


		ByteBuffer readBuffer = ByteBuffer.allocate(256);
		ByteBuffer writeBuffer = ByteBuffer.allocate(Agent.REQUEST_HEAD_LENGTH);
		
		Task task = queue.poll();

		boolean isRunning = task != null;
		while(isRunning) {

			selector.select();

			Iterator<SelectionKey> it = selector.selectedKeys().iterator();
			while (it.hasNext()) {
				SelectionKey key = it.next();
				it.remove();

				try {
					if (key.isConnectable()) {
						if (clientSocket.finishConnect()) {
							System.out.println(" Connected successfully!");

							// Send message
							writeBuffer = ByteBuffer.allocate(Agent.REQUEST_HEAD_LENGTH);
							int nBodyBytes = task.onHeadSending(readBuffer);
							

							writeBuffer.flip();
							clientSocket.write(writeBuffer);

							// Now listen for response
							receptionMode = Mode.SEND_BODY;
							writeBuffer = ByteBuffer.allocate(nBodyBytes);
							key.interestOps(SelectionKey.OP_READ);
						}
					} 
					else if (key.isWritable()) {

						int bytesWritten = clientSocket.write(writeBuffer);
						
						if (bytesWritten > 0 && !writeBuffer.hasRemaining()) {
							if(receptionMode == Mode.SEND_HEAD) {
								int nBodyBytes = task.onHeadSending(readBuffer);
								
								writeBuffer.flip();
								clientSocket.write(writeBuffer);

								// Now listen for response
								receptionMode = Mode.SEND_BODY;
								writeBuffer = ByteBuffer.allocate(nBodyBytes);
								key.interestOps(SelectionKey.OP_READ);
							}
							else if(receptionMode == Mode.RECEIVE_HEAD) {
								
								task.onBodySending(readBuffer);
								
								writeBuffer.flip();
								clientSocket.write(writeBuffer);

								// Now listen for response
								receptionMode = Mode.SEND_BODY;
								readBuffer = ByteBuffer.allocate(Agent.RESPONSE_HEAD_LENGTH);
								key.interestOps(SelectionKey.OP_READ);
							}
						}	
						else if(bytesWritten == -1) {

							// Close after one exchange
							System.out.println("Closing connection.");
							clientSocket.close();
							isRunning = false;
						}

					} 
					else if (key.isReadable()) {

						int bytesRead = clientSocket.read(readBuffer);

						if (bytesRead > 0 && !readBuffer.hasRemaining()) {
							readBuffer.flip();

							if(receptionMode == Mode.RECEIVE_HEAD) {

								int nBodyBytes = task.onHeadReceived(readBuffer);

								receptionMode = Mode.RECEIVE_BODY;
								readBuffer = ByteBuffer.allocate(nBodyBytes);
								key.interestOps(SelectionKey.OP_READ);
							}
							else if(receptionMode == Mode.RECEIVE_BODY) {

								task.onBodyReceived(readBuffer);

								task = queue.poll();
								isRunning = task != null;

								receptionMode = Mode.SEND_HEAD;
								writeBuffer = ByteBuffer.allocate(Agent.REQUEST_HEAD_LENGTH);
								key.interestOps(SelectionKey.OP_WRITE);
							}
						}
						else if(bytesRead == -1) {

							// Close after one exchange
							System.out.println("Closing connection.");
							clientSocket.close();
							isRunning = false;
						}
					}
				} catch (IOException e) {
					System.out.println("Connection error: " + e.getMessage());
					clientSocket.close();
					return;
				}
			}
		}
	}
}
