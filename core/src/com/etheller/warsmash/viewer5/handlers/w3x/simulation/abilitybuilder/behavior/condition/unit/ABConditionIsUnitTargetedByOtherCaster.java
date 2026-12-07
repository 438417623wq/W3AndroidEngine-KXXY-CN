package com.etheller.warsmash.viewer5.handlers.w3x.simulation.abilitybuilder.behavior.condition.unit;

import java.util.Map;

import com.badlogic.gdx.math.Rectangle;
import com.etheller.warsmash.viewer5.handlers.w3x.simulation.CSimulation;
import com.etheller.warsmash.viewer5.handlers.w3x.simulation.CUnit;
import com.etheller.warsmash.viewer5.handlers.w3x.simulation.CUnitEnumFunction;
import com.etheller.warsmash.viewer5.handlers.w3x.simulation.abilities.autocast.CAutocastAbility;
import com.etheller.warsmash.viewer5.handlers.w3x.simulation.abilitybuilder.behavior.callback.unitcallbacks.ABUnitCallback;
import com.etheller.warsmash.viewer5.handlers.w3x.simulation.abilitybuilder.core.ABCondition;
import com.etheller.warsmash.viewer5.handlers.w3x.simulation.abilitybuilder.core.ABLocalStoreKeys;
import com.etheller.warsmash.viewer5.handlers.w3x.simulation.behaviors.BehaviorTargetUnitVisitor;
import com.etheller.warsmash.viewer5.handlers.w3x.simulation.behaviors.CBehavior;
import com.etheller.warsmash.viewer5.handlers.w3x.simulation.behaviors.CBehaviorMove;

/**
 * True when another unit of the caster's owner is already carrying out the same order on the unit, so that a second
 * autocaster looks elsewhere.
 */
public class ABConditionIsUnitTargetedByOtherCaster extends ABCondition {
	private static final float SEARCH_RANGE = 1200f;

	private ABUnitCallback unit;

	@Override
	public Boolean callback(CSimulation game, CUnit caster, Map<String, Object> localStore, final int castId) {
		final CUnit theUnit = unit.callback(game, caster, localStore, castId);
		final Object ability = localStore.get(ABLocalStoreKeys.ABILITY);
		if ((theUnit == null) || !(ability instanceof CAutocastAbility)) {
			return false;
		}
		return isTargetedByOtherCaster(game, caster, theUnit, ((CAutocastAbility) ability).getBaseOrderId());
	}

	static boolean isTargetedByOtherCaster(final CSimulation game, final CUnit caster, final CUnit target,
			final int orderId) {
		final Rectangle rect = new Rectangle(target.getX() - SEARCH_RANGE, target.getY() - SEARCH_RANGE,
				SEARCH_RANGE * 2, SEARCH_RANGE * 2);
		final boolean[] found = new boolean[1];
		game.getWorldCollision().enumUnitsInRect(rect, new CUnitEnumFunction() {
			@Override
			public boolean call(final CUnit other) {
				if ((other == caster) || (other.getPlayerIndex() != caster.getPlayerIndex())) {
					return false;
				}
				CBehavior behavior = other.getCurrentBehavior();
				if (behavior instanceof CBehaviorMove) {
					behavior = ((CBehaviorMove) behavior).getRangedBehavior();
				}
				if ((behavior != null) && (behavior.getHighlightOrderId() == orderId)
						&& (behavior.visit(BehaviorTargetUnitVisitor.INSTANCE) == target)) {
					found[0] = true;
					return true;
				}
				return false;
			}
		});
		return found[0];
	}

}