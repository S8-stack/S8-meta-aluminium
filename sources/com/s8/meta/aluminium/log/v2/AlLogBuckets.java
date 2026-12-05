package com.s8.meta.aluminium.log.v2;

import java.io.ByteArrayOutputStream;
import java.io.Closeable;
import java.io.IOException;
import java.nio.ByteBuffer;
import java.nio.channels.FileChannel;
import java.nio.channels.FileLock;
import java.nio.channels.OverlappingFileLockException;
import java.nio.charset.StandardCharsets;
import java.nio.file.AtomicMoveNotSupportedException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.nio.file.StandardOpenOption;
import java.util.List;

import com.s8.base.io.json.JSON_Lexicon;
import com.s8.base.io.json.JsonStyle;
import com.s8.base.io.json.utilities.JsonStaticReader;
import com.s8.base.io.json.utilities.JsonStaticWriter;


/**
 * Circular set of append-only JSONL files ("buckets"), plus their timemap.
 *
 * <p>
 * Layout of the log folder:
 * <pre>
 * ${folder}/
 *    .lock              (held while a JVM writes to this folder)
 *    timemap.json       (time range and line count of every bucket, see {@link AlLogTimemap})
 *    bucket-000.jsonl
 *    bucket-001.jsonl
 *    ...
 *    bucket-255.jsonl
 * </pre>
 * </p>
 *
 * <ul>
 * <li>Lines are only ever appended to the current bucket through a {@link FileChannel}
 * (no rewrite of the file).</li>
 * <li>Once the current bucket holds {@link #maxLines} lines, writing moves on to the next
 * bucket (index + 1, modulo {@link #nBuckets}), which is truncated first: it holds the
 * oldest events.</li>
 * <li>At startup, the current bucket is the one whose <b>first</b> line has the most recent
 * timestamp: when writing moves on to a bucket, it is emptied, so its first event is newer than
 * the first event of every other bucket. The current bucket is then read entirely to count
 * its lines (and to drop a possibly torn last line after a crash); from there on, it is
 * write-only. The first and last line of the other buckets are read to rebuild the timemap.</li>
 * <li>The timemap is kept in memory and written to <code>timemap.json</code> (temporary file
 * + atomic move) when {@link #isTimemapDue()}: at most once per {@link #TIMEMAP_PERIOD_MS}
 * while events arrive, right away when writing moved on to another bucket, and on close.</li>
 * </ul>
 *
 * Not thread-safe: owned by the {@link AlLogWatchTask} thread.
 */
class AlLogBuckets implements Closeable {


	public final static String LOCK_FILENAME = ".lock";

	public final static String BUCKET_PREFIX = "bucket-";

	public final static String BUCKET_SUFFIX = ".jsonl";

	/** Minimum delay between two writes of the timemap while events keep arriving */
	public final static long TIMEMAP_PERIOD_MS = 1000;

	/** Max size read to retrieve the first or last line of a bucket */
	private final static int MAX_LINE_BYTES = 16 * 1024 * 1024;


	public final Path folder;

	public final int nBuckets;

	public final int maxLines;

	private final JSON_Lexicon lexicon;

	private final String bucketNameFormat;


	private FileChannel lockChannel;

	/**
	 * The lock isn't "a .lock file exists". AlLogBuckets.open() opens .lock and
	 * calls FileChannel.tryLock(). That asks the operating system for a lock on the
	 * open file (fcntl on Linux and macOS, LockFileEx on Windows). The lock belongs
	 * to the process. When the process ends, for any reason, the kernel closes its
	 * files and drops its locks. That covers a normal exit, an uncaught exception,
	 * an OOM kill, kill -9, a container restart, or a JVM segfault.
	 */
	private FileLock lock;

	private FileChannel channel;

	private int index;

	private int lineCount;

	private ByteBuffer buffer = ByteBuffer.allocate(64 * 1024);


	/* <timemap> */

	private final long[] firsts;

	private final long[] lasts;

	private final int[] counts;

	private boolean isTimemapDirty = false;

	private boolean hasRotated = false;

	private long lastTimemapWrite = 0;

	/* </timemap> */



