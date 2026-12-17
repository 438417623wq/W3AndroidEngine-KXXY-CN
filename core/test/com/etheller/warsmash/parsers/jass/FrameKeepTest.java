package com.etheller.warsmash.parsers.jass;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.IdentityHashMap;
import java.util.Set;
import java.util.concurrent.CopyOnWriteArrayList;

import org.junit.jupiter.api.Test;

import com.etheller.warsmash.parsers.fdf.frames.SimpleFrame;
import com.etheller.warsmash.parsers.fdf.frames.UIFrame;

class FrameKeepTest {
	private final FrameKeep keep = new FrameKeep();

	private static Set<UIFrame> treeOf(final UIFrame root) {
		final Set<UIFrame> tree = java.util.Collections.newSetFromMap(new IdentityHashMap<>());
		FrameKeep.collect(root, tree);
		return tree;
	}

	private void keepEverything(final UIFrame frame, final UIFrame tooltip) {
		final int id = this.keep.idOf(frame);
		this.keep.registrations.put(id, new CopyOnWriteArrayList<>());
		this.keep.scriptFrames.add(frame);
		this.keep.tooltips.put(frame, tooltip);
		this.keep.textSizeLimits.put(frame, 5);
		this.keep.ranges.put(frame, new float[] { 0, 1, 1 });
		this.keep.layoutDirty.add(frame);
		this.keep.hiddenByScript.add(frame);
	}

	private boolean nothingKept() {
		return this.keep.frameIds.isEmpty() && this.keep.registrations.isEmpty() && this.keep.scriptFrames.isEmpty()
				&& this.keep.tooltips.isEmpty() && this.keep.textSizeLimits.isEmpty() && this.keep.ranges.isEmpty()
				&& this.keep.layoutDirty.isEmpty() && this.keep.hiddenByScript.isEmpty();
	}

	@Test
	void aTreeIsForgottenWithEveryFrameUnderIt() {
		for (int round = 0; round < 1000; round++) {
			final SimpleFrame root = new SimpleFrame("Root", null);
			final SimpleFrame a = new SimpleFrame("A", root);
			final SimpleFrame b = new SimpleFrame("B", a);
			root.add(a);
			a.add(b);
			keepEverything(root, a);
			keepEverything(a, b);
			keepEverything(b, root);
			assertEquals(3, treeOf(root).size());
			this.keep.forget(treeOf(root));
			assertTrue(nothingKept());
		}
		assertNull(this.keep.frameOf(1));
		assertEquals(3000, this.keep.frames.size());
		assertTrue(this.keep.frames.stream().allMatch(java.util.Objects::isNull));
	}

	@Test
	void aTooltipThatIsDestroyedLeavesItsFrameTheOtherWay() {
		final SimpleFrame owner = new SimpleFrame("Owner", null);
		final SimpleFrame tip = new SimpleFrame("Tip", null);
		keepEverything(owner, tip);
		final Set<UIFrame> gone = treeOf(tip);
		this.keep.forget(gone);
		assertTrue(this.keep.tooltips.isEmpty());
		assertNotNull(this.keep.frameOf(this.keep.knownId(owner)));
		assertEquals(1, this.keep.frameIds.size());
	}

	@Test
	void forgettingTwiceChangesNothing() {
		final SimpleFrame root = new SimpleFrame("Root", null);
		keepEverything(root, root);
		final Set<UIFrame> tree = treeOf(root);
		this.keep.forget(tree);
		this.keep.forget(new ArrayList<>(tree));
		assertTrue(nothingKept());
	}

	@Test
	void aFrameKnownAgainGetsANewNumber() {
		final SimpleFrame root = new SimpleFrame("Root", null);
		final int first = this.keep.idOf(root);
		this.keep.forget(treeOf(root));
		assertNull(this.keep.knownId(root));
		assertEquals(first + 1, this.keep.idOf(root));
		assertNull(this.keep.frameOf(first));
	}
}
