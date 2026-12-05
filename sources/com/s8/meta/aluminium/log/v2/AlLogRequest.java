package com.s8.meta.aluminium.log.v2;

import com.s8.api.log.S8LogEntryNature;


/**
 * What the calling thread puts in the queue: only cheap work happens on the caller
 * side (one allocation + {@link System#currentTimeMillis()}). Joining the messages,
 * composing JSON and writing to disk are done by the {@link AlLogWatchTask}.
 *
 * @param timestamp ms since epoch, taken when the event was recorded (not when written)
 * @param nature
 * @param issuer
 * @param user optional
 * @param event title of the box
 * @param messages body of the box, joined with line breaks (may be null or empty)
 */
record AlLogRequest(
		long timestamp,
		S8LogEntryNature nature,
		Class<?> issuer,
		String user,
		String event,
		String[] messages) {

}
