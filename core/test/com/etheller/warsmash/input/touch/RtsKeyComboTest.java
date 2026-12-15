package com.etheller.warsmash.input.touch;

import static org.junit.jupiter.api.Assertions.*;

import java.util.ArrayList;
import java.util.List;

import org.junit.jupiter.api.Test;

import com.badlogic.gdx.Input;

class RtsKeyComboTest {
	@Test
	void aButtonCanCarryModifiers() {
		final List<String> mods = new ArrayList<>();
		mods.add(RtsKeyBinding.CTRL);
		mods.add(RtsKeyBinding.SHIFT);
		final RtsKeyBinding key = new RtsKeyBinding("g1", "1", RtsKeyBinding.GROUP_PREFIX + "1", mods,
				RtsKeyBinding.Trigger.TAP, 400, 0.9f, 0.5f, 44);
		assertEquals(2, key.mods.size());
		assertEquals(2, key.modifierCodes().size());
		assertTrue(key.modifierCodes().contains(Input.Keys.CONTROL_LEFT));
		assertTrue(key.modifierCodes().contains(Input.Keys.SHIFT_LEFT));
		assertEquals(Input.Keys.NUM_1, key.mainKeyCode());
		assertEquals("CS1", key.displayLabel(false));
	}

	@Test
	void onlyModifiersAreAcceptedAsModifiers() {
		final List<String> mods = new ArrayList<>();
		mods.add(RtsKeyBinding.CTRL);
		mods.add(RtsKeyBinding.KEY_PREFIX + "Q");
		mods.add(RtsKeyBinding.CTRL);
		final RtsKeyBinding key = new RtsKeyBinding("q", "Q", RtsKeyBinding.KEY_PREFIX + "Q", mods,
				RtsKeyBinding.Trigger.TAP, 400, 0.5f, 0.5f, 44);
		assertEquals(1, key.mods.size());
	}

	@Test
	void theTriggerIsKeptInStepWithTheOldHoldFlag() {
		final RtsKeyBinding key = new RtsKeyBinding("s", "Shift", RtsKeyBinding.SHIFT, 0.5f, 0.5f, 44, true);
		assertEquals(RtsKeyBinding.Trigger.LATCH, key.trigger);
		assertTrue(key.hold);
		key.setTrigger(RtsKeyBinding.Trigger.LONG_PRESS);
		assertFalse(key.hold);
		assertEquals(RtsKeyBinding.Trigger.LONG_PRESS, key.trigger);
	}

	@Test
	void aLongPressButtonStaysDownAndThenLetsGo() {
		final RtsKeyBinding shift = new RtsKeyBinding("s", "Shift", RtsKeyBinding.SHIFT, null,
				RtsKeyBinding.Trigger.LATCH, 400, 0.9f, 0.5f, 46);
		assertTrue(shift.canLock(shift.action));

		final RtsKeyBinding click = new RtsKeyBinding("l", "L", RtsKeyBinding.MOUSE_LEFT, null,
				RtsKeyBinding.Trigger.LATCH, 400, 0.9f, 0.5f, 46);
		assertFalse(click.canLock(click.action), "a click is over at once, so locking it would only light the button");

		final RtsKeyBinding tap = new RtsKeyBinding("q", "Q", RtsKeyBinding.KEY_PREFIX + "Q", null,
				RtsKeyBinding.Trigger.TAP, 400, 0.9f, 0.5f, 44);
		assertFalse(tap.canLock(tap.action));
	}

