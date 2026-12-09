package com.etheller.warsmash.viewer5.handlers.w3x.ui;

import com.etheller.warsmash.viewer5.handlers.w3x.simulation.CUnit;
import com.etheller.warsmash.viewer5.handlers.w3x.simulation.behaviors.CBehaviorAttack;
import com.etheller.warsmash.viewer5.handlers.w3x.simulation.abilities.CAbilityAttack;
import com.etheller.warsmash.viewer5.handlers.w3x.simulation.combat.attacks.CUnitAttack;

/** Presentation geometry only: orders and damage continue to use the simulation's target checks. */
final class RpgRangeIndicator {
	float range;
	float area;
	float x;
	float y;
	MobileAimShape.Shape shape = MobileAimShape.Shape.NONE;

	static float positive(final float value) {
		return Float.isFinite(value) && value > 0f ? value : 0f;
	}

	static float attackRange(final CUnit caster) {
		if (caster == null || caster.isDead() || caster.isHidden() || caster.isRemovedFromGame() || caster.isDisableAttacks()) return 0f;
		final CAbilityAttack ability = caster.getFirstAbilityOfType(CAbilityAttack.class);
		if (ability == null || ability.isDisabled()) return 0f;
		// The active attack knows which weapon was chosen for ground/air or alternate-form attacks.
		if (caster.getCurrentBehavior() instanceof CBehaviorAttack) {
			final CUnitAttack weapon = ((CBehaviorAttack) caster.getCurrentBehavior()).getUnitAttack();
			if (weapon != null && caster.getCurrentAttacks().contains(weapon)) return positive(weapon.getRange());
		}
		return caster.getCurrentAttacks().isEmpty() ? 0f : positive(caster.getCurrentAttacks().get(0).getRange());
	}

	void skill(final CUnit caster, final MobileAimShape data, final boolean aimed, final float aimX, final float aimY) {
		this.shape = data.shape;
		this.range = positive(data.range);
		this.area = positive(data.area);
		final double facing = Math.toRadians(caster.getFacing());
		float dx = aimed ? aimX - caster.getX() : (float) Math.cos(facing);
		float dy = aimed ? aimY - caster.getY() : (float) Math.sin(facing);
		final float length = (float) Math.hypot(dx, dy);
		if (length > 0f) { dx /= length; dy /= length; }
		else { dx = (float) Math.cos(facing); dy = (float) Math.sin(facing); }
		float distance = aimed ? length : this.range * 0.5f;
		if (this.range > 0f) distance = Math.min(distance, this.range);
		if (this.shape == MobileAimShape.Shape.AROUND || this.shape == MobileAimShape.Shape.NONE) distance = 0f;
		if (this.shape == MobileAimShape.Shape.FRONT) distance = positive(data.front);
		this.x = caster.getX() + dx * distance;
		this.y = caster.getY() + dy * distance;
	}
}
