package com.etheller.warsmash.viewer5.handlers.w3x.ui;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * Which units the Hero Arena stick walks: the units of the selection the player can order to move (a controlled
 * neutral, a summon, another hero, shared units), and the hero when the selection holds none of them. Open ground
 * takes no tap order in the scheme, so the stick is the only way to walk what is selected.
 */
final class ArenaStickPick {
	/** What the pick needs to know of a unit. */
	interface Units<T> {
		/** Whether the unit is the player's to order, visible, alive and able to move. */
		boolean drivable(T unit);
	}

	private ArenaStickPick() {
	}

	/**
	 * @param selection the selected units in selection order
	 * @param hero the hero of the scheme, or null
	 * @return the selected units that can be driven, else the hero alone when it can be, else none
	 */
	static <T> List<T> pick(final List<T> selection, final T hero, final Units<T> check) {
		List<T> driven = null;
		for (final T unit : selection) {
			if (check.drivable(unit)) {
				if (driven == null) {
					driven = new ArrayList<>(selection.size());
				}
				driven.add(unit);
			}
		}
		if (driven != null) {
			return driven;
		}
		if ((hero != null) && check.drivable(hero)) {
			return Collections.singletonList(hero);
		}
		return Collections.emptyList();
	}

	/** Whether the stick has to select the hero first: it walks the hero and the selection does not hold it. */
	static <T> boolean selectsHero(final List<T> driven, final T hero, final List<T> selection) {
		return (driven.size() == 1) && (driven.get(0) == hero) && !selection.contains(hero);
	}
}
