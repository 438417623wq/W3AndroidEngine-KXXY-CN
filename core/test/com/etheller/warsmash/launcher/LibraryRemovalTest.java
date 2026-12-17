package com.etheller.warsmash.launcher;

import static org.junit.jupiter.api.Assertions.*;

import java.io.ByteArrayInputStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Set;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import com.etheller.warsmash.datasources.CompoundDataSource;
import com.etheller.warsmash.datasources.FolderDataSource;
import com.etheller.warsmash.datasources.MapsFolderDataSource;
import com.etheller.warsmash.units.DataTable;
import com.etheller.warsmash.util.StringBundle;

class LibraryRemovalTest {
	@TempDir Path temp;

	private Path write(final String relative) throws Exception {
		final Path file = this.temp.resolve(relative);
		Files.createDirectories(file.getParent());
		return Files.writeString(file, "fixture");
	}

	private DataTable ini() throws Exception {
		final DataTable ini = new DataTable(StringBundle.EMPTY);
		final String text = "[DataSources]\nType00=Folder\nPath00=" + this.temp.resolve("game")
				+ "\nType01=Maps\nPath01=" + this.temp.resolve("player") + "\n[CustomContent]\nFolder="
				+ this.temp.resolve("player") + "\n";
		ini.readTXT(new ByteArrayInputStream(text.getBytes(StandardCharsets.UTF_8)), true);
		return ini;
	}

	private List<LibraryRemoval> maps(final String... paths) throws Exception {
		final CompoundDataSource data = new CompoundDataSource(List.of(new FolderDataSource(this.temp.resolve("game")),
				new MapsFolderDataSource(this.temp.resolve("player"))));
		try {
			return LibraryRemoval.preview(ini(), data, List.of(paths), false);
		}
		finally {
			data.close();
		}
	}

	@Test void allMeansExactlyTheFilteredEntries() {
		final MapLibrary.Selection s = new MapLibrary.Selection();
		s.show(List.of("built-in", "unpacked", "broken", "imported"));
		s.selected.add("broken");
		s.toggleAll();
		assertTrue(s.all());
		assertEquals(4, s.selected.size());
		s.show(List.of("broken", "built-in"));
		assertEquals(Set.of("broken", "built-in"), s.selected);
		s.toggleAll();
		assertTrue(s.selected.isEmpty());
		s.show(List.of());
		assertFalse(s.all());
		s.show(List.of("A.w3n", "B.w3n"));
		s.toggleAll();
		assertEquals(Set.of("A.w3n", "B.w3n"), s.selected);
	}

	@Test void mixedSelectionIncludesBuiltinsBrokenArchivesAndVirtualMaps() throws Exception {
		final Path builtin = write("game/Maps/Melee/Example.W3X");
		final Path top = write("game/Top.w3m");
		final Path broken = write("player/Maps/Custom/Broken.w3x");
		final Path keep = write("player/Maps/Custom/Other.w3x");
		final List<LibraryRemoval> plans = maps("maps\\melee\\example.w3x", "Top.w3m", "Maps/Custom/Broken.w3x", "Maps/Packed.w3x");
		assertEquals(4, plans.size());
		for (final LibraryRemoval plan : plans.subList(0, 3)) {
			assertTrue(plan.canDelete(), plan.path);
			assertEquals(7, plan.bytes);
			assertTrue(plan.deleteFile());
		}
		assertFalse(plans.get(3).canDelete());
		assertEquals(0, plans.get(3).bytes);
		assertFalse(plans.get(3).deleteFile());
		assertFalse(Files.exists(builtin) || Files.exists(top) || Files.exists(broken));
		assertTrue(Files.exists(keep));
	}

	@Test void sameNameOnlyRemovesWinningLayer() throws Exception {
		final Path lower = write("game/Maps/Custom/A.w3x");
		final Path upper = write("player/Maps/Custom/A.w3x");
		assertTrue(maps("Maps/Custom/A.w3x").get(0).deleteFile());
		assertTrue(Files.exists(lower));
		assertFalse(Files.exists(upper));
	}

