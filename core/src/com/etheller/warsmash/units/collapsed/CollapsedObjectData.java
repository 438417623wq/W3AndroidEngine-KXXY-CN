package com.etheller.warsmash.units.collapsed;

import java.util.List;
import java.util.Locale;
import java.util.Map;

import com.etheller.warsmash.units.GameObject;
import com.etheller.warsmash.units.ObjectData;
import com.etheller.warsmash.units.StandardObjectData.WarcraftData;
import com.etheller.warsmash.units.custom.Change;
import com.etheller.warsmash.units.custom.ObjectDataChangeEntry;
import com.etheller.warsmash.units.custom.War3ObjectDataChangeset;
import com.etheller.warsmash.units.manager.MutableObjectData.WorldEditorDataType;
import com.etheller.warsmash.util.DataErrors;
import com.etheller.warsmash.util.War3ID;
import com.etheller.warsmash.util.WorldEditStrings;

public class CollapsedObjectData {

	public static void apply(final WorldEditStrings worldEditStrings, final WorldEditorDataType worldEditorDataType,
			final ObjectData sourceSLKData, final ObjectData sourceSLKMetaData,
			final War3ObjectDataChangeset editorData) {
		apply(worldEditStrings, worldEditorDataType, sourceSLKData, sourceSLKMetaData, editorData, false);
	}

	/**
	 * @param mapAbilityData the map has its own Units\AbilityData.slk: it replaces the game's, and an empty cell of a
	 *                       row stays empty instead of taking the value of the row's base ability (DotA's Invoker
	 *                       orbs are Fan of Knives rows with no cost, cooldown or damage).
	 */
	public static void apply(final WorldEditStrings worldEditStrings, final WorldEditorDataType worldEditorDataType,
			final ObjectData sourceSLKData, final ObjectData sourceSLKMetaData,
			final War3ObjectDataChangeset editorData, final boolean mapAbilityData) {
		if (worldEditorDataType == WorldEditorDataType.ABILITIES) {
			final ObjectData inheritingData = mapAbilityData && (sourceSLKData instanceof WarcraftData)
					? ((WarcraftData) sourceSLKData).getTable("Profile")
					: sourceSLKData;
			for (final String originalKey : sourceSLKData.keySet()) {
				final GameObject originalObject = sourceSLKData.get(originalKey);
				final String code = originalObject.getFieldAsString("code", 0);
				if (code != null) {
					final GameObject codeObject = sourceSLKData.get(code);
					if (codeObject != null) {
						inheritingData.inheritFrom(originalKey, code);
					}
				}
			}
		}
		final boolean abilities = worldEditorDataType == WorldEditorDataType.ABILITIES;
		for (final Map.Entry<War3ID, ObjectDataChangeEntry> entry : editorData.getCustom()) {
			final War3ID unitId = entry.getKey();
			final ObjectDataChangeEntry unitChanges = entry.getValue();
			final War3ID oldId = unitChanges.getOldId();
			final War3ID newId = unitChanges.getNewId();
			final String unitIdString = newId.toString();
			sourceSLKData.cloneUnit(oldId.asStringValue(), newId.asStringValue());
			final GameObject gameObject = sourceSLKData.get(unitIdString);
			if (gameObject != null) {
				for (final Map.Entry<War3ID, List<Change>> changeEntry : unitChanges.getChanges()) {
					final War3ID metaKey = changeEntry.getKey();
					final List<Change> changes = changeEntry.getValue();
					final GameObject metaDataField = sourceSLKMetaData.get(metaKey.asStringValue());
					if (metaDataField == null) {
						DataErrors.report(DataErrors.BAD_ENTRY, "meta data field " + metaKey,
								"UNKNOWN META DATA FIELD: " + metaKey + " on " + unitId);
						continue;
					}
					applyChange(gameObject, changes, metaDataField);
				}
				if (abilities) {
					carryLastLevel(gameObject, sourceSLKMetaData);
				}
			}
		}
		for (final Map.Entry<War3ID, ObjectDataChangeEntry> entry : editorData.getOriginal()) {
			final War3ID unitId = entry.getKey();
			final ObjectDataChangeEntry unitChanges = entry.getValue();
			final War3ID oldId = unitChanges.getOldId();
			final War3ID newId = unitChanges.getNewId();
			final String unitIdString = oldId.toString();
			final GameObject gameObject = sourceSLKData.get(unitIdString);
			if (gameObject != null) {
				for (final Map.Entry<War3ID, List<Change>> changeEntry : unitChanges.getChanges()) {
					final War3ID metaKey = changeEntry.getKey();
					final List<Change> changes = changeEntry.getValue();
					final GameObject metaDataField = sourceSLKMetaData.get(metaKey.asStringValue());
					if (metaDataField == null) {
						DataErrors.report(DataErrors.BAD_ENTRY, "meta data field " + metaKey,
								"UNKNOWN META DATA FIELD: " + metaKey + " on " + unitId);
						continue;
					}
					applyChange(gameObject, changes, metaDataField);
				}
				if (abilities) {
					carryLastLevel(gameObject, sourceSLKMetaData);
				}
			}
		}
		resolveStringReferencesInNames(worldEditStrings, sourceSLKData);
	}

