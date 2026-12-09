package com.etheller.warsmash.viewer5.handlers.w3x.simulation.abilities.types.definitions.impl;

import java.util.ArrayList;
import java.util.List;

import com.etheller.warsmash.units.GameObject;
import com.etheller.warsmash.util.War3ID;
import com.etheller.warsmash.viewer5.handlers.w3x.simulation.abilities.types.CAbilityType;
import com.etheller.warsmash.viewer5.handlers.w3x.simulation.abilities.types.definitions.CAbilityTypeDefinition;
import com.etheller.warsmash.viewer5.handlers.w3x.simulation.abilities.types.impl.CAbilityTypeEngineeringUpgrade;
import com.etheller.warsmash.viewer5.handlers.w3x.simulation.abilities.types.impl.CAbilityTypeEngineeringUpgradeLevelData;

/**
 * Engineering Upgrade: Data A is the move speed bonus (a fraction of the base speed), Data B the attack damage bonus,
 * Data C to F the upgraded abilities as "replaced,replacing" at each level.
 */
public class CAbilityTypeDefinitionEngineeringUpgrade
		extends AbstractCAbilityTypeDefinition<CAbilityTypeEngineeringUpgradeLevelData>
		implements CAbilityTypeDefinition {
	@Override
	protected CAbilityTypeEngineeringUpgradeLevelData createLevelData(final GameObject abilityEditorData,
			final int level) {
		final float moveSpeed = abilityEditorData.getFieldAsFloat(DATA_A + level, 0);
		final int damage = abilityEditorData.getFieldAsInteger(DATA_B + level, 0);
		final List<War3ID[]> upgrades = new ArrayList<>();
		for (final String field : new String[] { DATA_C, DATA_D, DATA_E, DATA_F }) {
			final String pair = abilityEditorData.getField(field + level);
			War3ID[] ids = null;
			if (pair != null) {
				final String[] parts = pair.trim().split(",");
				if ((parts.length == 2) && (parts[0].trim().length() == 4) && (parts[1].trim().length() == 4)) {
					ids = new War3ID[] { War3ID.fromString(parts[0].trim()), War3ID.fromString(parts[1].trim()) };
				}
			}
			upgrades.add(ids);
		}
		final String buff = abilityEditorData.getField(BUFF + level);
		final War3ID buffId = ((buff != null) && (buff.trim().length() == 4)) ? War3ID.fromString(buff.trim()) : null;
		return new CAbilityTypeEngineeringUpgradeLevelData(getTargetsAllowed(abilityEditorData, level), moveSpeed,
				damage, buffId, upgrades);
	}

	@Override
	protected CAbilityType<?> innerCreateAbilityType(final War3ID alias, final GameObject abilityEditorData,
			final List<CAbilityTypeEngineeringUpgradeLevelData> levelData) {
		return new CAbilityTypeEngineeringUpgrade(alias, abilityEditorData.getFieldAsWar3ID(CODE, -1), levelData);
	}
}
