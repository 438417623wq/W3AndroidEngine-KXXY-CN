package com.etheller.warsmash.parsers.jass;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.lang.reflect.Field;
import java.lang.reflect.Modifier;

import org.junit.jupiter.api.Test;

import com.etheller.warsmash.viewer5.handlers.w3x.save.SavedTransient;

/**
 * A frame event registration is held by its trigger, so a save writes it. An inner class would write the whole frame
 * natives (every frame of the script) through its outer reference, and a save of a map with its own interface failed.
 */
class FrameNativesSaveTest {
	@Test
	void registrationDoesNotHoldTheFrameNativesInASave() throws NoSuchFieldException {
		assertTrue(Modifier.isStatic(FrameNatives.Registration.class.getModifiers()));
		for (final Field field : FrameNatives.Registration.class.getDeclaredFields()) {
			assertFalse(field.isSynthetic(), "outer reference " + field.getName());
		}
		final Field owner = FrameNatives.Registration.class.getDeclaredField("owner");
		assertNotNull(owner.getAnnotation(SavedTransient.class));
	}
}
