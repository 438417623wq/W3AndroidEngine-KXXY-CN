package com.etheller.warsmash.viewer5.handlers.w3x.simulation.abilities.skills.neutral.creeps;

import com.etheller.warsmash.units.GameObject;
import com.etheller.warsmash.util.War3ID;
import com.etheller.warsmash.viewer5.handlers.w3x.simulation.CSimulation;
import com.etheller.warsmash.viewer5.handlers.w3x.simulation.CUnit;
import com.etheller.warsmash.viewer5.handlers.w3x.simulation.abilities.skills.CAbilityPointTargetSpellBase;
import com.etheller.warsmash.viewer5.handlers.w3x.simulation.abilities.skills.human.unit.CAbilityAreaDetection;
import com.etheller.warsmash.viewer5.handlers.w3x.simulation.abilities.targeting.AbilityTarget;
import com.etheller.warsmash.viewer5.handlers.w3x.simulation.abilities.types.definitions.impl.AbilityFields;
import com.etheller.warsmash.viewer5.handlers.w3x.simulation.orders.OrderIds;
import com.etheller.warsmash.viewer5.handlers.w3x.simulation.players.CPlayer;
import com.etheller.warsmash.viewer5.handlers.w3x.simulation.players.vision.CTimedCircleFogModifier;
import com.etheller.warsmash.viewer5.handlers.w3x.simulation.trigger.JassGameEventsWar3;
import com.etheller.warsmash.viewer5.handlers.w3x.simulation.trigger.enumtypes.CEffectType;
import com.etheller.warsmash.viewer5.handlers.w3x.simulation.trigger.enumtypes.CFogState;
import com.etheller.warsmash.viewer5.handlers.w3x.simulation.util.AbilityActivationReceiver;
import com.etheller.warsmash.viewer5.handlers.w3x.simulation.util.CommandStringErrorKeys;

/**
 * Neutral Detection (Reveal): reveals an area around the target point or unit anywhere on the map for the duration
 * and detects the invisible units in it, for gold and lumber. Measured on 1.29: it acts the moment the order is
 * issued, wherever the caster is, and only the effect event fires; an order without a target does nothing and costs
 * nothing, and an order the owner cannot pay for is refused.
 */
public class CAbilityNeutralDetection extends CAbilityPointTargetSpellBase {
	private int goldCost;
	private int lumberCost;
	private float areaOfEffect;
	private byte detectLevels;

	public CAbilityNeutralDetection(final int handleId, final War3ID alias) {
		super(handleId, alias);
	}

	@Override
	public int getBaseOrderId() {
		return OrderIds.neutraldetectaoe;
	}

	@Override
	public void populateData(final GameObject worldEditorAbility, final int level) {
		this.goldCost = worldEditorAbility.getFieldAsInteger(AbilityFields.DATA_A + level, 0);
		this.lumberCost = worldEditorAbility.getFieldAsInteger(AbilityFields.DATA_B + level, 0);
		this.detectLevels = CAbilityAreaDetection
				.detectLevels(worldEditorAbility.getFieldAsInteger(AbilityFields.DATA_C + level, 0));
		this.areaOfEffect = worldEditorAbility.getFieldAsFloat(AbilityFields.AREA_OF_EFFECT + level, 0);
	}

	@Override
	protected void innerCheckCanUseSpell(final CSimulation game, final CUnit unit, final int orderId,
			final AbilityActivationReceiver receiver) {
		final CPlayer player = game.getPlayer(unit.getPlayerIndex());
		if (player.getGold() < this.goldCost) {
			receiver.activationCheckFailed(CommandStringErrorKeys.NOT_ENOUGH_GOLD);
		}
		else if (player.getLumber() < this.lumberCost) {
			receiver.activationCheckFailed(CommandStringErrorKeys.NOT_ENOUGH_LUMBER);
		}
		else {
			receiver.useOk();
		}
	}

	@Override
	public boolean checkBeforeQueue(final CSimulation game, final CUnit caster, final int playerIndex,
			final int orderId, final boolean autoOrder, final AbilityTarget target) {
		if ((orderId != getBaseOrderId()) || (target == null)) {
			return true;
		}
		game.getPlayer(caster.getPlayerIndex()).charge(this.goldCost, this.lumberCost);
		caster.fireSpellEvents(game, JassGameEventsWar3.EVENT_UNIT_SPELL_EFFECT, this, target);
		final float x = target.getX();
		final float y = target.getY();
		game.getPlayer(caster.getPlayerIndex()).addFogModifer(game, new CTimedCircleFogModifier(CFogState.VISIBLE,
				this.areaOfEffect, x, y, getDuration(), this.detectLevels), false);
		game.spawnSpellEffectOnPoint(x, y, 0, getAlias(), CEffectType.EFFECT, 0).remove();
		return false;
	}

	@Override
	public boolean doEffect(final CSimulation simulation, final CUnit caster, final AbilityTarget target) {
		return false;
	}

	@Override
	public float getUIAreaOfEffect() {
		return this.areaOfEffect;
	}

	@Override
	public int getUIGoldCost() {
		return this.goldCost;
	}

	@Override
	public int getUILumberCost() {
		return this.lumberCost;
	}
}
