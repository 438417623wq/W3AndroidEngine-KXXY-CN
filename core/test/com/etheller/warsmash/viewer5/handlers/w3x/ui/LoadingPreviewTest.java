package com.etheller.warsmash.viewer5.handlers.w3x.ui;

import static org.junit.jupiter.api.Assertions.*;

import java.util.ArrayList;
import java.util.List;

import org.junit.jupiter.api.Test;

import com.badlogic.gdx.graphics.Texture;
import com.etheller.warsmash.testing.TestObjects;

class LoadingPreviewTest {
	@Test void missingPreviewFallsBackToTerrainOnAndroid() {
		final List<String> tried = new ArrayList<>();
		final Texture map = TestObjects.allocate(Texture.class);
		assertSame(map, MenuLoadingScreen.mapPreview(false, name -> {
			tried.add(name);
			return name.equals("war3mapMap.blp") ? map : null;
		}));
		assertEquals(List.of("war3mapPreview.blp", "war3mapMap.blp"), tried);
	}

	@Test void aCustomPreviewWins() {
		final Texture preview = TestObjects.allocate(Texture.class);
		assertSame(preview, MenuLoadingScreen.mapPreview(false, name -> {
			assertEquals("war3mapPreview.blp", name);
			return preview;
		}));
	}

	@Test void invalidPreviewStillAllowsTheTerrainImage() {
		final Texture map = TestObjects.allocate(Texture.class);
		assertSame(map, MenuLoadingScreen.mapPreview(false, name -> {
			if (name.equals("war3mapPreview.blp")) throw new IllegalStateException();
			return map;
		}));
	}

	@Test void hiddenMapNeverReadsEitherImage() {
		assertNull(MenuLoadingScreen.mapPreview(true, name -> fail(name)));
	}

	@Test void twoBadImagesLeaveThePlaceholderToTheUi() {
		assertNull(MenuLoadingScreen.mapPreview(false, name -> { throw new IllegalArgumentException(name); }));
		assertNull(MenuLoadingScreen.mapPreview(false, name -> null));
	}
}
