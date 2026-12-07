package com.etheller.warsmash.viewer5.handlers.w3x.camera;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.lang.reflect.Constructor;
import java.lang.reflect.Field;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import com.badlogic.gdx.Input;
import com.badlogic.gdx.math.Vector3;
import com.etheller.warsmash.viewer5.handlers.w3x.ui.GameOptions;

class GameCameraManagerTapTest {
	private Field currentField;
	private Object savedOptions;

	// The options read their file through libGDX; the test gives the camera default options without reading it.
	@BeforeEach
	void useDefaultOptions() throws Exception {
		this.currentField = GameOptions.class.getDeclaredField("current");
		this.currentField.setAccessible(true);
		this.savedOptions = this.currentField.get(null);
		final Constructor<GameOptions> constructor = GameOptions.class.getDeclaredConstructor();
		constructor.setAccessible(true);
		this.currentField.set(null, constructor.newInstance());
	}

	@AfterEach
	void restoreOptions() throws Exception {
		this.currentField.set(null, this.savedOptions);
	}

	private static GameCameraManager manager() {
		final GameCameraManager manager = new GameCameraManager(new CameraPreset[0],
				new CameraRates(0, 0, 0, 0, 1, 1));
		manager.target = new Vector3();
		return manager;
	}

	@Test
	void aKeyPressedAndReleasedWithinOneFrameStillMovesTheCamera() {
		final CameraPanControls controls = new CameraPanControls();
		controls.pressUp();
		controls.up = false;
		assertTrue(controls.movesUp());
		controls.endFrame();
		assertEquals(false, controls.movesUp());
	}

	@Test
	void aHeldKeyKeepsMovingAfterTheTapIsUsed() {
		final CameraPanControls controls = new CameraPanControls();
		controls.pressLeft();
		controls.endFrame();
		assertTrue(controls.movesLeft());
	}

	@Test
	void theManagerMovesForATapAndStopsAfterIt() {
		final GameCameraManager manager = manager();
		manager.keyDown(Input.Keys.UP);
		manager.keyUp(Input.Keys.UP);
		manager.applyVelocity(0.016f, false, false, false, false);
		final float moved = manager.target.y;
		assertTrue(moved > 0, "the tap moved the camera");
		manager.applyVelocity(0.016f, false, false, false, false);
		assertEquals(moved, manager.target.y, 0f);
	}
}
