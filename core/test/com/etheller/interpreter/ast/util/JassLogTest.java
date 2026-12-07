package com.etheller.interpreter.ast.util;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.File;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

class JassLogTest {
	@Test
	void logsAreListedNewestFirstAndOthersAreIgnored(@TempDir final Path folder) throws IOException {
		for (final String name : new String[] { "999.jass.log", "1000.jass.log", "50.jass.log", "other.txt" }) {
			Files.write(folder.resolve(name), new byte[] { 1 });
		}
		final List<File> logs = JassLog.logs(folder.toFile());
		assertEquals(3, logs.size());
		assertEquals("1000.jass.log", logs.get(0).getName());
		assertEquals("999.jass.log", logs.get(1).getName());
		assertEquals("50.jass.log", logs.get(2).getName());
	}

	@Test
	void aMissingFolderHasNoLogs(@TempDir final Path folder) {
		assertTrue(JassLog.logs(folder.resolve("none").toFile()).isEmpty());
	}
}
