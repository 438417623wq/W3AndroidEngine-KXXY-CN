package com.etheller.warsmash.viewer5.handlers.w3x.simulation.behaviors;

import com.etheller.warsmash.viewer5.handlers.w3x.simulation.CSimulation;
import com.etheller.warsmash.viewer5.handlers.w3x.simulation.abilities.targeting.AbilityTarget;

public interface CRangedBehavior extends CBehavior {
	boolean isWithinRange(final CSimulation simulation);

	/** True when the walk to the target is pointless because the target is gone for good; the walk then ends. */
	default boolean isTargetTaken(final CSimulation simulation) {
		return false;
	}

	void endMove(CSimulation game, boolean interrupted);
	
	AbilityTarget getTarget();
}
