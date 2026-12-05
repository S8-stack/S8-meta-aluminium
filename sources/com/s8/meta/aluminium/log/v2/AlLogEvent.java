package com.s8.meta.aluminium.log.v2;

import com.s8.base.io.json.JSON_Field;
import com.s8.base.io.json.JSON_Type;


/**
 * One log entry, as written to disk: one JSON object per line (JSONL).
 *
 * <p>
 * Example line:
 * <pre>
 * {"t": 1733344502123,"level": "INFO","issuer": "com.a2.builder.agent.TreeExpander","event": "Node expanded","message": "...","user": "pc"}
 * </pre>
 * </p>
 *
 * <p>
 * Levels are stored as plain strings ({@link com.s8.api.log.S8LogEntryNature#name()}):
 * the S8 JSON composer writes enums unquoted, which would not be valid JSON.
 * </p>
 */
@JSON_Type(name = "S8LogEvent")
public class AlLogEvent {

	/** Timestamp, in milliseconds since epoch (UTC). */
	public @JSON_Field(name = "t") long timestamp;

	/** Nature name: TRACE, DEBUG, INFO, SUCCESS, WARNING, EXCEPTION, ERROR, FATAL */
	public @JSON_Field(name = "level") String level;

	/** Fully qualified name of the issuing class */
	public @JSON_Field(name = "issuer") String issuer;

	/** Event name: displayed as the box title */
	public @JSON_Field(name = "event") String event;

	/** Message: displayed as the box body */
	public @JSON_Field(name = "message") String message;

	/** Optional user (omitted from the line when null) */
	public @JSON_Field(name = "user") String user;


	public AlLogEvent() {
		super();
	}

}
