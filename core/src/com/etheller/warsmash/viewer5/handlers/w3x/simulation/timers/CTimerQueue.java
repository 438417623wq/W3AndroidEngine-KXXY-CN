package com.etheller.warsmash.viewer5.handlers.w3x.simulation.timers;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.function.Predicate;

/**
 * The running timers, earliest first: by fire tick, then time, then start order, then the order they were queued in.
 * A binary heap; each timer keeps the key it was queued with and its place in the heap, so it is removed without a
 * search and a key changed while it waits does not upset the others.
 */
public final class CTimerQueue {
	private CTimer[] heap = new CTimer[64];
	private int size;
	private long queued;

	public int size() {
		return this.size;
	}

	public boolean isEmpty() {
		return this.size == 0;
	}

	public CTimer peek() {
		return this.size == 0 ? null : this.heap[0];
	}

	public void add(final CTimer timer) {
		timer.queuedTick = timer.getEngineFireTick();
		timer.queuedTime = timer.getQueueTime();
		timer.queuedSequence = timer.getSequence();
		timer.queuedOrder = ++this.queued;
		if (this.size == this.heap.length) {
			this.heap = Arrays.copyOf(this.heap, this.size * 2);
		}
		siftUp(this.size++, timer);
	}

	/** Timers of a queue kept as a sorted list, in that order. */
	public void addInOrder(final List<CTimer> timers) {
		for (final CTimer timer : timers) {
			add(timer);
		}
	}

	public CTimer poll() {
		if (this.size == 0) {
			return null;
		}
		final CTimer first = this.heap[0];
		removeAt(0);
		return first;
	}

	public boolean remove(final CTimer timer) {
		final int index = timer.queueIndex;
		if ((index < 0) || (index >= this.size) || (this.heap[index] != timer)) {
			return false;
		}
		removeAt(index);
		return true;
	}

	public void removeIf(final Predicate<CTimer> filter) {
		int kept = 0;
		for (int i = 0; i < this.size; i++) {
			final CTimer timer = this.heap[i];
			if (!filter.test(timer)) {
				this.heap[kept++] = timer;
			}
		}
		if (kept == this.size) {
			return;
		}
		Arrays.fill(this.heap, kept, this.size, null);
		this.size = kept;
		for (int i = 0; i < kept; i++) {
			this.heap[i].queueIndex = i;
		}
		for (int i = (kept >>> 1) - 1; i >= 0; i--) {
			siftDown(i, this.heap[i]);
		}
	}

	/** The timers in the order they fire. */
	public List<CTimer> inOrder() {
		final CTimer[] copy = Arrays.copyOf(this.heap, this.size);
		Arrays.sort(copy, (a, b) -> before(a, b) ? -1 : (before(b, a) ? 1 : 0));
		return new ArrayList<>(Arrays.asList(copy));
	}

	private void removeAt(final int index) {
		final int last = --this.size;
		final CTimer moved = this.heap[last];
		this.heap[last] = null;
		if (index != last) {
			siftDown(index, moved);
			if (this.heap[index] == moved) {
				siftUp(index, moved);
			}
		}
	}

	private void siftUp(int index, final CTimer timer) {
		final CTimer[] heap = this.heap;
		while (index > 0) {
			final int parent = (index - 1) >>> 1;
			final CTimer above = heap[parent];
			if (!before(timer, above)) {
				break;
			}
			heap[index] = above;
			above.queueIndex = index;
			index = parent;
		}
		heap[index] = timer;
		timer.queueIndex = index;
	}

	private void siftDown(int index, final CTimer timer) {
		final CTimer[] heap = this.heap;
		final int half = this.size >>> 1;
		while (index < half) {
			int child = (index << 1) + 1;
			CTimer below = heap[child];
			final int right = child + 1;
			if ((right < this.size) && before(heap[right], below)) {
				child = right;
				below = heap[child];
			}
			if (!before(below, timer)) {
				break;
			}
			heap[index] = below;
			below.queueIndex = index;
			index = child;
		}
		heap[index] = timer;
		timer.queueIndex = index;
	}

	private static boolean before(final CTimer a, final CTimer b) {
		if (a.queuedTick != b.queuedTick) {
			return a.queuedTick < b.queuedTick;
		}
		if (a.queuedTime != b.queuedTime) {
			return a.queuedTime < b.queuedTime;
		}
		if (a.queuedSequence != b.queuedSequence) {
			return a.queuedSequence < b.queuedSequence;
		}
		return a.queuedOrder < b.queuedOrder;
	}
}
