package com.etheller.warsmash.viewer5.handlers.w3x.simulation.abilitybuilder.behavior.action.unit;

import java.util.Map;

import com.etheller.warsmash.viewer5.handlers.w3x.simulation.CSimulation;
import com.etheller.warsmash.viewer5.handlers.w3x.simulation.CUnit;
import com.etheller.warsmash.viewer5.handlers.w3x.simulation.CUnitType;
import com.etheller.warsmash.viewer5.handlers.w3x.simulation.abilitybuilder.behavior.callback.idcallbacks.ABIDCallback;
import com.etheller.warsmash.viewer5.handlers.w3x.simulation.abilitybuilder.behavior.callback.integercallbacks.ABIntegerCallback;
import com.etheller.warsmash.viewer5.handlers.w3x.simulation.abilitybuilder.behavior.callback.unitcallbacks.ABUnitCallback;
import com.etheller.warsmash.viewer5.handlers.w3x.simulation.abilitybuilder.core.ABAction;

public class ABActionSetSpeed implements ABAction {

	private ABUnitCallback unit;
	private ABIntegerCallback value;
	/** A form that keeps the unit's own type but moves like another (Polymorph): the other type's minimum speed holds. */
	private ABIDCallback minSpeedOfType;

	@Override
	public void runAction(CSimulation game, CUnit caster, Map<String, Object> localStore, final int castId) {
		final CUnit targetUnit = this.unit.callback(game, caster, localStore, castId);
		if (this.minSpeedOfType != null) {
			final CUnitType formType = game.getUnitData()
					.getUnitType(this.minSpeedOfType.callback(game, caster, localStore, castId));
			int minSpeed = formType.getMinSpeed();
			if (minSpeed == 0) {
				minSpeed = (int) (formType.isBuilding() ? game.getGameplayConstants().getMinBldgSpeed()
						: game.getGameplayConstants().getMinUnitSpeed());
			}
			targetUnit.setMinSpeed(minSpeed);
		}
		targetUnit.setSpeed(value.callback(game, caster, localStore, castId));
	}

}
