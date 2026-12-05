package com.s8.meta.cmds;

import com.s8.api.log.S8LogEntryNature;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.file.Path;
import java.util.Random;

import com.s8.meta.aluminium.log.v2.S8JsonLog;


/**
 * Populates an S8 JSON log with a simulated build run, to try the log viewer
 * (<code>front/log-viewer/s8-log-viewer.html</code>).
 *
 * <pre>
 * RunLogDemo [folder] [burstEvents] [liveSeconds]
 *   folder       default: ${user.home}/logs-demo (kept apart from the real log)
 *   burstEvents  events written at once first, to fill several buckets (default: 40 000)
 *   liveSeconds  then events keep coming at a human pace, for the live view (default: 120)
 * </pre>
 *
 * Uses {@link S8JsonLog} directly rather than <code>S8.LOG</code>, so it does not need the
 * other S8 service providers (module factory, web server, script runner) on the module path.
 */
public class RunLogDemo {


	private static final String[] USERS = { "alice", "bob", "carol", null };

	private static final String[] NODES = {
			"root", "root/PLAN-architecture", "root/PLAN-go-to-market", "root/DEV-auth",
			"root/DEV-auth/DEV-login-form", "root/DEV-auth/DEV-session-store", "root/DEV-billing",
			"root/DEV-billing/DEV-stripe-webhooks", "root/DEV-gantt", "root/DEV-gantt/DEV-resource-planner",
			"root/MKTG-landing-page", "root/COM-launch-post" };


	private final S8JsonLog log;

	private final Random random = new Random(8);

	private int nodeCounter = 0;



	public RunLogDemo(S8JsonLog log) {
		this.log = log;
	}



	public static void main(String[] args) throws Exception {

		Path folder = args.length > 0 ? Path.of(args[0])
				: Path.of(System.getProperty("user.home"), "logs-demo");
		int burstEvents = args.length > 1 ? Integer.parseInt(args[1]) : 40_000;
		int liveSeconds = args.length > 2 ? Integer.parseInt(args[2]) : 120;

		try (S8JsonLog log = new S8JsonLog(folder)) {

			System.out.println("[RunLogDemo] Writing to: " + log.getFolder());
			System.out.println("[RunLogDemo] Open front/log-viewer/s8-log-viewer.html in Chrome/Edge,");
			System.out.println("             click \"Open log folder\" and pick the folder above.");

			RunLogDemo demo = new RunLogDemo(log);

			/* <burst> : fills a few buckets (16 000 lines each) */
			long t0 = System.nanoTime();
			int written = 0;
			int nextPause = 10_000;
			while (written < burstEvents) {
				written += demo.expandNode(false);
				if (written >= nextPause) {
					/* let the writer drain the queue (65 536 events max) */
					Thread.sleep(20);
					nextPause += 10_000;
				}
			}
			System.out.printf("[RunLogDemo] Burst: %,d events in %d ms%n", written,
					(System.nanoTime() - t0) / 1_000_000);
			/* </burst> */


			/* <live> : one node at a time, with pauses, for the live view */
			System.out.println("[RunLogDemo] Live events for " + liveSeconds + " s (Ctrl+C to stop earlier)...");
			long end = System.currentTimeMillis() + liveSeconds * 1000L;
			while (System.currentTimeMillis() < end) {
				demo.expandNode(true);
			}
			/* </live> */

			log.record(S8LogEntryNature.FATAL, RunLogDemo.class, "alice", "Run stopped",
					"Demo finished after " + liveSeconds + " s of live events.",
					"No more events will be written.");
		}
		System.out.println("[RunLogDemo] Done.");
	}



	/**
	 * Simulate the expansion of one plan node.
	 * @return number of events issued
	 */
	private int expandNode(boolean isLive) throws InterruptedException {
		int n = 0;
		String node = NODES[nodeCounter++ % NODES.length];
		String user = USERS[random.nextInt(USERS.length)];
		int attempt = nodeCounter;

		log.record(S8LogEntryNature.TRACE, RunLogDemo.class, user, "Prompt built",
				"node: " + node,
				"ancestors: " + (node.split("/").length - 1),
				"prompt length: " + (800 + random.nextInt(4000)) + " chars");
		n++;
		pause(isLive, 50, 200);

		log.record(S8LogEntryNature.DEBUG, RunLogDemo.class, user, "Cursor CLI started", "agent -p --output-format stream-json --trust --force \"EXPAND " + node + "\"");
		n++;
		pause(isLive, 300, 1500);

		log.record(S8LogEntryNature.INFO, RunLogDemo.class, user, "Node expanding", node + " (attempt #" + attempt + ")");
		n++;
		pause(isLive, 200, 900);

		int roll = random.nextInt(100);

		if (roll < 20) {
			/* validation issue, then recovery */
			log.record(S8LogEntryNature.WARNING, RunLogDemo.class, user, "Correction retry",
					"Validation failed for " + node + ":",
					"  > info.json: unknown status \"DONE\"",
					"  > " + node + "/sub-1: missing vision.md",
					"Retry " + (1 + random.nextInt(3)) + "/8");
			n++;
			pause(isLive, 300, 1200);
		}

		if (roll >= 20 && roll < 26) {
			/* exception with a cause: a failed step */
			IOException cause = new IOException("No space left on device");
			UncheckedIOException exception = new UncheckedIOException("Failed to write " + node + "/info.json", cause);
			log.record(S8LogEntryNature.EXCEPTION, RunLogDemo.class, user, "Node write failed",
					"Expansion of " + node + " aborted, the node stays PENDING.", log.format(exception));
			n++;
		}
		else if (roll >= 26 && roll < 30) {
			/* recovered exception */
			IllegalStateException exception = new IllegalStateException("Cursor CLI exited with code 1, retrying " + node);
			log.record(S8LogEntryNature.WARNING, RunLogDemo.class, user, exception.getClass().getSimpleName(),
					log.format(exception));
			n++;
		}
		else if (roll == 30) {
			/* fatal */
			log.record(S8LogEntryNature.ERROR, RunLogDemo.class, user, "Out of memory",
					log.format(new OutOfMemoryError("Java heap space (simulated)")));
			n++;
		}
		else {
			int subtasks = 2 + random.nextInt(5);
			log.record(S8LogEntryNature.SUCCESS, RunLogDemo.class, user, "Node expanded", node + ": " + subtasks + " subtasks created, status EXPANDED");
			n++;
		}
		pause(isLive, 500, 2500);
		return n;
	}


	private void pause(boolean isLive, int minMs, int maxMs) throws InterruptedException {
		if (isLive) {
			Thread.sleep(minMs + random.nextInt(maxMs - minMs));
		}
	}

}
