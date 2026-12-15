package com.etheller.warsmash.launcher;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.ByteArrayInputStream;
import java.io.File;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.util.Arrays;
import java.util.Collections;
import java.util.LinkedHashSet;
import java.util.List;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import com.etheller.warsmash.datasources.CompoundDataSource;
import com.etheller.warsmash.datasources.DataSource;
import com.etheller.warsmash.datasources.FolderDataSource;
import com.etheller.warsmash.parsers.w3x.War3Map;

/** Unit tests for CustomMods: filename validation, ordering, INI persistence, and dual-tier priority layering. */
class CustomModsTest {
	@TempDir
	File temp;

	private static void write(final File file, final String text) throws IOException {
		file.getParentFile().mkdirs();
		Files.write(file.toPath(), text.getBytes(StandardCharsets.UTF_8));
	}

	@Test
	void modFileNameAcceptsMpqMixAndAsi() {
		assertEquals("HeroPack.mpq", CustomMods.modFileName("HeroPack.mpq"));
		assertEquals("HD_Models.MIX", CustomMods.modFileName("downloads/sub\\HD_Models.MIX"));
		assertEquals("pack_1.mpq", CustomMods.modFileName("pack:1.mpq"));
		assertEquals("HeroPack.asi", CustomMods.modFileName("HeroPack.asi"));
		assertEquals("Models.ASI", CustomMods.modFileName("downloads/Models.ASI"));
		assertNull(CustomMods.modFileName(".asi"));
		assertNull(CustomMods.modFileName("map.w3x"));
		assertNull(CustomMods.modFileName("archive.zip"));
		assertNull(CustomMods.modFileName(".mpq"));
		assertNull(CustomMods.modFileName(".mix"));
		assertNull(CustomMods.modFileName(null));
	}

	@Test
	void invalidArchiveIsRejectedOnImport() {
		final File root = new File(this.temp, "content");
		assertTrue(root.mkdirs());
		final CustomContent.ImportException exc = assertThrows(CustomContent.ImportException.class,
				() -> CustomMods.importMod(root, "bad.mix",
						new ByteArrayInputStream("not an mpq".getBytes(StandardCharsets.UTF_8)), 10));
		assertEquals(CustomContent.Problem.UNREADABLE, exc.problem);
		assertTrue(CustomMods.listFiles(root).isEmpty());
	}

	@Test
	void entriesFollowConfiguredOrderAndAppendNewFiles() throws IOException {
		final File root = new File(this.temp, "content");
		assertTrue(root.mkdirs());
		assertTrue(CustomContent.ensureStructure(root));
		final File modsDir = CustomMods.folder(root);
		write(new File(modsDir, "Alpha.mpq"), "a");
		write(new File(modsDir, "Beta.mix"), "b");
		write(new File(modsDir, "Gamma.mpq"), "c");

		final List<CustomMods.ModEntry> entries = CustomMods.listEntries(root,
				Arrays.asList("Gamma.mpq", "Alpha.mpq"),
				new LinkedHashSet<>(Arrays.asList("Alpha.mpq", "Beta.mix")),
				new LinkedHashSet<>(Collections.singletonList("Beta.mix")));

		assertEquals(3, entries.size());
		assertEquals("Gamma.mpq", entries.get(0).name);
		assertFalse(entries.get(0).enabled);
		assertFalse(entries.get(0).overrideMap);

		assertEquals("Alpha.mpq", entries.get(1).name);
		assertTrue(entries.get(1).enabled);
		assertFalse(entries.get(1).overrideMap);

		assertEquals("Beta.mix", entries.get(2).name);
		assertTrue(entries.get(2).enabled);
		assertTrue(entries.get(2).overrideMap);
	}

	@Test
	void settingsSurviveAndAreKeptInOwnSections() throws IOException {
		final File settings = new File(this.temp, "warsmash.ini");
		write(settings, "[DataSources]\nCount=1\nType00=Folder\nPath00=x\n");
		final EngineSettings engine = new EngineSettings(new File(this.temp, "Save"), "Player", settings);
		assertFalse(engine.modsEnabled());

		engine.setModsEnabled(true);
		engine.setModsOrder(Arrays.asList("A.mix", "B.mpq"));
		engine.setModsActive(Collections.singletonList("B.mpq"));
		engine.setModsOverrideMap(Collections.singletonList("B.mpq"));

		assertTrue(engine.modsEnabled());
		assertEquals(Arrays.asList("A.mix", "B.mpq"), engine.modsOrder());
		assertEquals(Collections.singletonList("B.mpq"), engine.modsActive());
		assertEquals(Collections.singletonList("B.mpq"), engine.modsOverrideMap());
		assertTrue(EngineSettings.ownSections(settings).contains("[Mods]"));
	}

	@Test
	void dualTierPriorityOrdersStandardBelowMapAndOverrideAboveMap() throws IOException {
		final File baseDir = new File(this.temp, "base");
		final File stdModDir = new File(this.temp, "stdMod");
		final File mapDir = new File(this.temp, "map");
		final File ovrModDir = new File(this.temp, "ovrMod");

		write(new File(baseDir, "shared.txt"), "base");
		write(new File(baseDir, "map_overridden.txt"), "base");
		write(new File(baseDir, "ovr_overridden.txt"), "base");

		write(new File(stdModDir, "shared.txt"), "stdMod");
		write(new File(stdModDir, "map_overridden.txt"), "stdMod");
		write(new File(stdModDir, "external_only.txt"), "stdMod");

		write(new File(mapDir, "map_overridden.txt"), "map");
		write(new File(mapDir, "ovr_overridden.txt"), "map");
		write(new File(mapDir, "war3map.w3i"), "stub");

		write(new File(ovrModDir, "ovr_overridden.txt"), "ovrMod");

		final DataSource base = new FolderDataSource(baseDir.toPath());
		final DataSource stdMod = new FolderDataSource(stdModDir.toPath());
		final DataSource ovrMod = new FolderDataSource(ovrModDir.toPath());
		final CompoundDataSource game = new CompoundDataSource(Arrays.asList(base, stdMod, ovrMod));
		game.addMapOverrides(Collections.singletonList(ovrMod));

		final War3Map map = new War3Map(game, mapDir);
		try {
			assertEquals("stdMod", readText(map, "shared.txt"));
			assertEquals("stdMod", readText(map, "external_only.txt"));
			assertEquals("map", readText(map, "map_overridden.txt"));
			assertEquals("ovrMod", readText(map, "ovr_overridden.txt"));
		}
		finally {
			map.close();
			game.close();
		}
	}

	private static String readText(final DataSource source, final String path) throws IOException {
		final byte[] bytes = new byte[source.read(path).remaining()];
		source.read(path).get(bytes);
		return new String(bytes, StandardCharsets.UTF_8);
	}
}
