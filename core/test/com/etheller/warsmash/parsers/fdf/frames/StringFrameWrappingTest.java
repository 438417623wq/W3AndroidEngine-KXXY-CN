package com.etheller.warsmash.parsers.fdf.frames;

import static org.junit.jupiter.api.Assertions.*;

import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import org.junit.jupiter.api.Test;

import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.g2d.BitmapFont;
import com.badlogic.gdx.graphics.g2d.BitmapFont.BitmapFontData;
import com.badlogic.gdx.graphics.g2d.BitmapFont.Glyph;
import com.badlogic.gdx.graphics.g2d.GlyphLayout;
import com.badlogic.gdx.graphics.g2d.TextureRegion;
import com.etheller.warsmash.parsers.fdf.datamodel.TextJustify;

class StringFrameWrappingTest {
    private BitmapFont font(final String text) {
        final BitmapFont font = new BitmapFont(new BitmapFontData(), new TextureRegion(), false);
        font.getData().capHeight = 2;
        font.getData().lineHeight = 3;
        font.getData().spaceXadvance = 1;
        for (final char c : (text + " " ).toCharArray()) {
            final Glyph glyph = new Glyph();
            glyph.id = c;
            glyph.width = c < 128 ? 1 : 2;
            glyph.height = 2;
            glyph.xadvance = glyph.width;
            font.getData().setGlyph(c, glyph);
        }
        return font;
    }

    private StringFrame layout(final String text, final float width, final BitmapFont font) throws Exception {
        final StringFrame frame = new StringFrame("test", null, Color.WHITE, TextJustify.LEFT, TextJustify.TOP,
                font, text, Color.YELLOW, Color.GRAY);
        reflow(frame, width);
        return frame;
    }

    private void reflow(final StringFrame frame, final float width) throws Exception {
        final Method method = StringFrame.class.getDeclaredMethod("createInternalFrames", GlyphLayout.class, float.class);
        method.setAccessible(true);
        method.invoke(frame, new GlyphLayout(), width);
    }

    @SuppressWarnings("unchecked")
    private List<SingleStringFrame> pieces(final StringFrame frame) throws Exception {
        final Field field = StringFrame.class.getDeclaredField("internalFrames");
        field.setAccessible(true);
        return (List<SingleStringFrame>) field.get(frame);
    }

    private String text(final SingleStringFrame piece) throws Exception {
        final Field field = SingleStringFrame.class.getDeclaredField("text");
        field.setAccessible(true);
        return (String) field.get(piece);
    }

    private List<String> lines(final StringFrame frame) throws Exception {
        final Map<Float, StringBuilder> lines = new LinkedHashMap<>();
        for (final SingleStringFrame piece : pieces(frame)) {
            lines.computeIfAbsent(piece.getLineY(), ignored -> new StringBuilder()).append(text(piece));
        }
        final List<String> result = new ArrayList<>();
        for (final StringBuilder line : lines.values()) {
            result.add(line.toString());
        }
        return result;
    }

    @Test
    void unspacedCampaignTextWrapsAtTheActualFrameWidth() throws Exception {
        final String text = "这是没有手动换行的中文战役载入说明".repeat(8);
        final StringFrame frame = layout(text, 54, font(text));
        assertEquals(text, String.join("", lines(frame)));
        assertTrue(lines(frame).size() > 1);
        assertEquals(27, lines(frame).get(0).length());
        assertTrue(frame.getPredictedViewportWidth() <= 54);
    }

    @Test
    void punctuationStaysWithItsNeighbour() throws Exception {
        final String text = "甲乙丙，丁戊。己庚！辛壬？癸子；丑寅：卯辰、巳午。";
        final StringFrame frame = layout(text, 6, font(text));
        assertEquals(text, String.join("", lines(frame)));
        for (final String line : lines(frame)) {
            assertFalse("，。！？；：、".contains(line.substring(0, 1)), line);
        }
        assertTrue(frame.getPredictedViewportWidth() <= 6);
    }

