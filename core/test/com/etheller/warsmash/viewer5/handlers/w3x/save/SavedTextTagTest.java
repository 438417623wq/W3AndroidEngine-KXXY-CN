package com.etheller.warsmash.viewer5.handlers.w3x.save;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.lang.reflect.Field;
import java.lang.reflect.Modifier;

import org.junit.jupiter.api.Test;

import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.math.Vector2;
import com.badlogic.gdx.math.Vector3;
import com.etheller.warsmash.viewer5.handlers.w3x.TextTag;

/**
 * A text tag is saved as its own values only: the stand-in that passes its changes to the render side (with the
 * render side's controller) and the render types it draws with stay out of the save, and loading makes the drawn tag
 * again from the values.
 */
class SavedTextTagTest {
	/** Stands for the stand-in of the threaded mode, which holds what may not be saved. */
	private static final class Recording extends TextTag {
		final Object renderSide = new Object();

		Recording() {
			super(new Vector3(1, 2, 3), new Vector2(), "", Color.WHITE, 5, 1, 0.02f, 0);
		}
	}

	private static TextTag scripted() {
		final Recording tag = new Recording();
		tag.setText("|cffff0000Gold|r");
		tag.setPosition(100, 200, 16);
		tag.setVelocity(0.01f, 0.02f);
		tag.setColor(255, 128, 0, 200);
		tag.setFontHeight(0.03f);
		tag.setFadeStart(2);
		tag.setLifetimeDuration(4);
		tag.setLifetime(1.5f);
		tag.setPermanent(false);
		tag.setVisible(false);
		tag.setCentered(true);
		tag.setReceivingPlayer(3);
		tag.setHandleId(99);
		return tag;
	}

	@Test
	void savedTagKeepsOnlyTheTagsOwnFieldsWithoutRenderTypes() {
		for (Class<?> type = SavedTextTag.class; type != Object.class; type = type.getSuperclass()) {
			for (final Field field : type.getDeclaredFields()) {
				if (Modifier.isStatic(field.getModifiers()) || field.isAnnotationPresent(SavedTransient.class)) {
					continue;
				}
				final String name = field.getType().getName();
				assertTrue(!name.startsWith("com.badlogic.gdx.graphics.") && !name.contains(".simthread."),
						field + " would be saved");
			}
		}
	}

	@Test
	void theDrawnTagIsMadeAgainWithEveryValueAndTakesLaterChanges() {
		final TextTag original = scripted();
		final SavedTextTag saved = new SavedTextTag(original);
		assertNull(saved.drawn());
		final TextTag drawn = new TextTag(new Vector3(), new Vector2(), "", Color.WHITE, 0, 0, 0, 0);
		saved.attach(drawn);
		assertSame(drawn, saved.drawn());
		assertEquals(original.getText(), drawn.getText());
		assertEquals(original.getPosition(), drawn.getPosition());
		assertEquals(original.getColor(), drawn.getColor());
		assertEquals(original.getFontHeight(), drawn.getFontHeight());
		assertEquals(original.getFadeStart(), drawn.getFadeStart());
		assertEquals(original.getLifetimeDuration(), drawn.getLifetimeDuration());
		assertEquals(original.getRemainingLife(), drawn.getRemainingLife(), 1e-6f);
		assertEquals(original.isVisible(), drawn.isVisible());
		assertEquals(original.isCentered(), drawn.isCentered());
		assertEquals(original.isShownTo(3), drawn.isShownTo(3));
		assertEquals(original.isShownTo(2), drawn.isShownTo(2));
		assertEquals(99, drawn.getHandleId());
		saved.setText("next");
		saved.setColor(0, 0, 255, 255);
		assertEquals("next", drawn.getText());
		assertEquals(new Color(0, 0, 1, 1), drawn.getColor());
	}

	@Test
	void aLoadedTagWithoutItsColourObjectStillHasItsColour() throws ReflectiveOperationException {
		final TextTag tag = scripted();
		final Field color = TextTag.class.getDeclaredField("color");
		color.setAccessible(true);
		color.set(tag, null);
		assertEquals(new Color(1f, 128 / 255f, 0f, 200 / 255f), tag.getColor());
		assertEquals(200 / 255f, tag.getDrawAlpha(), 1e-6f);
	}
}