	@Test
	void aGroupKeyFiresItsDigitOnceAndCannotStayDown() {
		// The original's digit is an event, not a state: holding it down does nothing a second time, so a lock on a
		// group key would only leave the light on and confuse the next tap.
		final RtsKeyBinding group = new RtsKeyBinding("g1", "1", RtsKeyBinding.GROUP_PREFIX + "1", null,
				RtsKeyBinding.Trigger.LATCH, 400, 0.9f, 0.5f, 42);
		assertTrue(RtsKeyBinding.isGroupAction(group.action));
		assertFalse(group.canLock(group.action));
		assertFalse(RtsKeyBinding.triggerAllowed(group.action, RtsKeyBinding.Trigger.LATCH));
		assertTrue(RtsKeyBinding.triggerAllowed(group.action, RtsKeyBinding.Trigger.LONG_PRESS));
		assertEquals(RtsKeyBinding.Trigger.TAP, group.effectiveTrigger(),
				"a layout written by an older build locks its digits; it must still fire once");
	}

	@Test
	void aModifierKeyOnlyMeansAnythingWhileHeld() {
		// Pressed and lifted inside one gesture a modifier is invisible to the game, so a tap or a delay on Shift,
		// Ctrl or Alt sends nothing at all; only the latch leaves the key down.
		assertTrue(RtsKeyBinding.triggerAllowed(RtsKeyBinding.SHIFT, RtsKeyBinding.Trigger.LATCH));
		assertFalse(RtsKeyBinding.triggerAllowed(RtsKeyBinding.SHIFT, RtsKeyBinding.Trigger.TAP));
		assertFalse(RtsKeyBinding.triggerAllowed(RtsKeyBinding.SHIFT, RtsKeyBinding.Trigger.LONG_PRESS));
		assertFalse(RtsKeyBinding.triggerAllowed(RtsKeyBinding.CTRL, RtsKeyBinding.Trigger.TAP));
		assertFalse(RtsKeyBinding.triggerAllowed(RtsKeyBinding.ALT, RtsKeyBinding.Trigger.LONG_PRESS));
		assertEquals(RtsKeyBinding.Trigger.LATCH, RtsKeyBinding.defaultTrigger(RtsKeyBinding.CTRL));
		assertEquals(RtsKeyBinding.Trigger.TAP, RtsKeyBinding.defaultTrigger(RtsKeyBinding.KEY_PREFIX + "Q"));
		assertTrue(RtsKeyBinding.triggerAllowed(RtsKeyBinding.KEY_PREFIX + "Q", RtsKeyBinding.Trigger.LONG_PRESS));

		final RtsKeyBinding shift = new RtsKeyBinding("s", "Shift", RtsKeyBinding.SHIFT, 0.9f, 0.5f, 46, false);
		assertEquals(RtsKeyBinding.Trigger.LATCH, shift.effectiveTrigger());
	}

	@Test
	void thePanKeysAreTheBrowserKeysTheCameraListensFor() {
		assertTrue(RtsKeyBinding.isPanKey(Input.Keys.UP));
		assertTrue(RtsKeyBinding.isPanKey(Input.Keys.DOWN));
		assertTrue(RtsKeyBinding.isPanKey(Input.Keys.LEFT));
		assertTrue(RtsKeyBinding.isPanKey(Input.Keys.RIGHT));
		assertFalse(RtsKeyBinding.isPanKey(Input.Keys.Q));
		assertFalse(RtsKeyBinding.isPanKey(0));
	}

	@Test
	void aHeldModifierIsSeenWithoutTheKeyboard() {
		try {
			VirtualModifiers.setHeld(Input.Keys.CONTROL_LEFT, true);
			assertTrue(VirtualModifiers.isControlDown());
			assertTrue(VirtualModifiers.isDown(Input.Keys.CONTROL_RIGHT));
			VirtualModifiers.setHeld(Input.Keys.CONTROL_LEFT, false);
			assertFalse(VirtualModifiers.isControlDown());

			VirtualModifiers.setHeld(Input.Keys.ALT_LEFT, true);
			assertTrue(VirtualModifiers.isAltDown(), "Alt has no keyboard event on a touch screen, only this");
			final int held = VirtualModifiers.snapshot();
			VirtualModifiers.setHeld(Input.Keys.ALT_LEFT, false);
			assertFalse(VirtualModifiers.isAltDown());
			VirtualModifiers.restore(held);
			assertTrue(VirtualModifiers.isAltDown(), "a click that waited still sees the Alt it was made with");
			VirtualModifiers.setHeld(Input.Keys.ALT_LEFT, false);
			assertFalse(VirtualModifiers.isAltDown());
		}
		finally {
			VirtualModifiers.setHeld(Input.Keys.CONTROL_LEFT, false);
			VirtualModifiers.setHeld(Input.Keys.ALT_LEFT, false);
			VirtualModifiers.setShiftHeld(false);
		}
	}

