package com.etheller.warsmash.viewer5.handlers.w3x.ui;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotSame;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.List;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import com.badlogic.gdx.files.FileHandle;
import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.g2d.BitmapFont;
import com.badlogic.gdx.graphics.g2d.BitmapFont.BitmapFontData;
import com.badlogic.gdx.graphics.g2d.PixmapPacker;
import com.badlogic.gdx.graphics.g2d.TextureRegion;
import com.badlogic.gdx.graphics.g2d.freetype.FreeTypeFontGenerator;
import com.badlogic.gdx.utils.viewport.FitViewport;
import com.etheller.warsmash.input.touch.ControlScheme;
import com.etheller.warsmash.parsers.fdf.FontGeneratorHolder;
import com.etheller.warsmash.parsers.fdf.GameUI;
import com.etheller.warsmash.parsers.fdf.frames.SimpleFrame;
import com.etheller.warsmash.testing.TestObjects;
import com.etheller.warsmash.viewer5.handlers.w3x.War3MapViewer;

/** Exercises the real font cache and mode lifecycle, replacing only native glyph creation and GPU resources. */
class MobaFontOwnershipTest {
    private RecordingGenerator generator;
    private FontGeneratorHolder holder;
    private MeleeUI ui;
    private MobaControlAdapter adapter;

    private static final class RecordingFont extends BitmapFont {
        int disposals;

        RecordingFont() {
            super(new BitmapFontData(), new TextureRegion(), false);
            getData().capHeight = 20;
        }

        @Override
        public void dispose() {
            this.disposals++;
        }
    }

    private static final class RecordingGenerator extends FreeTypeFontGenerator {
        List<RecordingFont> created;
        FreeTypeFontParameter lastParameter;

        private RecordingGenerator() {
            super((FileHandle) null); // Allocated without this constructor; no native library is needed.
        }

        @Override
        public BitmapFont generateFont(final FreeTypeFontParameter parameter) {
            this.lastParameter = parameter;
            final RecordingFont font = new RecordingFont();
            this.created.add(font);
            return font;
        }

        @Override
        public void dispose() {
        }
    }

    @BeforeEach
    void setUp() {
        this.generator = TestObjects.allocate(RecordingGenerator.class);
        this.generator.created = new ArrayList<>();
        this.holder = new FontGeneratorHolder("ownership-test", this.generator);
        final GameUI root = TestObjects.allocate(GameUI.class);
        TestObjects.set(root, "fontGenerator", this.holder);
        TestObjects.set(root, "fontParam", new FreeTypeFontGenerator.FreeTypeFontParameter());
        TestObjects.set(root, "viewport", new FitViewport(1280, 720));
        this.ui = TestObjects.allocate(MeleeUI.class);
        this.ui.rootFrame = root;
        this.ui.tooltipFrame = new SimpleFrame("tooltip", null);
        TestObjects.set(this.ui, "commands", new MeleeUICommands(this.ui));
        TestObjects.set(this.ui, "input", new MeleeUIInput(this.ui));
        TestObjects.set(this.ui, "war3MapViewer", TestObjects.allocate(War3MapViewer.class));
        this.adapter = new MobaControlAdapter(this.ui);
    }

    @AfterEach
    void tearDown() {
        this.adapter.close();
        this.holder.dispose();
    }

    private RecordingFont rebuild(final float shortSide) {
        TestObjects.set(this.ui.mobile, "unit", shortSide);
        TestObjects.set(this.ui.mobile, "layoutHeight", 720);
        TestObjects.call(this.ui.mobile, "makeFont", new Class<?>[0]);
        return (RecordingFont) TestObjects.get(this.ui.mobile, "font");
    }

    @Test
    void mobaRtsMobaRepeatedlyReleasesOnlyTheMobaFont() {
        final RecordingFont shared = (RecordingFont) this.ui.rootFrame.generateFont(0.036f);
        RecordingFont previous = null;
        for (int i = 0; i < 16; i++) {
            this.adapter.changeScheme(ControlScheme.MOBA);
            final RecordingFont owned = rebuild(720);
            assertNotSame(shared, owned, "MOBA must own its font even when a shared font has the same size");
            assertNotSame(previous, owned, "Re-entry must not retrieve the disposed font");
            owned.getData().setScale(2);
            owned.setColor(Color.RED);
            assertEquals(1, shared.getData().scaleX);
            assertEquals(Color.WHITE, shared.getColor());
            this.adapter.changeScheme(ControlScheme.RTS);
            assertEquals(1, owned.disposals);
            assertEquals(0, shared.disposals);
            assertNull(this.ui.mobile);
            assertSame(shared, this.ui.rootFrame.generateFont(0.036f));
            previous = owned;
        }
        assertEquals(17, this.generator.created.size());
    }

    @Test
    void rebuildingAtTheSameOrAnotherSizeDoesNotUseReleasedCacheEntries() {
        final RecordingFont shared = (RecordingFont) this.ui.rootFrame.generateFont(0.036f);
        this.adapter.changeScheme(ControlScheme.MOBA);
        final RecordingFont first = rebuild(720);
        final RecordingFont sameSize = rebuild(720);
        assertNotSame(first, sameSize);
        assertEquals(1, first.disposals);
        assertEquals(0, sameSize.disposals);
        final RecordingFont resized = rebuild(600);
        assertNotSame(sameSize, resized);
        assertEquals(1, sameSize.disposals);
        assertEquals(0, resized.disposals);
        assertEquals(0, shared.disposals);
        this.adapter.close();
        this.adapter.close();
        assertEquals(1, resized.disposals, "Closing twice must not release a font twice");
        assertEquals(0, shared.disposals);
        for (int i = 1; i < this.generator.created.size(); i++) {
            assertEquals(1, this.generator.created.get(i).disposals);
        }
    }

    @Test
    void ownedFontsKeepIncrementalGenerationButNeverShareTheCallersPacker() {
        final FreeTypeFontGenerator.FreeTypeFontParameter parameter =
                new FreeTypeFontGenerator.FreeTypeFontParameter();
        parameter.size = 32;
        parameter.packer = TestObjects.allocate(PixmapPacker.class);
        final RecordingFont owned = (RecordingFont) this.holder.generateOwnedFont(parameter);
        try {
            assertNull(this.generator.lastParameter.packer);
            assertTrue(this.generator.lastParameter.incremental, "Chinese glyphs must still be generated on demand");
            assertEquals(32, this.generator.lastParameter.size);
            assertNotSame(parameter, this.generator.lastParameter);
            assertTrue(parameter.packer != null, "The caller's parameters must not be changed");
            assertEquals(1, owned.getRegions().size);
        } finally {
            owned.dispose();
        }
    }
}
