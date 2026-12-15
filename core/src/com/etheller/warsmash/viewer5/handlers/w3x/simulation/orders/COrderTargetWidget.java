package com.etheller.warsmash.viewer5.handlers.w3x.simulation.orders;

import com.etheller.warsmash.viewer5.handlers.w3x.simulation.CSimulation;
import com.etheller.warsmash.viewer5.handlers.w3x.simulation.CUnit;
import com.etheller.warsmash.viewer5.handlers.w3x.simulation.CWidget;
import com.etheller.warsmash.viewer5.handlers.w3x.simulation.abilities.CAbility;
import com.etheller.warsmash.viewer5.handlers.w3x.simulation.abilities.CAbilityAttack;
import com.etheller.warsmash.viewer5.handlers.w3x.simulation.abilities.targeting.AbilityPointTarget;
import com.etheller.warsmash.viewer5.handlers.w3x.simulation.behaviors.CBehaviorRpgIdle;
import com.etheller.warsmash.viewer5.handlers.w3x.simulation.behaviors.CBehavior;
import com.etheller.warsmash.viewer5.handlers.w3x.simulation.util.ExternStringMsgAbilityActivationReceiver;
import com.etheller.warsmash.viewer5.handlers.w3x.simulation.util.ExternStringMsgTargetCheckReceiver;

public class COrderTargetWidget implements COrder {
	private final int playerIndex;
	private final int abilityHandleId;
	private final int orderId;
	private final int targetHandleId;
	private final boolean queued;
	private boolean autoOrder;

	public COrderTargetWidget(final int playerIndex, final int abilityHandleId, final int orderId, final int targetHandleId,
			final boolean queued) {
		this(playerIndex, abilityHandleId, orderId, targetHandleId, queued, false);
	}

	public COrderTargetWidget(final int playerIndex, final int abilityHandleId, final int orderId, final int targetHandleId,
			final boolean queued, final boolean autoOrder) {
		this.playerIndex = playerIndex;
		this.abilityHandleId = abilityHandleId;
		this.orderId = orderId;
		this.targetHandleId = targetHandleId;
		this.queued = queued;
		this.autoOrder = autoOrder;
	}

	@Override
	public int getAbilityHandleId() {
		return this.abilityHandleId;
	}

	@Override
	public int getPlayerIndex() {
		return this.playerIndex;
	}

	@Override
	public int getOrderId() {
		return this.orderId;
	}

	@Override
	public CWidget getTarget(final CSimulation game) {
		return game.getWidget(this.targetHandleId);
	}

	@Override
	public boolean isQueued() {
		return this.queued;
	}

	@Override
	public boolean isValid(final CSimulation game, final CUnit caster) {
		return this.orderId != OrderIds.rpgautoattack || (CBehaviorRpgIdle.mayAcquire(caster)
				&& game.getGameTurnTick() >= caster.getCooldownEndTime()
				&& CAbilityAttack.canRpgHit(game, caster, getTarget(game)));
	}

	@Override
	public CBehavior begin(final CSimulation game, final CUnit caster) {
		if (this.orderId == OrderIds.rpgattack || this.orderId == OrderIds.rpgautoattack) {
			final CAbilityAttack attack = caster.getFirstAbilityOfType(CAbilityAttack.class);
			if (attack != null && attack.getHandleId() == this.abilityHandleId) attack.receiveRpgOrder(this.orderId);
		}
		if (!isValid(game, caster)) return caster.getCurrentBehavior();
		final CAbility ability = game.getAbility(this.abilityHandleId);
		if (ability == null) {
			if (!caster.order(game, this.orderId, this.getTarget(game))) {
				game.getCommandErrorListener().showInterfaceError(caster.getPlayerIndex(), "NOTEXTERN: No such ability");
			}
			return caster.pollNextOrderBehavior(game);
		}
		final ExternStringMsgAbilityActivationReceiver activation = new ExternStringMsgAbilityActivationReceiver();
		ability.checkCanUse(game, caster, this.playerIndex, this.orderId, this.autoOrder, activation);
		if (activation.isUseOk()) {
			final CWidget target = game.getWidget(this.targetHandleId);
			if (target == null) {
				return caster.pollNextOrderBehavior(game);
			}
			final ExternStringMsgTargetCheckReceiver<CWidget> targetReceiver = new ExternStringMsgTargetCheckReceiver<CWidget>();
			ability.checkCanTarget(game, caster, this.playerIndex, this.orderId, this.autoOrder, target, targetReceiver.reset());
			final CWidget checkedTarget = targetReceiver.getTarget();
			if (checkedTarget != null) {
				if ((this.orderId == OrderIds.attack) && (checkedTarget instanceof CUnit)
						&& ((CUnit) checkedTarget).isInvulnerable()) {
					// Measured: a script attack order on an invulnerable unit is reported as an attack order at the
					// unit's spot.
					caster.fireOrderEvents(game, new COrderTargetPoint(this.playerIndex, this.abilityHandleId,
							this.orderId, new AbilityPointTarget(checkedTarget.getX(), checkedTarget.getY()),
							this.queued, this.autoOrder));
				}
				else {
					caster.fireOrderEvents(game, this);
				}
				if (!isValid(game, caster)) return caster.getCurrentBehavior();
				return ability.begin(game, caster, this.playerIndex, this.orderId, this.autoOrder, checkedTarget);
			}
			else {
				game.getCommandErrorListener().showInterfaceError(caster.getPlayerIndex(),
						targetReceiver.getExternStringKey());
				return caster.pollNextOrderBehavior(game);
			}
		}
		else {
			game.getCommandErrorListener().showInterfaceError(caster.getPlayerIndex(),
					activation.getExternStringKey());
			return caster.pollNextOrderBehavior(game);
		}
	}

	@Override
	public int hashCode() {
		final int prime = 31;
		int result = 1;
		result = (prime * result) + this.abilityHandleId;
		result = (prime * result) + this.orderId;
		result = (prime * result) + (this.queued ? 1231 : 1237);
		result = (prime * result) + this.targetHandleId;
		return result;
	}

	@Override
	public boolean equals(final Object obj) {
		if (this == obj) {
			return true;
		}
		if (obj == null) {
			return false;
		}
		if (getClass() != obj.getClass()) {
			return false;
		}
		final COrderTargetWidget other = (COrderTargetWidget) obj;
		if (this.abilityHandleId != other.abilityHandleId) {
			return false;
		}
		if (this.orderId != other.orderId) {
			return false;
		}
		if (this.queued != other.queued) {
			return false;
		}
		if (this.targetHandleId != other.targetHandleId) {
			return false;
		}
		return true;
	}

	@Override
	public void fireEvents(final CSimulation game, final CUnit unit) {
		unit.fireOrderEvents(game, this);
	}
}
