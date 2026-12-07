package com.etheller.warsmash.launcher;

/**
 * Which launcher skin is shown: the one the player chose in Options, and until they choose, the one that goes with the
 * game data (Reforged art when the data has the Reforged interface, the classic art otherwise).
 */
public final class SkinChoice {
	private SkinChoice() {
	}

	/** Whether the stored value is a choice of the player; an absent value means the skin follows the data. */
	public static boolean isChosen(final String stored) {
		return SkinArt.CLASSIC_SKIN.equals(stored) || SkinArt.REFORGED_SKIN.equals(stored);
	}

	/**
	 * @param stored the value kept for the skin, or null when the player never chose
	 * @param dataHasReforged whether the game data has the Reforged interface the Reforged skin draws with
	 */
	public static String resolve(final String stored, final boolean dataHasReforged) {
		if (SkinArt.CLASSIC_SKIN.equals(stored)) {
			return SkinArt.CLASSIC_SKIN;
		}
		return dataHasReforged ? SkinArt.REFORGED_SKIN : SkinArt.CLASSIC_SKIN;
	}
}
