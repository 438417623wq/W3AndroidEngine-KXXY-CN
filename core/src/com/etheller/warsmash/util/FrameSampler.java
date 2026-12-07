package com.etheller.warsmash.util;

/**
 * Frame times of the last second, read twice a second: the average frame, and the worst one of this and the previous
 * half second. Holds no objects, so recording a frame allocates nothing.
 */
public final class FrameSampler {
	private static final long WINDOW_NANOS = 500_000_000L;

	private long last;
	private long windowStart;
	private int frames;
	private long sumNanos;
	private long worstNanos;
	private long previousWorstNanos;

	private float fps;
	private float averageMs;
	private float worstMs;

	/**
	 * Notes a frame drawn.
	 *
	 * @param nowNanos a monotonic clock
	 * @return true when the figures were just renewed
	 */
	public boolean frame(final long nowNanos) {
		if (this.last == 0) {
			this.last = nowNanos;
			this.windowStart = nowNanos;
			return false;
		}
		final long took = nowNanos - this.last;
		this.last = nowNanos;
		this.frames++;
		this.sumNanos += took;
		this.worstNanos = Math.max(this.worstNanos, took);
		final long elapsed = nowNanos - this.windowStart;
		if (elapsed < WINDOW_NANOS) {
			return false;
		}
		this.fps = (this.frames * 1_000_000_000f) / elapsed;
		this.averageMs = (this.sumNanos / (float) this.frames) / 1_000_000f;
		this.worstMs = Math.max(this.worstNanos, this.previousWorstNanos) / 1_000_000f;
		this.previousWorstNanos = this.worstNanos;
		this.windowStart = nowNanos;
		this.frames = 0;
		this.sumNanos = 0;
		this.worstNanos = 0;
		return true;
	}

	/** Forgets the frames noted, for a sampler that was not fed for a while. */
	public void reset() {
		this.last = 0;
		this.frames = 0;
		this.sumNanos = 0;
		this.worstNanos = 0;
		this.previousWorstNanos = 0;
	}

	public float fps() {
		return this.fps;
	}

	public float averageMs() {
		return this.averageMs;
	}

	public float worstMs() {
		return this.worstMs;
	}
}
