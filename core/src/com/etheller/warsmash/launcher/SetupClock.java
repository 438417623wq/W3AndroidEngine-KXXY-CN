package com.etheller.warsmash.launcher;

/**
 * The part done that a setup window's bar shows while the work has stages nothing measures (reading a game's indexes,
 * looking through a device): such a stage fills the bar towards a limit the longer it lasts, so that the bar always
 * moves forward and never stands still or runs to and fro, and the measured stage that follows carries it on from there.
 * The part done never goes back while one stage runs.
 */
public final class SetupClock {
	private String key = "";
	private long start;
	private double shown;

	/** Forgets the stage, so that the next one starts from nothing. */
	public synchronized void reset() {
		this.key = "";
		this.shown = 0;
	}

	/**
	 * @param stage names the stage; a different name starts the bar again
	 * @param measured the part of the measured work done, 0 to 1, or below 0 while the work has no measure
	 * @param unmeasured the part of the bar the unmeasured work fills at most, 0 to 1; the measured work fills the rest
	 * @param seconds how long the unmeasured work takes to fill most of that part
	 */
	public synchronized double fraction(final String stage, final double measured, final double unmeasured,
			final double seconds) {
		final long now = System.nanoTime();
		if (!stage.equals(this.key)) {
			this.key = stage;
			this.start = now;
			this.shown = 0;
		}
		final double value;
		if (measured < 0) {
			final double elapsed = (now - this.start) / 1e9;
			value = unmeasured * (1 - Math.exp(-elapsed / Math.max(0.1, seconds)));
		}
		else {
			value = unmeasured + ((1 - unmeasured) * Math.min(1, measured));
		}
		this.shown = Math.min(1, Math.max(this.shown, value));
		return this.shown;
	}
}
