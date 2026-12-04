package com.s8.meta.aluminium.log.v2;

import java.io.IOException;

import com.s8.base.io.json.composing.JSON_Writer;


/**
 * {@link JSON_Writer} that keeps the composed object on a single line.
 *
 * <p>
 * The S8 composer inserts structural line feeds between fields. Inside string
 * values, line feeds are always escaped (<code>\n</code>), so every raw
 * <code>'\n'</code> reaching this writer is structural and can be dropped
 * safely. The result is one valid JSON object per line (JSONL).
 * </p>
 *
 * <p>
 * Reusable: call {@link #reset()} before composing the next object (avoids
 * allocating a new buffer for every event).
 * </p>
 */
class AlLineJsonWriter implements JSON_Writer {


	private final StringBuilder builder = new StringBuilder(512);


	public void reset() {
		builder.setLength(0);
	}


	@Override
	public void write(char c) throws IOException {
		if (c != '\n') {
			builder.append(c);
		}
	}


	@Override
	public void write(String str) throws IOException {
		int n = str.length();
		for (int i = 0; i < n; i++) {
			char c = str.charAt(i);
			if (c != '\n') {
				builder.append(c);
			}
		}
	}


	@Override
	public void close() throws IOException {
		/* nothing to release */
	}


	/**
	 * @return the composed line, terminated by '\n'
	 */
	public String toLine() {
		builder.append('\n');
		return builder.toString();
	}

}
