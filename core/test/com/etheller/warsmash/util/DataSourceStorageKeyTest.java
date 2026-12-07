package com.etheller.warsmash.util;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Arrays;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import com.etheller.warsmash.datasources.CompoundDataSource;
import com.etheller.warsmash.datasources.DataSource;
import com.etheller.warsmash.datasources.FolderDataSource;

/**
 * What keeps a file past its data source (a copy on the disk) must tell a map's file from the game's file of the same
 * path.
 */
class DataSourceStorageKeyTest {
	private static final String PATH = "Sound/Interface/MouseClick1.wav";

	@TempDir
	Path temp;

	private DataSource folder(final String name, final String content) throws IOException {
		final Path root = this.temp.resolve(name);
		final Path file = root.resolve("Sound/Interface/MouseClick1.wav");
		Files.createDirectories(file.getParent());
		Files.write(file, content.getBytes("UTF-8"));
		return new FolderDataSource(root);
	}

	@Test
	void sameFileOfSamePathKeepsItsKey() throws IOException {
		final DataSource game = folder("game", "base sound");
		assertEquals(new DataSourceFileHandle(game, PATH).storageKey(), new DataSourceFileHandle(game, PATH).storageKey());
	}

	@Test
	void mapFileOverGameFileIsAnotherKey() throws IOException {
		final DataSource game = folder("game", "base sound");
		final DataSource mapA = folder("mapA", "sound of map A, which is longer");
		final DataSource mapB = folder("mapB", "map B");
		final String base = new DataSourceFileHandle(new CompoundDataSource(Arrays.asList(game)), PATH).storageKey();
		final String overA = new DataSourceFileHandle(new CompoundDataSource(Arrays.asList(game, mapA)), PATH)
				.storageKey();
		final String overB = new DataSourceFileHandle(new CompoundDataSource(Arrays.asList(game, mapB)), PATH)
				.storageKey();
		assertNotEquals(base, overA);
		assertNotEquals(base, overB);
		assertNotEquals(overA, overB);
	}

	@Test
	void mapWithoutTheFileGivesTheGameKey() throws IOException {
		final DataSource game = folder("game", "base sound");
		final Path empty = Files.createDirectories(this.temp.resolve("empty"));
		final String base = new DataSourceFileHandle(new CompoundDataSource(Arrays.asList(game)), PATH).storageKey();
		final String viaMap = new DataSourceFileHandle(
				new CompoundDataSource(Arrays.asList(game, new FolderDataSource(empty))), PATH).storageKey();
		assertEquals(base, viaMap);
	}
}
