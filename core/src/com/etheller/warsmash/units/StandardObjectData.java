package com.etheller.warsmash.units;

import java.io.IOException;
import java.io.InputStream;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;

import com.etheller.warsmash.datasources.DataSource;
import com.etheller.warsmash.datasources.GraphicsSet;
import com.etheller.warsmash.util.StringBundle;
import com.etheller.warsmash.util.WorldEditStrings;

public class StandardObjectData {
	private static final String[] CLASSIC_QUALITIES = { "sd" };
	private static final String[] CLASSIC_FALLBACK_QUALITIES = { "de" };
	/**
	 * The skin fields a graphics package changes that only change how things look. The simulation keeps the Classic
	 * values of the others (missile launch and impact heights, variation counts), so a game plays the same with any
	 * graphics. The icons show the units and spells, so they follow the graphics, not the interface.
	 */
	private static final Set<String> GRAPHICS_FIELDS = new HashSet<>(Arrays.asList("file", "fileVerFlags",
			"portrait", "modelScale", "scale", "legacyScale", "selZ", "walk", "run", "blend", "red", "green", "blue",
			"unitSound", "defScale", "minScale", "maxScale", "texFile", "texID", "portraitmodel", "lightweight",
			"selSize", "colorR", "colorG", "colorB", "Casterart", "Targetart", "Specialart", "Effectart",
			"projectileVisOffsetX", "projectileVisOffsetY", "Art", "Researchart"));
	private static final String[] UNIT_TEXT_FILES = { "Units\\CampaignUnitFunc.txt", "Units\\CampaignUnitStrings.txt",
			"Units\\HumanUnitFunc.txt", "Units\\HumanUnitStrings.txt", "Units\\NeutralUnitFunc.txt",
			"Units\\NeutralUnitStrings.txt", "Units\\NightElfUnitFunc.txt", "Units\\NightElfUnitStrings.txt",
			"Units\\OrcUnitFunc.txt", "Units\\OrcUnitStrings.txt", "Units\\UndeadUnitFunc.txt",
			"Units\\UndeadUnitStrings.txt" };
	private static final String[] ABILITY_TEXT_FILES = { "Units\\CampaignAbilityFunc.txt",
			"Units\\CampaignAbilityStrings.txt", "Units\\CommonAbilityFunc.txt", "Units\\CommonAbilityStrings.txt",
			"Units\\HumanAbilityFunc.txt", "Units\\HumanAbilityStrings.txt", "Units\\NeutralAbilityFunc.txt",
			"Units\\NeutralAbilityStrings.txt", "Units\\NightElfAbilityFunc.txt", "Units\\NightElfAbilityStrings.txt",
			"Units\\OrcAbilityFunc.txt", "Units\\OrcAbilityStrings.txt", "Units\\UndeadAbilityFunc.txt",
			"Units\\UndeadAbilityStrings.txt", "Units\\ItemAbilityFunc.txt", "Units\\ItemAbilityStrings.txt" };
	private static final String[] ITEM_TEXT_FILES = { "Units\\ItemFunc.txt", "Units\\ItemStrings.txt" };
	private static final String[] UPGRADE_TEXT_FILES = { "Units\\CampaignUpgradeFunc.txt",
			"Units\\CampaignUpgradeStrings.txt", "Units\\HumanUpgradeFunc.txt", "Units\\HumanUpgradeStrings.txt",
			"Units\\NeutralUpgradeFunc.txt", "Units\\NeutralUpgradeStrings.txt", "Units\\NightElfUpgradeFunc.txt",
			"Units\\NightElfUpgradeStrings.txt", "Units\\OrcUpgradeFunc.txt", "Units\\OrcUpgradeStrings.txt",
			"Units\\UndeadUpgradeFunc.txt", "Units\\UndeadUpgradeStrings.txt" };
	private WorldEditStrings worldEditStrings;
	private DataSource source;
	private final GraphicsSet graphics;
	/** The map's own files, or null when the data are not read for a map. */
	private final DataSource mapFiles;

	public StandardObjectData(final DataSource dataSource) {
		this(dataSource, GraphicsSet.CLASSIC);
	}

	public StandardObjectData(final DataSource dataSource, final GraphicsSet graphics) {
		this(dataSource, graphics, null);
	}

	/**
	 * @param mapFiles the files of the map the data source has over the game data, or null
	 */
	public StandardObjectData(final DataSource dataSource, final GraphicsSet graphics, final DataSource mapFiles) {
		this.source = dataSource;
		this.worldEditStrings = new WorldEditStrings(dataSource);
		this.graphics = graphics;
		this.mapFiles = mapFiles;
	}

