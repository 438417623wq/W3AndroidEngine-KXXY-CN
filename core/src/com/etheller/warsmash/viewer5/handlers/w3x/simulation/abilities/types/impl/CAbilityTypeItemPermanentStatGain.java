package com.etheller.warsmash.viewer5.handlers.w3x.simulation.abilities.types.impl;

import java.util.List;

import com.etheller.warsmash.units.GameObject;
import com.etheller.warsmash.util.War3ID;
import com.etheller.warsmash.viewer5.handlers.w3x.simulation.CSimulation;
import com.etheller.warsmash.viewer5.handlers.w3x.simulation.CUnit;
import com.etheller.warsmash.viewer5.handlers.w3x.simulation.abilities.CAbility;
import com.etheller.warsmash.viewer5.handlers.w3x.simulation.abilities.generic.CLevelingAbility;
import com.etheller.warsmash.viewer5.handlers.w3x.simulation.abilities.item.CAbilityItemPermanentStatGain;
import com.etheller.warsmash.viewer5.handlers.w3x.simulation.abilities.types.CAbilityType;

public class CAbilityTypeItemPermanentStatGain extends CAbilityType<CAbilityTypeItemStatBonusLevelData> {
	private final GameObject abilityEditorData;

	public CAbilityTypeItemPermanentStatGain(final War3ID alias, final War3ID code,
			final List<CAbilityTypeItemStatBonusLevelData> levelData, final GameObject abilityEditorData) {
		super(alias, code, levelData);
		this.abilityEditorData = abilityEditorData;
	}

	@Override
	public CAbilityTypeItemStatBonusLevelData getItemStatBonus() {
		return getLevelCount() > 0 ? getLevelData(0) : null;
	}

	@Override
	public CAbility createAbility(final int handleId) {
		final CAbilityItemPermanentStatGain ability = new CAbilityItemPermanentStatGain(handleId, getAlias());
		ability.populate(this.abilityEditorData, 1);
		return ability;
	}

	@Override
	public void setLevel(final CSimulation game, final CUnit unit, final CLevelingAbility existingAbility, final int level) {
		existingAbility.setLevel(game, unit, level);
		((CAbilityItemPermanentStatGain) existingAbility).populate(this.abilityEditorData, level);
	}
}