	@Test void verifiedUnpackedMapIsDeletedAndChangesFingerprint() throws Exception {
		final Path info = write("player/Maps/Custom/Folder.w3x/war3map.w3i");
		write("player/Maps/Custom/Folder.w3x/Textures/mark.blp");
		final Path other = write("player/Maps/Custom/Other.w3x/war3map.w3i");
		final String before = MapListCache.fingerprint(ini());
		final LibraryRemoval plan = maps("Maps/Custom/Folder.w3x").get(0);
		assertEquals(14, plan.bytes);
		assertTrue(plan.deleteFile());
		assertFalse(Files.exists(info.getParent()));
		assertTrue(Files.exists(other));
		assertNotEquals(before, MapListCache.fingerprint(ini()));
	}

	@Test void noTraversalOrDeletionOfUnverifiedFoldersAndSaves() throws Exception {
		final Path save = write("player/Maps/Custom/Protected.w3x/backup.w3z");
		write("player/Maps/Custom/Protected.w3x/war3map.w3i");
		final Path note = write("player/Maps/Custom/NotAMap.w3m/readme.txt");
		final Path outside = write("player/Saves/keep.w3x");
		for (final LibraryRemoval plan : maps("Maps/Custom/Protected.w3x", "Maps/Custom/NotAMap.w3m",
				"Maps/../Saves/keep.w3x", outside.toString())) {
			assertFalse(plan.canDelete());
			assertFalse(plan.deleteFile());
		}
		assertTrue(Files.exists(save) && Files.exists(note) && Files.exists(outside));
	}

	@Test void rechecksAfterConfirmation() throws Exception {
		final Path file = write("game/Maps/A.w3x");
		final LibraryRemoval plan = maps("Maps/A.w3x").get(0);
		Files.writeString(file, "replacement file");
		assertFalse(plan.deleteFile());
		assertEquals("replacement file", Files.readString(file));
	}

	@Test void campaignRemovalOnlyTouchesSelectedArchive() throws Exception {
		final Path chosen = write("player/Campaigns/A.W3N");
		final Path other = write("player/Campaigns/B.w3n");
		final Path progress = write("player/Save/progress.w3v");
		final Path outside = write("player/other.w3n");
		final List<LibraryRemoval> plans = LibraryRemoval.preview(ini(), null,
				List.of("A.W3N", "../other.w3n", "B.w3n/../B.w3n", "../Save/progress.w3v"), true);
		assertEquals(7, plans.get(0).bytes);
		assertTrue(plans.get(0).deleteFile());
		assertFalse(Files.exists(chosen));
		for (final LibraryRemoval p : plans.subList(1, plans.size())) { assertFalse(p.deleteFile()); }
		assertTrue(Files.exists(other) && Files.exists(progress) && Files.exists(outside));
	}

	@Test void deletedPathIsListedAgainWhenTheFileReturns() throws Exception {
		final String path = "Maps/Custom/Example.W3X";
		final Path map = write("player/" + path);
		final java.io.File cache = this.temp.resolve("maps.txt").toFile();
		final MapsFolderDataSource source = new MapsFolderDataSource(this.temp.resolve("player"));
		try {
			// A damaged fixture is listed with its reason, including across cache reloads.
			assertEquals(1, MapListCache.load(cache, ini(), source).skipped.size());
			assertTrue(maps(path).get(0).deleteFile());
			assertTrue(MapListCache.load(cache, ini(), source).skipped.isEmpty());
			Files.writeString(map, "reimported");
			assertEquals(1, MapListCache.load(cache, ini(), source).skipped.size());
			assertEquals(1, MapListCache.load(cache, ini(), source).skipped.size());
		}
		finally { source.close(); }
	}

	@Test void campaignSearchMatchesNameOrFilename() {
		assertTrue(MapLibrary.matches("|cffff0000自定义战役|r", "Chapter.w3n", "自定义"));
		assertTrue(MapLibrary.matches("战役", "Chapter.w3n", "CHAPTER"));
	}
}
