package com.s8.meta.tests.agent;

import java.io.IOException;

import com.s8.meta.env.agent.client.AgentClient;
import com.s8.meta.env.agent.client.EchoMessage;
import com.s8.meta.env.agent.server.AgentServer;

public class TestAgent02 {

	public static void main(String[] args) throws IOException {

		Thread thread0 = new Thread(new Runnable() {

			@Override
			public void run() {

				try {
					AgentServer server = new AgentServer(3000, true);
					server.run();
				}
				catch (IOException e) {
					e.printStackTrace();
				}
			}
		});

		thread0.start();


		Thread thread1 = new Thread(new Runnable() {

			@Override
			public void run() {

				try {
					AgentClient client = new AgentClient("localhost", 3000, true);
					client.run(new EchoMessage("Hello world!"));
				}
				catch (IOException e) {
					e.printStackTrace();
				}
			}
		});

		thread1.start();


	}

}