	/**
	 * The skin files of 2.0 and later data repeat fields of the tables (the model, scale and colours of a unit, the
	 * art of a destructable, the hero and minimap flags of a unit) and are read over them. A map made for earlier data
	 * replaces a table or a text file with its own copy that still has those fields; the cells in which it differs
	 * from the game's skin win, as the changes of its object data do. Where it repeats the skin's value, the skin's
	 * graphics quality still applies.
	 *
	 * @param target    the table the skins were read into
	 * @param skinPaths the skin files read into the target
	 * @param tables    pairs of the path of a table or text file and the table as read (null to read it again from
	 *                  the data)
	 */
	private void keepMapCells(final DataTable target, final String[] skinPaths, final Object... tables)
			throws IOException {
		if (this.mapFiles == null) {
			return;
		}
		DataTable skin = null;
		for (final String skinPath : skinPaths) {
			// A map with a skin file of its own made its tables and that file together.
			if (this.source.has(skinPath) && !this.mapFiles.has(skinPath)) {
				if (skin == null) {
					skin = new DataTable(this.worldEditStrings);
				}
				skin.readTXT(this.source.getResourceAsStream(skinPath), true);
			}
		}
		if (skin == null) {
			return;
		}
		for (int i = 0; i < tables.length; i += 2) {
			final String path = (String) tables[i];
			if (!this.mapFiles.has(path)) {
				continue;
			}
			DataTable mapTable = (DataTable) tables[i + 1];
			if (mapTable == null) {
				mapTable = new DataTable(this.worldEditStrings);
				if (path.toLowerCase(Locale.ROOT).endsWith(".txt")) {
					mapTable.readTXT(this.source.getResourceAsStream(path), true);
				}
				else {
					mapTable.readSLK(this.source.getResourceAsStream(path));
				}
			}
			for (final String id : mapTable.keySet()) {
				final Element skinEntry = skin.get(id);
				final Element entry = target.get(id);
				if ((skinEntry == null) || (entry == null)) {
					continue;
				}
				final Element row = mapTable.get(id);
				for (final String field : row.keySet()) {
					if (skinEntry.hasField(field) && row.hasFieldValue(field)
							&& !sameValue(row.getField(field), skinEntry.getField(field))) {
						entry.setField(field, row.getFieldAsList(field));
					}
				}
			}
		}
	}

	/** The text files read into a profile table, with no table of their own to pass on. */
	private static Object[] textFiles(final String... paths) {
		final Object[] tables = new Object[paths.length * 2];
		for (int i = 0; i < paths.length; i++) {
			tables[i * 2] = paths[i];
		}
		return tables;
	}

	/**
	 * The game reads every Func and Strings file into one profile, whichever kind of object a section is for; a map
	 * may keep its item or unit texts in any of the files it ships (DotA 6.90 has its item names and icons in
	 * OrcAbilityStrings.txt and empties ItemFunc.txt). The sections of the map's other text files fill the fields an
	 * object of the table does not have yet, so that its icon and texts are there.
	 *
	 * @param profile the text table of one kind of object
	 * @param ids     the rawcodes of that kind of object
	 * @param ownPaths the text files the profile was read from
	 */
	private void fillFromMapTextFiles(final DataTable profile, final Set<String> ids, final String[] ownPaths)
			throws IOException {
		if (this.mapFiles == null) {
			return;
		}
		final Set<String> own = new HashSet<>(Arrays.asList(ownPaths));
		for (final String[] group : new String[][] { ITEM_TEXT_FILES, UNIT_TEXT_FILES, ABILITY_TEXT_FILES,
				UPGRADE_TEXT_FILES }) {
			for (final String path : group) {
				if (own.contains(path) || !this.mapFiles.has(path)) {
					continue;
				}
				final InputStream stream = this.source.getResourceAsStream(path);
				if (stream == null) {
					continue;
				}
				final DataTable foreign = new DataTable(this.worldEditStrings);
				foreign.readTXT(stream, true);
				for (final String id : foreign.keySet()) {
					if (!ids.contains(id)) {
						continue;
					}
					final Element from = foreign.get(id);
					Element into = profile.get(id);
					if (into == null) {
						into = new LMUnit(id, profile);
						profile.put(id, into);
					}
					for (final String field : from.keySet()) {
						if (!into.hasField(field)) {
							into.setField(field, from.getFieldAsList(field));
						}
					}
				}
			}
		}
	}

