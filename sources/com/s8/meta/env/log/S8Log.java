package com.s8.meta.env.log;

import java.nio.ByteBuffer;
import java.nio.channels.FileChannel;
import java.util.concurrent.ConcurrentLinkedQueue;

public class S8Log {
	
	
	private boolean isDisplayedInConsole;
	
	
	
	public S8Log() {
		
	}

	public void writeMessage(String message);
	
	public void writeWarning(String message);

	public void writeException(String message);
	
	public void writeError(String message);
	
	
	private final FileChannel channel;
    private final ByteBuffer buffer;
    private final long flushThresholdBytes;
    private final ConcurrentLinkedQueue<E>t lock = new ReentrantLock();

    public EfficientFileLogger(Path logFile, int bufferSizeKb, long flushThresholdBytes) throws IOException {
        this.channel = FileChannel.open(logFile,
                StandardOpenOption.CREATE,
                StandardOpenOption.WRITE,
                StandardOpenOption.APPEND);

        this.buffer = ByteBuffer.allocateDirect(bufferSizeKb * 1024);
        this.flushThresholdBytes = flushThresholdBytes;
    }

    public void log(String message) throws IOException {
        byte[] data = (message + System.lineSeparator()).getBytes(StandardCharsets.UTF_8);

        lock.lock();
        try {
            if (buffer.remaining() < data.length) {
                flushInternal();
            }
            buffer.put(data);

            if (buffer.position() >= flushThresholdBytes) {
                flushInternal();
            }
        } finally {
            lock.unlock();
        }
    }

    private void flushInternal() throws IOException {
        if (buffer.position() == 0) return;

        buffer.flip();
        channel.write(buffer);
        buffer.clear();

        channel.force(false);   // fast durability (data only, no metadata)
    }

    public void flush() throws IOException {
        lock.lock();
        try {
            flushInternal();
        } finally {
            lock.unlock();
        }
    }

    @Override
    public void close() throws IOException {
        flush();
        channel.close();
    }

}
