package com.etheller.warsmash.viewer5.handlers.w3x.ui;

/**
 * Which widgets under a finger of the chain gesture a minion's skill may be aimed at, before the skill's own target
 * rules (its target flags) are asked: a unit that lives and is seen, or a destructable (a gate, a rock, a tree) that
 * still stands. The skill's flags then decide, as they do for a click, so a skill that does not take destructables
 * or trees looks past them.
 */
final class ArenaChainTarget {
	private ArenaChainTarget() {
	}

	static boolean aimable(final boolean unit, final boolean dead, final boolean hidden, final boolean visible,
			final boolean removed) {
		if (dead || removed) {
			return false;
		}
		return !unit || (!hidden && visible);
	}
}