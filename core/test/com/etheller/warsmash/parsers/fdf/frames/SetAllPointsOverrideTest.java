package com.etheller.warsmash.parsers.fdf.frames;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.Test;

import com.etheller.warsmash.parsers.fdf.datamodel.FramePoint;

/** Points a script sets decide the edges they name over the points SetAllPoints filled in from the parent. */
class SetAllPointsOverrideTest {
	@Test
	void setPointsMoveAFrameOfSetAllPoints() {
		final SimpleFrame root = new SimpleFrame("root", null);
		root.getRenderBounds().set(0, 0, 800, 600);
		final SimpleFrame pillar = new SimpleFrame("pillar", root);
		pillar.setSetAllPoints(true);
		pillar.addSetPoint(new SetPoint(FramePoint.BOTTOMLEFT, root, FramePoint.BOTTOMLEFT, -500, 0));
		pillar.addSetPoint(new SetPoint(FramePoint.TOPRIGHT, root, FramePoint.BOTTOMLEFT, 0, 600));
		pillar.positionBounds(null, null);
		assertEquals(-500f, pillar.getRenderBounds().x);
		assertEquals(500f, pillar.getRenderBounds().width);
		assertEquals(0f, pillar.getRenderBounds().y);
		assertEquals(600f, pillar.getRenderBounds().height);
	}

	@Test
	void setAllPointsAloneFillsTheParent() {
		final SimpleFrame root = new SimpleFrame("root", null);
		root.getRenderBounds().set(0, 0, 800, 600);
		final SimpleFrame cover = new SimpleFrame("cover", root);
		cover.setSetAllPoints(true);
		cover.positionBounds(null, null);
		assertEquals(0f, cover.getRenderBounds().x);
		assertEquals(800f, cover.getRenderBounds().width);
	}
}
