package com.etheller.warsmash.viewer5.handlers.w3x.ui;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;

import org.junit.jupiter.api.Test;

import com.etheller.warsmash.testing.TestObjects;
import com.etheller.warsmash.viewer5.handlers.mdx.MdxComplexInstance;
import com.etheller.warsmash.viewer5.handlers.w3x.ui.MeleeUIInfoPanel.Portrait;

class PortraitVisibilityTest {
	// The previous merge retained the visibility check but lost its only call in the render loop.
	@Test
	void frameUpdateChecksPortraitTexturesAfterAnimation() throws IOException {
		final Path core = Files.isDirectory(Path.of("core/src")) ? Path.of("core") : Path.of(".");
		final String source = Files.readString(core.resolve("src/com/etheller/warsmash/viewer5/handlers/w3x/ui/MeleeUI.java"));
		final int start = source.indexOf("public void update(final float deltaTime)");
		assertTrue(start >= 0);
		final String update = source.substring(start, source.indexOf("\n\t}", start));
		final int animation = update.indexOf("this.portrait.update(deltaTime);");
		assertTrue(animation >= 0 && update.indexOf("this.portrait.showWhenTexturesReady();") > animation,
				"MeleeUI.update must reveal the portrait once its textures are ready");
	}

	@Test
	void hiddenPortraitAppearsWhenReadyAndRecoversAfterTextureEviction() {
		final Portrait portrait = TestObjects.allocate(Portrait.class);
		portrait.showWhenTexturesReady(); // No selection yet.
		final TestModel hero = hiddenModel();
		portrait.modelInstance = hero;
		hero.pending = true;
		portrait.showWhenTexturesReady();
		assertFalse(hero.shown());
		hero.pending = false;
		portrait.showWhenTexturesReady();
		assertTrue(hero.shown());
		hero.pending = true;
		portrait.showWhenTexturesReady();
		assertFalse(hero.shown());
		hero.pending = false;
		portrait.showWhenTexturesReady();
		assertTrue(hero.shown());

		final TestModel nextUnit = hiddenModel();
		portrait.modelInstance = nextUnit;
		portrait.showWhenTexturesReady();
		assertTrue(nextUnit.shown());
	}

	private static TestModel hiddenModel() {
		final TestModel model = TestObjects.allocate(TestModel.class);
		model.attachments = java.util.Collections.emptyList();
		model.hide();
		return model;
	}

	private static final class TestModel extends MdxComplexInstance {
		boolean pending;

		TestModel() {
			super(null);
		}

		@Override
		public boolean hasPendingTexture() {
			return this.pending;
		}
	}
}
