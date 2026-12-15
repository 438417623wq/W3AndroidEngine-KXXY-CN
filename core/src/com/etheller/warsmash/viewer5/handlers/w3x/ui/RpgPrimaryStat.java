package com.etheller.warsmash.viewer5.handlers.w3x.ui;

import com.etheller.warsmash.viewer5.handlers.w3x.simulation.CUnit;
import com.etheller.warsmash.viewer5.handlers.w3x.simulation.abilities.hero.CPrimaryAttribute;

/** The highlight follows the displayed hero, not whichever of the three numbers is largest. */
final class RpgPrimaryStat {
	private static final long NOTICE_NANOS = 1_000_000_000L;
	private CUnit hero;
	private CPrimaryAttribute primary;
	private long changedAt;

	void show(final CUnit shown, final long now) {
		final CUnit next = (shown != null && shown.getHeroData() != null) ? shown : null;
		final CPrimaryAttribute attribute = next == null ? null : next.getUnitType().getPrimaryAttribute();
		if (next != this.hero || attribute != this.primary) {
			this.hero = next;
			this.primary = attribute;
			this.changedAt = now;
		}
	}

	boolean marks(final CPrimaryAttribute attribute) {
		return this.primary == attribute;
	}

	float noticeRemaining(final long now) {
		return this.primary == null ? 0f : Math.max(0f, 1f - (float) (now - this.changedAt) / NOTICE_NANOS);
	}
}
