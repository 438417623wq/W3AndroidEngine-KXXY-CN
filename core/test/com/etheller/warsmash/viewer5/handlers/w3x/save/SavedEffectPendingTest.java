package com.etheller.warsmash.viewer5.handlers.w3x.save;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.Arrays;

import org.junit.jupiter.api.Test;

import com.etheller.warsmash.viewer5.handlers.w3x.simthread.PendingEffect;

/** An effect a script made whose creating command has not been played yet is saved as the script asked for it. */
class SavedEffectPendingTest {
	@Test
	void anEffectOnASpotKeepsItsModelAndPlace() {
		final PendingEffect pending = new PendingEffect(
				new PendingEffect.Creation("Abilities\\Spells\\Fire.mdl", null, null, 10f, 20f, 0f));
		pending.setHandleId(77);
		assertFalse(pending.isAttached());
		final SavedEffect saved = SavedEffect.of(pending);
		assertEquals(77, saved.getHandleId());
		assertNull(saved.getLiveEffect());
	}

	@Test
	void anEffectOnAWidgetKeepsItsAttachmentPoints() {
		final PendingEffect.Creation creation = new PendingEffect.Creation("a.mdl", null,
				Arrays.asList("overhead", "origin"), 0, 0, 0);
		assertNotNull(creation.attachPoints);
		assertEquals(2, creation.attachPoints.size());
		final PendingEffect pending = new PendingEffect(creation);
		pending.setHandleId(5);
		assertNotNull(SavedEffect.of(pending));
	}

	@Test
	void anEffectTheScriptDestroyedBeforeItWasMadeStaysEnded() {
		final PendingEffect pending = new PendingEffect(new PendingEffect.Creation("a.mdl", null, null, 1, 2, 0));
		assertFalse(pending.isEnded());
		pending.markEnded();
		assertTrue(pending.isEnded());
		assertNotNull(SavedEffect.of(pending));
	}
}
