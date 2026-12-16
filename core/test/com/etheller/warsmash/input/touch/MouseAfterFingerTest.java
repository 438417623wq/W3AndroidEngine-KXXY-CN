package com.etheller.warsmash.input.touch;

import static org.junit.jupiter.api.Assertions.*;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;

import com.etheller.warsmash.input.touch.VirtualModifiers.ShiftState;

/** A physical mouse used after a finger picks and holds Shift like a mouse, not like a finger. */
class MouseAfterFingerTest {
	@AfterEach
	void tearDown() {
		TouchInputRouter.install(null);
		VirtualCursor.setFingerInput(false);
		VirtualModifiers.setShiftHeld(false);
	}

	@Test
	void mouseUseClearsTheFingerPick() {
		VirtualCursor.setFingerInput(true);
		assertTrue(VirtualCursor.isFingerInput());
		TouchInputRouter.mouseUsed();
		assertFalse(VirtualCursor.isFingerInput());
	}

	@Test
	void mouseHoldsAndReleasesShift() {
		TouchInputRouter.install(
				new TouchInputRouter(TouchSettings.defaults(1f, ControlScheme.TOUCH), () -> 0, false));
		TouchInputRouter.mouseShift(true);
		assertEquals(ShiftState.HELD, VirtualModifiers.getShiftState());
		TouchInputRouter.mouseShift(false);
		assertEquals(ShiftState.OFF, VirtualModifiers.getShiftState());
	}
}
