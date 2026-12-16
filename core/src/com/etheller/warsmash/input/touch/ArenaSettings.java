package com.etheller.warsmash.input.touch;

import java.util.function.Function;

import com.etheller.warsmash.units.Element;

/** One immutable set of the Hero Arena settings, as the game reads them from the [Touch] section. */
public final class ArenaSettings {
	public static final ArenaSettings DEFAULTS = parse(key -> "");

	private final int[] values;

	private ArenaSettings(final int[] values) {
		this.values = values;
	}

	/** @param stored the stored text of a [Touch] key, empty when the file leaves it out */
	public static ArenaSettings parse(final Function<String, String> stored) {
		final ArenaSetting[] all = ArenaSetting.values();
		final int[] values = new int[all.length];
		for (final ArenaSetting setting : all) {
			values[setting.ordinal()] = setting.parse(stored.apply(setting.key));
		}
		return new ArenaSettings(values);
	}

	public static ArenaSettings fromIni(final Element touch) {
		return touch == null ? DEFAULTS : parse(touch::getField);
	}

	public int value(final ArenaSetting setting) {
		return this.values[setting.ordinal()];
	}

	public boolean on(final ArenaSetting setting) {
		return this.values[setting.ordinal()] != 0;
	}

	/** A copy with one setting changed. */
	public ArenaSettings with(final ArenaSetting setting, final int value) {
		final int[] changed = this.values.clone();
		changed[setting.ordinal()] = setting.check ? (value != 0 ? 1 : 0) : setting.clamp(value);
		return new ArenaSettings(changed);
	}

	/** Whether a setting is in force: it is on, and so is its master. */
	public boolean active(final ArenaSetting setting) {
		return on(setting) && ((setting.master == null) || on(setting.master));
	}

	public float followScale() {
		return value(ArenaSetting.FOLLOW_DISTANCE) / 100f;
	}

	public float cameraSeconds() {
		return value(ArenaSetting.CAMERA_SMOOTH_MS) / 1000f;
	}

	public float attackReachScale() {
		return value(ArenaSetting.ATTACK_REACH_PCT) / 100f;
	}

	public long doubleTapMs() {
		return value(ArenaSetting.DOUBLE_TAP_MS);
	}

	public long buttonTapMs() {
		return value(ArenaSetting.BUTTON_TAP_MS);
	}

	public long buttonHoldMs() {
		return value(ArenaSetting.BUTTON_HOLD_MS);
	}

	public long stickTapMs() {
		return value(ArenaSetting.STICK_TAP_MS);
	}

	public float stickDeadZone() {
		return value(ArenaSetting.STICK_DEAD_ZONE) / 100f;
	}

	@Override
	public boolean equals(final Object other) {
		return (other instanceof ArenaSettings) && java.util.Arrays.equals(this.values, ((ArenaSettings) other).values);
	}

	@Override
	public int hashCode() {
		return java.util.Arrays.hashCode(this.values);
	}
}
