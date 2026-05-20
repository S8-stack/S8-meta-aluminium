package com.s8.meta.env.agent.client;

import java.io.IOException;
import java.net.InetSocketAddress;
import java.nio.channels.SelectionKey;
import java.nio.channels.Selector;
import java.nio.channels.SocketChannel;
import java.util.Iterator;

public class AgentClient {


	private final String host;

	private final int port;

	private boolean isVerbose;



	
	private Connection connection;
	


	public AgentClient(String host, int port, boolean isVerbose) {
		super();
		this.host = host;
		this.port = port;
		this.isVerbose = isVerbose;

	}


	public void run(Request... request) throws IOException {
		Selector selector = Selector.open();
		SocketChannel clientSocket = SocketChannel.open();
		clientSocket.configureBlocking(false);

		// Start non-blocking connection
		clientSocket.connect(new InetSocketAddress(host, port));
		clientSocket.register(selector, SelectionKey.OP_CONNECT);

		if(isVerbose) {
			System.out.println("Connecting to " + host + ":" + port + "...");        	
		}

		

		boolean isRunning = true;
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

							connection = new Connection(key, clientSocket);
							connection.setup(request);
						}
					} 
					else if (key.isWritable()) {

						connection.write();
						
						if(connection.isClosed()) {
							System.out.println("Closing connection.");
							isRunning = false;
						}
					} 
					else if (key.isReadable()) {

						connection.read();
					
						if(connection.isClosed()) {
							System.out.println("Closing connection.");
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