	private static Object[] concat(final Object[] a, final Object... b) {
		final Object[] result = Arrays.copyOf(a, a.length + b.length);
		System.arraycopy(b, 0, result, a.length, b.length);
		return result;
	}

	private void applyQualities(final DataTable table) {
		table.applyQualitySuffixes(CLASSIC_QUALITIES, CLASSIC_FALLBACK_QUALITIES);
		if (this.graphics != GraphicsSet.CLASSIC) {
			table.applyQualityOverrides(this.graphics.getQualities(), GRAPHICS_FIELDS);
		}
	}

	/** Whether two cells hold the same value; "1" and "1.0" are the same number. */
	private static boolean sameValue(final String a, final String b) {
		if (a.trim().equalsIgnoreCase(b.trim())) {
			return true;
		}
		try {
			return Double.parseDouble(a.trim()) == Double.parseDouble(b.trim());
		}
		catch (final NumberFormatException e) {
			return false;
		}
	}

	public WarcraftData getStandardUnits() {

		final DataTable profile = new DataTable(this.worldEditStrings);
		final DataTable unitAbilities = new DataTable(this.worldEditStrings);
		final DataTable unitBalance = new DataTable(this.worldEditStrings);
		final DataTable unitData = new DataTable(this.worldEditStrings);
		final DataTable unitUI = new DataTable(this.worldEditStrings);
		final DataTable unitWeapons = new DataTable(this.worldEditStrings);

		try {
			for (final String path : UNIT_TEXT_FILES) {
				profile.readTXT(this.source.getResourceAsStream(path), true);
			}

			unitAbilities.readSLK(this.source.getResourceAsStream("Units\\UnitAbilities.slk"));

			unitBalance.readSLK(this.source.getResourceAsStream("Units\\UnitBalance.slk"));

			unitData.readSLK(this.source.getResourceAsStream("Units\\UnitData.slk"));

			unitUI.readSLK(this.source.getResourceAsStream("Units\\UnitUI.slk"));

			unitWeapons.readSLK(this.source.getResourceAsStream("Units\\UnitWeapons.slk"));
			final InputStream unitSkin = this.source.getResourceAsStream("Units\\UnitSkin.txt");
			if (unitSkin != null) {
				profile.readTXT(unitSkin, true);
			}
			final InputStream unitWeaponsFunc = this.source.getResourceAsStream("Units\\UnitWeaponsFunc.txt");
			if (unitWeaponsFunc != null) {
				profile.readTXT(unitWeaponsFunc, true);
			}
			final InputStream unitWeaponsSkin = this.source.getResourceAsStream("Units\\UnitWeaponsSkin.txt");
			if (unitWeaponsSkin != null) {
				profile.readTXT(unitWeaponsSkin, true);
			}
			fillFromMapTextFiles(profile, unitData.keySet(), UNIT_TEXT_FILES);
			applyQualities(profile);
			keepMapCells(profile, new String[] { "Units\\UnitSkin.txt", "Units\\UnitWeaponsSkin.txt" },
					concat(textFiles(UNIT_TEXT_FILES), "Units\\UnitWeaponsFunc.txt", null, "Units\\UnitUI.slk", unitUI,
							"Units\\UnitData.slk", unitData, "Units\\UnitBalance.slk", unitBalance,
							"Units\\UnitAbilities.slk", unitAbilities, "Units\\UnitWeapons.slk", unitWeapons));
		}
		catch (final IOException e) {
			throw new RuntimeException(e);
		}

		final WarcraftData units = new WarcraftData(this.worldEditStrings);

		units.add(profile, "Profile", false);
		units.add(unitAbilities, "UnitAbilities", true);
		units.add(unitBalance, "UnitBalance", true);
		units.add(unitData, "UnitData", true);
		units.add(unitUI, "UnitUI", true);
		units.add(unitWeapons, "UnitWeapons", true);

		return units;
	}

