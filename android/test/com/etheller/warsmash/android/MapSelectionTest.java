package com.etheller.warsmash.android;

import static org.junit.Assert.*;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;
import java.util.function.Supplier;
import org.junit.Test;
import com.etheller.warsmash.launcher.GameCatalog.MapDetails;

public class MapSelectionTest {
	private final List<String> reads = new ArrayList<>();
	private Supplier<Boolean> active;
	private Consumer<MapDetails> finish;
	private int displays;
	private final MapSelection page = new MapSelection((path, side, current, done) -> {
		assertEquals(256, side);
		reads.add(path);
		active = current;
		finish = done;
	}, 256, details -> displays++);

	@Test public void fiftyRapidChoicesReadOnlyTheFirstAndLast() {
		for (int i = 1; i <= 50; i++) page.choose(i + ".w3x");
		assertEquals(1, reads.size());
		assertFalse(active.get());
		finish.accept(null);
		assertEquals(0, displays);
		assertEquals("50.w3x", reads.get(1));
		page.choose(new String("50.w3x"));
		assertTrue(active.get());
		finish.accept(null);
		assertEquals(1, displays);
		assertEquals(2, reads.size());
		page.choose("50.w3x"); // retry after failure
		assertEquals(3, reads.size());
	}

	@Test public void leavingDropsTheQueuedChoiceAndLateResult() {
		page.choose("a");
		page.choose("b");
		page.cancel();
		assertFalse(active.get());
		finish.accept(null);
		assertEquals(0, displays);
		assertEquals(1, reads.size());
	}

	@Test public void returningToTheSamePathNeedsAFreshRequest() {
		page.choose("a");
		page.choose("b");
		page.choose("a");
		assertFalse(active.get());
		finish.accept(null);
		assertTrue(active.get());
		assertEquals(2, reads.size());
		assertEquals(0, displays);
	}
}
