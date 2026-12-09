package com.etheller.warsmash.viewer5.handlers.w3x.simulation.abilities.types.impl;

import java.util.ArrayList;
import java.util.List;

import com.etheller.warsmash.util.War3ID;
import com.etheller.warsmash.viewer5.handlers.w3x.simulation.CSimulation;
import com.etheller.warsmash.viewer5.handlers.w3x.simulation.CUnit;
import com.etheller.warsmash.viewer5.handlers.w3x.simulation.abilities.CAbility;
import com.etheller.warsmash.viewer5.handlers.w3x.simulation.abilities.generic.CLevelingAbility;
import com.etheller.warsmash.viewer5.handlers.w3x.simulation.abilities.skills.neutral.tinker.CAbilityEngineeringUpgrade;
import com.etheller.warsmash.viewer5.handlers.w3x.simulation.abilities.types.CAbilityType;

public class CAbilityTypeEngineeringUpgrade extends CAbilityType<CAbilityTypeEngineeringUpgradeLevelData> {
	private static final int LINES = 4;

	private final List<List<War3ID>> ladders = new ArrayList<>();

	public CAbilityTypeEngineeringUpgrade(final War3ID alias, final War3ID code,
			final List<CAbilityTypeEngineeringUpgradeLevelData> levelData) {
		super(alias, code, levelData);
		// Each line is a ladder: the ability as it is without the upgrade, then the one that stands for it at each
		// level of the upgrade. A level that names no replacement keeps the previous rung.
		for (int line = 0; line < LINES; line++) {
			final List<War3ID> ladder = new ArrayList<>();
			War3ID base = null;
			for (final CAbilityTypeEngineeringUpgradeLevelData level : levelData) {
				final War3ID[] pair = line < level.getUpgrades().size() ? level.getUpgrades().get(line) : null;
				if ((pair != null) && (base == null)) {
					base = pair[0];
					ladder.add(base);
				}
			}
			if (base != null) {
				War3ID rung = base;
				for (final CAbilityTypeEngineeringUpgradeLevelData level : levelData) {
					final War3ID[] pair = line < level.getUpgrades().size() ? level.getUpgrades().get(line) : null;
					if (pair != null) {
						rung = pair[1];
					}
					ladder.add(rung);
				}
				this.ladders.add(ladder);
			}
		}
	}

	/** The ability each line holds at an upgrade level (0 = not upgraded), per ladder. */
	public List<List<War3ID>> getLadders() {
		return this.ladders;
	}

	public CAbilityTypeEngineeringUpgradeLevelData getLevel(final int level) {
		return getLevelData(Math.min(level, getLevelCount()) - 1);
	}

	@Override
	public CAbility createAbility(final int handleId) {
		return new CAbilityEngineeringUpgrade(handleId, getCode(), getAlias(), this);
	}

	@Override
	public void setLevel(final CSimulation game, final CUnit unit, final CLevelingAbility existingAbility,
			final int level) {
		existingAbility.setLevel(game, unit, level);
	}
}