	@Test
	void theHoldTimeStaysInRange() {
		assertEquals(RtsKeyBinding.MIN_HOLD_MS, RtsKeyBinding.clampHoldMs(10));
		assertEquals(RtsKeyBinding.MAX_HOLD_MS, RtsKeyBinding.clampHoldMs(9_000));
		assertEquals(400, RtsKeyBinding.clampHoldMs(400));
	}

	@Test
	void combosAndTriggersSurviveTheRoundTrip() {
		final RtsKeyLayout layout = new RtsKeyLayout();
		final List<String> mods = new ArrayList<>();
		mods.add(RtsKeyBinding.CTRL);
		layout.add(new RtsKeyBinding("g1c", "1", RtsKeyBinding.GROUP_PREFIX + "1", mods,
				RtsKeyBinding.Trigger.LONG_PRESS, 320, 0.8f, 0.6f, 42));
		layout.add(new RtsKeyBinding("q", "Q", RtsKeyBinding.KEY_PREFIX + "Q", 0.7f, 0.6f, 44, false));

		final RtsKeyLayout back = RtsKeyLayout.fromJson(layout.toJson(), RtsKeyLayout.defaultLayout());
		final RtsKeyBinding combo = back.byId("g1c");
		assertNotNull(combo);
		assertEquals(1, combo.mods.size());
		assertEquals(RtsKeyBinding.CTRL, combo.mods.get(0));
		assertEquals(RtsKeyBinding.Trigger.LONG_PRESS, combo.trigger);
		assertEquals(320, combo.holdMs);
		assertEquals("C1", combo.displayLabel(false));
		assertEquals(RtsKeyBinding.Trigger.TAP, back.byId("q").trigger);
	}

	@Test
	void aVersionOneLayoutStillLoads() {
		final String old = "{\"version\":1,\"keys\":[" //
				+ "{\"id\":\"s\",\"label\":\"Shift\",\"action\":\"SHIFT\",\"x\":0.9,\"y\":0.5,\"size\":46,\"hold\":true},"
				+ "{\"id\":\"q\",\"label\":\"Q\",\"action\":\"KEY:Q\",\"x\":0.8,\"y\":0.5,\"size\":46,\"hold\":false}]}";
		final RtsKeyLayout layout = RtsKeyLayout.fromJson(old, null);
		assertNotNull(layout);
		assertEquals(2, layout.keys().size());
		assertEquals(RtsKeyBinding.Trigger.LATCH, layout.byId("s").trigger);
		assertEquals(RtsKeyBinding.Trigger.TAP, layout.byId("q").trigger);
		assertTrue(layout.byId("s").mods.isEmpty());
	}

	@Test
	void theCatalogCoversAWholeKeyboard() {
		int keys = 0;
		for (final String group : RtsKeyCatalog.groups()) {
			assertFalse(RtsKeyCatalog.of(group).isEmpty(), "group " + group + " has keys");
			for (final RtsKeyCatalog.Entry entry : RtsKeyCatalog.of(group)) {
				keys++;
				if (entry.isKey()) {
					assertNotEquals(0, RtsKeyCatalog.codeFor(entry.keyName), "code for " + entry.keyName);
				}
			}
		}
		assertTrue(keys > 90, "the catalog offers more than ninety keys but had " + keys);
		assertEquals(Input.Keys.F12, RtsKeyCatalog.codeFor("F12"));
		assertEquals(Input.Keys.NUMPAD_5, RtsKeyCatalog.codeFor("numpad_5"));
		assertEquals(Input.Keys.PAGE_DOWN, RtsKeyCatalog.codeFor("PAGE_DOWN"));
		assertEquals(0, RtsKeyCatalog.codeFor("NOPE"));
		assertEquals("Q", RtsKeyCatalog.nameForCode(Input.Keys.Q));
	}