	public WarcraftData getStandardItems() {
		final DataTable profile = new DataTable(this.worldEditStrings);
		final DataTable itemData = new DataTable(this.worldEditStrings);

		try {
			profile.readTXT(this.source.getResourceAsStream("Units\\ItemFunc.txt"), true);
			profile.readTXT(this.source.getResourceAsStream("Units\\ItemStrings.txt"), true);
			itemData.readSLK(this.source.getResourceAsStream("Units\\ItemData.slk"));
			final InputStream itemSkin = this.source.getResourceAsStream("Units\\ItemSkin.txt");
			if (itemSkin != null) {
				profile.readTXT(itemSkin, true);
			}
			fillFromMapTextFiles(profile, itemData.keySet(), ITEM_TEXT_FILES);
			applyQualities(profile);
			keepMapCells(profile, new String[] { "Units\\ItemSkin.txt" }, "Units\\ItemFunc.txt", null,
					"Units\\ItemStrings.txt", null, "Units\\ItemData.slk", itemData);
		}
		catch (final IOException e) {
			throw new RuntimeException(e);
		}

		final WarcraftData units = new WarcraftData(this.worldEditStrings);

		units.add(profile, "Profile", false);
		units.add(itemData, "ItemData", true);

		return units;
	}

	public WarcraftData getStandardDestructables() {
		final DataTable destructableData = new DataTable(this.worldEditStrings);

		try {
			destructableData.readSLK(this.source.getResourceAsStream("Units\\DestructableData.slk"));
			final InputStream unitSkin = this.source.getResourceAsStream("Units\\DestructableSkin.txt");
			if (unitSkin != null) {
				destructableData.readTXT(unitSkin, true);
			}
			applyQualities(destructableData);
			keepMapCells(destructableData, new String[] { "Units\\DestructableSkin.txt" },
					"Units\\DestructableData.slk", null);
		}
		catch (final IOException e) {
			throw new RuntimeException(e);
		}

		final WarcraftData units = new WarcraftData(this.worldEditStrings);

		units.add(destructableData, "DestructableData", true);

		return units;
	}

	public WarcraftData getStandardDoodads() {

		final DataTable destructableData = new DataTable(this.worldEditStrings);

		try {
			destructableData.readSLK(this.source.getResourceAsStream("Doodads\\Doodads.slk"));
			final InputStream unitSkin = this.source.getResourceAsStream("Doodads\\DoodadSkins.txt");
			if (unitSkin != null) {
				destructableData.readTXT(unitSkin, true);
			}
			applyQualities(destructableData);
			keepMapCells(destructableData, new String[] { "Doodads\\DoodadSkins.txt" }, "Doodads\\Doodads.slk", null);
		}
		catch (final IOException e) {
			throw new RuntimeException(e);
		}

		final WarcraftData units = new WarcraftData(this.worldEditStrings);

		units.add(destructableData, "DoodadData", true);

		return units;
	}

	public DataTable getStandardUnitMeta() {
		final DataTable unitMetaData = new DataTable(this.worldEditStrings);
		try {
			unitMetaData.readSLK(this.source.getResourceAsStream("Units\\UnitMetaData.slk"));
		}
		catch (final IOException e) {
			throw new RuntimeException(e);
		}
		return unitMetaData;
	}

	public DataTable getStandardDestructableMeta() {
		final DataTable unitMetaData = new DataTable(this.worldEditStrings);
		try {
			unitMetaData.readSLK(this.source.getResourceAsStream("Units\\DestructableMetaData.slk"));
		}
		catch (final IOException e) {
			throw new RuntimeException(e);
		}
		return unitMetaData;
	}

	public DataTable getStandardDoodadMeta() {
		final DataTable unitMetaData = new DataTable(this.worldEditStrings);
		try {
			unitMetaData.readSLK(this.source.getResourceAsStream("Doodads\\DoodadMetaData.slk"));
		}
		catch (final IOException e) {
			throw new RuntimeException(e);
		}
		return unitMetaData;
	}

	public WarcraftData getStandardAbilities() {

		final DataTable profile = new DataTable(this.worldEditStrings);
		final DataTable abilityData = new DataTable(this.worldEditStrings);

		try {
			for (final String path : ABILITY_TEXT_FILES) {
				profile.readTXT(this.source.getResourceAsStream(path), true);
			}

			final InputStream unitSkin = this.source.getResourceAsStream("Units\\AbilitySkin.txt");
			if (unitSkin != null) {
				profile.readTXT(unitSkin, true);
			}

			abilityData.readSLK(this.source.getResourceAsStream("Units\\AbilityData.slk"));
			fillFromMapTextFiles(profile, abilityData.keySet(), ABILITY_TEXT_FILES);
			applyQualities(profile);
			keepMapCells(profile, new String[] { "Units\\AbilitySkin.txt" },
					concat(textFiles(ABILITY_TEXT_FILES), "Units\\AbilityData.slk", abilityData));
		}
		catch (final IOException e) {
			throw new RuntimeException(e);
		}

		final WarcraftData abilities = new WarcraftData(this.worldEditStrings);

		abilities.add(profile, "Profile", true);
		abilities.add(abilityData, "AbilityData", true);

		return abilities;
	}

