package com.s8.meta.env.agent;


import java.io.IOException;
import java.net.InetSocketAddress;
import java.nio.channels.SelectionKey;
import java.nio.channels.Selector;
import java.nio.channels.ServerSocketChannel;
import java.nio.channels.SocketChannel;
import java.util.Iterator;


public class AgentServer {

	public static final int DEFAULT_PORT = 3000;
	
	public class Properties {
		public int port = DEFAULT_PORT;
		public boolean isVerbose = false;
	}

	
	
	private final int port;
	
	private final boolean isVerbose;
	
	boolean isRunning = false;
	
	
	
	public AgentServer(Properties properties) {
		super();
		this.port = properties.port;
		this.isVerbose = properties.isVerbose;
	}
	
	
	public void run() throws IOException {
		
		Selector selector = Selector.open();
		ServerSocketChannel serverChannel = ServerSocketChannel.open();

		serverChannel.bind(new InetSocketAddress(port));
		serverChannel.configureBlocking(false);
		serverChannel.register(selector, SelectionKey.OP_ACCEPT);

		if(isVerbose) {
			System.out.println("[Agent Server] Server listening on port " + port);			
		}

		isRunning = true;

		while (isRunning) {
			selector.select();

			Iterator<SelectionKey> keyIterator = selector.selectedKeys().iterator();

			while (keyIterator.hasNext()) {
				SelectionKey key = keyIterator.next();
				keyIterator.remove();

				try {
					if (key.isAcceptable()) {
						SocketChannel clientSocket = ((ServerSocketChannel) key.channel()).accept();
						clientSocket.configureBlocking(false);
						clientSocket.register(selector, SelectionKey.OP_READ);
						if(isVerbose) {
							System.out.println("Client connected: " + clientSocket.getRemoteAddress());	
						}
						key.attach(new Connection(key, clientSocket));
					} 
					else if (key.isReadable()) {

						Connection connection = (Connection) key.attachment();						
						connection.read();
						
					} 
					else if (key.isWritable()) {
						Connection connection = (Connection) key.attachment();						
						connection.write();
					}
				} catch (IOException e) {
					System.out.println("Client error: " + e.getMessage());
					key.cancel();
					key.channel().close();
				}
			}
		}
	}
	
	
	
	
}
