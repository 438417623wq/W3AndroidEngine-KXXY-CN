package com.etheller.warsmash.launcher;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.io.File;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import com.etheller.warsmash.datasources.GraphicsSet;
import com.etheller.warsmash.datasources.GraphicsSettings;

class LauncherOptionsShadowsTest {
	@TempDir
	File temp;

	private EngineSettings settings() {
		return new EngineSettings(new File(this.temp, "Save"), "p", new File(this.temp, "warsmash.ini"));
	}

	private EngineSettings phone() {
		return new EngineSettings(new File(this.temp, "Save"), "p", new File(this.temp, "warsmash.ini")) {
			@Override
			public boolean mobile() {
				return true;
			}
		};
	}

	private static LauncherOptions.Row quality() {
		return LauncherOptions.SHADOW_QUALITY;
	}

	@Test
	void unsetQualityIsLowUnderClassicGraphicsAndHighUnderHdOnDesktop() {
		final EngineSettings engine = settings();
		assertEquals(1, quality().value(engine));
		engine.setGraphics(GraphicsSettings.KEY_SET, GraphicsSet.REFORGED.getIniName());
		assertEquals(GraphicsSettings.receiveShadowsDefault(false) ? 3 : 2, quality().value(engine));
	}

	@Test
	void unsetQualityIsMediumUnderHdOnAPhone() {
		final EngineSettings engine = phone();
		engine.setGraphics(GraphicsSettings.KEY_SET, GraphicsSet.REFORGED.getIniName());
		assertEquals(GraphicsSettings.receiveShadowsDefault(true) ? 3 : 2, quality().value(engine));
	}

	@Test
	void aNamedModeWinsOverTheGraphics() {
		final EngineSettings engine = settings();
		engine.setGraphics(GraphicsSettings.KEY_UNIT_SHADOWS, "Full");
		assertEquals(GraphicsSettings.receiveShadowsDefault(false) ? 3 : 2, quality().value(engine));
		engine.setNumber("unitShadowMode", 0);
		assertEquals(0, quality().value(engine));
	}

	@Test
	void storedShadowsOfEarlierLaunchersReadAsTheirQuality() {
		final EngineSettings engine = settings();
		engine.setNumber("unitShadowMode", 2);
		engine.setFlag(LauncherOptions.KEY_RECEIVE_SHADOWS, true);
		assertEquals(3, quality().value(engine));
		engine.setFlag(LauncherOptions.KEY_RECEIVE_SHADOWS, false);
		assertEquals(2, quality().value(engine));
		engine.setNumber("unitShadowMode", 1);
		assertEquals(1, quality().value(engine));
	}

	@Test
	void everyQualityIsStoredWhereTheGameReadsIt() {
		final EngineSettings engine = settings();
		quality().set(engine, 3);
		assertEquals(2, engine.number("unitShadowMode", -1));
		assertEquals(true, engine.flag(LauncherOptions.KEY_RECEIVE_SHADOWS, false));
		quality().set(engine, 2);
		assertEquals(2, engine.number("unitShadowMode", -1));
		assertEquals(false, engine.flag(LauncherOptions.KEY_RECEIVE_SHADOWS, true));
		quality().set(engine, 1);
		assertEquals(1, engine.number("unitShadowMode", -1));
		quality().set(engine, 0);
		assertEquals(0, engine.number("unitShadowMode", -1));
		assertEquals(0, quality().value(engine));
	}
}