	public WarcraftData getStandardAbilityBuffs() {
		final DataTable profile = new DataTable(this.worldEditStrings);
		final DataTable abilityData = new DataTable(this.worldEditStrings);

		try {
			for (final String path : ABILITY_TEXT_FILES) {
				profile.readTXT(this.source.getResourceAsStream(path), true);
			}

			final InputStream buffSkin = this.source.getResourceAsStream("Units\\AbilityBuffSkin.txt");
			if (buffSkin != null) {
				profile.readTXT(buffSkin, true);
			}

			abilityData.readSLK(this.source.getResourceAsStream("Units\\AbilityBuffData.slk"));
			fillFromMapTextFiles(profile, abilityData.keySet(), ABILITY_TEXT_FILES);
			applyQualities(profile);
			keepMapCells(profile, new String[] { "Units\\AbilityBuffSkin.txt" },
					concat(textFiles(ABILITY_TEXT_FILES), "Units\\AbilityBuffData.slk", abilityData));
		}
		catch (final IOException e) {
			throw new RuntimeException(e);
		}

		final WarcraftData abilities = new WarcraftData(this.worldEditStrings);

		abilities.add(profile, "Profile", false);
		abilities.add(abilityData, "AbilityData", true);

		return abilities;
	}

	public WarcraftData getStandardUpgrades() {
		final DataTable profile = new DataTable(this.worldEditStrings);
		final DataTable upgradeData = new DataTable(this.worldEditStrings);

		try {
			profile.readTXT(this.source.getResourceAsStream("Units\\CampaignUpgradeFunc.txt"), true);
			profile.readTXT(this.source.getResourceAsStream("Units\\CampaignUpgradeStrings.txt"), true);
			profile.readTXT(this.source.getResourceAsStream("Units\\HumanUpgradeFunc.txt"), true);
			profile.readTXT(this.source.getResourceAsStream("Units\\HumanUpgradeStrings.txt"), true);
			profile.readTXT(this.source.getResourceAsStream("Units\\NeutralUpgradeFunc.txt"), true);
			profile.readTXT(this.source.getResourceAsStream("Units\\NeutralUpgradeStrings.txt"), true);
			profile.readTXT(this.source.getResourceAsStream("Units\\NightElfUpgradeFunc.txt"), true);
			profile.readTXT(this.source.getResourceAsStream("Units\\NightElfUpgradeStrings.txt"), true);
			profile.readTXT(this.source.getResourceAsStream("Units\\OrcUpgradeFunc.txt"), true);
			profile.readTXT(this.source.getResourceAsStream("Units\\OrcUpgradeStrings.txt"), true);
			profile.readTXT(this.source.getResourceAsStream("Units\\UndeadUpgradeFunc.txt"), true);
			profile.readTXT(this.source.getResourceAsStream("Units\\UndeadUpgradeStrings.txt"), true);

			final InputStream upgradeSkin = this.source.getResourceAsStream("Units\\UpgradeSkin.txt");
			if (upgradeSkin != null) {
				profile.readTXT(upgradeSkin, true);
			}

			upgradeData.readSLK(this.source.getResourceAsStream("Units\\UpgradeData.slk"));
			fillFromMapTextFiles(profile, upgradeData.keySet(), UPGRADE_TEXT_FILES);
			applyQualities(profile);
			keepMapCells(profile, new String[] { "Units\\UpgradeSkin.txt" },
					concat(textFiles(UPGRADE_TEXT_FILES), "Units\\UpgradeData.slk", upgradeData));
		}
		catch (final IOException e) {
			throw new RuntimeException(e);
		}

		final WarcraftData units = new WarcraftData(this.worldEditStrings);

		units.add(profile, "Profile", false);
		units.add(upgradeData, "UpgradeData", true);

		return units;
	}

	public DataTable getStandardUpgradeMeta() {
		final DataTable unitMetaData = new DataTable(this.worldEditStrings);
		try {
			unitMetaData.readSLK(this.source.getResourceAsStream("Units\\UpgradeMetaData.slk"));
		}
		catch (final IOException e) {
			throw new RuntimeException(e);
		}
		return unitMetaData;
	}

	public DataTable getStandardUpgradeEffectMeta() {
		final DataTable unitMetaData = new DataTable(this.worldEditStrings);
		try {
			unitMetaData.readSLK(this.source.getResourceAsStream("Units\\UpgradeEffectMetaData.slk"));
		}
		catch (final IOException e) {
			throw new RuntimeException(e);
		}
		return unitMetaData;
	}

