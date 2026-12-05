package com.s8.meta.aluminium.log.v2;

import com.s8.base.io.json.JSON_Field;
import com.s8.base.io.json.JSON_Type;


/**
 * Index of the log folder, written as <code>timemap.json</code> next to the buckets:
 * the time range (first to last timestamp) and line count of every bucket.
 *
 * <p>
 * Rewritten (atomically: temporary file + move) by the watch thread at most once per
 * second while events arrive, immediately when writing moves on to another bucket, and
 * when the log closes. Rebuilt from the bucket files at startup.
 * </p>
 *
 * <pre>
 * {
 *   "version": 1, "nBuckets": 256, "maxLines": 16000, "current": 5, "updated": 1733344502123,
 *   "buckets": [ {"index": 0, "file": "bucket-000.jsonl", "first": ..., "last": ..., "lines": 16000}, ... ]
 * }
 * </pre>
 * Empty buckets have <code>lines = 0</code> (and <code>first = last = 0</code>).
 */
@JSON_Type(name = "S8LogTimemap")
public class AlLogTimemap {

	public final static String FILENAME = "timemap.json";

	public final static int VERSION = 1;


	public @JSON_Field(name = "version") int version = VERSION;

	/** Number of buckets of the circular log */
	public @JSON_Field(name = "nBuckets") int nBuckets;

	/** Lines per bucket before moving on to the next one */
	public @JSON_Field(name = "maxLines") int maxLines;

	/** Index of the bucket being written */
	public @JSON_Field(name = "current") int current;

	/** When this timemap was written (ms since epoch) */
	public @JSON_Field(name = "updated") long updated;

	/** One entry per bucket, in index order */
	public @JSON_Field(name = "buckets") Bucket[] buckets;


	public AlLogTimemap() {
		super();
	}



	@JSON_Type(name = "S8LogTimemapBucket")
	public static class Bucket {

		public @JSON_Field(name = "index") int index;

		public @JSON_Field(name = "file") String file;

		/** Timestamp of the first event (ms since epoch), 0 if empty */
		public @JSON_Field(name = "first") long first;

		/** Timestamp of the last event (ms since epoch), 0 if empty */
		public @JSON_Field(name = "last") long last;

		/** Number of events (lines) */
		public @JSON_Field(name = "lines") int lines;


		public Bucket() {
			super();
		}
	}

}
