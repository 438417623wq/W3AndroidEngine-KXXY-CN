package com.etheller.warsmash.datasources;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import com.etheller.warsmash.WarsmashGdxMapScreen;
import com.etheller.warsmash.parsers.w3x.War3Map;
import com.etheller.warsmash.parsers.w3x.objectdata.Warcraft3MapObjectData;
import com.etheller.warsmash.units.DataTable;
import com.etheller.warsmash.units.Element;

import mpq.MPQArchive;

class GameLanguageSourceTest {
	@TempDir
	Path folder;

	@AfterEach
	void resetLanguage() {
		GameLanguage.useInGame(new DataTable(null));
		GameLanguage.useForSkin("");
	}

	private DataTable folderConfiguration() throws Exception {
		write("ui/WorldEditGameStrings.txt", "base");
		write("units/UnitData.slk", "base");
		final DataTable ini = new DataTable(null);
		final Element sources = new Element("DataSources", ini);
		sources.setField("Count", "1");
		sources.setField("Type00", "Folder");
		sources.setField("Path00", this.folder.toString());
		ini.put("DataSources", sources);
		return ini;
	}

	private void write(final String path, final String value) throws Exception {
		final Path file = this.folder.resolve(path);
		Files.createDirectories(file.getParent());
		Files.writeString(file, value, StandardCharsets.UTF_8);
	}

	@Test
	void chinesePackerLocaleReachesTheMapAndArchiveReaders() throws Exception {
		final DataTable ini = folderConfiguration();
		write("w3-datapacker.txt", "locale=zhCN\n");
		assertEquals("zhCN", GameLanguage.effective(ini));
		GameLanguage.useInGame(ini);
		assertEquals("zhCN", GameLanguage.inGame());
		assertEquals(0x804, MPQArchive.getPreferredLocale());
		assertEquals("zhcn", GraphicsSettings.locale(ini));
	}

	@Test
	void configLocaleAlsoMountsTheLanguageLayerAndChoosesTheFont() throws Exception {
		final DataTable ini = folderConfiguration();
		write("config.txt", "LANGID='zhCN'\n");
		write("_locales/zhcn.w3mod/ui/WorldEditGameStrings.txt", "Chinese text");
		final DataSource data = WarsmashGdxMapScreen.parseDataSources(ini);
		try {
			assertEquals("Chinese text", new String(data.read("ui/WorldEditGameStrings.txt").array(), StandardCharsets.UTF_8));
			assertEquals("zhCN", GameLanguage.inGame());
			assertEquals("zhCN", GameLanguage.skinLanguage());
		}
		finally {
			data.close();
		}
	}

	@Test
	void anExplicitChoiceWinsOverThePackLanguage() throws Exception {
		final DataTable ini = folderConfiguration();
		write("w3-datapacker.txt", "locale=zhCN\n");
		GameLanguage.apply(ini, "enUS");
		assertEquals("enUS", GameLanguage.effective(ini));
	}

	@Test
	void aMountedLocaleFolderIsRecognizedWithoutCascPrefixes() throws Exception {
		final DataTable ini = folderConfiguration();
		ini.get("DataSources").setField("Type01", "Folder");
		ini.get("DataSources").setField("Path01", this.folder.resolve("_Locales/zhTW.w3mod").toString());
		assertEquals("zhTW", GameLanguage.effective(ini));
	}

	@Test
	void anUnlabelledFolderStillDefaultsToEnglish() throws Exception {
		assertEquals("enUS", GameLanguage.effective(folderConfiguration()));
	}

	@Test
	void campaignTextFollowsThePackThenExplicitLanguageChangesAcrossReloads() throws Exception {
		final DataTable ini = folderConfiguration();
		write("w3-datapacker.txt", "locale=zhCN\n");
		final String mission = "maps/campaign/human01.w3m";
		write(mission + "/war3map.w3i", "map info");
		write(mission + "/war3map.j", "// shared mission script");
		write(mission + "/war3map.wts", "STRING 1\n{\nEnglish dialogue\n}\n");
		write(mission + "/_Locales/zhCN.w3mod/war3map.wts", "STRING 1\n{\n中文对白\n}\n");
		final String[] choices = { "", "enUS", "zhCN" };
		final String[] expected = { "中文对白", "English dialogue", "中文对白" };
		for (int i = 0; i < choices.length; i++) {
			GameLanguage.apply(ini, choices[i]);
			final DataSource data = WarsmashGdxMapScreen.parseDataSources(ini);
			final War3Map map = new War3Map(data, mission);
			try {
				assertEquals(expected[i], Warcraft3MapObjectData.loadWTS(map).get(1), choices[i]);
			}
			finally {
				map.close();
				data.close();
			}
		}
	}
}
