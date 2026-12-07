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
import com.etheller.warsmash.units.collapsed.CollapsedObjectData;
import com.etheller.warsmash.units.custom.Change;
import com.etheller.warsmash.units.custom.ObjectDataChangeEntry;
import com.etheller.warsmash.units.custom.War3ObjectDataChangeset;
import com.etheller.warsmash.units.manager.MutableObjectData.WorldEditorDataType;
import com.etheller.warsmash.util.War3ID;

/**
 * The layers of the unit and ability data, for fields of every kind: the base tables and text files, the skin files of
 * 2.0 and later data read over them, and the map's object data and its own files over both.
 */
class ObjectDataPrecedenceTest {
	private static final String UNIT_UI = "ID;PWXL;N;E\r\nB;X5;Y3;D0\r\nC;Y1;X1;K\"unitUIID\"\r\nC;X2;K\"file\"\r\n"
			+ "C;X3;K\"hideHeroBar\"\r\nC;X4;K\"modelScale\"\r\nC;X5;K\"hideHeroMinimap\"\r\n"
			+ "C;Y2;X1;K\"Hpal\"\r\nC;X2;K\"units\\base\\paladin\"\r\nC;X3;K0\r\nC;X4;K1\r\nC;X5;K0\r\n"
			+ "C;Y3;X1;K\"Hamg\"\r\nC;X2;K\"units\\base\\archmage\"\r\nC;X3;K0\r\nC;X4;K1\r\nC;X5;K0\r\nE\r\n";
	private static final String UNIT_FUNC = "[Hpal]\r\nArt=base\\paladin.blp\r\nButtonpos=0,0\r\n"
			+ "[Hamg]\r\nArt=base\\archmage.blp\r\nButtonpos=1,0\r\n";
	private static final String UNIT_SKIN = "[Hpal]\r\nfile=units\\skin\\paladin\r\nhideHeroBar=0\r\nmodelScale=1.1\r\n"
			+ "Art=skin\\paladin.blp\r\nhideHeroMinimap=0\r\n"
			+ "[Hamg]\r\nfile=units\\skin\\archmage\r\nhideHeroBar=0\r\nmodelScale=1.2\r\nArt=skin\\archmage.blp\r\n"
			+ "hideHeroMinimap=0\r\n";
	private static final String UNIT_META = "ID;PWXL;N;E\r\nB;X6;Y6;D0\r\nC;Y1;X1;K\"ID\"\r\nC;X2;K\"field\"\r\n"
			+ "C;X3;K\"slk\"\r\nC;X4;K\"index\"\r\nC;X5;K\"repeat\"\r\nC;X6;K\"type\"\r\n"
			+ "C;Y2;X1;K\"uhhb\"\r\nC;X2;K\"hideHeroBar\"\r\nC;X3;K\"UnitUI\"\r\nC;X4;K-1\r\nC;X5;K0\r\nC;X6;K\"bool\"\r\n"
			+ "C;Y3;X1;K\"usca\"\r\nC;X2;K\"modelScale\"\r\nC;X3;K\"UnitUI\"\r\nC;X4;K-1\r\nC;X5;K0\r\nC;X6;K\"real\"\r\n"
			+ "C;Y4;X1;K\"umdl\"\r\nC;X2;K\"file\"\r\nC;X3;K\"UnitUI\"\r\nC;X4;K-1\r\nC;X5;K0\r\nC;X6;K\"model\"\r\n"
			+ "C;Y5;X1;K\"uico\"\r\nC;X2;K\"Art\"\r\nC;X3;K\"Profile\"\r\nC;X4;K-1\r\nC;X5;K0\r\nC;X6;K\"icon\"\r\n"
			+ "C;Y6;X1;K\"ubpx\"\r\nC;X2;K\"Buttonpos\"\r\nC;X3;K\"Profile\"\r\nC;X4;K0\r\nC;X5;K0\r\nC;X6;K\"int\"\r\nE\r\n";
	private static final String ABILITY_DATA = "ID;PWXL;N;E\r\nB;X3;Y2;D0\r\nC;Y1;X1;K\"alias\"\r\nC;X2;K\"code\"\r\n"
			+ "C;X3;K\"levels\"\r\nC;Y2;X1;K\"AHhb\"\r\nC;X2;K\"AHhb\"\r\nC;X3;K3\r\nE\r\n";
	private static final String ABILITY_FUNC = "[AHhb]\r\nArt=base\\holybolt.blp\r\nCasterart=base\\caster.mdl\r\n"
			+ "Missilespeed=1000\r\n";
	private static final String ABILITY_SKIN = "[AHhb]\r\nArt=skin\\holybolt.blp\r\nCasterart=skin\\caster.mdl\r\n";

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

