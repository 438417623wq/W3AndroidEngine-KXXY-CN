package com.etheller.warsmash.viewer5.handlers.w3x.simulation.abilitybuilder.behavior.action.unit;

import java.util.Map;

import com.etheller.warsmash.parsers.jass.JassTextGenerator;
import com.etheller.warsmash.viewer5.handlers.w3x.simulation.CSimulation;
import com.etheller.warsmash.viewer5.handlers.w3x.simulation.CUnit;
import com.etheller.warsmash.viewer5.handlers.w3x.simulation.abilitybuilder.behavior.callback.unitcallbacks.ABUnitCallback;
import com.etheller.warsmash.viewer5.handlers.w3x.simulation.abilitybuilder.core.ABSingleAction;

/** Raises the damaged event with no damage that a spell of another player raises on the unit it affects. */
public class ABActionRaiseSpellHitEvents implements ABSingleAction {

	private ABUnitCallback source;
	private ABUnitCallback target;
	private int count = 1;

	@Override
	public void runAction(final CSimulation game, final CUnit caster, final Map<String, Object> localStore,
			final int castId) {
		final CUnit sourceUnit = this.source.callback(game, caster, localStore, castId);
		final CUnit targetUnit = this.target.callback(game, caster, localStore, castId);
		if (targetUnit != null) {
			targetUnit.raiseSpellEffectHitEvents(game, sourceUnit, this.count);
		}
	}

	@Override
	public String generateJassEquivalent(final JassTextGenerator jassTextGenerator) {
		throw new UnsupportedOperationException();
	}
}
