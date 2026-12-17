package com.etheller.warsmash.parsers.jass;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;

import org.junit.jupiter.api.Test;

import com.etheller.warsmash.parsers.fdf.frames.SimpleFrame;
import com.etheller.warsmash.parsers.jass.FrameReadCache.Capture;
import com.etheller.warsmash.parsers.jass.FrameReadCache.State;

class FrameReadCacheTest {
	private final FrameReadCache cache = new FrameReadCache();
	private final SimpleFrame root = new SimpleFrame("Root", null);
	private final SimpleFrame a = new SimpleFrame("A", this.root);
	private final SimpleFrame b = new SimpleFrame("B", this.root);
	private final SimpleFrame c = new SimpleFrame("C", this.a);

	FrameReadCacheTest() {
		this.root.add(this.a);
		this.root.add(this.b);
		this.a.add(this.c);
	}

	private void read(final SimpleFrame frame) {
		this.cache.install(this.cache.capture(frame));
	}

	@Test
	void aFrameIsKeptWithTheFramesUnderIt() {
		assertNull(this.cache.lookup(this.root));
		read(this.root);
		final State state = this.cache.lookup(this.root);
		assertNotNull(state);
		assertEquals(List.of(this.a, this.b), state.children);
		assertNull(state.parent);
		assertTrue(state.visible);
		assertEquals("Root", state.name);
		assertSame(this.a, this.cache.lookup(this.c).parent);
		assertEquals(List.of(this.c), this.cache.lookup(this.a).children);
	}

	@Test
	void theKeptChildrenCannotBeChanged() {
		read(this.root);
		assertThrows(UnsupportedOperationException.class, () -> this.cache.lookup(this.root).children.clear());
	}

	@Test
	void hidingAFrameDropsItsCopyOnly() {
		read(this.root);
		this.a.setVisible(false);
		assertNull(this.cache.lookup(this.a));
		assertNotNull(this.cache.lookup(this.b));
		read(this.a);
		assertFalse(this.cache.lookup(this.a).visible);
		this.a.setScriptHidden(true);
		this.a.setVisible(true);
		assertNull(this.cache.lookup(this.a));
		read(this.a);
		assertFalse(this.cache.lookup(this.a).visible);
	}

	@Test
	void changingTheChildrenDropsTheOwnersCopy() {
		read(this.root);
		final SimpleFrame d = new SimpleFrame("D", this.root);
		this.root.add(d);
		assertNull(this.cache.lookup(this.root));
		read(this.root);
		assertEquals(List.of(this.a, this.b, d), this.cache.lookup(this.root).children);
		this.root.remove(this.b);
		assertNull(this.cache.lookup(this.root));
		read(this.root);
		assertEquals(List.of(this.a, d), this.cache.lookup(this.root).children);
		this.root.add(0, this.b);
		assertNull(this.cache.lookup(this.root));
		assertNotNull(this.cache.lookup(this.a));
	}

	@Test
	void aNewParentDropsTheFramesCopy() {
		read(this.root);
		this.c.setParent(this.b);
		assertNull(this.cache.lookup(this.c));
		read(this.c);
		assertSame(this.b, this.cache.lookup(this.c).parent);
	}

	@Test
	void aCopyReadBeforeAChangeIsNotKept() {
		final List<Capture> captures = this.cache.capture(this.root);
		this.a.setVisible(false);
		this.cache.install(captures);
		assertNull(this.cache.lookup(this.a));
		assertNotNull(this.cache.lookup(this.root));
	}

	@Test
	void namesAreKeptForTheEpochTheyWereFoundAt() {
		assertNull(this.cache.named("A", 7, 3));
		this.cache.putNamed("A", 7, 3, this.a);
		assertSame(this.a, this.cache.named("A", 7, 3).frame);
		assertNull(this.cache.named("A", 7, 4));
		assertNull(this.cache.named("A", 0, 3));
		this.cache.putNamed("None", 0, 5, null);
		assertNotNull(this.cache.named("None", 0, 5));
		assertNull(this.cache.named("None", 0, 5).frame);
	}

	@Test
	void aCreationKeepsTheFramesAndTheNamesItMade() {
		final FrameReadCache.Fresh fresh = new FrameReadCache.Fresh();
		fresh.captures.addAll(this.cache.capture(this.a));
		fresh.captures.add(this.cache.captureOne(this.root));
		fresh.named("C", 7, 2, this.c);
		this.cache.install(fresh);
		assertSame(this.c, this.cache.named("C", 7, 2).frame);
		assertNotNull(this.cache.lookup(this.c));
		assertEquals(List.of(this.a, this.b), this.cache.lookup(this.root).children);
	}

	@Test
	void aForgottenFrameLeavesNoCopyAndNoNameLookup() {
		read(this.root);
		this.cache.putNamed("A", 0, 1, this.a);
		this.cache.putNamed("B", 0, 1, this.b);
		this.cache.forget(this.a);
		assertNull(this.cache.lookup(this.a));
		assertNull(this.cache.named("A", 0, 1));
		assertNotNull(this.cache.named("B", 0, 1));
		assertNotNull(this.cache.lookup(this.b));
	}
}
