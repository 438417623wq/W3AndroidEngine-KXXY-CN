package com.etheller.warsmash.viewer5.handlers.w3x.simulation.behaviors;

import com.etheller.warsmash.viewer5.handlers.w3x.simulation.CSimulation;
import com.etheller.warsmash.viewer5.handlers.w3x.simulation.CUnit;
import com.etheller.warsmash.viewer5.handlers.w3x.simulation.orders.COrder;
import com.etheller.warsmash.viewer5.handlers.w3x.simulation.orders.OrderIds;

/** After a manual single swing, wait for input instead of automatically starting another attack. */
public final class CBehaviorRpgIdle extends CBehaviorStop {
	private final CUnit owner;

	public CBehaviorRpgIdle(final CUnit unit) {
		super(unit);
		this.owner = unit;
	}

	/** Never replace walking, channeling, interacting, or a queued map/player order with a passive swing. */
	public static boolean mayAcquire(final CUnit unit) {
		final CBehavior current = unit.getCurrentBehavior();
		if (current == null || unit.isDead() || unit.isRemovedFromGame() || unit.isHidden() || unit.isPaused() || unit.isStunnedBySpell()
				|| unit.isDisableAttacks() || !unit.getOrderQueue().isEmpty()) {
			return false;
		}
		if (current instanceof CBehaviorRpgIdle || current == unit.getStopBehavior()) {
			return true;
		}
		if (current instanceof CBehaviorAttack && ((CBehaviorAttack) current).isRpgSingleSwing()) {
			final CBehaviorAttack swing = (CBehaviorAttack) current;
			return !swing.isRpgWaitingForSwing() && !swing.isBeforeDamagePoint();
		}
		if (!(current instanceof CBehaviorAttack) && !(current instanceof CBehaviorMove
				&& ((CBehaviorMove) current).getRangedBehavior() instanceof CBehaviorAttack)) {
			return false;
		}
		// Native acquisition has no player order; beginOrder sets the incoming order before its final recheck.
		final COrder order = unit.getCurrentOrder();
		return order == null || order.getOrderId() == OrderIds.rpgstand || order.getOrderId() == OrderIds.rpgautoattack;
	}

	public static boolean mayStand(final CUnit unit) {
		final CBehavior current = unit.getCurrentBehavior();
		return current != null && (current.getHighlightOrderId() == OrderIds.rpgapproach
				|| (!(current instanceof CBehaviorRpgIdle) && !(current instanceof CBehaviorAttack
						&& ((CBehaviorAttack) current).isRpgSingleSwing()) && mayAcquire(unit)));
	}

	@Override
	public CBehavior update(final CSimulation game) {
		if (this.owner.getAttackBehavior() != null) {
			this.owner.getAttackBehavior().updateRpgCooldown(game);
		}
		return this.owner.getOrderQueue().isEmpty() ? this : this.owner.pollNextOrderBehavior(game);
	}
}
