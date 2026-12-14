package com.etheller.warsmash.viewer5.handlers.w3x.simulation.behaviors;

import com.etheller.warsmash.viewer5.handlers.w3x.simulation.abilities.CAbility;
import com.etheller.warsmash.viewer5.handlers.w3x.simulation.CSimulation;

public interface CBehavior {
	/**
	 * Executes one step of game simulation of the current order, and then returns
	 * the next behavior for the unit after the result of the update cycle.
	 *
	 * @return
	 */
	CBehavior update(CSimulation game);

	void begin(CSimulation game);

	void end(CSimulation game, boolean interrupted);

	int getHighlightOrderId();
	
	boolean interruptable();
	
	CBehaviorCategory getBehaviorCategory();

	/** Whether the unit is in the channel of a spell whose effect is done (it is held in the cast until the channel ends). */
	default boolean isChanneling() {
		return false;
	}

	/** Whether the unit took this order up by itself (autocast) rather than by an order it was given. */
	default boolean isAutoOrder() {
		return false;
	}

	/** The ability whose cast this behavior runs, or null when it is not a spell cast. */
	default CAbility getCastAbility() {
		return null;
	}

	/**
	 * Whether the spell's effect is done and only the backswing of its cast is left, which any new order cuts short
	 * without taking anything from the spell.
	 */
	default boolean isInBackswing() {
		return false;
	}

	public <T> T visit(CBehaviorVisitor<T> visitor);
}
