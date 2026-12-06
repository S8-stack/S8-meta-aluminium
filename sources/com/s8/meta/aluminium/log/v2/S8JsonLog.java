package com.s8.meta.aluminium.log.v2;

import java.io.IOException;
import java.nio.file.Path;
import java.util.List;
import java.util.concurrent.ArrayBlockingQueue;
import java.util.concurrent.BlockingQueue;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.atomic.AtomicLong;

import com.s8.api.flow.S8User;
import com.s8.api.log.S8Log;
import com.s8.api.log.S8LogEntryNature;
import com.s8.base.io.json.JSON_Lexicon;
import com.s8.base.io.json.types.JSON_CompilingException;
import com.s8.tools.env.LogProperties;
import com.s8.tools.env.S8Env;


/**
 * {@link S8Log} implementation writing JSONL files in a circular set of buckets.
 *
 * <h2>Where</h2>
 * Only in the folder given by <code>S8Env.LOCAL.getLogProperties()</code> (S8-tools), i.e.
 * <code>log.path</code> in <code>/etc/s8-conf.properties</code> (default: <code>~/logs</code>).
 * There is no other way to choose it.
 * If that folder cannot be used (not writable, or already held by another running
 * log), events are printed to System.err.
 *
 * <h2>How</h2>
 * <ul>
 * <li>{@link #record} only takes a timestamp and enqueues a request
 * (non-blocking: if the queue is full, the event is dropped and counted; a WARNING
 * reports the count later).</li>
 * <li>A single daemon thread ({@link AlLogWatchTask}) composes the JSON lines with
 * S8-base-io-JSON and appends them to the buckets ({@link AlLogBuckets}).</li>
 * <li>A JVM shutdown hook calls {@link #close()} so pending events are written.</li>
 * </ul>
 *
 * <h2>Natures</h2>
 * The {@link S8LogEntryNature} is written as the <code>level</code> of the line
 * (TRACE, DEBUG, INFO, SUCCESS, WARNING, EXCEPTION, ERROR, FATAL): the viewer picks
 * the box color and icon from it. Messages are joined with line breaks (null messages
 * are skipped).
 * <ul>
 * <li>a null <code>nature</code> discards the record silently;</li>
 * <li>a null <code>issuer</code> or <code>user</code> is accepted: the field is left
 * out of the line (an issuer should nonetheless always be given, to trace entries
 * back to the code).</li>
 * </ul>
 *
 * <h2>Throwables</h2>
 * {@link #format(Exception)} and {@link #format(Error)} render a stack trace as text
 * (see {@link AlLogFormat}), to be passed as a message:
 * <pre>
 * S8.LOG.record(S8LogEntryNature.EXCEPTION, MyClass.class, user, "Failed to save", S8.LOG.format(e));
 * </pre>
 */
public class S8JsonLog implements S8Log, AutoCloseable {


	public final static int DEFAULT_NB_BUCKETS = 256;

	public final static int DEFAULT_MAX_LINES_PER_BUCKET = 16_000;

	public final static int DEFAULT_QUEUE_CAPACITY = 64 * 1024;


	/**
	 * @return the log folder of the S8 environment (<code>log.path</code> of
	 * <code>/etc/s8-conf.properties</code>), or null if undefined
	 */
	public static Path getConfiguredFolder() {
		LogProperties properties = S8Env.LOCAL.getLogProperties();
		return properties != null ? properties.getPath() : null;
	}



	private final BlockingQueue<AlLogRequest> queue;

	private final AtomicLong dropped = new AtomicLong();

	private final AtomicBoolean isClosed = new AtomicBoolean(false);

	private final AlLogBuckets buckets;

	private final Thread thread;

	private final Thread shutdownHook;



