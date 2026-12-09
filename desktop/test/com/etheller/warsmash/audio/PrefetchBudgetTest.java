package com.etheller.warsmash.audio;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.lang.reflect.Field;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;

import org.junit.jupiter.api.Test;

/**
 * The files being decoded at once count in the prefetch budget by what they will decode to, so that the check made
 * when a file is queued is not the only one: a queue of hundreds of files cannot all be held decoded on a small heap.
 */
class PrefetchBudgetTest {
	private static OpenALAudio audio(final ConcurrentHashMap<String, Long> sizes, final Set<String> awaited)
			throws Exception {
		final Field unsafe = Class.forName("sun.misc.Unsafe").getDeclaredField("theUnsafe");
		unsafe.setAccessible(true);
		final sun.misc.Unsafe theUnsafe = (sun.misc.Unsafe) unsafe.get(null);
		// the constructor opens the sound device
		final OpenALAudio audio = (OpenALAudio) theUnsafe.allocateInstance(OpenALAudio.class);
		for (final String name : new String[] { "prefetchedSizes", "awaited" }) {
			final Field field = OpenALAudio.class.getDeclaredField(name);
			field.setAccessible(true);
			theUnsafe.putObject(audio, theUnsafe.objectFieldOffset(field), name.equals("awaited") ? awaited : sizes);
		}
		return audio;
	}

	private static long budget() throws Exception {
		final Field field = OpenALAudio.class.getDeclaredField("PREFETCH_BUDGET");
		field.setAccessible(true);
		return field.getLong(null);
	}

	@Test
	void roomLeftTakesTheFileAndItsDecodedSize() throws Exception {
		final ConcurrentHashMap<String, Long> sizes = new ConcurrentHashMap<>();
		sizes.put("a", 1000L);
		sizes.put("b", 0L);
		final OpenALAudio audio = audio(sizes, ConcurrentHashMap.newKeySet());
		assertTrue(audio.reserveDecoding("b", 100, 12));
		assertEquals(1300L, sizes.get("b"));
	}

	@Test
	void fullBudgetLeavesTheFileToItsSound() throws Exception {
		final ConcurrentHashMap<String, Long> sizes = new ConcurrentHashMap<>();
		sizes.put("a", budget() / 2);
		sizes.put("c", budget() / 2);
		sizes.put("b", 0L);
		final OpenALAudio audio = audio(sizes, ConcurrentHashMap.newKeySet());
		assertFalse(audio.reserveDecoding("b", 100, 12));
		assertEquals(0L, sizes.get("b"));
	}

	@Test
	void aFileASoundWaitsForIsAlwaysDecoded() throws Exception {
		final ConcurrentHashMap<String, Long> sizes = new ConcurrentHashMap<>();
		sizes.put("a", budget());
		sizes.put("b", 0L);
		final Set<String> awaited = ConcurrentHashMap.newKeySet();
		awaited.add("b");
		final OpenALAudio audio = audio(sizes, awaited);
		assertTrue(audio.reserveDecoding("b", 100, 12));
		assertEquals(1300L, sizes.get("b"));
	}
}
