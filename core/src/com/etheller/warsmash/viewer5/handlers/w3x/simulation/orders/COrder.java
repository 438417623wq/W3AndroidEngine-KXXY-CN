package com.etheller.warsmash.viewer5.handlers.w3x.simulation.orders;

import com.etheller.warsmash.viewer5.handlers.w3x.simulation.CSimulation;
import com.etheller.warsmash.viewer5.handlers.w3x.simulation.CUnit;
import com.etheller.warsmash.viewer5.handlers.w3x.simulation.abilities.targeting.AbilityTarget;
import com.etheller.warsmash.viewer5.handlers.w3x.simulation.behaviors.CBehavior;

public interface COrder {
	int getAbilityHandleId();

	int getPlayerIndex();

	int getOrderId();

	CBehavior begin(final CSimulation game, CUnit caster);

	AbilityTarget getTarget(CSimulation game);

	boolean isQueued();

	/** Optional execution-time constraint carried by an order, independent of the local UI mode. */
	default boolean isValid(final CSimulation game, final CUnit caster) { return true; }

	void fireEvents(CSimulation game, CUnit unit);
}
