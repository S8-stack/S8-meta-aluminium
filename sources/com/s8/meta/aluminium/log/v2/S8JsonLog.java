package com.s8.meta.aluminium.log.v2;

import java.io.IOException;
import java.nio.file.Path;
import java.util.concurrent.ArrayBlockingQueue;
import java.util.concurrent.BlockingQueue;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.atomic.AtomicLong;

import com.s8.api.log.S8Log;
import com.s8.api.log.S8LogEntryLevel;
import com.s8.base.io.json.JSON_Lexicon;
import com.s8.base.io.json.types.JSON_CompilingException;


/**
 * {@link S8Log} implementation writing JSONL files in a circular set of buckets.
 *
 * <h2>Where</h2>
 * <ul>
 * <li>System property <code>s8.log.dir</code> if set,</li>
 * <li>otherwise <code>${user.home}/.s8/logs</code>.</li>
 * </ul>
 * If that folder is already used by another running log, <code>-${pid}</code> is appended
 * to the folder name. If no folder can be opened, events are printed to System.err.
 *
 * <h2>How</h2>
 * <ul>
 * <li><code>print_*</code> methods only take a timestamp and enqueue a request
 * (non-blocking: if the queue is full, the event is dropped and counted; a WARNING
 * reports the count later).</li>
 * <li>A single daemon thread ({@link AlLogWatchTask}) composes the JSON lines with
 * S8-base-io-JSON and appends them to the buckets ({@link AlLogBuckets}).</li>
 * <li>A JVM shutdown hook calls {@link #close()} so pending events are written.</li>
 * </ul>
 *
 * <h2>Levels</h2>
 * <ul>
 * <li><code>print_TRACE</code> → TRACE, <code>print_DEBUG</code> → DEBUG,
 * <code>print_INFO</code> → INFO, <code>print_SUCCESS</code> → SUCCESS,
 * <code>print_WARNING</code> → WARNING</li>
 * <li><code>print_EXCEPTION</code> → ERROR (red: a step that failed)</li>
 * <li><code>print_ERROR</code> → FATAL (magenta: the run stopped)</li>
 * </ul>
 */
public class S8JsonLog implements S8Log, AutoCloseable {


	public final static String FOLDER_PROPERTY = "s8.log.dir";

	public final static int DEFAULT_NB_BUCKETS = 64;

	public final static int DEFAULT_MAX_LINES_PER_BUCKET = 16_000;

	public final static int DEFAULT_QUEUE_CAPACITY = 64 * 1024;


	/**
	 * @return <code>s8.log.dir</code> if set, <code>${user.home}/.s8/logs</code> otherwise
	 */
	public static Path getDefaultFolder() {
		String property = System.getProperty(FOLDER_PROPERTY);
		if (property != null && !property.isBlank()) {
			return Path.of(property);
		}
		return Path.of(System.getProperty("user.home"), ".s8", "logs");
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
	 * @param nBuckets number of files of the circular log (default: 64)
	 * @param maxLinesPerBucket lines per file before moving on to the next one (default: 16 000)
	 * @param queueCapacity max number of events waiting to be written (default: 65 536)
	 */
	public S8JsonLog(Path folder, int nBuckets, int maxLinesPerBucket, int queueCapacity) {
		super();

		JSON_Lexicon lexicon;
		try {
			lexicon = JSON_Lexicon.from(AlLogEvent.class);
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



	private void push(S8LogEntryLevel level, Class<?> issuer, String event, String message, String user,
			Throwable throwable) {
		if (isClosed.get()) { return; }
		AlLogRequest request = new AlLogRequest(System.currentTimeMillis(), level, issuer, event, message, user,
				throwable);
		if (!queue.offer(request)) {
			dropped.incrementAndGet();
		}
	}


	private static String titleOf(Throwable throwable) {
		return throwable != null ? throwable.getClass().getSimpleName() : "(null)";
	}



	/* <TRACE> */

	@Override
	public void print_TRACE(Class<?> issuer, String event, String message, String user) {
		push(S8LogEntryLevel.TRACE, issuer, event, message, user, null);
	}

	@Override
	public void print_TRACE(Class<?> issuer, String event, String message) {
		push(S8LogEntryLevel.TRACE, issuer, event, message, null, null);
	}

	/* </TRACE> */


	/* <DEBUG> */

	@Override
	public void print_DEBUG(Class<?> issuer, String event, String message, String user) {
		push(S8LogEntryLevel.DEBUG, issuer, event, message, user, null);
	}

	@Override
	public void print_DEBUG(Class<?> issuer, String event, String message) {
		push(S8LogEntryLevel.DEBUG, issuer, event, message, null, null);
	}

	/* </DEBUG> */


	/* <INFO> */

	@Override
	public void print_INFO(Class<?> issuer, String event, String message, String user) {
		push(S8LogEntryLevel.INFO, issuer, event, message, user, null);
	}

	@Override
	public void print_INFO(Class<?> issuer, String event, String message) {
		push(S8LogEntryLevel.INFO, issuer, event, message, null, null);
	}

	/* </INFO> */


	/* <SUCCESS> */

	@Override
	public void print_SUCCESS(Class<?> issuer, String event, String message, String user) {
		push(S8LogEntryLevel.SUCCESS, issuer, event, message, user, null);
	}

	@Override
	public void print_SUCCESS(Class<?> issuer, String event, String message) {
		push(S8LogEntryLevel.SUCCESS, issuer, event, message, null, null);
	}

	/* </SUCCESS> */


	/* <WARNING> */

	@Override
	public void print_WARNING(Class<?> issuer, String event, String message, String user) {
		push(S8LogEntryLevel.WARNING, issuer, event, message, user, null);
	}

	@Override
	public void print_WARNING(Class<?> issuer, String event, String message) {
		push(S8LogEntryLevel.WARNING, issuer, event, message, null, null);
	}

	@Override
	public void print_WARNING(Class<?> issuer, Exception exception) {
		push(S8LogEntryLevel.WARNING, issuer, titleOf(exception), null, null, exception);
	}

	/* </WARNING> */


	/* <EXCEPTION> : ERROR level (red) */

	@Override
	public void print_EXCEPTION(Class<?> issuer, String event, String message, String user) {
		push(S8LogEntryLevel.ERROR, issuer, event, message, user, null);
	}

	@Override
	public void print_EXCEPTION(Class<?> issuer, String event, String message) {
		push(S8LogEntryLevel.ERROR, issuer, event, message, null, null);
	}

	@Override
	public void print_EXCEPTION(Class<?> issuer, Exception exception) {
		push(S8LogEntryLevel.ERROR, issuer, titleOf(exception), null, null, exception);
	}

	/* </EXCEPTION> */


	/* <ERROR> : FATAL level (magenta) */

	@Override
	public void print_ERROR(Class<?> issuer, String event, String message, String user) {
		push(S8LogEntryLevel.FATAL, issuer, event, message, user, null);
	}

	@Override
	public void print_ERROR(Class<?> issuer, String event, String message) {
		push(S8LogEntryLevel.FATAL, issuer, event, message, null, null);
	}

	@Override
	public void print_ERROR(Class<?> issuer, Error error, String user) {
		push(S8LogEntryLevel.FATAL, issuer, titleOf(error), null, user, error);
	}

	@Override
	public void print_ERROR(Class<?> issuer, Error error) {
		push(S8LogEntryLevel.FATAL, issuer, titleOf(error), null, null, error);
	}

	/* </ERROR> */

}
