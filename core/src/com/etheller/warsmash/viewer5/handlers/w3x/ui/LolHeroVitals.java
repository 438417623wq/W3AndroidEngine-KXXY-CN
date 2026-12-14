package com.etheller.warsmash.viewer5.handlers.w3x.ui;

import com.etheller.warsmash.viewer5.handlers.w3x.simulation.CUnit;

/** One sample per presented frame. The two LOL bars must agree even during a rapid hero swap. */
final class LolHeroVitals {
	private static final float HOLD = 0.15f;
	private static final float FALL = 0.40f;
	static final float HEAL_TIME = 0.82f;
	CUnit hero;
	float hp, trail, mana, healTime;
	int maximum, maxMana;
	String hpText, manaText, shortHp, shortMana, percent, healText;
	private float life, trailStart, trailTime;
	private int hpNumber, manaNumber, healing, pct;

	static boolean eligible(final CUnit unit, final int localPlayer) {
		return unit != null && unit.getPlayerIndex() == localPlayer && !unit.isRemovedFromGame()
				&& unit.isHero() && !unit.isIllusion();
	}

	void clear() {
		this.hero = null;
		this.healTime = this.trailTime = 0f;
	}

	void sample(final CUnit unit, final float dt) {
		update(unit, unit.isDead() ? 0f : unit.getLife(), unit.getMaximumLife(), unit.getMana(), unit.getMaximumMana(), dt);
	}

	private static float bounded(final float value, final int max) {
		return Float.isFinite(value) ? Math.max(0f, Math.min(value, max)) : 0f;
	}

	void update(final CUnit unit, final float current, final int max, final float mp, final int mpMax, final float dt) {
		final float next = bounded(current, max);
		final float fraction = next / Math.max(1, max);
		final boolean reset = unit != this.hero || max != this.maximum || this.life <= 0 || next <= 0;
		final float elapsed = Float.isFinite(dt) ? Math.max(0f, dt) : 0f;
		this.healTime = Math.max(0f, this.healTime - elapsed);
		this.trailTime = Math.max(0f, this.trailTime - elapsed);
		if (reset) {
			this.healTime = this.trailTime = 0f;
		}
		else if (next < this.life) {
			// Tiny periodic drains must not hold the gold trail open forever.
			if (this.trailTime <= 0 || this.hp - fraction >= 0.005f) {
				this.trailStart = Math.max(this.trail, this.hp);
				this.trailTime = HOLD + FALL;
			}
			this.healTime = 0f;
		}
		else if (next - this.life >= Math.max(1f, max * 0.001f)) {
			// Ignore passive regeneration noise. Merge closely spaced pulses into one readable number.
			final int gain = Math.round(next - this.life);
			this.healing = this.healTime > HEAL_TIME - 0.18f ? this.healing + gain : gain;
			this.healText = "+" + compact(this.healing);
			this.healTime = HEAL_TIME;
			this.trailTime = 0f;
		}
		final float remaining = Math.min(1f, this.trailTime / FALL);
		this.trail = fraction + Math.max(0f, this.trailStart - fraction) * remaining * remaining;
		this.life = next;
		this.hp = fraction;
		this.hero = unit;
		final float manaValue = bounded(mp, mpMax);
		this.mana = manaValue / Math.max(1, mpMax);
		final int hpInt = Math.min(Math.max(0, max), Math.round(next));
		final int mpInt = Math.min(Math.max(0, mpMax), Math.round(manaValue));
		if (this.hpText == null || hpInt != this.hpNumber || max != this.maximum) {
			this.hpNumber = hpInt;
			this.maximum = max;
			this.hpText = hpInt + " / " + Math.max(0, max);
			this.shortHp = compact(hpInt) + "/" + compact(max);
		}
		if (this.manaText == null || mpInt != this.manaNumber || mpMax != this.maxMana) {
			this.manaNumber = mpInt;
			this.maxMana = mpMax;
			this.manaText = mpInt + " / " + Math.max(0, mpMax);
			this.shortMana = compact(mpInt) + "/" + compact(mpMax);
		}
		final int percentage = fraction > 0f ? Math.max(1, (int) (fraction * 100f)) : 0;
		if (this.percent == null || this.pct != percentage) {
			this.pct = percentage;
			this.percent = percentage + "%";
		}
	}

	static String compact(final int n) {
		if (n < 10000) return Integer.toString(Math.max(0, n));
		final boolean large = n >= 100000000;
		final int divisor = large ? 100000000 : 10000;
		final int tenths = n / (divisor / 10);
		return (tenths / 10) + (tenths % 10 == 0 ? "" : "." + (tenths % 10)) + (large ? "亿" : "万");
	}

	boolean critical() {
		return this.hp > 0f && this.hp < 0.25f;
	}
}