	/**
	 * The log (used by {@link java.util.ServiceLoader}, i.e. <code>S8.LOG</code>).
	 * Writes to {@link #getConfiguredFolder()}.
	 * Never throws: falls back to System.err if the folder cannot be used.
	 */
	public S8JsonLog() {
		super();

		JSON_Lexicon lexicon;
		try {
			lexicon = JSON_Lexicon.from(AlLogEvent.class, AlLogTimemap.class);
		}
		catch (JSON_CompilingException e) {
			/* static definition: can only happen if AlLogEvent is broken */
			throw new IllegalStateException("[S8Log] Cannot compile log event JSON type", e);
		}

		this.queue = new ArrayBlockingQueue<>(DEFAULT_QUEUE_CAPACITY);
		this.buckets = openBuckets(getConfiguredFolder(), lexicon);

		thread = new Thread(new AlLogWatchTask(queue, dropped, lexicon, buckets), "S8Log-watch");
		thread.setDaemon(true);
		thread.start();

		shutdownHook = new Thread(this::close, "S8Log-shutdown");
		Runtime.getRuntime().addShutdownHook(shutdownHook);
	}



	private static AlLogBuckets openBuckets(Path folder, JSON_Lexicon lexicon) {
		if (folder == null) {
			System.err.println("[S8Log] No log folder defined by S8Env: events go to System.err");
			return null;
		}
		AlLogBuckets buckets = new AlLogBuckets(folder, DEFAULT_NB_BUCKETS, DEFAULT_MAX_LINES_PER_BUCKET, lexicon);
		try {
			buckets.open();
			return buckets;
		}
		catch (IOException e) {
			System.err.println("[S8Log] Cannot use log folder " + folder + ": " + e.getMessage()
					+ " (events go to System.err)");
			try { buckets.close(); } catch (IOException e1) { /* ignore */ }
			return null;
		}
	}



	/**
	 * @return the folder written to, or null if events go to System.err
	 */
	public Path getFolder() {
		return buckets != null ? buckets.folder : null;
	}



	/**
	 * Write pending events and release the folder. Called automatically at JVM shutdown.
	 * Events issued after closing are ignored.
	 */
	@Override
	public void close() {
		if (isClosed.compareAndSet(false, true)) {
			try {
				queue.put(AlLogWatchTask.STOP);
				thread.join(TimeUnit.SECONDS.toMillis(10));
			}
			catch (InterruptedException e) {
				Thread.currentThread().interrupt();
			}
			if (Thread.currentThread() != shutdownHook) {
				try {
					Runtime.getRuntime().removeShutdownHook(shutdownHook);
				}
				catch (IllegalStateException e) {
					/* JVM already shutting down */
				}
			}
		}
	}



	@Override
	public void record(S8LogEntryNature nature, Class<?> issuer, S8User user, String event, String... messages) {
		push(nature, issuer, user, event, messages);
	}


	@Override
	public void record(S8LogEntryNature nature, Class<?> issuer, S8User user, String event, List<String> messages) {
		/* copied now: the caller may modify its list after this call */
		push(nature, issuer, user, event, messages != null ? messages.toArray(new String[0]) : null);
	}


	@Override
	public void record(S8LogEntryNature nature, Class<?> issuer, S8User user, String event) {
		/* no message: the line has no "message" field */
		push(nature, issuer, user, event, null);
	}


	private void push(S8LogEntryNature nature, Class<?> issuer, S8User user, String event, String[] messages) {
		
		
		/*
		 * 
		 */
		String username = user != null ? user.getUsername() : null;
		
		
		/* null nature: record discarded (as specified by S8Log) */
		if (nature == null || isClosed.get()) { return; }
		AlLogRequest request = new AlLogRequest(System.currentTimeMillis(), nature, issuer, username, event, messages);
		if (!queue.offer(request)) {
			dropped.incrementAndGet();
		}
	}



	@Override
	public String format(Error error) {
		return AlLogFormat.format(error);
	}


	@Override
	public String format(Exception exception) {
		return AlLogFormat.format(exception);
	}

}
