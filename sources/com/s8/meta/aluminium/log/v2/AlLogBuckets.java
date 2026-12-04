package com.s8.meta.aluminium.log.v2;

import java.io.ByteArrayOutputStream;
import java.io.Closeable;
import java.io.IOException;
import java.nio.ByteBuffer;
import java.nio.channels.FileChannel;
import java.nio.channels.FileLock;
import java.nio.channels.OverlappingFileLockException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardOpenOption;
import java.util.List;

import com.s8.base.io.json.JSON_Lexicon;
import com.s8.base.io.json.utilities.JsonStaticReader;


/**
 * Circular set of append-only JSONL files ("buckets").
 *
 * <p>
 * Layout of the log folder:
 * <pre>
 * ${folder}/
 *    .lock             (held while a JVM writes to this folder)
 *    bucket-00.jsonl
 *    bucket-01.jsonl
 *    ...
 *    bucket-63.jsonl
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
 * the first event of every other bucket. Only the first line of each bucket is read for
 * that. The current bucket is then read entirely to count its lines (and to drop a
 * possibly torn last line after a crash); from there on, it is write-only.</li>
 * </ul>
 *
 * Not thread-safe: owned by the {@link AlLogWatchTask} thread.
 */
class AlLogBuckets implements Closeable {


	public final static String LOCK_FILENAME = ".lock";

	public final static String BUCKET_PREFIX = "bucket-";

	public final static String BUCKET_SUFFIX = ".jsonl";

	/** Max size read to retrieve the first line of a bucket */
	private final static int MAX_FIRST_LINE_BYTES = 16 * 1024 * 1024;


	public final Path folder;

	public final int nBuckets;

	public final int maxLines;

	private final JSON_Lexicon lexicon;


	private FileChannel lockChannel;

	private FileLock lock;

	private FileChannel channel;

	private int index;

	private int lineCount;

	private ByteBuffer buffer = ByteBuffer.allocate(64 * 1024);



	public AlLogBuckets(Path folder, int nBuckets, int maxLines, JSON_Lexicon lexicon) {
		super();
		if (nBuckets < 2) { throw new IllegalArgumentException("At least 2 buckets are required"); }
		if (maxLines < 1) { throw new IllegalArgumentException("maxLines must be > 0"); }
		this.folder = folder;
		this.nBuckets = nBuckets;
		this.maxLines = maxLines;
		this.lexicon = lexicon;
	}


	public Path getBucketPath(int i) {
		return folder.resolve(String.format("%s%02d%s", BUCKET_PREFIX, i, BUCKET_SUFFIX));
	}


	public int getIndex() {
		return index;
	}


	public int getLineCount() {
		return lineCount;
	}



	/**
	 * Lock the folder, find the most recent bucket and position the channel at its end.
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
		int current = -1;
		long currentTimestamp = Long.MIN_VALUE;
		for (int i = 0; i < nBuckets; i++) {
			Path path = getBucketPath(i);
			if (Files.isRegularFile(path) && Files.size(path) > 0) {
				long t = readFirstTimestamp(path);
				if (current < 0 || t > currentTimestamp) {
					current = i;
					currentTimestamp = t;
				}
			}
		}
		/* </find-current-bucket> */


		if (current < 0) {
			/* fresh folder */
			index = 0;
			openFresh(index);
		}
		else {
			index = current;
			openExisting(index);
			if (lineCount >= maxLines) {
				rotate();
			}
		}
	}



	/**
	 * Append the lines (each one terminated by '\n') to the buckets, moving on to the
	 * next bucket whenever the current one is full. A single write + force per bucket.
	 *
	 * @param lines
	 * @throws IOException
	 */
	public void append(List<String> lines) throws IOException {
		if (channel == null) { throw new IOException("Log buckets are closed"); }
		for (String line : lines) {
			if (lineCount >= maxLines) {
				flush();
				rotate();
			}
			byte[] bytes = line.getBytes(StandardCharsets.UTF_8);
			if (buffer.remaining() < bytes.length) {
				flush();
				if (buffer.capacity() < bytes.length) {
					buffer = ByteBuffer.allocate(bytes.length);
				}
			}
			buffer.put(bytes);
			lineCount++;
		}
		flush();
		channel.force(false);
	}



	@Override
	public void close() throws IOException {
		try {
			if (channel != null) {
				flush();
				channel.force(false);
				channel.close();
				channel = null;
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

			while (!isComplete && lineBytes.size() < MAX_FIRST_LINE_BYTES) {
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

			if (!isComplete) { return Long.MIN_VALUE; }

			String line = lineBytes.toString(StandardCharsets.UTF_8);
			AlLogEvent event = (AlLogEvent) lexicon.parse(new JsonStaticReader(line), AlLogEvent.class, false);
			return event.timestamp;
		}
		catch (Exception e) {
			return Long.MIN_VALUE;
		}
	}

}
