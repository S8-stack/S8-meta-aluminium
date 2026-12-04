package com.s8.meta.aluminium.log.v2;

import com.s8.api.log.S8LogEntryLevel;


/**
 * What the calling thread puts in the queue: only cheap work happens on the caller
 * side (one allocation + {@link System#currentTimeMillis()}). Composing JSON,
 * rendering stack traces and writing to disk are done by the {@link AlLogWatchTask}.
 *
 * @param timestamp ms since epoch, taken when the event was issued (not when written)
 * @param level
 * @param issuer
 * @param event title (exception class name for exceptions)
 * @param message body (may be null when a throwable is given)
 * @param user optional
 * @param throwable optional, its stack trace becomes the message
 */
record AlLogRequest(
		long timestamp,
		S8LogEntryLevel level,
		Class<?> issuer,
		String event,
		String message,
		String user,
		Throwable throwable) {

}
