package com.etheller.warsmash.parsers.w3x;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.File;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import com.etheller.warsmash.datasources.DataSource;
import com.etheller.warsmash.datasources.FolderDataSource;
import com.etheller.warsmash.datasources.GameLanguage;
import com.etheller.warsmash.datasources.GraphicsSet;
import com.etheller.warsmash.datasources.LayeredDataSource;
import com.etheller.warsmash.parsers.w3x.objectdata.Warcraft3MapObjectData;
import com.etheller.warsmash.units.DataTable;
import com.etheller.warsmash.units.custom.WTS;

class War3MapLocaleTest {
	@TempDir
	File temp;

	@AfterEach
	void english() {
		GameLanguage.useInGame(new DataTable(null));
	}

	private File map(final boolean withLanguageFolders) throws Exception {
		final File map = new File(this.temp, "map.w3x");
		Files.createDirectories(map.toPath());
		write(new File(map, "war3map.wts"), "STRING 1\n{\nObjective\n}\n\nSTRING 2\n{\nOnly in the map\n}\n");
		write(new File(map, "war3map.j"), "// script");
		if (withLanguageFolders) {
			final File german = new File(map, "_Locales/deDE.w3mod");
			Files.createDirectories(german.toPath());
			write(new File(german, "war3map.wts"), "STRING 1\n{\nZiel\n}\n");
			final File spanish = new File(map, "_Locales/esES.w3mod");
			Files.createDirectories(spanish.toPath());
			write(new File(spanish, "war3map.wts"), "STRING 1\n{\nObjetivo\n}\n");
		}
		return map;
	}

	private static void write(final File file, final String text) throws Exception {
		Files.createDirectories(file.getParentFile().toPath());
		Files.write(file.toPath(), text.getBytes(StandardCharsets.UTF_8));
	}

	private War3Map chineseMap(final GraphicsSet graphics, final boolean hdChinese, final boolean differentScript) throws Exception {
		final DataTable ini = new DataTable(null);
		GameLanguage.apply(ini, "zhCN");
		GameLanguage.useInGame(ini);
		final File game = new File(this.temp, "game");
		write(new File(game, "_hd.w3mod/units/human/footman/footman.mdx"), "model");
		write(new File(game, "_de.w3mod/units/human/footman/footman.mdx"), "model");
		final File map = map(false);
		write(new File(map, "_Locales/zhCN.w3mod/war3map.wts"), "STRING 1\n{\n守住阵地\n}\n");
		write(new File(map, "_hd.w3mod/war3map.wts"), "STRING 1\n{\nHold the line\n}\n");
		write(new File(map, "_hd.w3mod/_locales/zhcn.w3mod/sound/dialogue.flac"), "Chinese voice");
		if (hdChinese) {
			write(new File(map, "_hd.w3mod/_locales/zhcn.w3mod/war3map.wts"), "STRING 1\n{\n高清中文对白\n}\n");
		}
		if (differentScript) {
			write(new File(map, "_hd.w3mod/war3map.j"), "// a different mission script and string numbering");
		}
		return new War3Map(LayeredDataSource.wrap(new FolderDataSource(game.toPath()), graphics, "zhcn"), map);
	}

	@Test
	void hdDefaultStringsDoNotReplaceChineseStringsOfTheSameMapScript() throws Exception {
		final War3Map map = chineseMap(GraphicsSet.REFORGED, false, false);
		try {
			assertEquals("守住阵地", Warcraft3MapObjectData.loadWTS(map).get(1));
			assertEquals("Chinese voice", new String(map.read("sound/dialogue.flac").array(), StandardCharsets.UTF_8));
			assertEquals("// script", new String(map.read("war3map.j").array(), StandardCharsets.UTF_8));
		}
		finally {
			map.close();
		}
	}

	@Test
	void aGraphicsPackagesOwnChineseStringsWin() throws Exception {
		final War3Map map = chineseMap(GraphicsSet.REFORGED, true, true);
		assertEquals("高清中文对白", Warcraft3MapObjectData.loadWTS(map).get(1));
		map.close();
	}

	@Test
	void aDifferentGraphicsScriptDoesNotBorrowUnrelatedClassicStringIds() throws Exception {
		final War3Map map = chineseMap(GraphicsSet.REFORGED, false, true);
		assertEquals("Hold the line", Warcraft3MapObjectData.loadWTS(map).get(1));
		map.close();
	}

	@Test
	void deGraphicsAlsoKeepTheChineseStrings() throws Exception {
		final War3Map map = chineseMap(GraphicsSet.DE, false, false);
		assertEquals("守住阵地", Warcraft3MapObjectData.loadWTS(map).get(1));
		map.close();
	}

	private WTS wts(final String language, final boolean withLanguageFolders) throws Exception {
		final DataTable ini = new DataTable(null);
		GameLanguage.apply(ini, language);
		GameLanguage.useInGame(ini);
		final File game = new File(this.temp, "game");
		Files.createDirectories(game.toPath());
		final War3Map map = new War3Map(new FolderDataSource(game.toPath()), map(withLanguageFolders));
		return Warcraft3MapObjectData.loadWTS(map);
	}

	@Test
	void theLanguageFolderOfTheMapWinsOverItsRootFile() throws Exception {
		assertEquals("Ziel", wts("deDE", true).get(1));
		assertEquals("Objetivo", wts("esES", true).get(1));
	}

	@Test
	void anEnglishGameReadsTheRootFileAndNothingChanges() throws Exception {
		assertEquals("Objective", wts("enUS", true).get(1));
		assertEquals("Objective", wts("", true).get(1));
	}

	@Test
	void aMapWithoutTheFolderOfTheLanguageIsReadAsBefore() throws Exception {
		assertEquals("Objective", wts("deDE", false).get(1));
		assertEquals("Objective", wts("frFR", true).get(1));
	}

	@Test
	void aFileTheFolderLacksStillComesFromTheMapRoot() throws Exception {
		final DataTable ini = new DataTable(null);
		GameLanguage.apply(ini, "deDE");
		GameLanguage.useInGame(ini);
		final File game = new File(this.temp, "game");
		Files.createDirectories(game.toPath());
		final War3Map map = new War3Map(new FolderDataSource(game.toPath()), map(true));
		assertEquals("// script", new String(map.read("war3map.j").array(), StandardCharsets.UTF_8));
		assertEquals("Ziel", Warcraft3MapObjectData.loadWTS(map).get(1));
	}

	@Test
	void theLanguageFolderIsFoundInAnySpellingOfThePath() throws Exception {
		final DataSource contents = new FolderDataSource(map(true).toPath());
		final DataSource localized = War3Map.localized(contents, "deDE");
		assertTrue(new String(localized.read("war3map.wts").array(), StandardCharsets.UTF_8).contains("Ziel"));
		assertSame(contents, War3Map.localized(contents, "enUS"));
		assertNull(GameLanguage.mapFolder("enUS"));
		assertEquals("_Locales/deDE.w3mod/", GameLanguage.mapFolder("dede"));
	}

	@Test
	void aMapWithoutAListfileOrChineseFolderStillLoadsItsDefaultStrings() throws Exception {
		final DataSource contents = new FolderDataSource(map(false).toPath()) {
			@Override
			public java.util.Collection<String> getListfile() {
				return null;
			}
		};
		assertSame(contents, War3Map.localized(contents, "zhCN"));
		assertEquals("Objective", Warcraft3MapObjectData.loadWTS(contents).get(1));
		contents.close();
	}
}
