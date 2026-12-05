package com.s8.meta.aluminium.log.v2;

import java.io.IOException;
import java.nio.file.Path;
import java.util.List;
import java.util.concurrent.ArrayBlockingQueue;
import java.util.concurrent.BlockingQueue;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.atomic.AtomicLong;

import com.s8.api.log.S8Log;
import com.s8.api.log.S8LogEntryNature;
import com.s8.base.io.json.JSON_Lexicon;
import com.s8.base.io.json.types.JSON_CompilingException;


/**
 * {@link S8Log} implementation writing JSONL files in a circular set of buckets.
 *
 * <h2>Where</h2>
 * <ul>
 * <li>System property <code>s8.log.dir</code> if set,</li>
 * <li>otherwise <code>${user.home}/logs</code>.</li>
 * </ul>
 * If that folder is already used by another running log, <code>-${pid}</code> is appended
 * to the folder name. If no folder can be opened, events are printed to System.err.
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


	public final static String FOLDER_PROPERTY = "s8.log.dir";

	public final static int DEFAULT_NB_BUCKETS = 256;

	public final static int DEFAULT_MAX_LINES_PER_BUCKET = 16_000;

	public final static int DEFAULT_QUEUE_CAPACITY = 64 * 1024;


	/**
	 * @return <code>s8.log.dir</code> if set, <code>${user.home}/logs</code> otherwise
	 */
	public static Path getDefaultFolder() {
		String property = System.getProperty(FOLDER_PROPERTY);
		if (property != null && !property.isBlank()) {
			return Path.of(property);
		}
		return Path.of(System.getProperty("user.home"), "logs");
	}



	private final BlockingQueue<AlLogRequest> queue;

	private final AtomicLong dropped = new AtomicLong();

	private final AtomicBoolean isClosed = new AtomicBoolean(false);

	private final AlLogBuckets buckets;

	private final Thread thread;

	private final Thread shutdownHook;



	/**
	 * Default log (used by {@link java.util.ServiceLoader}, i.e. <code>S8.LOG</code>).
	 * Never throws: falls back to another folder, then to System.err.
	 */
	public S8JsonLog() {
		this(null, DEFAULT_NB_BUCKETS, DEFAULT_MAX_LINES_PER_BUCKET, DEFAULT_QUEUE_CAPACITY);
	}


	/**
	 * @param folder log folder (null for the default one)
	 */
	public S8JsonLog(Path folder) {
		this(folder, DEFAULT_NB_BUCKETS, DEFAULT_MAX_LINES_PER_BUCKET, DEFAULT_QUEUE_CAPACITY);
	}


	/**
	 * @param folder log folder (null for the default one)
	 * @param nBuckets number of files of the circular log (default: 256)
	 * @param maxLinesPerBucket lines per file before moving on to the next one (default: 16 000)
	 * @param queueCapacity max number of events waiting to be written (default: 65 536)
	 */
	public S8JsonLog(Path folder, int nBuckets, int maxLinesPerBucket, int queueCapacity) {
		super();

		JSON_Lexicon lexicon;
		try {
			lexicon = JSON_Lexicon.from(AlLogEvent.class, AlLogTimemap.class);
		}
		catch (JSON_CompilingException e) {
			/* static definition: can only happen if AlLogEvent is broken */
			throw new IllegalStateException("[S8Log] Cannot compile log event JSON type", e);
		}

		this.queue = new ArrayBlockingQueue<>(queueCapacity);
		this.buckets = openBuckets(folder, nBuckets, maxLinesPerBucket, lexicon);

		thread = new Thread(new AlLogWatchTask(queue, dropped, lexicon, buckets), "S8Log-watch");
		thread.setDaemon(true);
		thread.start();

		shutdownHook = new Thread(this::close, "S8Log-shutdown");
		Runtime.getRuntime().addShutdownHook(shutdownHook);
	}



	private static AlLogBuckets openBuckets(Path folder, int nBuckets, int maxLines, JSON_Lexicon lexicon) {

		Path base = folder != null ? folder : getDefaultFolder();
		Path[] candidates = new Path[] {
				base,
				base.resolveSibling(base.getFileName() + "-" + ProcessHandle.current().pid())
		};

		for (Path candidate : candidates) {
			AlLogBuckets buckets = new AlLogBuckets(candidate, nBuckets, maxLines, lexicon);
			try {
				buckets.open();
				return buckets;
			}
			catch (IOException e) {
				System.err.println("[S8Log] Cannot use log folder " + candidate + ": " + e.getMessage());
				try { buckets.close(); } catch (IOException e1) { /* ignore */ }
			}
		}
		System.err.println("[S8Log] No usable log folder: events go to System.err");
		return null;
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
	public void record(S8LogEntryNature nature, Class<?> issuer, String user, String event, String... messages) {
		push(nature, issuer, user, event, messages);
	}


	@Override
	public void record(S8LogEntryNature nature, Class<?> issuer, String user, String event, List<String> messages) {
		/* copied now: the caller may modify its list after this call */
		push(nature, issuer, user, event, messages != null ? messages.toArray(new String[0]) : null);
	}


	@Override
	public void record(S8LogEntryNature nature, Class<?> issuer, String user, String event) {
		/* no message: the line has no "message" field */
		push(nature, issuer, user, event, null);
	}


	private void push(S8LogEntryNature nature, Class<?> issuer, String user, String event, String[] messages) {
		/* null nature: record discarded (as specified by S8Log) */
		if (nature == null || isClosed.get()) { return; }
		AlLogRequest request = new AlLogRequest(System.currentTimeMillis(), nature, issuer, user, event, messages);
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