	private StandardObjectData data(final File map) throws Exception {
		final DataSource game = new FolderDataSource(folder("game", "UI/WorldEditGameStrings.txt",
				"[WorldEditStrings]\r\n", "Units/UnitUI.slk", UNIT_UI, "Units/HumanUnitFunc.txt", UNIT_FUNC,
				"Units/UnitSkin.txt", UNIT_SKIN, "Units/UnitMetaData.slk", UNIT_META, "Units/AbilityData.slk",
				ABILITY_DATA, "Units/HumanAbilityFunc.txt", ABILITY_FUNC, "Units/AbilitySkin.txt", ABILITY_SKIN)
				.toPath());
		final DataSource mapFiles = map == null ? null : new FolderDataSource(map.toPath());
		final DataSource data = mapFiles == null ? game : new CompoundDataSource(Arrays.asList(game, mapFiles));
		return new StandardObjectData(data, GraphicsSet.CLASSIC, mapFiles);
	}

	private static Change change(final int type, final Object value) {
		final Change change = new Change();
		change.setVartype(type);
		if (value instanceof Integer) {
			change.setLongval((Integer) value);
		}
		else if (value instanceof Float) {
			change.setRealval((Float) value);
		}
		else {
			change.setStrval((String) value);
		}
		return change;
	}

	private static ObjectDataChangeEntry entry(final War3ObjectDataChangeset changes, final String oldId,
			final String newId) {
		final ObjectDataChangeEntry entry = new ObjectDataChangeEntry(War3ID.fromString(oldId),
				War3ID.fromString(newId));
		if (oldId.equals(newId)) {
			changes.getOriginal().put(War3ID.fromString(oldId), entry);
		}
		else {
			changes.getCustom().put(War3ID.fromString(newId), entry);
		}
		return entry;
	}

	private static void add(final ObjectDataChangeEntry entry, final String metaKey, final Change change) {
		entry.getChanges().add(War3ID.fromString(metaKey), change);
	}

	@Test
	void theSkinWinsOverTheBaseDataForEveryKindOfField() throws Exception {
		final WarcraftData units = data(null).getStandardUnits();
		assertEquals("units\\skin\\paladin", units.get("Hpal").getField("file"));
		assertEquals(1.1f, units.get("Hpal").getFieldFloatValue("modelScale"), 1e-6f);
		assertEquals("skin\\paladin.blp", units.get("Hpal").getField("Art"));
		assertEquals("0,0", units.get("Hpal").getField("Buttonpos"));
		final WarcraftData abilities = data(null).getStandardAbilities();
		assertEquals("skin\\holybolt.blp", abilities.get("AHhb").getField("Art"));
	}

