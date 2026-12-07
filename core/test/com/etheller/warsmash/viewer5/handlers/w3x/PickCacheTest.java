package com.etheller.warsmash.viewer5.handlers.w3x;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.lang.reflect.Proxy;
import java.util.Random;

import org.junit.jupiter.api.Test;

import com.etheller.warsmash.viewer5.handlers.w3x.rendersim.RenderWidget;
import com.etheller.warsmash.viewer5.handlers.w3x.simulation.CWidgetFilterFunction;

class PickCacheTest {
	private static final class Always implements PickCache.SameWithinFrame {
		@Override
		public boolean call(final com.etheller.warsmash.viewer5.handlers.w3x.simulation.CWidget unit) {
			return true;
		}
	}

	private static RenderWidget widget() {
		return (RenderWidget) Proxy.newProxyInstance(RenderWidget.class.getClassLoader(),
				new Class<?>[] { RenderWidget.class }, (proxy, method, args) -> null);
	}

	private static float[] key(final float seed) {
		final float[] key = new float[PickCache.KEY_LENGTH];
		for (int i = 0; i < key.length; i++) {
			key[i] = seed + i;
		}
		return key;
	}

	/** The pick as the viewer makes it: ask the cache, compute on a miss, remember. */
	private static RenderWidget pick(final PickCache cache, final CWidgetFilterFunction filter, final float[] key,
			final int frame, final int version, final int size, final RenderWidget[] world, final int[] computed) {
		if (PickCache.isCacheable(filter)) {
			final int slot = cache.find(filter, key, frame, version, size);
			if (slot >= 0) {
				return cache.result(slot);
			}
		}
		computed[0]++;
		final RenderWidget found = world[(int) key[0] % world.length];
		if (PickCache.isCacheable(filter)) {
			cache.put(filter, key, frame, version, size, found);
		}
		return found;
	}

	@Test
	void sameKeyIsAnsweredFromTheCache() {
		final PickCache cache = new PickCache();
		final CWidgetFilterFunction filter = new Always();
		final RenderWidget[] world = { widget(), widget(), null };
		final int[] computed = { 0 };
		final RenderWidget first = pick(cache, filter, key(1), 5, 2, 10, world, computed);
		final RenderWidget again = pick(cache, filter, key(1), 5, 2, 10, world, computed);
		assertSame(first, again);
		assertEquals(1, computed[0]);
	}

	@Test
	void aNothingFoundIsRemembered() {
		final PickCache cache = new PickCache();
		final CWidgetFilterFunction filter = new Always();
		final RenderWidget[] world = { null };
		final int[] computed = { 0 };
		assertNull(pick(cache, filter, key(3), 1, 1, 1, world, computed));
		assertNull(pick(cache, filter, key(3), 1, 1, 1, world, computed));
		assertEquals(1, computed[0]);
	}

	@Test
	void anyChangeOfWhatAPickReadsAsksAgain() {
		final PickCache cache = new PickCache();
		final CWidgetFilterFunction filter = new Always();
		final RenderWidget[] world = { widget() };
		final int[] computed = { 0 };
		pick(cache, filter, key(1), 5, 2, 10, world, computed);
		assertEquals(1, computed[0]);
		pick(cache, filter, key(1), 6, 2, 10, world, computed);
		pick(cache, filter, key(1), 5, 3, 10, world, computed);
		pick(cache, filter, key(1), 5, 2, 11, world, computed);
		pick(cache, new Always(), key(1), 5, 2, 10, world, computed);
		assertEquals(5, computed[0]);
		for (int i = 0; i < PickCache.KEY_LENGTH; i++) {
			final float[] changed = key(1);
			changed[i] += 0.5f;
			final int before = computed[0];
			pick(cache, filter, changed, 5, 2, 10, world, computed);
			assertEquals(before + 1, computed[0], "element " + i);
		}
	}

	@Test
	void aFilterWithStateIsNeverCached() {
		final CWidgetFilterFunction stateful = unit -> true;
		assertFalse(PickCache.isCacheable(stateful));
		assertTrue(PickCache.isCacheable(CWidgetFilterFunction.ACCEPT_ALL));
		assertTrue(PickCache.isCacheable(new Always()));
		assertFalse(PickCache.isCacheable(CWidgetFilterFunction.ACCEPT_ALL_LIVING));
		final PickCache cache = new PickCache();
		final RenderWidget[] world = { widget() };
		final int[] computed = { 0 };
		pick(cache, stateful, key(1), 1, 1, 1, world, computed);
		pick(cache, stateful, key(1), 1, 1, 1, world, computed);
		assertEquals(2, computed[0]);
	}

	/**
	 * Random picks over a world that changes only when the frame advances give, cached, what a fresh pick gives every
	 * time, whatever the mix of points, filters and frames.
	 */
	@Test
	void cachedAnswersEqualFreshAnswers() {
		final Random random = new Random(7);
		final PickCache cache = new PickCache();
		final CWidgetFilterFunction[] filters = { new Always(), new Always(), CWidgetFilterFunction.ACCEPT_ALL,
				unit -> true };
		final RenderWidget[] world = new RenderWidget[7];
		for (int i = 0; i < world.length; i++) {
			world[i] = (i % 3) == 0 ? null : widget();
		}
		int frame = 0;
		int version = 0;
		int size = 100;
		final float[][] points = { key(0), key(1), key(2), key(3), key(4), key(5) };
		final int[] computed = { 0 };
		final int[] fresh = { 0 };
		for (int n = 0; n < 20000; n++) {
			if (random.nextInt(8) == 0) {
				frame++;
				for (int i = 0; i < world.length; i++) {
					world[i] = random.nextInt(3) == 0 ? null : widget();
				}
				if (random.nextBoolean()) {
					version++;
					size += random.nextInt(3) - 1;
				}
			}
			final CWidgetFilterFunction filter = filters[random.nextInt(filters.length)];
			final float[] key = points[random.nextInt(points.length)];
			final RenderWidget cached = pick(cache, filter, key, frame, version, size, world, computed);
			assertSame(world[(int) key[0] % world.length], cached);
			fresh[0]++;
		}
		assertTrue(computed[0] < fresh[0], "the cache saved nothing: " + computed[0] + " of " + fresh[0]);
	}
}