	public DataTable getStandardAbilityMeta() {
		final DataTable unitMetaData = new DataTable(this.worldEditStrings);
		try {
			unitMetaData.readSLK(this.source.getResourceAsStream("Units\\AbilityMetaData.slk"));
		}
		catch (final IOException e) {
			throw new RuntimeException(e);
		}
		return unitMetaData;
	}

	public DataTable getStandardAbilityBuffMeta() {
		final DataTable unitMetaData = new DataTable(this.worldEditStrings);
		try {
			unitMetaData.readSLK(this.source.getResourceAsStream("Units\\AbilityBuffMetaData.slk"));
		}
		catch (final IOException e) {
			throw new RuntimeException(e);
		}
		return unitMetaData;
	}

	public DataTable getWorldEditData() {
		final DataTable unitMetaData = new DataTable(this.worldEditStrings);
		try {
			unitMetaData.readTXT(this.source.getResourceAsStream("UI\\WorldEditData.txt"), true);
		}
		catch (final IOException e) {
			throw new RuntimeException(e);
		}
		return unitMetaData;
	}

	public WorldEditStrings getWorldEditStrings() {
		return this.worldEditStrings;
	}

	public static class WarcraftData implements ObjectData {
		WorldEditStrings worldEditStrings;
		List<DataTable> tables = new ArrayList<>();
		Map<StringKey, DataTable> tableMap = new HashMap<>();
		Map<StringKey, WarcraftObject> units = new HashMap<>();

		public WarcraftData(final WorldEditStrings worldEditStrings) {
			this.worldEditStrings = worldEditStrings;
		}

		@Override
		public String getLocalizedString(final String key) {
			return this.worldEditStrings.getString(key);
		}

		public void add(final DataTable data, final String name, final boolean canMake) {
			this.tableMap.put(new StringKey(name), data);
			this.tables.add(data);
			if (canMake) {
				for (final String id : data.keySet()) {
					// A sorted SLK can contain column labels among its records. Only object
					// rawcodes belong in the shared index used by both simulation and UI.
					if ((id.length() != 4) && (id.length() != 3)) {
						continue;
					}
					if (!this.units.containsKey(new StringKey(id))) {
						this.units.put(new StringKey(id), new WarcraftObject(data.get(id).getId(), this));
					}
				}
			}
		}

		public List<DataTable> getTables() {
			return this.tables;
		}

		/**
		 * Packs the fields of all objects for reading. The tables of the game's data are some twenty megabytes of
		 * hash slots a quarter to two thirds empty; a field set later makes its object's table a hash table again.
		 */
		public void compactFields() {
			for (final DataTable table : this.tables) {
				table.compactFields();
			}
		}

		public void setTables(final List<DataTable> tables) {
			this.tables = tables;
		}

		public DataTable getTable(final String tableName) {
			return this.tableMap.get(new StringKey(tableName));
		}

		@Override
		public GameObject get(final String id) {
			return this.units.get(new StringKey(id));
		}

		@Override
		public void setValue(final String slk, final String id, final String field, final String value) {
			get(id).setField(slk, field, value);
		}

		@Override
		public Set<String> keySet() {
			final Set<String> keySet = new HashSet<>();
			for (final StringKey key : this.units.keySet()) {
				keySet.add(key.getString());
			}
			return keySet;
		}

		@Override
		public void cloneUnit(final String parentId, final String cloneId) {
			for (final DataTable table : this.tables) {
				table.cloneUnit(parentId, cloneId);
			}
			// Measured: a custom unit's script name (UnitId2String) is not its parent's but custom_ and its own id.
			final DataTable unitUi = this.tableMap.get(new StringKey("UnitUI"));
			final Element unitUiClone = unitUi == null ? null : unitUi.get(cloneId);
			if (unitUiClone != null) {
				unitUiClone.setField("name", "custom_" + cloneId);
			}
			this.units.put(new StringKey(cloneId), new WarcraftObject(cloneId, this));
		}

		@Override
		public void inheritFrom(String childKey, String parentKey) {
			for (final DataTable table : this.tables) {
				table.inheritFrom(childKey, parentKey);
			}
		}
	}

	public static class WarcraftObject implements GameObject {
		String id;
		WarcraftData dataSource;

		public WarcraftObject(final String id, final WarcraftData dataSource) {
			this.id = id;
			this.dataSource = dataSource;
		}