	@Test
	void theMapsObjectDataWinsOverTheSkinForEveryKindOfField() throws Exception {
		final StandardObjectData data = data(null);
		final WarcraftData units = data.getStandardUnits();
		final War3ObjectDataChangeset changes = new War3ObjectDataChangeset('u');
		final ObjectDataChangeEntry paladin = entry(changes, "Hpal", "Hpal");
		add(paladin, "uhhb", change(War3ObjectDataChangeset.VAR_TYPE_BOOLEAN, 1));
		add(paladin, "usca", change(War3ObjectDataChangeset.VAR_TYPE_REAL, 0.75f));
		add(paladin, "umdl", change(War3ObjectDataChangeset.VAR_TYPE_STRING, "units\\map\\paladin"));
		add(paladin, "uico", change(War3ObjectDataChangeset.VAR_TYPE_STRING, "map\\paladin.blp"));
		add(paladin, "ubpx", change(War3ObjectDataChangeset.VAR_TYPE_INT, 3));
		final ObjectDataChangeEntry custom = entry(changes, "Hamg", "H000");
		add(custom, "uhhb", change(War3ObjectDataChangeset.VAR_TYPE_BOOLEAN, 1));
		add(custom, "umdl", change(War3ObjectDataChangeset.VAR_TYPE_STRING, "units\\map\\custom"));
		CollapsedObjectData.apply(data.getWorldEditStrings(), WorldEditorDataType.UNITS, units,
				data.getStandardUnitMeta(), changes);

		final GameObject changed = units.get("Hpal");
		assertEquals(1, changed.getFieldValue("hideHeroBar"));
		assertEquals(0.75f, changed.getFieldFloatValue("modelScale"), 1e-6f);
		assertEquals("units\\map\\paladin", changed.getField("file"));
		assertEquals("map\\paladin.blp", changed.getField("Art"));
		assertEquals("3,0", changed.getField("Buttonpos"));
		// The fields the map leaves alone keep the skin's values.
		assertEquals(0, changed.getFieldValue("hideHeroMinimap"));

		final GameObject clone = units.get("H000");
		assertEquals(1, clone.getFieldValue("hideHeroBar"));
		assertEquals("units\\map\\custom", clone.getField("file"));
		assertEquals(1.2f, clone.getFieldFloatValue("modelScale"), 1e-6f);
		assertEquals("skin\\archmage.blp", clone.getField("Art"));
		// The base unit of the clone is not changed with it.
		assertEquals(0, units.get("Hamg").getFieldValue("hideHeroBar"));
		assertEquals("units\\skin\\archmage", units.get("Hamg").getField("file"));
	}

	@Test
	void theMapsOwnTextFilesWinOverTheSkin() throws Exception {
		final File map = folder("map", "Units/HumanUnitFunc.txt",
				"[Hpal]\r\nArt=map\\paladin.blp\r\nButtonpos=2,1\r\n[Hamg]\r\nArt=skin\\archmage.blp\r\n",
				"Units/HumanAbilityFunc.txt", "[AHhb]\r\nArt=map\\holybolt.blp\r\nCasterart=base\\caster.mdl\r\n");
		final StandardObjectData data = data(map);
		final WarcraftData units = data.getStandardUnits();
		assertEquals("map\\paladin.blp", units.get("Hpal").getField("Art"));
		assertEquals("2,1", units.get("Hpal").getField("Buttonpos"));
		// A cell that repeats the skin's value leaves the skin in place.
		assertEquals("skin\\archmage.blp", units.get("Hamg").getField("Art"));
		assertEquals("units\\skin\\paladin", units.get("Hpal").getField("file"));
		final WarcraftData abilities = data.getStandardAbilities();
		assertEquals("map\\holybolt.blp", abilities.get("AHhb").getField("Art"));
		assertEquals("base\\caster.mdl", abilities.get("AHhb").getField("Casterart"));
	}

	@Test
	void theMapsOwnTableWinsOverTheSkinForEveryKindOfField() throws Exception {
		final File map = folder("map", "Units/UnitUI.slk", UNIT_UI.replace("C;X3;K0\r\nC;X4;K1\r\nC;X5;K0\r\nC;Y3",
				"C;X3;K1\r\nC;X4;K0.5\r\nC;X5;K1\r\nC;Y3"));
		final WarcraftData units = data(map).getStandardUnits();
		assertEquals(1, units.get("Hpal").getFieldValue("hideHeroBar"));
		assertEquals(1, units.get("Hpal").getFieldValue("hideHeroMinimap"));
		assertEquals(0.5f, units.get("Hpal").getFieldFloatValue("modelScale"), 1e-6f);
		assertEquals("units\\base\\paladin", units.get("Hpal").getField("file"));
		assertEquals(0, units.get("Hamg").getFieldValue("hideHeroBar"));
	}
}