	public AlLogBuckets(Path folder, int nBuckets, int maxLines, JSON_Lexicon lexicon) {
		super();
		if (nBuckets < 2) { throw new IllegalArgumentException("At least 2 buckets are required"); }
		if (maxLines < 1) { throw new IllegalArgumentException("maxLines must be > 0"); }
		this.folder = folder;
		this.nBuckets = nBuckets;
		this.maxLines = maxLines;
		this.lexicon = lexicon;

		/* bucket-000 ... bucket-255: the index always has the same number of digits */
		int digits = Math.max(2, Integer.toString(nBuckets - 1).length());
		this.bucketNameFormat = BUCKET_PREFIX + "%0" + digits + "d" + BUCKET_SUFFIX;

		this.firsts = new long[nBuckets];
		this.lasts = new long[nBuckets];
		this.counts = new int[nBuckets];
	}


	public String getBucketName(int i) {
		return String.format(bucketNameFormat, i);
	}


	public Path getBucketPath(int i) {
		return folder.resolve(getBucketName(i));
	}


	public int getIndex() {
		return index;
	}


	public int getLineCount() {
		return lineCount;
	}



	/**
	 * Lock the folder, find the most recent bucket, position the channel at its end and
	 * rebuild the timemap.
	 *
	 * @throws IOException if the folder cannot be created, or is already in use by
	 * another log (another JVM, or another instance in this JVM)
	 */
	public void open() throws IOException {

		Files.createDirectories(folder);

		/* <lock> : two writers on the same buckets would corrupt each other */
		lockChannel = FileChannel.open(folder.resolve(LOCK_FILENAME),
				StandardOpenOption.CREATE, StandardOpenOption.WRITE);
		try {
			lock = lockChannel.tryLock();
		}
		catch (OverlappingFileLockException e) {
			lock = null;
		}
		if (lock == null) {
			lockChannel.close();
			lockChannel = null;
			throw new IOException("Log folder already in use: " + folder);
		}
		/* </lock> */


		/* <find-current-bucket> */
		boolean[] isFilled = new boolean[nBuckets];
		boolean hasAny = false;
		long newest = Long.MIN_VALUE;
		for (int i = 0; i < nBuckets; i++) {
			Path path = getBucketPath(i);
			if (Files.isRegularFile(path) && Files.size(path) > 0) {
				isFilled[i] = true;
				firsts[i] = readFirstTimestamp(path);
				if (!hasAny || firsts[i] > newest) {
					newest = firsts[i];
				}
				hasAny = true;
			}
		}

		/*
		 * Under bursts, several buckets can start within the same millisecond. Buckets
		 * are filled one after the other, so the tied buckets are consecutive: the
		 * current one is the last of that run (its successor is not tied).
		 */
		int current = -1;
		if (hasAny) {
			for (int i = 0; i < nBuckets && current < 0; i++) {
				int next = (i + 1) % nBuckets;
				boolean isTied = isFilled[i] && firsts[i] == newest;
				boolean isNextTied = isFilled[next] && firsts[next] == newest;
				if (isTied && !isNextTied) {
					current = i;
				}
			}
			if (current < 0) {
				/* all buckets tied: cannot tell, take the first one */
				current = 0;
			}
		}
		/* </find-current-bucket> */


		/* <rebuild-timemap> */
		AlLogTimemap previous = readTimemap();
		for (int i = 0; i < nBuckets; i++) {
			if (!isFilled[i]) {
				firsts[i] = 0;
				lasts[i] = 0;
				counts[i] = 0;
			}
			else if (i != current) {
				lasts[i] = readLastTimestamp(getBucketPath(i));
				/*
				 * Counting the lines of every bucket would mean reading the whole log.
				 * A bucket other than the current one was left because it was full,
				 * unless the previous timemap knows better.
				 */
				AlLogTimemap.Bucket known = previous != null && previous.buckets != null
						&& i < previous.buckets.length ? previous.buckets[i] : null;
				counts[i] = known != null && known.first == firsts[i] && known.lines > 0 ? known.lines : maxLines;
			}
		}
		/* </rebuild-timemap> */


		if (current < 0) {
			/* fresh folder */
			index = 0;
			openFresh(index);
		}
		else {
			index = current;
			openExisting(index);
			counts[index] = lineCount;
			lasts[index] = lineCount > 0 ? readLastTimestamp(getBucketPath(index)) : 0;
			if (lineCount >= maxLines) {
				rotate();
			}
		}

		writeTimemap();
	}



