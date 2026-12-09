package com.etheller.warsmash.parsers.fdf.frames;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

/** A frame kept beside its owner is as see-through as the owner is, and a see-through frame takes no mouse. */
class HeldFrameOpacityTest {
	@Test
	void ownerOpacityReachesTheFrameHeldBesideIt() {
		final SimpleFrame root = new SimpleFrame("root", null);
		final SimpleFrame owner = new SimpleFrame("button", root);
		final SimpleFrame icon = new SimpleFrame("icon", owner);
		icon.setHeldBy(owner, root);
		assertFalse(icon.isTransparent());
		owner.setRenderAlpha(0f);
		assertTrue(icon.isTransparent());
		assertTrue(owner.isTransparent());
		owner.setRenderAlpha(0.5f);
		assertFalse(icon.isTransparent());
	}

	@Test
	void aFrameNotHeldBesideItsOwnerFollowsOnlyItsOwnOpacity() {
		final SimpleFrame root = new SimpleFrame("root", null);
		final SimpleFrame owner = new SimpleFrame("panel", root);
		final SimpleFrame child = new SimpleFrame("child", owner);
		owner.setRenderAlpha(0f);
		assertFalse(child.isTransparent());
		child.setRenderAlpha(0f);
		assertTrue(child.isTransparent());
	}
}
