package com.s8.meta.env.agent;

import java.io.IOException;
import java.net.InetSocketAddress;
import java.nio.ByteBuffer;
import java.nio.channels.SelectionKey;
import java.nio.channels.Selector;
import java.nio.channels.SocketChannel;
import java.nio.charset.StandardCharsets;
import java.util.Iterator;

public class AgentClient {

	private static final String HOST = "localhost";
    private static final int PORT = 3000;
    private static final String MESSAGE = "Hello from NIO Client!\n";

    public static void main(String[] args) throws IOException {
        Selector selector = Selector.open();
        SocketChannel client = SocketChannel.open();
        client.configureBlocking(false);

        // Start non-blocking connection
        client.connect(new InetSocketAddress(HOST, PORT));
        client.register(selector, SelectionKey.OP_CONNECT);

        System.out.println("Connecting to " + HOST + ":" + PORT + "...");

        ByteBuffer readBuffer = ByteBuffer.allocate(1024);

        while (true) {
            selector.select();

            Iterator<SelectionKey> it = selector.selectedKeys().iterator();
            while (it.hasNext()) {
                SelectionKey key = it.next();
                it.remove();

                try {
                    if (key.isConnectable()) {
                        if (client.finishConnect()) {
                            System.out.println(" Connected successfully!");

                            // Send message
                            ByteBuffer writeBuffer = ByteBuffer.wrap(MESSAGE.getBytes(StandardCharsets.UTF_8));
                            client.write(writeBuffer);
                            System.out.println("Sent: " + MESSAGE.trim());

                            // Now listen for response
                            key.interestOps(SelectionKey.OP_READ);
                        }
                    } 
                    else if (key.isReadable()) {
                        readBuffer.clear();
                        int bytesRead = client.read(readBuffer);

                        if (bytesRead > 0) {
                            readBuffer.flip();
                            String response = StandardCharsets.UTF_8.decode(readBuffer).toString().trim();
                            System.out.println("Received: " + response);

                            // Close after one exchange
                            System.out.println("Closing connection.");
                            client.close();
                            return;
                        }
                    }
                } catch (IOException e) {
                    System.out.println("Connection error: " + e.getMessage());
                    client.close();
                    return;
                }
            }
        }
    }
}
