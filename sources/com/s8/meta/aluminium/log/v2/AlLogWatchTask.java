package com.s8.meta.aluminium.log.v2;

import java.io.IOException;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.BlockingQueue;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicLong;

import com.s8.api.log.S8LogEntryNature;
import com.s8.base.io.json.JSON_Lexicon;
import com.s8.base.io.json.JsonStyle;


/**
 * The single thread that turns queued requests into JSONL lines and writes them.
 *
 * <p>
 * Loop: block on the queue until one request arrives, drain what else is
 * waiting (up to {@link #MAX_BATCH_SIZE}), compose every request, then append the
 * whole batch to the buckets (one write + one force). Under load, many events
 * share the cost of a disk sync; when idle, an event is written right away.
 * </p>
 */
class AlLogWatchTask implements Runnable {


	public final static int MAX_BATCH_SIZE = 4096;


	/** Sentinel put by {@link S8JsonLog#close()} to stop the loop */
	public final static AlLogRequest STOP = new AlLogRequest(0, null, null, null, null, null);


	private final BlockingQueue<AlLogRequest> queue;

	private final AtomicLong dropped;

	private final JSON_Lexicon lexicon;

	/** null if the log folder could not be opened: lines go to System.err */
	private final AlLogBuckets buckets;


	private final AlLineJsonWriter writer = new AlLineJsonWriter();

	private final AlLogEvent event = new AlLogEvent();



	public AlLogWatchTask(BlockingQueue<AlLogRequest> queue, AtomicLong dropped,
			JSON_Lexicon lexicon, AlLogBuckets buckets) {
		super();
		this.queue = queue;
		this.dropped = dropped;
		this.lexicon = lexicon;
		this.buckets = buckets;
	}



	@Override
	public void run() {

		List<AlLogRequest> batch = new ArrayList<>(MAX_BATCH_SIZE);
		List<AlLogLine> lines = new ArrayList<>(MAX_BATCH_SIZE + 1);

		boolean isRunning = true;
		while (isRunning) {

			try {
				if (buckets != null && buckets.isTimemapDirty()) {
					/* pending timemap changes: wait no longer than until they are due */
					AlLogRequest request = queue.poll(buckets.getTimemapDelay(), TimeUnit.MILLISECONDS);
					if (request == null) {
						writeTimemap();
						continue;
					}
					batch.add(request);
				}
				else {
					batch.add(queue.take());
				}
			}
			catch (InterruptedException e) {
				/* write what is left, then stop */
				isRunning = false;
			}
			queue.drainTo(batch, MAX_BATCH_SIZE - batch.size());


			/* <overflow-report> */
			long nDropped = dropped.getAndSet(0);
			if (nDropped > 0) {
				compose(new AlLogRequest(System.currentTimeMillis(), S8LogEntryNature.WARNING,
						S8JsonLog.class, null, "Log overflow",
						new String[] { nDropped + " event(s) dropped: the log queue was full" }), lines);
			}
			/* </overflow-report> */

			for (AlLogRequest request : batch) {
				if (request == STOP) {
					isRunning = false;
				}
				else {
					compose(request, lines);
				}
			}

			write(lines);
			if (buckets != null && buckets.isTimemapDue()) {
				writeTimemap();
			}

			batch.clear();
			lines.clear();
		}

		try {
			if (buckets != null) {
				buckets.close();
			}
		}
		catch (IOException e) {
			System.err.println("[S8Log] Failed to close log buckets: " + e.getMessage());
		}
	}



	private void compose(AlLogRequest request, List<AlLogLine> lines) {

		event.timestamp = request.timestamp();
		event.level = request.nature().name();
		event.issuer = request.issuer() != null ? request.issuer().getName() : null;
		event.event = request.event();
		event.user = request.user();

		event.message = join(request.messages());

		try {
			writer.reset();
			lexicon.composeDefault(writer, event, JsonStyle.JSON, "", false);
			lines.add(new AlLogLine(request.timestamp(), writer.toLine()));
		}
		catch (IOException e) { /* includes JSON_ComposingException */
			System.err.println("[S8Log] Failed to compose event \"" + request.event() + "\": " + e.getMessage());
		}
	}


	private void writeTimemap() {
		try {
			buckets.writeTimemap();
		}
		catch (IOException e) {
			System.err.println("[S8Log] Failed to write the timemap in " + buckets.folder + ": " + e.getMessage());
		}
	}


	private void write(List<AlLogLine> lines) {
		if (lines.isEmpty()) { return; }
		if (buckets != null) {
			try {
				buckets.append(lines);
				return;
			}
			catch (IOException e) {
				System.err.println("[S8Log] Failed to write to " + buckets.folder + ": " + e.getMessage());
			}
		}
		/* fallback: never lose events silently */
		lines.forEach(line -> System.err.print(line.text()));
	}


	/** messages joined with line breaks (null ones skipped), null if none */
	private static String join(String[] messages) {
		if (messages == null) { return null; }
		StringBuilder builder = null;
		for (String message : messages) {
			if (message == null) { continue; }
			if (builder == null) { builder = new StringBuilder(message.length() + 16); }
			else { builder.append('\n'); }
			builder.append(message);
		}
		return builder != null ? builder.toString() : null;
	}

}
