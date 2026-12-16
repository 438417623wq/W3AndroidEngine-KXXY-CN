package com.etheller.warsmash.viewer5.handlers.w3x.ui;

/**
 * What a minion of the Hero Arena scheme does on its own: a unit a skill of the hero made (a summon, an illusion, a
 * clone) or one the player hired. It follows the hero and attacks the hero's locked target, else the enemy attacking
 * the hero, while that stands inside the hero's attack radius; when the hero walks farther away than that it leaves
 * the fight and comes back. An enemy tower firing at it sends it back to the hero for a while, and it does not go
 * under a tower where no allied soldiers stand to take the shots. The rules only choose; the orders they lead to are
 * the player's own, so a network game and a replay see nothing a player could not have given by hand.
 */
final class ArenaMinionRules {
	/** How often the minions think, in simulation steps: 7 steps of 1/20 s. */
	static final int THINK_STEPS = 7;
	/** How long a minion a tower fired at stays with the hero, in simulation steps. */
	static final int RETREAT_STEPS = 40;
	/** A minion coming back stops coming back after this long even if it never got near, in simulation steps. */
	static final int RETURN_STEPS = 100;
	/** How long after a spell took a unit it still counts as taken by it, in simulation steps (3 s). */
	static final int TAKEN_STEPS = 60;
	/** How far past the hero's follow distance a coming-back minion counts as back, in map units. */
	static final float BACK_MARGIN = 150f;

	/** What the minion is to do now. */
	enum Act {
		/** Leave it as it is: no hero to follow, or the player's own order still runs. */
		KEEP,
		/** Walk after the hero. */
		FOLLOW,
		/** Attack {@link Seen#chosen}. */
		ATTACK
	}

	/** What the rules see of one minion at one think; filled by the caller, read by {@link #decide}. */
	static final class Seen {
		/** Whether the hero lives and can be followed. */
		boolean hero;
		/** The minion's distance to the hero. */
		float heroDistance;
		/** The hero's attack radius: its attack range and the search margin of the Attack button. */
		float radius;
		/** How near the hero a coming-back minion counts as back. */
		float back;
		/** The hero's locked target, 0 for none or one the minion cannot attack. */
		int lock;
		/** The locked target's distance to the hero. */
		float lockDistance;
		/** Whether the locked target stands under an enemy tower that no allied soldier stands under. */
		boolean lockUncovered;
		/** The nearest enemy attacking the hero, 0 for none. */
		int attacker;
		float attackerDistance;
		boolean attackerUncovered;
		/** Whether an enemy tower fires at the minion now. */
		boolean towerOnMinion;
		/** Out: the unit to attack for {@link Act#ATTACK}. */
		int chosen;

		void clear() {
			this.hero = false;
			this.heroDistance = 0;
			this.radius = 0;
			this.back = 0;
			this.lock = 0;
			this.lockDistance = 0;
			this.lockUncovered = false;
			this.attacker = 0;
			this.attackerDistance = 0;
			this.attackerUncovered = false;
			this.towerOnMinion = false;
			this.chosen = 0;
		}
	}

	/** What a minion keeps between thinks. */
	static final class State {
		/** Coming back to the hero, since this step; -1 while not. */
		int returningSince = -1;
		/** Kept with the hero after a tower fired at it, until this step. */
		int retreatUntil = -1;

		void clear() {
			this.returningSince = -1;
			this.retreatUntil = -1;
		}
	}

	private ArenaMinionRules() {
	}

	/** The hero's attack radius for an attack range, as the Attack button's search circle has it. */
	static float radius(final float heroAttackRange) {
		return radius(heroAttackRange, 1f);
	}

	static float radius(final float heroAttackRange, final float reachScale) {
		return ArenaAttackPick.radius(heroAttackRange, reachScale);
	}

	/** How near the hero a minion coming back counts as back: past the distance a follow stops at. */
	static float back(final float followRange, final float radius) {
		return Math.max(followRange + BACK_MARGIN, radius * 0.5f);
	}

	/**
	 * Whether a unit of the player is a minion that came to it by a spell of the player's own units (Charm, Possession,
	 * Control Magic, an item that casts one: the spell took this very unit, shortly before the player had it) or was
	 * raised by Animate Dead. A unit a script gave the player, a rescued one, one the player made or trained is none of
	 * that; a unit it had that died and came back through Resurrection is its own again, not taken. It stays a minion
	 * until it dies or goes back to its old owner.
	 *
	 * @param newToPlayer not among the player's units at the last think
	 * @param stepsSinceSpell game steps since a spell last took this unit, a negative number for never
	 * @param raised a corpse of the player's own that Animate Dead raised
	 * @param revived a corpse of the player's own that came back by Resurrection
	 */
	static boolean takenOver(final boolean newToPlayer, final int stepsSinceSpell, final boolean raised,
			final boolean revived) {
		if (revived) {
			return false;
		}
		return raised || (newToPlayer && (stepsSinceSpell >= 0) && (stepsSinceSpell <= TAKEN_STEPS));
	}

	static Act decide(final Seen seen, final State state, final int step) {
		seen.chosen = 0;
		if (!seen.hero) {
			state.clear();
			return Act.KEEP;
		}
		if (seen.towerOnMinion) {
			state.retreatUntil = step + RETREAT_STEPS;
		}
		if (step < state.retreatUntil) {
			return Act.FOLLOW;
		}
		if (state.returningSince >= 0) {
			if ((seen.heroDistance > seen.back) && ((step - state.returningSince) < RETURN_STEPS)) {
				return Act.FOLLOW;
			}
			state.returningSince = -1;
		}
		final int target = pick(seen);
		if (target != 0) {
			seen.chosen = target;
			return Act.ATTACK;
		}
		if (seen.heroDistance > Math.max(seen.back, seen.radius)) {
			// The hero walked away from the fight: the minion leaves it and comes back all the way before it takes
			// another target.
			state.returningSince = step;
		}
		return Act.FOLLOW;
	}

	private static int pick(final Seen seen) {
		if ((seen.lock != 0) && (seen.lockDistance <= seen.radius) && !seen.lockUncovered) {
			return seen.lock;
		}
		if ((seen.attacker != 0) && (seen.attackerDistance <= seen.radius) && !seen.attackerUncovered) {
			return seen.attacker;
		}
		return 0;
	}
}
