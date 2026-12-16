package com.etheller.warsmash.viewer5.handlers.w3x.simulation.combat.projectile;

import com.etheller.warsmash.viewer5.handlers.w3x.simulation.CSimulation;
import com.etheller.warsmash.viewer5.handlers.w3x.simulation.CUnit;
import com.etheller.warsmash.viewer5.handlers.w3x.simulation.abilities.targeting.AbilityTarget;

/**
 * A spell missile that is only seen: the spell has already done its work on the target when it is launched (Fan of
 * Knives sends one at every unit it hurt), so its landing changes nothing.
 */
public class CSpellArtProjectile extends CProjectile {
	public CSpellArtProjectile(final float x, final float y, final float speed, final AbilityTarget target,
			final boolean homingEnabled, final CUnit source) {
		super(x, y, speed, target, homingEnabled, source);
	}

	@Override
	protected void onHitTarget(final CSimulation game) {
	}
}
