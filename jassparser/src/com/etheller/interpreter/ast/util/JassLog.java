package com.etheller.interpreter.ast.util;

import java.io.File;
import java.io.FileNotFoundException;
import java.io.FileOutputStream;
import java.io.PrintStream;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

import com.etheller.warsmash.util.Log;

public class JassLog {
	/** The script logs kept in the folder; the older ones are deleted when a new one is started. */
	public static final int KEEP = 5;
	private static final String SUFFIX = ".jass.log";
	public static PrintStream jassLogWriter;
	private static volatile File folder = new File("Logs");

	/** Where the script logs go; a platform without a working folder names the one of its own logs. */
	public static void setFolder(final File logFolder) {
		folder = logFolder;
	}

	public static File getFolder() {
		return folder;
	}

	/** The script logs in the folder, newest first. */
	public static List<File> logs(final File logFolder) {
		final List<File> logs = new ArrayList<>();
		final File[] listed = logFolder.listFiles();
		if (listed != null) {
			for (final File file : listed) {
				if (file.isFile() && file.getName().endsWith(SUFFIX)) {
					logs.add(file);
				}
			}
		}
		logs.sort(Comparator.comparing((final File file) -> file.getName().length())
				.thenComparing(File::getName).reversed());
		return logs;
	}

	public static PrintStream getWriter() {
		if (jassLogWriter == null) {
			final File logFolder = folder;
			logFolder.mkdirs();
			final List<File> kept = logs(logFolder);
			for (int i = KEEP - 1; i < kept.size(); i++) {
				kept.get(i).delete();
			}
			try {
				jassLogWriter = new PrintStream(
						new FileOutputStream(new File(logFolder, System.currentTimeMillis() + SUFFIX)));
			}
			catch (final FileNotFoundException e) {
				Log.error(e);
				jassLogWriter = System.err;
			}
		}
		return jassLogWriter;
	}

	public static void report(final Throwable t) {
		final PrintStream writer = getWriter();
		t.printStackTrace(writer);
		writer.flush();
	}
}