	/**
	 * Append the lines (each one terminated by '\n') to the buckets, moving on to the
	 * next bucket whenever the current one is full. A single write + force per bucket.
	 *
	 * @param lines
	 * @throws IOException
	 */
	public void append(List<AlLogLine> lines) throws IOException {
		if (channel == null) { throw new IOException("Log buckets are closed"); }
		for (AlLogLine line : lines) {
			if (lineCount >= maxLines) {
				flush();
				rotate();
			}
			byte[] bytes = line.text().getBytes(StandardCharsets.UTF_8);
			if (buffer.remaining() < bytes.length) {
				flush();
				if (buffer.capacity() < bytes.length) {
					buffer = ByteBuffer.allocate(bytes.length);
				}
			}
			buffer.put(bytes);

			if (lineCount == 0) { firsts[index] = line.timestamp(); }
			lasts[index] = line.timestamp();
			lineCount++;
			counts[index] = lineCount;
		}
		flush();
		channel.force(false);
		if (!lines.isEmpty()) { isTimemapDirty = true; }
	}



	/**
	 * @return true if the timemap has changes that should be written now
	 */
	public boolean isTimemapDue() {
		return isTimemapDirty && (hasRotated || getTimemapDelay() == 0);
	}


	/**
	 * @return true if the timemap has changes not written yet
	 */
	public boolean isTimemapDirty() {
		return isTimemapDirty;
	}


	/**
	 * @return ms to wait before the pending timemap changes can be written (0: now)
	 */
	public long getTimemapDelay() {
		return Math.max(0, lastTimemapWrite + TIMEMAP_PERIOD_MS - System.currentTimeMillis());
	}



	/**
	 * Write <code>timemap.json</code>: composed in a temporary file, then moved over the
	 * previous one, so readers never see a half-written timemap.
	 *
	 * @throws IOException
	 */
	public void writeTimemap() throws IOException {

		AlLogTimemap timemap = new AlLogTimemap();
		timemap.nBuckets = nBuckets;
		timemap.maxLines = maxLines;
		timemap.current = index;
		timemap.updated = System.currentTimeMillis();
		timemap.buckets = new AlLogTimemap.Bucket[nBuckets];
		for (int i = 0; i < nBuckets; i++) {
			AlLogTimemap.Bucket bucket = new AlLogTimemap.Bucket();
			bucket.index = i;
			bucket.file = getBucketName(i);
			bucket.lines = counts[i];
			bucket.first = counts[i] > 0 ? firsts[i] : 0;
			bucket.last = counts[i] > 0 ? lasts[i] : 0;
			timemap.buckets[i] = bucket;
		}

		JsonStaticWriter writer = new JsonStaticWriter();
		lexicon.composeDefault(writer, timemap, JsonStyle.JSON, "\t", false);

		Path target = folder.resolve(AlLogTimemap.FILENAME);
		Path temporary = folder.resolve(AlLogTimemap.FILENAME + ".tmp");
		Files.writeString(temporary, writer.toString(), StandardCharsets.UTF_8,
				StandardOpenOption.CREATE, StandardOpenOption.WRITE, StandardOpenOption.TRUNCATE_EXISTING);
		try {
			Files.move(temporary, target, StandardCopyOption.REPLACE_EXISTING, StandardCopyOption.ATOMIC_MOVE);
		}
		catch (AtomicMoveNotSupportedException e) {
			Files.move(temporary, target, StandardCopyOption.REPLACE_EXISTING);
		}

		isTimemapDirty = false;
		hasRotated = false;
		lastTimemapWrite = timemap.updated;
	}



	@Override
	public void close() throws IOException {
		try {
			if (channel != null) {
				flush();
				channel.force(false);
				channel.close();
				channel = null;
				writeTimemap();
			}
		}
		finally {
			if (lock != null) {
				lock.release();
				lock = null;
			}
			if (lockChannel != null) {
				lockChannel.close();
				lockChannel = null;
			}
		}
	}



	private void flush() throws IOException {
		buffer.flip();
		while (buffer.hasRemaining()) {
			channel.write(buffer);
		}
		buffer.clear();
	}


	private void rotate() throws IOException {
		channel.force(false);
		channel.close();
		index = (index + 1) % nBuckets;
		openFresh(index);
		firsts[index] = 0;
		lasts[index] = 0;
		counts[index] = 0;
		hasRotated = true;
		isTimemapDirty = true;
	}


	private void openFresh(int i) throws IOException {
		channel = FileChannel.open(getBucketPath(i),
				StandardOpenOption.CREATE,
				StandardOpenOption.WRITE,
				StandardOpenOption.TRUNCATE_EXISTING);
		lineCount = 0;
	}


