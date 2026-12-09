package com.etheller.warsmash.launcher;

import static org.junit.jupiter.api.Assertions.*;

import java.io.File;
import java.nio.file.Files;
import java.nio.file.Path;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.Assumptions;
import org.junit.jupiter.api.io.TempDir;

class UserMapFilesTest {
	@TempDir Path temp;

	private File write(final String path) throws Exception {
		final Path file = this.temp.resolve(path);
		Files.createDirectories(file.getParent());
		Files.writeString(file, "fixture");
		return file.toFile();
	}

	@Test
	void deletesOnlyTheSelectedArchiveIncludingNestedAndBrokenMaps() throws Exception {
		final File selected = write("content/Maps/Custom/Sub/选中.w3x");
		final File kept = write("content/Maps/Custom/保留.w3m");
		final File save = write("content/Saves/keep.w3z");
		final File root = this.temp.resolve("content").toFile();
		assertTrue(UserMapFiles.delete(root, "Maps\\Custom\\Sub\\选中.w3x"));
		assertFalse(selected.exists());
		assertTrue(kept.exists());
		assertTrue(save.exists());
		assertFalse(UserMapFiles.delete(root, "Maps\\Custom\\Sub\\选中.w3x"));
	}

	@Test
	void refusesTraversalAbsolutePathsNonMapsDirectoriesAndAbsentBuiltins() throws Exception {
		final File outside = write("content/Saves/keep.w3x");
		write("content/Maps/Custom/notes.txt");
		write("content/Maps/Custom/folder.w3x/war3map.j");
		final File root = this.temp.resolve("content").toFile();
		for (final String path : new String[] { "Maps/../Saves/keep.w3x", "Maps/Custom/../../Saves/keep.w3x",
				outside.getAbsolutePath(), "Maps/Custom/notes.txt", "Maps/Custom/folder.w3x", "Maps/Builtin.w3x",
				"Maps//Custom/map.w3x", "Maps/C:/map.w3x" }) {
			assertFalse(UserMapFiles.delete(root, path), path);
		}
		assertTrue(outside.exists());
		assertNull(UserMapFiles.resolve(null, "Maps/a.w3x"));
	}

	@Test
	void resolvesTheSameCaseInsensitivePathsAsTheGame() throws Exception {
		final File map = write("content/Maps/Custom/Mixed.W3X");
		assertEquals(map.getCanonicalFile(), UserMapFiles.resolve(this.temp.resolve("content").toFile(),
				"maps/custom/mixed.w3x").getCanonicalFile());
	}

	@Test
	void refusesSymbolicLinksOutOfTheUserMapDirectory() throws Exception {
		final File outside = write("outside/keep.w3x");
		final Path maps = this.temp.resolve("content/Maps");
		Files.createDirectories(maps);
		try {
			Files.createSymbolicLink(maps.resolve("linked.w3x"), outside.toPath());
			Files.createSymbolicLink(maps.resolve("linked-folder"), outside.getParentFile().toPath());
		}
		catch (final Exception e) {
			Assumptions.abort("Symbolic links unavailable: " + e.getMessage());
		}
		final File root = this.temp.resolve("content").toFile();
		assertFalse(UserMapFiles.delete(root, "Maps/linked.w3x"));
		assertFalse(UserMapFiles.delete(root, "Maps/linked-folder/keep.w3x"));
		assertTrue(outside.exists());
	}
}
