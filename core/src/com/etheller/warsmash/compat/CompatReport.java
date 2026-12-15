package com.etheller.warsmash.compat;

import java.io.File;
import java.io.IOException;
import java.io.PrintWriter;
import java.nio.charset.StandardCharsets;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.atomic.AtomicInteger;

import com.badlogic.gdx.Gdx;
import com.etheller.interpreter.ast.value.JassValue;
import com.etheller.warsmash.util.Log;
import com.etheller.warsmash.util.NativeGapSink;

/**
 * What a map asked the platform for, written where a test run can read it: the families registered, the calls that
 * answered nothing on purpose and why, and the declared natives that had no code at all. A map is tried with this
 * board once and the file says what to write next, in place of reading a log by hand.
 *
 * <p>
 * The file is written as soon as a call without code is first reached, so that a run that is killed still leaves
 * what it found; a session that ends normally writes it once more with the final counts.
 */
public final class CompatReport {
	public static final String FILE_NAME = "compat-report.json";

	private final String mapName;
	private final String profileId;
	private final Map<String, Integer> families = new LinkedHashMap<>();
	private final Map<String, Stub> stubs = new ConcurrentHashMap<>();
	private final Map<String, AtomicInteger> gaps = new ConcurrentHashMap<>();
	private final Set<String> written = ConcurrentHashMap.newKeySet();
	private final AtomicBoolean summarySaid = new AtomicBoolean();
	private final boolean writable;
	private File file;

	private CompatReport(final String mapName, final String profileId, final boolean writable) {
		this.mapName = mapName;
		this.profileId = profileId;
		this.writable = writable;
	}

	public static CompatReport forRun(final String mapName, final String profileId) {
		return new CompatReport(mapName, profileId, true);
	}

	/** A report that reads the run but writes no file, for a test that only exercises the calls. */
	public static CompatReport none() {
		return new CompatReport("", "", false);
	}

	public String getMapName() {
		return this.mapName;
	}

	public String getProfileId() {
		return this.profileId;
	}

	/** Keeps the gaps of this class's own report, and says where the file is once. */
	void install() {
		NativeGapSink.set(this::missing);
		Runtime.getRuntime().addShutdownHook(new Thread(this::finish, "compat-report"));
		if (this.writable) {
			Log.info("compat report: " + file().getAbsolutePath());
		}
		write();
	}

	void family(final String id, final int natives) {
		this.families.put(id, natives);
	}

	/** The stub of this name, made on its first call so that a name a map never asks for stays out of the report. */
	Stub stub(final String name, final String reason, final JassValue value) {
		final Stub known = this.stubs.get(name);
		if (known != null) {
			return known;
		}
		final Stub stub = new Stub(name, reason, value);
		this.stubs.put(name, stub);
		return stub;
	}

	/** A declared native that no family answers: the gap a map run is looking for. */
	public void missing(final String name) {
		this.gaps.computeIfAbsent(name, key -> new AtomicInteger()).incrementAndGet();
	}

	/** Writes the file the first time a given call is answered by nothing. */
	void stubAsked(final Stub stub) {
		if (this.written.add(stub.getName())) {
			write();
		}
	}

	/** The last write of a session, with one line in the log in place of the whole file. */
	public void finish() {
		write();
		if (this.summarySaid.compareAndSet(false, true)) {
			Log.info("compat: " + askedStubs() + " platform calls answered nothing, " + this.gaps.size()
					+ " declared natives had no code");
		}
	}

	/**
	 * The stubs a map actually reached. A call whose code is missing only for some maps is registered for every map,
	 * so counting the ones that were never asked would say a map leans on calls it never made.
	 */
	private int askedStubs() {
		int asked = 0;
		for (final Stub stub : this.stubs.values()) {
			if (stub.getCalls() > 0) {
				asked++;
			}
		}
		return asked;
	}

	private void write() {
		if (!this.writable) {
			return;
		}
		final File target = file();
		final File directory = target.getParentFile();
		if ((directory != null) && !directory.exists() && !directory.mkdirs()) {
			return;
		}
		try (PrintWriter writer = new PrintWriter(target, StandardCharsets.UTF_8)) {
			writer.print(json());
		}
		catch (final IOException error) {
			Log.warn("compat report: cannot write " + target + ": " + error.getMessage());
		}
	}

	private File file() {
		if (this.file == null) {
			File resolved = null;
			try {
				if (Gdx.files != null) {
					resolved = Gdx.files.local(FILE_NAME).file();
				}
			}
			catch (final Throwable error) {
				resolved = null;
			}
			this.file = resolved != null ? resolved
					: new File(System.getProperty("java.io.tmpdir", "."), FILE_NAME);
		}
		return this.file;
	}

	public String json() {
		final StringBuilder json = new StringBuilder("{\n");
		json.append("  \"map\": ").append(quote(this.mapName)).append(",\n");
		json.append("  \"profile\": ").append(quote(this.profileId)).append(",\n");
		json.append("  \"families\": {");
		boolean first = true;
		for (final Map.Entry<String, Integer> entry : this.families.entrySet()) {
			json.append(first ? "" : ", ").append(quote(entry.getKey())).append(": ").append(entry.getValue());
			first = false;
		}
		json.append("},\n");
		json.append("  \"stubs\": [");
		boolean firstStub = true;
		for (final Stub stub : this.stubs.values()) {
			if (stub.getCalls() == 0) {
				continue;
			}
			json.append(firstStub ? "\n" : ",\n");
			json.append("    {\"name\": ").append(quote(stub.getName())).append(", \"calls\": ")
					.append(stub.getCalls()).append(", \"reason\": ").append(quote(stub.getReason())).append("}");
			firstStub = false;
		}
		json.append(firstStub ? "],\n" : "\n  ],\n");
		json.append("  \"gaps\": [");
		boolean firstGap = true;
		for (final Map.Entry<String, AtomicInteger> entry : this.gaps.entrySet()) {
			json.append(firstGap ? "\n" : ",\n");
			json.append("    {\"name\": ").append(quote(entry.getKey())).append(", \"calls\": ")
					.append(entry.getValue().get()).append("}");
			firstGap = false;
		}
		json.append(firstGap ? "]\n" : "\n  ]\n");
		return json.append("}\n").toString();
	}

	private static String quote(final String value) {
		final StringBuilder quoted = new StringBuilder("\"");
		for (int index = 0; index < value.length(); index++) {
			final char character = value.charAt(index);
			switch (character) {
			case '"':
				quoted.append("\\\"");
				break;
			case '\\':
				quoted.append("\\\\");
				break;
			case '\n':
				quoted.append("\\n");
				break;
			case '\r':
				quoted.append("\\r");
				break;
			case '\t':
				quoted.append("\\t");
				break;
			default:
				if (character < 0x20) {
					quoted.append(String.format("\\u%04x", (int) character));
				}
				else {
					quoted.append(character);
				}
				break;
			}
		}
		return quoted.append('"').toString();
	}
}