    @Test
    void openingBracketsAndQuotesDoNotEndTheLine() throws Exception {
        final String text = "甲乙《中文》丙丁（任务）戊己“对白”庚辛。";
        final StringFrame frame = layout(text, 8, font(text));
        for (final String line : lines(frame)) {
            assertFalse("《（“".contains(line.substring(line.length() - 1)), line);
            assertFalse("》）”。".contains(line.substring(0, 1)), line);
        }
        assertEquals(text, String.join("", lines(frame)));
        assertTrue(frame.getPredictedViewportWidth() <= 8);
    }

    @Test
    void colorChangesDoNotCreateBreaksBeforeClosingPunctuation() throws Exception {
        final String text = "甲乙丙|cffff0000，丁|r戊己庚";
        final StringFrame frame = layout(text, 6, font(text));
        assertEquals(List.of("甲乙", "丙，丁", "戊己庚"), lines(frame));
        boolean red = false;
        for (final SingleStringFrame piece : pieces(frame)) {
            if (text(piece).contains("，")) {
                assertEquals(Color.RED, piece.getColor());
                red = true;
            }
            if (text(piece).contains("戊")) {
                assertEquals(Color.WHITE, piece.getColor());
            }
        }
        assertTrue(red);
    }

    @Test
    void mixedTextKeepsLatinWordsTogether() throws Exception {
        final String text = "甲乙Warcraft中文12任务";
        final StringFrame frame = layout(text, 10, font(text));
        assertEquals(List.of("甲乙", "Warcraft中", "文12任务"), lines(frame));
        assertTrue(frame.getPredictedViewportWidth() <= 10);
    }

    @Test
    void exactFitAndManualBreaksRemainIntact() throws Exception {
        final String text = "甲乙丙|n丁戊己\r\n|n庚辛壬";
        assertEquals(List.of("甲乙丙", "丁戊己", "", "庚辛壬"), lines(layout(text, 6, font(text))));
    }

    @Test
    void unboundedFramesKeepASingleLine() throws Exception {
        final String text = "甲乙|cffff0000丙丁|r戊己";
        assertEquals(List.of("甲乙丙丁戊己"), lines(layout(text, 0, font(text))));
    }

    @Test
    void blankAndColorOnlyLinesKeepSpacingWithoutRenderingGlyphs() throws Exception {
        final BitmapFont font = font("");
        final StringFrame frame = layout("|cffff0000|r|n\r\n", 20, font);
        assertEquals(List.of("", "", ""), lines(frame));
        assertEquals(3 * font.getLineHeight(), frame.getPredictedViewportHeight());
        assertEquals(0, frame.getPredictedViewportWidth());
        for (final SingleStringFrame piece : pieces(frame)) {
            piece.setFontShadowColor(Color.BLACK);
            // Empty lines need neither a layout nor a graphics context, even with shadows enabled.
            assertDoesNotThrow(() -> piece.internalRender(null, font, null));
        }
    }

    @Test
    void missingGlyphsAndEmptyTextDoNotBreakMeasurement() throws Exception {
        final BitmapFont font = font("A");
        assertDoesNotThrow(() -> layout("\u0001|n甲|nA", 20, font));
        final StringFrame empty = layout("", 20, font);
        assertEquals(List.of(""), lines(empty));
        assertEquals(font.getLineHeight(), empty.getPredictedViewportHeight());
        assertEquals(0, empty.getPredictedViewportWidth());
    }

    @Test
    void wrappingUsesGlyphMetricsAndReflowsWhenWidthOrScaleChanges() throws Exception {
        final String text = "甲乙丙丁戊己";
        final BitmapFont font = font(text);
        font.getData().getGlyph('乙').width = 4;
        font.getData().getGlyph('乙').xadvance = 4;
        final StringFrame frame = layout(text, 6, font);
        assertEquals(List.of("甲乙", "丙丁戊", "己"), lines(frame));
        reflow(frame, 8);
        assertEquals(List.of("甲乙丙", "丁戊己"), lines(frame));
        font.getData().setScale(2);
        reflow(frame, 8);
        assertEquals(List.of("甲", "乙", "丙丁", "戊己"), lines(frame));
    }

    @Test
    void latinSpacesAndColoredWordsKeepTheirText() throws Exception {
        final String text = "Hello |cffff0000War|rcraft world";
        final StringFrame frame = layout(text, 10, font(text));
        assertEquals(List.of("Hello ", "Warcraft ", "world"), lines(frame));
    }
}
