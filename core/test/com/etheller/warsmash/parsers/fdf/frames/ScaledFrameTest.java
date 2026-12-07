package com.etheller.warsmash.parsers.fdf.frames;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

import com.etheller.warsmash.parsers.fdf.datamodel.FramePoint;

/** A scaled frame is hit where it is drawn, and a script's hiding is a layer over the game's own showing. */
class ScaledFrameTest {
	@Test
	void scaleMapsPointsAboutTheCenter() {
		final SimpleFrame frame = new SimpleFrame("scaled", null);
		frame.getRenderBounds().set(10, 10, 20, 20);
		assertEquals(35f, AbstractRenderableFrame.localX(frame, 35f));
		frame.setRenderScale(2f);
		assertEquals(20f, AbstractRenderableFrame.localX(frame, 20f));
		assertEquals(22.5f, AbstractRenderableFrame.localX(frame, 25f));
		assertEquals(22.5f, AbstractRenderableFrame.localY(frame, 25f));
	}

	@Test
	void scriptHidingKeepsTheGamesOwnState() {
		final SimpleFrame frame = new SimpleFrame("hidden", null);
		frame.setScriptHidden(true);
		assertFalse(frame.isVisible());
		frame.setVisible(true);
		assertFalse(frame.isVisible());
		frame.setScriptHidden(false);
		assertTrue(frame.isVisible());
	}

	@Test
	void gameShowingIsKeptUnderTheScriptsHiding() {
		final SimpleFrame frame = new SimpleFrame("board", null);
		frame.setVisible(true);
		frame.setScriptHidden(true);
		assertFalse(frame.isVisible());
		assertTrue(frame.isShownByGame());
		frame.setVisible(false);
		frame.setScriptHidden(false);
		assertFalse(frame.isShownByGame());
	}

	@Test
	void scriptPlacingReplacesThePlaceTheGameGave() {
		final SimpleFrame root = new SimpleFrame("root", null);
		final SimpleFrame frame = new SimpleFrame("board", root);
		assertTrue(frame.isPlacedOnlyBy(null));
		final SetPoint own = new SetPoint(FramePoint.TOPRIGHT, root, FramePoint.TOPRIGHT, 0, 0);
		frame.addSetPoint(own);
		assertTrue(frame.isPlacedOnlyBy(own));
		assertFalse(frame.isPlacedOnlyBy(null));
		frame.addSetPoint(new SetPoint(FramePoint.TOPLEFT, root, FramePoint.TOPLEFT, 0, 0));
		assertFalse(frame.isPlacedOnlyBy(own));
		frame.clearFramePointAssignments();
		frame.addSetPoint(new SetPoint(FramePoint.TOPRIGHT, root, FramePoint.TOPRIGHT, 0.1f, 0));
		assertFalse(frame.isPlacedOnlyBy(own));
	}
}
