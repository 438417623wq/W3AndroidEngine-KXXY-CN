package com.etheller.warsmash.networking;

import com.etheller.warsmash.util.Log;

public interface GameTurnManager {
	int getLatestCompletedTurn();

	void turnCompleted(int gameTurnTick);

	void framesSkipped(float skippedCount);

	/** Extra simulation steps requested this frame to drain live network backlog; never authorizes a turn. */
	default int liveCatchUpSteps() {
		return 0;
	}

	/**
	 * Called each frame while the game is paused. A game that takes its turns from a host has to go on taking them,
	 * because the command that ends the pause comes in one.
	 */
	default void whilePaused() {
	}

	/**
	 * Called once a frame after the frame's own steps: how many more steps the game should make this frame because it
	 * has fallen behind the turns it was given. Each still needs {@link #getLatestCompletedTurn()} to allow it.
	 */
	default int extraSteps() {
		return 0;
	}

	GameTurnManager PAUSED = new GameTurnManager() {
		@Override
		public int getLatestCompletedTurn() {
			return Integer.MIN_VALUE;
		}

		@Override
		public void turnCompleted(final int gameTurnTick) {
			Log.warn("got turnCompleted(" + gameTurnTick + ") while paused !!");
		}

		@Override
		public void framesSkipped(final float skippedCount) {
		}
	};

	GameTurnManager LOCAL = new GameTurnManager() {
		@Override
		public int getLatestCompletedTurn() {
			return Integer.MAX_VALUE;
		}

		@Override
		public void turnCompleted(final int gameTurnTick) {
		}

		@Override
		public void framesSkipped(final float skippedCount) {
		}
	};

}
