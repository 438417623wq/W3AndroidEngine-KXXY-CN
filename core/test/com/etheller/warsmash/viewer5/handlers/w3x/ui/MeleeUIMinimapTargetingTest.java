package com.etheller.warsmash.viewer5.handlers.w3x.ui;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

import com.badlogic.gdx.Input;
import com.badlogic.gdx.math.Rectangle;

class MeleeUIMinimapTargetingTest {
	@Test
	void leftClickOnTheMinimapWhileTargetingGivesTheOrder() {
		assertTrue(MeleeUIInput.minimapClickGivesOrder(Input.Buttons.LEFT, true, true));
	}

	@Test
	void withoutATargetedOrderTheMinimapOnlyMovesTheCamera() {
		assertFalse(MeleeUIInput.minimapClickGivesOrder(Input.Buttons.LEFT, false, false));
		assertFalse(MeleeUIInput.minimapClickGivesOrder(Input.Buttons.LEFT, true, false));
	}

	@Test
	void rightAndMiddleClicksNeverGiveTheTargetedOrder() {
		assertFalse(MeleeUIInput.minimapClickGivesOrder(Input.Buttons.RIGHT, true, true));
		assertFalse(MeleeUIInput.minimapClickGivesOrder(Input.Buttons.MIDDLE, true, true));
	}

	@Test
	void hoverTipOverTheChatButtonIsMovedAway() {
		final Rectangle bar = new Rectangle(0, 0.55f, 0.4f, 0.05f);
		assertTrue(MeleeUI.tipReachesTopBar(new Rectangle(0.3f, 0.52f, 0.2f, 0.05f), 1f, bar, null));
	}

	@Test
	void hoverTipClearOfTheTopBarStays() {
		final Rectangle bar = new Rectangle(0, 0.55f, 0.4f, 0.05f);
		assertFalse(MeleeUI.tipReachesTopBar(new Rectangle(0.3f, 0.3f, 0.2f, 0.05f), 1f, bar, null));
		assertFalse(MeleeUI.tipReachesTopBar(new Rectangle(0.5f, 0.56f, 0.2f, 0.03f), 1f, bar));
	}

	@Test
	void hoverTipAboveTheWorldTopIsMovedAway() {
		assertTrue(MeleeUI.tipReachesTopBar(new Rectangle(0.5f, 0.9f, 0.2f, 0.2f), 1f));
	}
}
