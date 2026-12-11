package com.etheller.warsmash.viewer5.handlers.w3x.simulation.abilities.types.impl;

import java.util.EnumSet;
import java.util.List;

import com.etheller.warsmash.util.War3ID;
import com.etheller.warsmash.viewer5.handlers.w3x.simulation.abilities.types.CAbilityTypeLevelData;
import com.etheller.warsmash.viewer5.handlers.w3x.simulation.combat.CTargetType;

public class CAbilityTypeEngineeringUpgradeLevelData extends CAbilityTypeLevelData {
	private final float moveSpeedBonus;
	private final int damageBonus;
	private final War3ID buffId;
	private final List<War3ID[]> upgrades;

	/**
	 * @param upgrades one entry per upgraded ability line (Data C to F): the ability replaced at this level and the one
	 *                 that replaces it, or null for a line the level does not use
	 */
	public CAbilityTypeEngineeringUpgradeLevelData(final EnumSet<CTargetType> targetsAllowed,
			final float moveSpeedBonus, final int damageBonus, final War3ID buffId, final List<War3ID[]> upgrades) {
		super(targetsAllowed);
		this.moveSpeedBonus = moveSpeedBonus;
		this.damageBonus = damageBonus;
		this.buffId = buffId;
		this.upgrades = upgrades;
	}

	public float getMoveSpeedBonus() {
		return this.moveSpeedBonus;
	}

	public int getDamageBonus() {
		return this.damageBonus;
	}

	public War3ID getBuffId() {
		return this.buffId;
	}

	public List<War3ID[]> getUpgrades() {
		return this.upgrades;
	}
}
