package com.etheller.warsmash.viewer5.handlers.w3x.ui;

import java.util.List;

/**
 * Which of the player's heroes the Hero Arena scheme acts for, and where its hero buttons start, when the player owns
 * more than one hero (a second hero, copies of a hero that are heroes themselves): the stick, the ring and the lock go
 * with the hero the player selected alone last, and every hero the bar of the teams does not show keeps its own
 * button below the bar.
 */
final class ArenaHeroPick {
	/** What the pick needs to know of a hero. */
	interface Heroes<T> {
		/** Whether the hero is one of the player's own that the scheme may act for: no illusion, not hidden. */
		boolean counts(T hero);

		boolean dead(T hero);
	}

	private ArenaHeroPick() {
	}

	/**
	 * @param chosen the hero the player selected alone last, or null
	 * @param heroes the player's heroes in the order they came
	 * @return the chosen hero while it lives and still counts, else the first living hero, else the first one
	 */
	static <T> T pick(final T chosen, final List<T> heroes, final Heroes<T> check) {
		if ((chosen != null) && !check.dead(chosen) && check.counts(chosen) && heroes.contains(chosen)) {
			return chosen;
		}
		T first = null;
		for (final T hero : heroes) {
			if (!check.counts(hero)) {
				continue;
			}
			if (!check.dead(hero)) {
				return hero;
			}
			if (first == null) {
				first = hero;
			}
		}
		return first;
	}

	/**
	 * How far the hero buttons move down so that the first one shown starts under the bar of the teams.
	 *
	 * @param columnTop the top of the first button where the layout puts it, in design units from the bottom
	 * @param step the distance from one button to the next
	 * @param firstShown the index of the first button shown, -1 for none
	 * @param limit the lowest point of the bar in the same units, NaN without the bar
	 * @param gap the space kept between the bar and the button
	 * @return the move down, 0 or more
	 */
	static float drop(final float columnTop, final float step, final int firstShown, final float limit,
			final float gap) {
		if ((firstShown < 0) || Float.isNaN(limit)) {
			return 0;
		}
		final float top = columnTop - (firstShown * step);
		return Math.max(0, top - (limit - gap));
	}
}