		public void setField(final String field, final String value, final int index) {
			if (index == -1) {
				setField(field, value);
				return;
			}
			for (final DataTable table : this.dataSource.getTables()) {
				final Element element = table.get(this.id);
				if ((element != null) && element.hasField(field)) {
					element.setField(field, value, index);
					return;
				}
			}
		}

		@Override
		public void setField(final String slk, final String field, final String value, final int index) {
			if (index == -1) {
				setField(slk, field, value);
				return;
			}
			DataTable slkTable = this.dataSource.getTable(slk);
			if (slkTable == null) {
				this.dataSource.add(new DataTable(StringBundle.EMPTY), slk, false);
				slkTable = this.dataSource.getTable(slk);
			}
			Element element = slkTable.get(this.id);
			if (element == null) {
				element = new LMUnit(this.id, slkTable);
				slkTable.put(this.id, element);
			}
			element.setField(field, value, index);
			for (final Element shadowing : shadowing(slkTable, field)) {
				shadowing.setField(field, value, index);
			}
		}

		@Override
		public void clearFieldList(final String slk, final String field) {
			DataTable slkTable = this.dataSource.getTable(slk);
			if (slkTable == null) {
				this.dataSource.add(new DataTable(StringBundle.EMPTY), slk, false);
				slkTable = this.dataSource.getTable(slk);
			}
			Element element = slkTable.get(this.id);
			if (element == null) {
				element = new LMUnit(this.id, slkTable);
				slkTable.put(this.id, element);
			}
			element.clearFieldList(slk, field);
			for (final Element shadowing : shadowing(slkTable, field)) {
				shadowing.clearFieldList(slk, field);
			}
		}

		/**
		 * The entries of this object in the tables read before the given one that have the field too, which a read
		 * of the field finds first: the 2.0 and later skin files (in the Profile table) repeat fields of the unit
		 * tables, and a change of the map's object data or of its own table must not be hidden by them.
		 */
		private List<Element> shadowing(final DataTable slkTable, final String field) {
			List<Element> found = Collections.emptyList();
			for (final DataTable table : this.dataSource.getTables()) {
				if (table == slkTable) {
					break;
				}
				final Element element = table.get(this.id);
				if ((element != null) && element.hasField(field)) {
					if (found.isEmpty()) {
						found = new ArrayList<>(1);
					}
					found.add(element);
				}
			}
			return found;
		}

		@Override
		public String getField(final String field, final int index) {
			for (final DataTable table : this.dataSource.getTables()) {
				final Element element = table.get(this.id);
				if ((element != null) && element.hasField(field)) {
					return element.getField(field, index);
				}
			}
			return "";
		}

		@Override
		public List<String> getFieldAsList(final String field) {
			for (final DataTable table : this.dataSource.getTables()) {
				final Element element = table.get(this.id);
				if ((element != null) && element.hasField(field)) {
					return element.getFieldAsList(field);
				}
			}
			return Collections.emptyList();
		}

		@Override
		public int getFieldValue(final String field, final int index) {
			for (final DataTable table : this.dataSource.getTables()) {
				final Element element = table.get(this.id);
				if ((element != null) && element.hasField(field)) {
					return element.getFieldValue(field, index);
				}
			}
			return 0;
		}

		@Override
		public void setField(final String field, final String value) {
			for (final DataTable table : this.dataSource.getTables()) {
				final Element element = table.get(this.id);
				if ((element != null) && element.hasField(field)) {
					element.setField(field, value);
					return;
				}
			}
			final Element element = this.dataSource.tables.get(0).get(this.id);
			element.setField(field, value);
		}

		@Override
		public void setField(final String slk, final String field, final String value) {
			DataTable slkTable = this.dataSource.getTable(slk);
			if (slkTable == null) {
				this.dataSource.add(new DataTable(StringBundle.EMPTY), slk, false);
				slkTable = this.dataSource.getTable(slk);
			}
			Element element = slkTable.get(this.id);
			if (element == null) {
				element = new LMUnit(this.id, slkTable);
				slkTable.put(this.id, element);
			}
			element.setField(field, value);
			for (final Element shadowing : shadowing(slkTable, field)) {
				shadowing.setField(field, value);
			}
		}

		@Override
		public String getField(final String field) {
			for (final DataTable table : this.dataSource.getTables()) {
				final Element element = table.get(this.id);
				if ((element != null) && element.hasField(field)) {
					return element.getField(field);
				}
			}
			return "";
		}

