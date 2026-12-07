package com.etheller.warsmash.launcher;

import com.etheller.warsmash.input.touch.TouchHudLayout;
import com.etheller.warsmash.input.touch.TouchLayout;

/**
 * Where the platform keeps the layout of the touch buttons, for the editor the game's Options menu opens. The platform
 * installs one at start; without one the menu offers no editor.
 */
public interface TouchHudLayoutStore {
	/** Keeps the layout for this and the next games. */
	void save(TouchHudLayout layout);

	/** Keeps the touch scheme (how a finger works on the world) the player chose in the game's Options. */
	default void saveTouchLayout(final TouchLayout layout) {
	}

	/** Whether the Hero Arena scheme shows the multiboards; they are hidden there until the player turns them on. */
	default boolean arenaMultiboard() {
		return false;
	}

	/** Keeps the player's choice of showing the multiboards in the Hero Arena scheme. */
	default void saveArenaMultiboard(final boolean shown) {
	}

	/** Whether the touch schemes still in testing are offered in the game's Options. */
	default boolean experimentalControls() {
		return false;
	}

	final class Holder {
		private static volatile TouchHudLayoutStore installed;

		private Holder() {
		}

		public static void install(final TouchHudLayoutStore store) {
			installed = store;
		}

		/** The platform's store, or null. */
		public static TouchHudLayoutStore get() {
			return installed;
		}
	}
}