	/**
	 * Read the whole bucket once to count lines. A last line without '\n' is the
	 * trace of an interrupted write: it is cut off so the file stays valid JSONL.
	 */
	private void openExisting(int i) throws IOException {

		channel = FileChannel.open(getBucketPath(i), StandardOpenOption.READ, StandardOpenOption.WRITE);

		long size = channel.size();
		long lastLineFeed = -1;
		int count = 0;

		ByteBuffer readBuffer = ByteBuffer.allocateDirect(1024 * 1024);
		long position = 0;
		while (position < size) {
			readBuffer.clear();
			int n = channel.read(readBuffer, position);
			if (n < 0) { break; }
			readBuffer.flip();
			for (int k = 0; k < n; k++) {
				if (readBuffer.get(k) == '\n') {
					count++;
					lastLineFeed = position + k;
				}
			}
			position += n;
		}

		if (lastLineFeed != size - 1) {
			channel.truncate(lastLineFeed + 1);
		}

		channel.position(channel.size());
		lineCount = count;
	}


	/**
	 * @return the timestamp of the first event of the bucket, or {@link Long#MIN_VALUE}
	 * if it cannot be read
	 */
	private long readFirstTimestamp(Path path) {
		try (FileChannel readChannel = FileChannel.open(path, StandardOpenOption.READ)) {

			ByteArrayOutputStream lineBytes = new ByteArrayOutputStream(512);
			ByteBuffer readBuffer = ByteBuffer.allocate(8 * 1024);
			boolean isComplete = false;

			while (!isComplete && lineBytes.size() < MAX_LINE_BYTES) {
				readBuffer.clear();
				int n = readChannel.read(readBuffer);
				if (n < 0) { break; }
				readBuffer.flip();
				while (readBuffer.hasRemaining()) {
					byte b = readBuffer.get();
					if (b == '\n') { isComplete = true; break; }
					lineBytes.write(b);
				}
			}

			return isComplete ? parseTimestamp(lineBytes.toString(StandardCharsets.UTF_8)) : Long.MIN_VALUE;
		}
		catch (IOException e) {
			return Long.MIN_VALUE;
		}
	}


	/**
	 * Read the last complete line of the bucket, from the end of the file: a few
	 * kilobytes are enough unless the last event is very long.
	 *
	 * @return the timestamp of the last event of the bucket, or 0 if it cannot be read
	 */
	private long readLastTimestamp(Path path) {
		try (FileChannel readChannel = FileChannel.open(path, StandardOpenOption.READ)) {
			long size = readChannel.size();
			int window = 8 * 1024;
			while (true) {
				int length = (int) Math.min(size, window);
				ByteBuffer readBuffer = ByteBuffer.allocate(length);
				readChannel.read(readBuffer, size - length);
				byte[] bytes = readBuffer.array();

				/* skip the trailing '\n' (and anything after the last one) */
				int end = length;
				while (end > 0 && bytes[end - 1] != '\n') { end--; }
				if (end == 0) { return 0; }
				end--;

				int start = end;
				while (start > 0 && bytes[start - 1] != '\n') { start--; }

				if (start > 0 || length == size) {
					long t = parseTimestamp(new String(bytes, start, end - start, StandardCharsets.UTF_8));
					return t == Long.MIN_VALUE ? 0 : t;
				}
				if (window >= MAX_LINE_BYTES) { return 0; }
				window *= 4;
			}
		}
		catch (IOException e) {
			return 0;
		}
	}


	private long parseTimestamp(String line) {
		try {
			AlLogEvent event = (AlLogEvent) lexicon.parse(new JsonStaticReader(line), AlLogEvent.class, false);
			return event.timestamp;
		}
		catch (Exception e) {
			return Long.MIN_VALUE;
		}
	}


	private AlLogTimemap readTimemap() {
		Path path = folder.resolve(AlLogTimemap.FILENAME);
		try {
			if (!Files.isRegularFile(path)) { return null; }
			String content = Files.readString(path, StandardCharsets.UTF_8);
			AlLogTimemap timemap = (AlLogTimemap) lexicon.parse(new JsonStaticReader(content), AlLogTimemap.class,
					false);
			return timemap != null && timemap.nBuckets == nBuckets ? timemap : null;
		}
		catch (Exception e) {
			return null;
		}
	}

}