		@Override
		public int getFieldValue(final String field) {
			for (final DataTable table : this.dataSource.getTables()) {
				final Element element = table.get(this.id);
				if ((element != null) && element.hasField(field)) {
					return element.getFieldValue(field);
				}
			}
			return 0;
		}

		@Override
		public float getFieldFloatValue(final String field) {
			for (final DataTable table : this.dataSource.getTables()) {
				final Element element = table.get(this.id);
				if ((element != null) && element.hasField(field)) {
					return element.getFieldFloatValue(field);
				}
			}
			return 0f;
		}

		@Override
		public float getFieldFloatValue(final String field, final int index) {
			for (final DataTable table : this.dataSource.getTables()) {
				final Element element = table.get(this.id);
				if ((element != null) && element.hasField(field)) {
					return element.getFieldFloatValue(field, index);
				}
			}
			return 0f;
		}

		/*
		 * (non-Javadoc) I'm not entirely sure this is still safe to use
		 *
		 * @see com.hiveworkshop.wc3.units.GameObject#getFieldAsList(java.lang. String)
		 */
		@Override
		public List<? extends GameObject> getFieldAsList(final String field, final ObjectData objectData) {
			for (final DataTable table : this.dataSource.getTables()) {
				final Element element = table.get(this.id);
				if ((element != null) && element.hasField(field)) {
					return element.getFieldAsList(field, objectData);
				}
			}
			return new ArrayList<>();// empty list if not found
		}

		@Override
		public String getId() {
			return this.id;
		}

		@Override
		public ObjectData getTable() {
			return this.dataSource;
		}

		@Override
		public String getLegacyName() {
			final DataTable dataTable = this.dataSource.tableMap.get(new StringKey("UnitUI"));
			if (dataTable != null) {
				final Element element = dataTable.get(this.id);
				if (element != null) {
					return element.getField("name");
				}
				else {
					return null;
				}
			}
			return null;
		}

		@Override
		public String getName() {
			String name = getField("Name");
			boolean nameKnown = name.length() >= 1;
			if (!nameKnown && !getField("code").equals(this.id) && (getField("code").length() >= 4)) {
				final WarcraftObject other = (WarcraftObject) this.dataSource.get(getField("code").substring(0, 4));
				if (other != null) {
					name = other.getName();
					nameKnown = true;
				}
			}
			if (!nameKnown && (getField("EditorName").length() > 1)) {
				name = getField("EditorName");
				nameKnown = true;
			}
			if (!nameKnown && (getField("Editorname").length() > 1)) {
				name = getField("Editorname");
				nameKnown = true;
			}
			if (!nameKnown && (getField("BuffTip").length() > 1)) {
				name = getField("BuffTip");
				nameKnown = true;
			}
			if (!nameKnown && (getField("Bufftip").length() > 1)) {
				name = getField("Bufftip");
				nameKnown = true;
			}
			if (nameKnown && name.startsWith("WESTRING")) {
				if (!name.contains(" ")) {
					name = this.dataSource.getLocalizedString(name);
				}
				else {
					final String[] names = name.split(" ");
					name = "";
					for (final String subName : names) {
						if (name.length() > 0) {
							name += " ";
						}
						if (subName.startsWith("WESTRING")) {
							name += this.dataSource.getLocalizedString(subName);
						}
						else {
							name += subName;
						}
					}
				}
				if (name.startsWith("\"") && name.endsWith("\"")) {
					name = name.substring(1, name.length() - 1);
				}
				setField("Name", name);
			}
			if (!nameKnown) {
				name = this.dataSource.getLocalizedString("WESTRING_UNKNOWN") + " '" + getId() + "'";
			}
			if (getField("campaign").startsWith("1") && Character.isUpperCase(getId().charAt(0))) {
				name = getField("Propernames");
				if (name.contains(",")) {
					name = name.split(",")[0];
				}
			}
			String suf = getField("EditorSuffix");
			if ((suf.length() > 0) && !suf.equals("_")) {
				if (suf.startsWith("WESTRING")) {
					suf = this.dataSource.getLocalizedString(suf);
				}
				if (!suf.startsWith(" ")) {
					name += " ";
				}
				name += suf;
			}
			return name;
		}

		@Override
		public Set<String> keySet() {
			final Set<String> keySet = new HashSet<>();
			for (final DataTable table : this.dataSource.tables) {
				final Element element = table.get(this.id);
				if (element != null) {
					keySet.addAll(element.keySet());
				}
			}
			return keySet;
		}
	}

	private StandardObjectData() {
		this.graphics = GraphicsSet.CLASSIC;
		this.mapFiles = null;
	}
}