	@Test
	void aBookKeepsSeveralLayoutsAndSwitchesBetweenThem() {
		final RtsLayoutBook book = RtsLayoutBook.fresh();
		assertEquals(1, book.size());
		assertEquals(RtsLayoutBook.DEFAULT_ID, book.activeId());

		final RtsLayoutBook.Slot second = book.create("法师流", book.activeLayout());
		assertNotNull(second);
		assertEquals(2, book.size());

		assertTrue(book.select(second.id()));
		assertEquals(second.id(), book.activeId());
		assertEquals(12, book.activeLayout().keys().size());

		assertTrue(book.rename(second.id(), "近战"));
		assertEquals("近战", book.byId(second.id()).name());
	}

	@Test
	void aBookAlwaysKeepsOneLayout() {
		final RtsLayoutBook book = RtsLayoutBook.fresh();
		assertFalse(book.remove(RtsLayoutBook.DEFAULT_ID));
		assertEquals(1, book.size());
		book.create("临时", null);
		assertTrue(book.select(RtsLayoutBook.DEFAULT_ID));
		final String secondId = book.slots().get(1).id();
		assertTrue(book.remove(secondId));
		assertEquals(1, book.size());
		assertEquals(RtsLayoutBook.DEFAULT_ID, book.activeId());
	}

	@Test
	void theBookSurvivesTheJsonRoundTrip() {
		final RtsLayoutBook book = RtsLayoutBook.fresh();
		final RtsLayoutBook.Slot extra = book.create("编队流", null);
		book.select(extra.id());
		extra.layout().add(new RtsKeyBinding("x", "X", RtsKeyBinding.KEY_PREFIX + "X", 0.5f, 0.5f, 44, false));

		final RtsLayoutBook back = RtsLayoutBook.fromJson(book.toJson(), RtsLayoutBook.fresh());
		assertEquals(2, back.size());
		assertEquals(extra.id(), back.activeId());
		assertEquals("编队流", back.active().name());
		assertEquals(1, back.activeLayout().keys().size());
		assertEquals(RtsKeyBinding.KEY_PREFIX + "X", back.activeLayout().byId("x").action);
	}

	@Test
	void aBrokenBookFallsBack() {
		final RtsLayoutBook fallback = RtsLayoutBook.fresh();
		assertSame(fallback, RtsLayoutBook.fromJson("{oops", fallback));
		assertSame(fallback, RtsLayoutBook.fromJson("", fallback));
		assertSame(fallback, RtsLayoutBook.fromJson("{\"layouts\":[]}", fallback));
	}

	@Test
	void theStateFollowsTheActiveLayout() {
		final RtsOverlayState state = RtsOverlayState.get();
		final RtsLayoutBook original = state.book();
		try {
			final RtsLayoutBook book = RtsLayoutBook.fresh();
			final RtsLayoutBook.Slot second = book.create("第二套", null);
			state.setBook(book);
			assertEquals(RtsLayoutBook.DEFAULT_ID, state.book().activeId());
			assertEquals(12, state.layout().keys().size());
			assertTrue(state.selectLayout(second.id()));
			assertEquals("第二套", state.activeLayoutName());
			assertEquals(0, state.layout().keys().size());
			assertFalse(state.selectLayout("missing"));
		}
		finally {
			state.setBook(original);
		}
	}
}
