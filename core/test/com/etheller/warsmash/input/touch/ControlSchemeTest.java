package com.etheller.warsmash.input.touch;

import static org.junit.jupiter.api.Assertions.*;

import java.io.File;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import com.etheller.warsmash.launcher.EngineSettings;

class ControlSchemeTest {
	@AfterEach
	void reset() {
		TouchInputRouter.install(null);
	}

	@Test
	void sixSchemesKeepTheirPickerOrderAndRoundTrip() {
		assertArrayEquals(new ControlScheme[] { ControlScheme.MOUSE_KEYBOARD, ControlScheme.TOUCH,
				ControlScheme.RTS, ControlScheme.RPG, ControlScheme.AUTO_LR, ControlScheme.CUSTOM }, ControlScheme.values());
		for (final ControlScheme scheme : ControlScheme.values()) {
			assertSame(scheme, ControlScheme.parse(scheme.iniValue, null));
			assertEquals(scheme.isRpgLike(), scheme.usesMobileControls());
		}
	}

	@Test
	void parsesNamesAndKeepsTheFallback() {
		assertEquals(ControlScheme.TOUCH, ControlScheme.parse("touch", ControlScheme.MOUSE_KEYBOARD));
		assertEquals(ControlScheme.RPG, ControlScheme.parse(" Moba ", ControlScheme.TOUCH));
		assertEquals(ControlScheme.MOUSE_KEYBOARD, ControlScheme.parse(" Mouse ", ControlScheme.TOUCH));
		assertEquals(ControlScheme.TOUCH, ControlScheme.parse("", ControlScheme.TOUCH));
		assertEquals(ControlScheme.MOUSE_KEYBOARD, ControlScheme.parse("bogus", ControlScheme.MOUSE_KEYBOARD));
		assertEquals(TouchLayout.SMART, TouchLayout.parse("smart", TouchLayout.CLASSIC));
		assertEquals(TouchLayout.SMART, TouchLayout.parse("TapOrders", TouchLayout.CLASSIC));
		assertEquals(TouchLayout.DOUBLE_TAP, TouchLayout.parse(" DoubleTap ", TouchLayout.CLASSIC));
		assertEquals(TouchLayout.DOUBLE_TAP, TouchLayout.parse("singlefinger", TouchLayout.CLASSIC));
		assertEquals(TouchLayout.CLASSIC, TouchLayout.parse(null, TouchLayout.CLASSIC));
		assertEquals(TouchLayout.CLASSIC, TouchLayout.parse("bogus", TouchLayout.CLASSIC));
	}

	@Test
	void defaultsFollowThePlatform() {
		assertEquals(ControlScheme.TOUCH, TouchSettings.defaults(2f, ControlScheme.TOUCH).controlScheme);
		assertEquals(ControlScheme.MOUSE_KEYBOARD,
				TouchSettings.defaults(1f, ControlScheme.MOUSE_KEYBOARD).controlScheme);
		assertEquals(TouchLayout.CLASSIC, TouchSettings.defaults(1f, ControlScheme.TOUCH).touchLayout);
		assertEquals(64f, TouchSettings.defaults(2f, ControlScheme.TOUCH).doubleTapSlopPx);
	}

	@Test
	void switchingTheSchemeChangesWhatTheInterfaceSees() {
		final TouchInputRouter router = new TouchInputRouter(
				TouchSettings.defaults(1f, ControlScheme.MOUSE_KEYBOARD), () -> 0, false);
		TouchInputRouter.install(router);
		assertFalse(TouchInputRouter.isActive());
		assertFalse(VirtualCursor.isCursorHidden());
		router.setScheme(ControlScheme.TOUCH);
		assertTrue(TouchInputRouter.isActive());
		assertTrue(VirtualCursor.isCursorHidden());
		router.setScheme(ControlScheme.MOUSE_KEYBOARD);
		assertFalse(TouchInputRouter.isActive());
		assertFalse(VirtualCursor.isCursorHidden());
	}

	@Test
	void touchPlatformStartsActive() {
		TouchInputRouter
				.install(new TouchInputRouter(TouchSettings.defaults(1f, ControlScheme.TOUCH), () -> 0, false));
		assertTrue(TouchInputRouter.isActive());
	}

	@Test
	void oldAndNewConfigurationValuesAreRead(@TempDir final File folder) throws IOException {
		final File ini = new File(folder, "warsmash.ini");
		Files.write(ini.toPath(), "[Touch]\nTouchControls=Off\nTapSlopDp=10\n".getBytes(StandardCharsets.UTF_8));
		final EngineSettings engine = new EngineSettings(folder, "p", ini);
		assertEquals(ControlScheme.MOUSE_KEYBOARD, engine.controlScheme(ControlScheme.TOUCH));
		assertEquals(TouchStyle.DOUBLE_TAP, engine.touchStyle());
		assertEquals(PenButton.SHIFT, engine.penButton());
		engine.setTouch("ControlScheme", "MoBa");
		engine.setTouchStyle(TouchStyle.TAP_HOLD);
		engine.setPenButton(PenButton.DRAG);
		final EngineSettings migrated = new EngineSettings(folder, "p", ini);
		assertEquals(ControlScheme.RPG, migrated.controlScheme(ControlScheme.MOUSE_KEYBOARD));
		assertEquals("Rpg", new EngineSettings(folder, "p", ini).touch("ControlScheme", ""));
		assertEquals(TouchStyle.TAP_HOLD, migrated.touchStyle());
		assertEquals(PenButton.DRAG, migrated.penButton());
		assertEquals(TouchLayout.DOUBLE_TAP, engine.touchLayout());
		engine.setControlScheme(ControlScheme.TOUCH);
		engine.setTouchLayout(TouchLayout.DOUBLE_TAP);
		final EngineSettings again = new EngineSettings(folder, "p", ini);
		assertEquals(ControlScheme.TOUCH, again.controlScheme(ControlScheme.MOUSE_KEYBOARD));
		assertEquals(TouchLayout.DOUBLE_TAP, again.touchLayout());
		assertEquals("10", again.touch("TapSlopDp", ""));
	}
}
