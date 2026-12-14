package com.etheller.warsmash.viewer5.handlers.w3x.simulation.abilities.skills.neutral.creeps;

import java.util.Arrays;

import com.etheller.warsmash.viewer5.handlers.w3x.save.SavedTransient;
import com.etheller.warsmash.viewer5.handlers.w3x.simulation.CUnit;

/**
 * The enemies a fighting creep saw in reach of its opening spell at its last look, as the handles of those units in
 * ascending order. Any number fit; the two arrays are kept between looks.
 */
public final class ArrivalWatch {
	private static final int INITIAL_CAPACITY = 16;

	private boolean started;
	private int count;
	private int[] seen = new int[INITIAL_CAPACITY];

	@SavedTransient
	private int[] next;
	@SavedTransient
	private int nextCount;
	@SavedTransient
	CUnit best;
	@SavedTransient
	double bestDistance;

	/** Whether a look was made in the fight: before the first look nothing counts as arrived. */
	public boolean isStarted() {
		return this.started;
	}

	/** The fight is over: the next one starts with a look that only remembers. */
	public void reset() {
		this.started = false;
		this.count = 0;
	}

	public int size() {
		return this.count;
	}

	public void beginLook() {
		this.nextCount = 0;
		this.best = null;
		this.bestDistance = 0;
		if (this.next == null) {
			this.next = new int[Math.max(INITIAL_CAPACITY, this.seen.length)];
		}
	}

	/** An enemy in reach at this look. */
	public void record(final int handleId) {
		if (this.nextCount == this.next.length) {
			this.next = Arrays.copyOf(this.next, this.nextCount * 2);
		}
		this.next[this.nextCount++] = handleId;
	}

	/** Ends the look: what it recorded is what the next look compares with. */
	public void endLook() {
		Arrays.sort(this.next, 0, this.nextCount);
		final int[] before = this.seen;
		this.seen = this.next;
		this.next = before;
		this.count = this.nextCount;
		this.started = true;
		this.best = null;
	}

	/** Whether the unit was in reach at the look before. */
	public boolean wasSeen(final int handleId) {
		return Arrays.binarySearch(this.seen, 0, this.count, handleId) >= 0;
	}
}
