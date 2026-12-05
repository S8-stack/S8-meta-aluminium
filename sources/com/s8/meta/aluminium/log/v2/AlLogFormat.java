package com.s8.meta.aluminium.log.v2;

import java.util.Collections;
import java.util.IdentityHashMap;
import java.util.Set;


/**
 * Readable rendering of a throwable for the log (used by {@link S8JsonLog#format(Exception)}
 * and {@link S8JsonLog#format(Error)}).
 *
 * <pre>
 * java.io.UncheckedIOException: Failed to write a/b/info.json
 *   at com.a2.builder.Expander.write(Expander.java:140)
 *   at com.a2.builder.Expander.expand(Expander.java:96)
 *   ... 12 more frames
 * Caused by: java.io.IOException: No space left on device
 *   at sun.nio.ch.FileDispatcherImpl.write0(Native Method)
 *   ... 4 more (same as above)
 * </pre>
 *
 * <ul>
 * <li>two-space indentation instead of tabs (the viewer keeps whitespace);</li>
 * <li>at most {@link #MAX_FRAMES} frames per throwable;</li>
 * <li>frames shared with the enclosing trace are collapsed (as the JDK does);</li>
 * <li>causes and suppressed throwables are included, cycles are cut.</li>
 * </ul>
 */
class AlLogFormat {


	public final static int MAX_FRAMES = 40;

	private final static String INDENT = "  ";



	public static String format(Throwable throwable) {
		if (throwable == null) { return "(null)"; }
		StringBuilder builder = new StringBuilder(1024);
		Set<Throwable> visited = Collections.newSetFromMap(new IdentityHashMap<>());
		append(builder, throwable, new StackTraceElement[0], "", "", visited);
		/* no trailing line break */
		int n = builder.length();
		if (n > 0 && builder.charAt(n - 1) == '\n') { builder.setLength(n - 1); }
		return builder.toString();
	}



	private static void append(StringBuilder builder, Throwable throwable, StackTraceElement[] enclosing,
			String caption, String prefix, Set<Throwable> visited) {

		if (!visited.add(throwable)) {
			builder.append(prefix).append(caption).append("[circular reference: ")
				.append(header(throwable)).append("]\n");
			return;
		}

		builder.append(prefix).append(caption).append(header(throwable)).append('\n');

		StackTraceElement[] frames = throwable.getStackTrace();

		/* frames in common with the enclosing trace, counted from the end */
		int m = frames.length - 1, k = enclosing.length - 1;
		while (m >= 0 && k >= 0 && frames[m].equals(enclosing[k])) { m--; k--; }
		int nUnique = m + 1;
		int nCommon = frames.length - nUnique;

		int nShown = Math.min(nUnique, MAX_FRAMES);
		for (int i = 0; i < nShown; i++) {
			builder.append(prefix).append(INDENT).append("at ").append(frames[i]).append('\n');
		}
		if (nUnique > nShown) {
			builder.append(prefix).append(INDENT).append("... ").append(nUnique - nShown).append(" more frames\n");
		}
		if (nCommon > 0) {
			builder.append(prefix).append(INDENT).append("... ").append(nCommon).append(" more (same as above)\n");
		}

		for (Throwable suppressed : throwable.getSuppressed()) {
			append(builder, suppressed, frames, "Suppressed: ", prefix + INDENT, visited);
		}

		Throwable cause = throwable.getCause();
		if (cause != null) {
			append(builder, cause, frames, "Caused by: ", prefix, visited);
		}
	}


	private static String header(Throwable throwable) {
		String message = throwable.getLocalizedMessage();
		String name = throwable.getClass().getName();
		return message != null ? name + ": " + message : name;
	}

}
