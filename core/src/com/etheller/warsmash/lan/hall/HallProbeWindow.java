package com.etheller.warsmash.lan.hall;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

/** Bounded rolling statistics. All expiry/RTT decisions use the caller's monotonic clock. */
final class HallProbeWindow {
	static final long WINDOW_NANOS = 20_000_000_000L;
	static final long RTT_STALE_NANOS = 5_000_000_000L;
	private static final int MAX_SAMPLES = 20;
	private final ArrayDeque<Sample> samples = new ArrayDeque<>();

	private static final class Sample {
		final int rtt;
		final long completedNanos;
		final long wallMillis;
		Sample(final int rtt, final long completedNanos, final long wallMillis) {
			this.rtt = rtt;
			this.completedNanos = completedNanos;
			this.wallMillis = wallMillis;
		}
	}

	void add(final int rtt, final long nowNanos, final long wallMillis) {
		while (this.samples.size() >= MAX_SAMPLES) { this.samples.removeFirst(); }
		this.samples.addLast(new Sample(rtt, nowNanos, wallMillis));
	}

	HallMember apply(final HallMember member, final long nowNanos) {
		while (!this.samples.isEmpty()
				&& nowNanos - this.samples.peekFirst().completedNanos > WINDOW_NANOS) {
			this.samples.removeFirst();
		}
		if (this.samples.isEmpty()) { return member; }
		final List<Integer> rtts = new ArrayList<>();
		int lost = 0;
		int previous = -1;
		long jitterSum = 0;
		int jitterCount = 0;
		for (final Sample sample : this.samples) {
			if (sample.rtt < 0) { lost++; }
			else if (nowNanos - sample.completedNanos <= RTT_STALE_NANOS) {
				rtts.add(sample.rtt);
				if (previous >= 0) {
					jitterSum += Math.abs(sample.rtt - previous);
					jitterCount++;
				}
				previous = sample.rtt;
			}
		}
		final int[] sorted = new int[rtts.size()];
		for (int i = 0; i < sorted.length; i++) { sorted[i] = rtts.get(i); }
		Arrays.sort(sorted);
		final int count = sorted.length;
		final int median = count == 0 ? -1 : (int) (((long) sorted[(count - 1) / 2] + sorted[count / 2]) / 2);
		final int p95 = count == 0 ? -1 : sorted[(int) Math.ceil(count * 0.95) - 1];
		return member.withMeasurement(median, p95, jitterCount == 0 ? -1 : (int) (jitterSum / jitterCount),
				Math.round(100f * lost / this.samples.size()), this.samples.peekLast().wallMillis);
	}
}
