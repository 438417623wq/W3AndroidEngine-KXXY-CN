package com.etheller.warsmash.viewer5.handlers.w3x.simulation.abilitybuilder.behavior.condition.unit;

import java.util.EnumSet;
import java.util.Map;

import com.badlogic.gdx.math.Rectangle;
import com.etheller.warsmash.viewer5.handlers.w3x.simulation.CSimulation;
import com.etheller.warsmash.viewer5.handlers.w3x.simulation.CUnit;
import com.etheller.warsmash.viewer5.handlers.w3x.simulation.CUnitEnumFunction;
import com.etheller.warsmash.viewer5.handlers.w3x.simulation.CWidget;
import com.etheller.warsmash.viewer5.handlers.w3x.simulation.abilities.autocast.CAutocastAbility;
import com.etheller.warsmash.viewer5.handlers.w3x.simulation.abilitybuilder.ability.AbilityBuilderActiveAbility;
import com.etheller.warsmash.viewer5.handlers.w3x.simulation.abilitybuilder.behavior.callback.floatcallbacks.ABFloatCallback;
import com.etheller.warsmash.viewer5.handlers.w3x.simulation.abilitybuilder.core.ABCondition;
import com.etheller.warsmash.viewer5.handlers.w3x.simulation.abilitybuilder.core.ABLocalStoreKeys;
import com.etheller.warsmash.viewer5.handlers.w3x.simulation.combat.CTargetType;
import com.etheller.warsmash.viewer5.handlers.w3x.simulation.players.CAllianceType;
import com.etheller.warsmash.viewer5.handlers.w3x.simulation.util.BooleanAbilityTargetCheckReceiver;

/**
 * True when no other injured unit of the caster's side within range is a target the ability could take and free of
 * another caster's order: the caster is then the only one left to treat.
 */
public class ABConditionIsNoOtherInjuredAllyFree extends ABCondition {
	// A unit is found by its collision box, so the search rectangle reaches past the range by the largest unit radius.
	private static final float MAX_UNIT_RADIUS = 128f;

	private ABFloatCallback range;
	private ABFloatCallback missingAtLeast;

	@Override
	public Boolean callback(CSimulation game, CUnit caster, Map<String, Object> localStore, final int castId) {
		final Object ability = localStore.get(ABLocalStoreKeys.ABILITY);
		if (!(ability instanceof CAutocastAbility) || !(ability instanceof AbilityBuilderActiveAbility)) {
			return true;
		}
		final int orderId = ((CAutocastAbility) ability).getBaseOrderId();
		final EnumSet<CTargetType> targetsAllowed = ((AbilityBuilderActiveAbility) ability).getTargetsAllowed();
		final float reach = floatValue(range.callback(game, caster, localStore, castId));
		final float needed = floatValue(missingAtLeast.callback(game, caster, localStore, castId));
		final float half = reach + MAX_UNIT_RADIUS;
		final Rectangle rect = new Rectangle(caster.getX() - half, caster.getY() - half, half * 2, half * 2);
		final boolean[] found = new boolean[1];
		game.getWorldCollision().enumUnitsInRect(rect, new CUnitEnumFunction() {
			@Override
			public boolean call(final CUnit other) {
				if ((other != caster) && !other.isDead() && !other.isHidden()
						&& ((other.getMaximumLife() - other.getLife()) >= needed)
						&& ((other.getPlayerIndex() == caster.getPlayerIndex()) || game.getPlayer(caster.getPlayerIndex())
								.hasAlliance(other.getPlayerIndex(), CAllianceType.PASSIVE))
						&& caster.canReach(other, reach)
						&& other.canBeTargetedBy(game, caster, false, targetsAllowed,
								new BooleanAbilityTargetCheckReceiver<CWidget>())
						&& !ABConditionIsUnitTargetedByOtherCaster.isTargetedByOtherCaster(game, caster, other, orderId)) {
					found[0] = true;
					return true;
				}
				return false;
			}
		});
		return !found[0];
	}

}