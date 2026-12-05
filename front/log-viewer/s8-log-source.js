/*
 * S8 Log: access to a log folder, shared by s8-log-selector.html and s8-log-viewer.html.
 *
 * Two kinds of sources:
 * - a local folder, opened with the File System Access API (Chrome / Edge). The folder
 *   is remembered (IndexedDB), so both pages reuse it without asking again;
 * - a URL, when the pages are served over HTTP: ?src=<folder URL>, e.g. ?src=logs/
 *
 * A source lists the files of the folder: [{ name, getFile() -> File }]
 */
"use strict";
(() => {

const BUCKET_NAME = /^bucket-(\d+)\.jsonl$/;
const TIMEMAP = "timemap.json";
const hasFsAccess = "showDirectoryPicker" in window;

const params = new URLSearchParams(location.search);
let urlBase = params.get("src");
if (urlBase && !urlBase.endsWith("/")) { urlBase += "/"; }


/** @returns bucket index from a file name, or null */
function bucketIndex(name) {
	const m = BUCKET_NAME.exec(name);
	return m ? Number(m[1]) : null;
}


/** link to another page of the log, keeping the URL source if any */
function linkTo(page, extra) {
	const p = new URLSearchParams();
	if (urlBase) { p.set("src", urlBase); }
	for (const [k, v] of Object.entries(extra || {})) {
		if (v !== null && v !== undefined) { p.set(k, v); }
	}
	const q = p.toString();
	return page + (q ? "?" + q : "");
}


/* ---------- folder (File System Access API) ---------- */

function fromHandle(handle) {
	return {
		kind: "folder",
		name: handle.name,
		handle,
		async list() {
			const out = [];
			for await (const [name, entry] of handle.entries()) {
				if (entry.kind === "file") { out.push({ name, getFile: () => entry.getFile() }); }
			}
			return out;
		},
		async readText(name) {
			try {
				const fileHandle = await handle.getFileHandle(name);
				return await (await fileHandle.getFile()).text();
			}
			catch (e) {
				if (e.name === "NotFoundError") { return null; }
				throw e;
			}
		},
	};
}


/* ---------- URL (pages served over HTTP) ---------- */

async function fetchFile(base, name) {
	const response = await fetch(base + name, { cache: "no-store" });
	if (!response.ok) { return null; }
	const blob = await response.blob();
	const modified = Date.parse(response.headers.get("Last-Modified") || "");
	return new File([blob], name, { lastModified: Number.isNaN(modified) ? Date.now() : modified });
}

function fromUrl(base) {
	const source = {
		kind: "url",
		name: base,
		/* no directory listing over HTTP: the timemap says which buckets exist */
		async list() {
			const text = await source.readText(TIMEMAP);
			if (!text) { return []; }
			const timemap = JSON.parse(text);
			return (timemap.buckets || [])
				.filter(b => b.lines > 0)
				.map(b => ({ name: b.file, getFile: async () => (await fetchFile(base, b.file)) || new File([], b.file) }));
		},
		async readText(name) {
			const file = await fetchFile(base, name);
			return file ? file.text() : null;
		},
	};
	return source;
}


/* ---------- remembering the folder ---------- */

function idb() {
	return new Promise((resolve, reject) => {
		const req = indexedDB.open("s8-log-viewer", 1);
		req.onupgradeneeded = () => req.result.createObjectStore("kv");
		req.onsuccess = () => resolve(req.result);
		req.onerror = () => reject(req.error);
	});
}

async function storeHandle(handle) {
	try {
		const db = await idb();
		db.transaction("kv", "readwrite").objectStore("kv").put(handle, "dir");
	}
	catch (e) { /* not essential */ }
}

async function storedHandle() {
	try {
		const db = await idb();
		return await new Promise((resolve) => {
			const req = db.transaction("kv").objectStore("kv").get("dir");
			req.onsuccess = () => resolve(req.result || null);
			req.onerror = () => resolve(null);
		});
	}
	catch (e) {
		return null;
	}
}

/** ask the user for a folder; @returns a source, or null if cancelled */
async function pickFolder() {
	try {
		const handle = await window.showDirectoryPicker({ id: "s8-log", mode: "read" });
		await storeHandle(handle);
		return fromHandle(handle);
	}
	catch (e) {
		if (e.name !== "AbortError") { console.error(e); }
		return null;
	}
}

/**
 * The source to start with: ?src=..., else the remembered folder.
 * @returns {source} ready to use, or {reconnect: handle} if the browser needs the
 * user's permission again (call requestAccess on a click), or null
 */
async function initial() {
	if (urlBase) { return { source: fromUrl(urlBase) }; }
	if (!hasFsAccess) { return null; }
	const handle = await storedHandle();
	if (!handle) { return null; }
	try {
		if (await handle.queryPermission({ mode: "read" }) === "granted") {
			return { source: fromHandle(handle) };
		}
	}
	catch (e) { return null; }
	return { reconnect: handle };
}

/** @returns a source if the user granted access to the remembered folder */
async function requestAccess(handle) {
	if (await handle.requestPermission({ mode: "read" }) === "granted") { return fromHandle(handle); }
	return null;
}


window.S8LogSource = {
	BUCKET_NAME, TIMEMAP, hasFsAccess, params,
	bucketIndex, linkTo, fromHandle, fromUrl, pickFolder, initial, requestAccess,
};

})();
