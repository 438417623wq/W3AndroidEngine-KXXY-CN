package com.etheller.warsmash.lan.hall;

import java.util.Objects;

/** One device on the hall, with separate native route estimates and end-to-end probe results. */
public final class HallMember {
	public static final long MEASUREMENT_STALE_MS = 5000;

	private final String name;
	private final String address;
	private final boolean self;
	private final boolean direct;
	private final int latencyMs;
	private final String transport;
	private final int measuredRttMs;
	private final int measuredP95Ms;
	private final int measuredJitterMs;
	private final int measuredLossPercent;
	private final long measuredAtMillis;

	/** Backwards-compatible constructor: this latency is a native estimate, never a measured game RTT. */
	public HallMember(final String name, final String address, final boolean self, final boolean direct,
			final int latencyMs) {
		this(name, address, self, direct, latencyMs, "");
	}

	public HallMember(final String name, final String address, final boolean self, final boolean direct,
			final int latencyMs, final String transport) {
		this(name, address, self, direct, latencyMs, transport, -1, -1, -1, -1, 0);
	}

	private HallMember(final String name, final String address, final boolean self, final boolean direct,
			final int latencyMs, final String transport, final int measuredRttMs, final int measuredP95Ms,
			final int measuredJitterMs, final int measuredLossPercent, final long measuredAtMillis) {
		this.name = name;
		this.address = address;
		this.self = self;
		this.direct = direct;
		this.latencyMs = latencyMs;
		this.transport = transport == null ? "" : transport;
		this.measuredRttMs = measuredRttMs;
		this.measuredP95Ms = measuredP95Ms;
		this.measuredJitterMs = measuredJitterMs;
		this.measuredLossPercent = measuredLossPercent;
		this.measuredAtMillis = measuredAtMillis;
	}

	public String name() { return this.name; }
	public String address() { return this.address; }
	public boolean self() { return this.self; }
	/** Whether the latency-first route is direct; false also covers an unknown route. */
	public boolean direct() { return this.direct; }
	/** EasyTier's route/link estimate in milliseconds, or -1 when unknown. */
	public int latencyMs() { return this.latencyMs; }
	/** Observed transport to the selected next hop; empty when unavailable or ambiguous. */
	public String transport() { return this.transport; }

	/** Median RTT of successful virtual-IP echoes in the recent sample window, or -1. */
	public int measuredRttMs() { return measurementFresh() ? this.measuredRttMs : -1; }
	public int measuredP95Ms() { return measurementFresh() ? this.measuredP95Ms : -1; }
	/** Mean absolute difference between consecutive successful RTTs, or -1 with fewer than two. */
	public int measuredJitterMs() { return measurementFresh() ? this.measuredJitterMs : -1; }
	/** Percentage of completed probes that timed out; -1 until any probe has completed. */
	public int measuredLossPercent() { return measurementFresh() ? this.measuredLossPercent : -1; }
	/** Wall-clock time of the latest completed probe (including a timeout), or zero. */
	public long measuredAtMillis() { return this.measuredAtMillis; }
	public boolean measurementFresh() {
		final long age = System.currentTimeMillis() - this.measuredAtMillis;
		return this.measuredAtMillis > 0 && age >= 0 && age <= MEASUREMENT_STALE_MS;
	}

	public HallMember withMeasurement(final int medianMs, final int p95Ms, final int jitterMs,
			final int lossPercent, final long atMillis) {
		return new HallMember(this.name, this.address, this.self, this.direct, this.latencyMs, this.transport,
				medianMs, p95Ms, jitterMs, lossPercent, atMillis);
	}

	@Override
	public boolean equals(final Object other) {
		if (!(other instanceof HallMember)) { return false; }
		final HallMember that = (HallMember) other;
		return this.self == that.self && this.direct == that.direct && this.latencyMs == that.latencyMs
				&& this.measuredRttMs == that.measuredRttMs && this.measuredP95Ms == that.measuredP95Ms
				&& this.measuredJitterMs == that.measuredJitterMs && this.measuredLossPercent == that.measuredLossPercent
				&& this.measuredAtMillis == that.measuredAtMillis && this.name.equals(that.name)
				&& this.address.equals(that.address) && this.transport.equals(that.transport);
	}

	@Override
	public int hashCode() {
		return Objects.hash(this.name, this.address, this.self, this.direct, this.latencyMs, this.transport,
				this.measuredRttMs, this.measuredP95Ms, this.measuredJitterMs, this.measuredLossPercent,
				this.measuredAtMillis);
	}
}
