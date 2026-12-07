package com.etheller.warsmash.viewer5.handlers.w3x.simulation.abilities;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

import org.junit.jupiter.api.Test;

import com.etheller.warsmash.util.War3ID;
import com.etheller.warsmash.viewer5.handlers.w3x.rendersim.ability.OrderButtonUI;

/** A script that reads a button it has not set reads what the drawn copy of the button starts with. */
class OrderButtonDefaultsTest {
	@Test
	void aNewButtonStartsAsItsDrawnCopyDoes() {
		final OrderButtonUI drawn = new OrderButtonUI();
		final COrderButton button = new COrderButton(852000);
		assertEquals(drawn.getButtonPositionX(), button.getButtonPositionX());
		assertEquals(drawn.getButtonPositionY(), button.getButtonPositionY());
		assertEquals(drawn.getTip(), button.getTip());
		assertEquals(drawn.getUberTip(), button.getUberTip());
		assertEquals(drawn.getHotkey(), button.getHotkey());
		assertEquals(drawn.getPreviewBuildUnitId(), button.getPreviewBuildUnitId());
		assertEquals(drawn.getMouseTargetRadius(), button.getMouseTargetRadius());
	}

	@Test
	void whatAScriptSetsIsRead() {
		final COrderButton button = new COrderButton(852000);
		button.setButtonPositionX(2);
		button.setButtonPositionY(1);
		button.setTip("tip");
		button.setUberTip("uber");
		button.setHotkey('Q');
		button.setPreviewBuildUnitId(War3ID.fromString("hfoo"));
		button.setMouseTargetRadius(250f);
		assertEquals(2, button.getButtonPositionX());
		assertEquals(1, button.getButtonPositionY());
		assertEquals("tip", button.getTip());
		assertEquals("uber", button.getUberTip());
		assertEquals('Q', button.getHotkey());
		assertEquals(War3ID.fromString("hfoo"), button.getPreviewBuildUnitId());
		assertEquals(250f, button.getMouseTargetRadius());
		assertNull(new COrderButton(852001).getTip());
	}
}
