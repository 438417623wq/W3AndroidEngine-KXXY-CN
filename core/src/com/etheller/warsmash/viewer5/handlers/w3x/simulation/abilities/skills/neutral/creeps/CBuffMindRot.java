package com.etheller.warsmash.viewer5.handlers.w3x.simulation.abilities.skills.neutral.creeps;

import com.etheller.warsmash.util.War3ID;
import com.etheller.warsmash.util.WarsmashConstants;
import com.etheller.warsmash.viewer5.handlers.w3x.simulation.CSimulation;
import com.etheller.warsmash.viewer5.handlers.w3x.simulation.CUnit;
import com.etheller.warsmash.viewer5.handlers.w3x.simulation.abilities.CAbility;
import com.etheller.warsmash.viewer5.handlers.w3x.simulation.abilities.skills.util.CBuffTimed;
import com.etheller.warsmash.viewer5.handlers.w3x.simulation.abilitybuilder.buff.CPausedTickingBuff;

/**
 * Mind Rot on a unit: its mana drains every step until it has none left. Measured on 1.29: the duration in the data is
 * not used, nothing but an empty mana pool (or the unit's death) ends it, and a paused unit is drained too.
 */
public class CBuffMindRot extends CBuffTimed implements CPausedTickingBuff {
	private final float manaPerSecond;

	public CBuffMindRot(final int handleId, final War3ID alias, final float manaPerSecond) {
		super(handleId, alias, alias, 0);
		this.manaPerSecond = manaPerSecond;
	}

	@Override
	protected void onBuffAdd(final CSimulation game, final CUnit unit) {
	}

	@Override
	protected void onBuffRemove(final CSimulation game, final CUnit unit) {
	}

	@Override
	public void onTick(final CSimulation game, final CUnit unit) {
		final float drained = unit.getMana() - (this.manaPerSecond * WarsmashConstants.SIMULATION_STEP_TIME);
		if (drained <= 0) {
			unit.setMana(0);
			unit.remove(game, this);
			return;
		}
		unit.setMana(drained);
	}

	/** The mind rot on a unit, if any. */
	public static CBuffMindRot of(final CUnit unit) {
		for (final CAbility ability : unit.getAbilities()) {
			if (ability instanceof CBuffMindRot) {
				return (CBuffMindRot) ability;
			}
		}
		return null;
	}

	@Override
	public boolean isTimedLifeBar() {
		return false;
	}

	@Override
	public boolean isPositive() {
		return false;
	}

	@Override
	public boolean isDispellable() {
		return true;
	}

	@Override
	public boolean isMagic() {
		return true;
	}
}
