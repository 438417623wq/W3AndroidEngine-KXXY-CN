package com.etheller.warsmash.viewer5.handlers.w3x.simulation.behaviors;

import com.etheller.warsmash.util.WarsmashConstants;
import com.etheller.warsmash.viewer5.handlers.w3x.simulation.CSimulation;
import com.etheller.warsmash.viewer5.handlers.w3x.simulation.CUnit;
import com.etheller.warsmash.viewer5.handlers.w3x.simulation.abilities.CAbilityAttack;
import com.etheller.warsmash.viewer5.handlers.w3x.simulation.combat.attacks.CUnitAttack;
import com.etheller.warsmash.viewer5.handlers.w3x.simulation.orders.OrderIds;
import com.etheller.warsmash.viewer5.handlers.w3x.simulation.players.CAllianceType;
import com.etheller.warsmash.viewer5.handlers.w3x.simulation.util.CWidgetAbilityTargetCheckReceiver;

/**
 * A walk that buys a swing, never a native attack order that follows a fleeing target forever. The drag lock leashes
 * it to a short hop; the passive attack passes its own anchor, leash and deadline so a chase never drags the hero
 * across the map.
 */
public final class CBehaviorRpgApproach extends CBehaviorFollow {
	/** The drag lock's hop: about two weapon reaches for a melee hero, and never a pursuit. */
	public static final float DRAG_TRAVEL = 192;
	/** How far the passive attack may walk to reach an enemy it saw, about one screen. */
	public static final float PURSUIT_TRAVEL = 900;
	private static final double DRAG_SECONDS = 1.5;
	private static final double PURSUIT_SECONDS = 6.0;
	private final float originX;
	private final float originY;
	private final int untilTick;
	private final float travel;
	private final CUnit enemy;
	private final CUnitAttack weapon;

	private CBehaviorRpgApproach(final CSimulation game, final CUnit unit, final CUnit enemy, final CUnitAttack weapon,
			final float originX, final float originY, final float travel, final int untilTick) {
		super(unit);
		this.enemy = enemy;
		this.weapon = weapon;
		this.originX = originX;
		this.originY = originY;
		this.travel = travel;
		this.untilTick = untilTick;
	}

	/** The simulation tick this many seconds from now, for callers that own a chase deadline. */
	public static int ticksUntil(final CSimulation game, final double seconds) {
		return game.getGameTurnTick() + (int) Math.ceil(seconds / WarsmashConstants.SIMULATION_STEP_TIME);
	}

	public static CUnitAttack weaponFor(final CSimulation game, final CUnit unit, final CUnit enemy) {
		return weaponFor(game, unit, enemy, DRAG_TRAVEL);
	}

	/** A weapon that could hit the enemy after a walk of up to travel units, or null when none ever could. */
	public static CUnitAttack weaponFor(final CSimulation game, final CUnit unit, final CUnit enemy,
			final float travel) {
		if (unit == null || enemy == null || unit.isRemovedFromGame() || enemy.isRemovedFromGame()
				|| unit.isHidden() || unit.isDead() || unit.isPaused() || unit.isStunnedBySpell() || unit.isDisableAttacks()
				|| enemy.isDead() || enemy.isHidden() || enemy.isInvulnerable() || !enemy.isVisible(game, unit.getPlayerIndex())
				|| game.getPlayer(unit.getPlayerIndex()).hasAlliance(enemy.getPlayerIndex(), CAllianceType.PASSIVE)) {
			return null;
		}
		final CAbilityAttack ability = unit.getFirstAbilityOfType(CAbilityAttack.class);
		if (ability == null || ability.isDisabled()) {
			return null;
		}
		ability.checkCanTarget(game, unit, unit.getPlayerIndex(), OrderIds.rpgattack, false, enemy,
				CWidgetAbilityTargetCheckReceiver.INSTANCE.reset());
		if (CWidgetAbilityTargetCheckReceiver.INSTANCE.getTarget() == null) {
			return null;
		}
		for (final CUnitAttack attack : unit.getCurrentAttacks()) {
			if (enemy.canBeTargetedBy(game, unit, attack.getTargetsAllowed())
					&& unit.distance(enemy) >= unit.getUnitType().getMinimumAttackRange()
					&& (CAbilityAttack.inRpgRange(unit, enemy, attack)
							|| (!unit.isMovementDisabled() && unit.canReach(enemy, attack.getRange() + travel)))) {
				return attack;
			}
		}
		return null;
	}

	public static CBehavior start(final CSimulation game, final CUnit unit, final CUnit enemy) {
		return start(game, unit, enemy, unit.getX(), unit.getY(), DRAG_TRAVEL, ticksUntil(game, DRAG_SECONDS));
	}

	/** The passive attack's walk: one screen of travel and a few seconds to make it, anchored where it started. */
	public static CBehavior startPursuit(final CSimulation game, final CUnit unit, final CUnit enemy) {
		return start(game, unit, enemy, unit.getX(), unit.getY(), PURSUIT_TRAVEL,
				ticksUntil(game, PURSUIT_SECONDS));
	}

	/**
	 * Walks to the enemy while staying inside travel of the anchor passed in and gives up at untilTick: the passive
	 * attack re-issues the order against the same anchor, so a whole chase stays one bounded walk.
	 */
	public static CBehavior start(final CSimulation game, final CUnit unit, final CUnit enemy, final float anchorX,
			final float anchorY, final float travel, final int untilTick) {
		final CUnitAttack attack = weaponFor(game, unit, enemy, travel);
		if (attack == null) {
			return new CBehaviorRpgIdle(unit);
		}
		if (CAbilityAttack.inRpgRange(unit, enemy, attack)) {
			return unit.getAttackBehavior().resetRpg(game, attack, enemy, false);
		}
		return new CBehaviorRpgApproach(game, unit, enemy, attack, anchorX, anchorY, travel, untilTick)
				.innerReset(game, enemy);
	}

	@Override
	public int getHighlightOrderId() {
		return OrderIds.rpgapproach;
	}

	@Override
	protected boolean checkTargetStillValid(final CSimulation game) {
		return game.getGameTurnTick() < this.untilTick
				&& StrictMath.hypot(this.unit.getX() - this.originX, this.unit.getY() - this.originY) <= this.travel
				&& weaponFor(game, this.unit, this.enemy, this.travel) == this.weapon;
	}

	@Override
	public boolean isWithinRange(final CSimulation game) {
		// The walk checks this each simulation tick, including while waiting for a path.
		return !checkTargetStillValid(game) || CAbilityAttack.inRpgRange(this.unit, this.enemy, this.weapon);
	}

	@Override
	protected CBehavior updateOnInvalidTarget(final CSimulation game) {
		return new CBehaviorRpgIdle(this.unit);
	}

	@Override
	protected CBehavior update(final CSimulation game, final boolean withinFacingWindow) {
		return this.unit.getAttackBehavior().resetRpg(game, this.weapon, this.enemy, false);
	}
}
