package com.etheller.warsmash.units;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.io.File;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.util.Arrays;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import com.etheller.warsmash.datasources.CompoundDataSource;
import com.etheller.warsmash.datasources.DataSource;
import com.etheller.warsmash.datasources.FolderDataSource;
import com.etheller.warsmash.datasources.GraphicsSet;
import com.etheller.warsmash.units.StandardObjectData.WarcraftData;

/**
 * The game reads every Func and Strings file into one profile; a map may keep the texts of its items in any of them.
 */
class StandardObjectDataTextFilesTest {
	private static final String ITEM_HEADER = "ID;PWXL;N;E\r\nB;X2;Y3;D0\r\nC;Y1;X1;K\"itemID\"\r\nC;X2;K\"cooldownID\"\r\n";
	private static final String BUFF_HEADER = "ID;PWXL;N;E\r\nB;X2;Y3;D0\r\nC;Y1;X1;K\"alias\"\r\nC;X2;K\"code\"\r\n";
	private static final String CLAWS = "ReplaceableTextures\\CommandButtons\\BTNClawsOfAttack";
	private static final String INVISIBILITY = "ReplaceableTextures\\CommandButtons\\BTNInvisibility";

	@TempDir
	File temp;

	private File folder(final String name, final String... pathsAndTexts) throws Exception {
		final File folder = new File(this.temp, name);
		for (int i = 0; i < pathsAndTexts.length; i += 2) {
			final File file = new File(folder, pathsAndTexts[i]);
			Files.createDirectories(file.getParentFile().toPath());
			Files.write(file.toPath(), pathsAndTexts[i + 1].getBytes(StandardCharsets.UTF_8));
		}
		Files.createDirectories(folder.toPath());
		return folder;
	}

	private WarcraftData items(final File map) throws Exception {
		final File gameFolder = folder("game", "UI/WorldEditGameStrings.txt", "[WorldEditStrings]\r\n", //
				"Units/ItemFunc.txt", "[rat9]\r\nArt=" + CLAWS + "\r\n", //
				"Units/ItemData.slk", ITEM_HEADER + "C;Y2;X1;K\"rat9\"\r\nE\r\n");
		final DataSource game = new FolderDataSource(gameFolder.toPath());
		final DataSource mapFiles = map == null ? null : new FolderDataSource(map.toPath());
		final DataSource data = mapFiles == null ? game : new CompoundDataSource(Arrays.asList(game, mapFiles));
		return new StandardObjectData(data, GraphicsSet.CLASSIC, mapFiles).getStandardItems();
	}

	@Test
	void anItemOfTheMapIsReadFromTheMapsAbilityTextFile() throws Exception {
		final File map = folder("map", "Units/ItemFunc.txt", "", //
				"Units/ItemData.slk", ITEM_HEADER + "C;Y2;X1;K\"I00J\"\r\nE\r\n", //
				"Units/OrcAbilityStrings.txt", "[I00J]\r\nname=Invisibility\r\nart=" + INVISIBILITY + "\r\n");
		final WarcraftData items = items(map);
		assertEquals(INVISIBILITY, items.get("I00J").getField("Art"));
		assertEquals("Invisibility", items.get("I00J").getField("Name"));
	}

	@Test
	void theItemFileOfTheMapKeepsItsOwnFields() throws Exception {
		final File map = folder("map", "Units/ItemFunc.txt", "[I00J]\r\nArt=Own\\Icon\r\n", //
				"Units/ItemData.slk", ITEM_HEADER + "C;Y2;X1;K\"I00J\"\r\nE\r\n", //
				"Units/OrcAbilityStrings.txt", "[I00J]\r\nart=Other\\Icon\r\nname=Invisibility\r\n");
		final WarcraftData items = items(map);
		assertEquals("Own\\Icon", items.get("I00J").getField("Art"));
		assertEquals("Invisibility", items.get("I00J").getField("Name"));
	}

	private WarcraftData buffs(final File map) throws Exception {
		final File gameFolder = folder("game", "UI/WorldEditGameStrings.txt", "[WorldEditStrings]\r\n", //
				"Units/AbilityBuffData.slk", BUFF_HEADER + "C;Y2;X1;K\"BOvp\"\r\nE\r\n");
		final DataSource game = new FolderDataSource(gameFolder.toPath());
		final DataSource mapFiles = map == null ? null : new FolderDataSource(map.toPath());
		final DataSource data = mapFiles == null ? game : new CompoundDataSource(Arrays.asList(game, mapFiles));
		return new StandardObjectData(data, GraphicsSet.CLASSIC, mapFiles).getStandardAbilityBuffs();
	}

	@Test
	void aBuffOfTheMapIsReadFromTheMapsItemTextFile() throws Exception {
		final File map = folder("map", "Units/AbilityBuffData.slk", BUFF_HEADER + "C;Y2;X1;K\"BOvp\"\r\nE\r\n", //
				"Units/ItemStrings.txt", "[BOvp]\r\nBufftip=Overpower\r\nBuffArt=" + INVISIBILITY + "\r\n");
		final WarcraftData buffs = buffs(map);
		assertEquals("Overpower", buffs.get("BOvp").getField("Bufftip"));
		assertEquals(INVISIBILITY, buffs.get("BOvp").getField("BuffArt"));
	}

	@Test
	void theBuffFileOfTheMapKeepsItsOwnFields() throws Exception {
		final File map = folder("map", "Units/AbilityBuffData.slk", BUFF_HEADER + "C;Y2;X1;K\"BOvp\"\r\nE\r\n", //
				"Units/CommonAbilityFunc.txt", "[BOvp]\r\nBuffArt=\\Own\\Icon\r\n", //
				"Units/ItemStrings.txt", "[BOvp]\r\nBuffArt=\\Other\\Icon\r\nBufftip=Overpower\r\n");
		final WarcraftData buffs = buffs(map);
		assertEquals("\\Own\\Icon", buffs.get("BOvp").getField("BuffArt"));
		assertEquals("Overpower", buffs.get("BOvp").getField("Bufftip"));
	}

	@Test
	void theGameDataAloneIsUnchanged() throws Exception {
		assertEquals(CLAWS, items(null).get("rat9").getField("Art"));
	}
}