	private static void applyChange(final GameObject gameObject, final List<Change> changes,
			final GameObject metaDataField) {
		for (final Change change : changes) {
			int level = change.getLevel();
			final String slk = metaDataField.getField("slk");
			int index = metaDataField.getFieldValue("index");
			String metaDataName = metaDataField.getField("field");
			final int repeatCount = metaDataField.getFieldValue("repeat");
			final String appendIndexMode = metaDataField.getField("appendIndex");
			final int data = metaDataField.getFieldValue("data");
			if (data > 0) {
				// Measured on 1.29: a change of a Data A-F field only applies when its data pointer names that field.
				if (change.getDataptr() != data) {
					continue;
				}
				metaDataName += (char) ('A' + (data - 1));
			}
			if (repeatCount > 0) {
				switch (appendIndexMode) {
				case "0": {
					index = level - 1;
					break;
				}
				case "1": {
					final int upgradeExtensionLevel = level - 1;
					if (upgradeExtensionLevel > 0) {
						metaDataName += Integer.toString(upgradeExtensionLevel);
					}
					break;
				}
				default:
				case "": {
					if ((index == -1) || (repeatCount >= 10)) {
						if (level == 0) {
							level = 1;
						}
						if (repeatCount >= 10) {
							metaDataName += String.format(Locale.ROOT, "%2d", level).replace(' ', '0');
						}
						else {
							metaDataName += Integer.toString(level);
						}
					}
					else {
						index = level - 1;
					}
					break;
				}
				}
			}
			final String slkKey = metaDataName;
			switch (change.getVartype()) {
			case War3ObjectDataChangeset.VAR_TYPE_BOOLEAN: {
				gameObject.setField(slk, slkKey, Integer.toString(change.getLongval()), index);
				break;
			}
			case War3ObjectDataChangeset.VAR_TYPE_INT: {
				gameObject.setField(slk, slkKey, Integer.toString(change.getLongval()), index);
				break;
			}
			case War3ObjectDataChangeset.VAR_TYPE_REAL: {
				gameObject.setField(slk, slkKey, Float.toString(change.getRealval()), index);
				break;
			}
			case War3ObjectDataChangeset.VAR_TYPE_STRING: {
				final String fieldValue = change.getStrval();
				if (index == -1) {
					gameObject.clearFieldList(slk, slkKey);
					final int indexOfComma = fieldValue.indexOf(",");
					if (indexOfComma != -1) {
						final String[] splitLine = fieldValue.split(",");
						for (int splitChunkId = 0; splitChunkId < splitLine.length; splitChunkId++) {
							gameObject.setField(slk, slkKey, splitLine[splitChunkId], splitChunkId);
						}
					}
					else {
						gameObject.setField(slk, slkKey, fieldValue, index);
					}
				}
				else {
					gameObject.setField(slk, slkKey, fieldValue, index);
				}
				break;
			}
			case War3ObjectDataChangeset.VAR_TYPE_UNREAL: {
				gameObject.setField(slk, slkKey, Float.toString(change.getRealval()), index);
				break;
			}
			default:
				throw new IllegalStateException("Unsupported type: " + change.getVartype());
			}
		}
	}

	/**
	 * A map ability with more levels than its data lists only holds the fields the author changed; the levels after the
	 * last one that has a value for a field take that value (the area and targets of a level 16 stomp whose levels
	 * 4 and 5 are the last the map wrote), instead of reading 0 and no targets.
	 */
	private static void carryLastLevel(final GameObject gameObject, final ObjectData sourceSLKMetaData) {
		final int levels = gameObject.getFieldValue("levels");
		if (levels < 2) {
			return;
		}
		for (final String metaKey : sourceSLKMetaData.keySet()) {
			final GameObject metaDataField = sourceSLKMetaData.get(metaKey);
			final int repeatCount = metaDataField.getFieldValue("repeat");
			if ((repeatCount <= 0) || !metaDataField.getField("appendIndex").isEmpty()
					|| ((metaDataField.getFieldValue("index") != -1) && (repeatCount < 10))) {
				continue;
			}
			final int data = metaDataField.getFieldValue("data");
			String name = metaDataField.getField("field");
			if (data > 0) {
				name += (char) ('A' + (data - 1));
			}
			int last = 0;
			String lastValue = null;
			for (int level = 1; level <= levels; level++) {
				final String value = gameObject.getField(levelKey(name, level, repeatCount));
				if ((value != null) && !value.isEmpty()) {
					last = level;
					lastValue = value;
				}
			}
			if ((last == 0) || (last == levels)) {
				continue;
			}
			final String slk = metaDataField.getField("slk");
			for (int level = last + 1; level <= levels; level++) {
				gameObject.setField(slk, levelKey(name, level, repeatCount), lastValue);
			}
		}
	}

	private static String levelKey(final String name, final int level, final int repeatCount) {
		return repeatCount >= 10 ? name + String.format(Locale.ROOT, "%2d", level).replace(' ', '0')
				: name + level;
	}

	private static void resolveStringReferencesInNames(final WorldEditStrings worldEditStrings,
			final ObjectData sourceSLKData) {
		for (final String key : sourceSLKData.keySet()) {
			final GameObject gameObject = sourceSLKData.get(key);
			String name = gameObject.getField("Name");
			final String suffix = gameObject.getField("EditorSuffix");
			if (name.startsWith("WESTRING")) {
				if (!name.contains(" ")) {
					name = worldEditStrings.getString(name);
				}
				else {
					final String[] names = name.split(" ");
					name = "";
					for (final String subName : names) {
						if (name.length() > 0) {
							name += " ";
						}
						if (subName.startsWith("WESTRING")) {
							name += worldEditStrings.getString(subName);
						}
						else {
							name += subName;
						}
					}
				}
				if (name.startsWith("\"") && name.endsWith("\"")) {
					name = name.substring(1, name.length() - 1);
				}
				gameObject.setField("Name", name);
			}
			if (suffix.startsWith("WESTRING")) {
				gameObject.setField("EditorSuffix", worldEditStrings.getString(suffix));
			}
		}
	}
}
