package com.etheller.warsmash.viewer5.handlers.w3x.ui;

import com.badlogic.gdx.graphics.Texture;
import com.etheller.warsmash.parsers.fdf.GameUI;

/**
 * The game textures of the Hero Arena stick and bar, in one place so the ones chosen later can be dropped in: a path
 * per look, Classic first and Reforged second. A path that the data does not have gives null and the stick and the
 * bar draw their plain shapes instead. The heroes of the bar have no frame.
 */
final class ArenaSkin {
	/** The ring of the stick: a ring that the drawing tints and fades. */
	private static final String RING_CLASSIC = "ReplaceableTextures\\Selection\\SpellAreaOfEffect.dds";
	private static final String RING_REFORGED = "ReplaceableTextures\\Selection\\SpellAreaOfEffect.dds";
	/** The knob that follows the finger. */
	private static final String KNOB_CLASSIC = "UI\\Widgets\\EscMenu\\Forsaken\\FK-Slider-Knob.dds";
	private static final String KNOB_REFORGED = "UI\\Widgets\\EscMenu\\Forsaken\\FK-Slider-Knob.dds";
	/** What stands for an enemy hero not met yet: the Cancel icon, the art the lobby shows for a closed slot. */
	private static final String UNSEEN = "ReplaceableTextures\\CommandButtons\\BTNCancel.dds";

	/**
	 * What points from the stick to the hero while the camera is away. Null for both gives the drawn triangle; a path
	 * here replaces it, and the turn constants say how far the picture must turn to point to the right.
	 */
	private static final String MARKER_CLASSIC = "UI\\Widgets\\Glues\\GlueScreen-PullDown-Arrow.dds";
	private static final String MARKER_REFORGED = "UI\\Feedback\\CheckpointPopup\\Checkpoint-Arrow-Right.dds";
	private static final float MARKER_TURN_CLASSIC = 90f;
	private static final float MARKER_TURN_REFORGED = 180f;
	/** The chevron strokes cover about 0.68 of what the triangle covers in the same box, so its box is larger. */
	private static final float MARKER_SIZE_CLASSIC = 1f;
	private static final float MARKER_SIZE_REFORGED = 1.2f;

	final Texture unseen;
	final Texture marker;
	/** How far the marker picture turns, counterclockwise, to point to the right. */
	final float markerTurn;
	/** How large the box of the marker is drawn against the usual one, so both looks read equally large. */
	final float markerSize;
	final Texture ring;
	final Texture knob;

	ArenaSkin(final GameUI ui, final boolean reforged) {
		this.ring = ui.loadTexture(reforged ? RING_REFORGED : RING_CLASSIC, false);
		this.knob = ui.loadTexture(reforged ? KNOB_REFORGED : KNOB_CLASSIC, false);
		final String markerPath = reforged ? MARKER_REFORGED : MARKER_CLASSIC;
		this.markerSize = reforged ? MARKER_SIZE_REFORGED : MARKER_SIZE_CLASSIC;
		this.markerTurn = reforged ? MARKER_TURN_REFORGED : MARKER_TURN_CLASSIC;
		this.marker = markerPath == null ? null : ui.loadTexture(markerPath, false);
		this.unseen = ui.loadTexture(UNSEEN, false);
	}
}
