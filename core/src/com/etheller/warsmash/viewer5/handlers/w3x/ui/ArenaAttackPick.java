package com.etheller.warsmash.viewer5.handlers.w3x.ui;

/**
 * What the Attack button of the Hero Arena console attacks, as the basic attack button of the touch MOBAs picks it:
 * the target the player already chose (the locked one, else an enemy selected alone) while the hero can still attack
 * it; else, inside one search circle of the same size for every hero, the closest enemy hero, and only when no hero is
 * in it the closest other enemy, a structure last. The pick gives an ordinary attack order, so a network game and a
 * replay see only what a click could have given.
 */
final class ArenaAttackPick {
	/**
	 * How far past the hero's attack range the search reaches, in map units: a few steps, so the hero still takes a
	 * target that is about to come into range, as the attack button of mobile arena games does.
	 */
	static final float ACQUIRE_MARGIN = 150f;

	/** The units the search reads, all of them enemies the hero can attack now (alive, seen, attackable). */
	interface Candidates {
		int count();

		int handleId(int index);

		float x(int index);

		float y(int index);

		boolean hero(int index);

		boolean structure(int index);
	}

	private ArenaAttackPick() {
	}

	/** The search radius for a hero of this attack range: the range and a few steps more. */
	static float radius(final float attackRange) {
		return Math.max(0, attackRange) + ACQUIRE_MARGIN;
	}

	/**
	 * @param chosen the unit the player chose before (the locked target, else an enemy selected alone), 0 for none
	 * @param chosenAttackable whether the hero can still attack that unit
	 * @return the handle of the unit to attack, or 0 when nothing is in the circle
	 */
	static int pick(final int chosen, final boolean chosenAttackable, final float heroX, final float heroY,
			final float radius, final Candidates candidates) {
		if ((chosen != 0) && chosenAttackable) {
			return chosen;
		}
		final float limit = radius * radius;
		int best = -1;
		int bestRank = Integer.MAX_VALUE;
		float bestDistance = Float.MAX_VALUE;
		for (int i = 0; i < candidates.count(); i++) {
			final float dx = candidates.x(i) - heroX;
			final float dy = candidates.y(i) - heroY;
			final float distance = (dx * dx) + (dy * dy);
			if (distance > limit) {
				continue;
			}
			final int rank = candidates.hero(i) ? 0 : candidates.structure(i) ? 2 : 1;
			// Equal distances keep the lower handle, so the same scene always gives the same pick.
			if ((rank < bestRank) || ((rank == bestRank) && ((distance < bestDistance) || ((distance == bestDistance)
					&& (candidates.handleId(i) < candidates.handleId(best)))))) {
				best = i;
				bestRank = rank;
				bestDistance = distance;
			}
		}
		return best < 0 ? 0 : candidates.handleId(best);
	}
}
