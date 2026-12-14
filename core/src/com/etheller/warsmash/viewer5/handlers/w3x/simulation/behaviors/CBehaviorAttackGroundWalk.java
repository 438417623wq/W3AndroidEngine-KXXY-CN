package com.etheller.warsmash.viewer5.handlers.w3x.simulation.behaviors;

import com.etheller.warsmash.viewer5.handlers.w3x.simulation.CSimulation;
import com.etheller.warsmash.viewer5.handlers.w3x.simulation.CUnit;
import com.etheller.warsmash.viewer5.handlers.w3x.simulation.abilities.targeting.AbilityPointTarget;
import com.etheller.warsmash.viewer5.handlers.w3x.simulation.abilities.targeting.AbilityTarget;
import com.etheller.warsmash.viewer5.handlers.w3x.simulation.orders.OrderIds;

/**
 * Attack-ground by a unit whose weapon cannot hit the ground. Measured (1.29): it walks until the point is within its
 * attack range, stops there and keeps the order.
 */
public class CBehaviorAttackGroundWalk implements CRangedBehavior {
	private final CUnit unit;
	private final AbilityPointTarget target;
	private final float range;

	public CBehaviorAttackGroundWalk(final CUnit unit, final AbilityPointTarget target, final float range) {
		this.unit = unit;
		this.target = target;
		this.range = range;
	}

	@Override
	public int getHighlightOrderId() {
		return OrderIds.attackground;
	}

	@Override
	public boolean isWithinRange(final CSimulation simulation) {
		return StrictMath.hypot(this.unit.getX() - this.target.x, this.unit.getY() - this.target.y) <= this.range;
	}

	@Override
	public void endMove(final CSimulation game, final boolean interrupted) {
	}

	@Override
	public AbilityTarget getTarget() {
		return this.target;
	}

	@Override
	public CBehavior update(final CSimulation game) {
		return this;
	}

	@Override
	public void begin(final CSimulation game) {
		this.unit.getUnitAnimationListener().playStopAnimation();
	}

	@Override
	public void end(final CSimulation game, final boolean interrupted) {
	}

	@Override
	public boolean interruptable() {
		return true;
	}

	@Override
	public <T> T visit(final CBehaviorVisitor<T> visitor) {
		return visitor.accept(this);
	}

	@Override
	public CBehaviorCategory getBehaviorCategory() {
		return CBehaviorCategory.IDLE;
	}
}
