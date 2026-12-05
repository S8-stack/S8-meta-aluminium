package com.s8.meta.aluminium.log.v2;


/**
 * A composed line, ready to be appended (text ends with '\n'), with the timestamp
 * of its event (used to maintain the timemap).
 *
 * @param timestamp ms since epoch
 * @param text JSON object + '\n'
 */
record AlLogLine(long timestamp, String text) {

}
