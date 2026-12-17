package com.etheller.warsmash.viewer5.handlers.w3x.ui;

import com.etheller.warsmash.input.touch.ArenaSetting;

/**
 * What a finger on the Attack button of the Hero Arena console asks for. A tap attacks when the finger lifts, so a
 * finger that leaves the button can still turn the press into aiming: let go over the world, it attacks what lies
 * there; brought back onto the button, it cancels. A second tap soon after a tap stops the hero, as S does for last
 * hits: the first tap's attack has started, and the stop cancels its swing.
 */
final class ArenaAttackButton {
	/** How soon after a tap the next press on the button is the second of a double tap, unless the settings say otherwise. */
	static final long DOUBLE_TAP_MILLIS = ArenaSetting.DOUBLE_TAP_MS.fallback;

	enum Act {
		/** Nothing for the game. */
		NONE,
		/** The nearest enemy in reach, or the chosen one: what a tap always did. */
		ATTACK,
		/** Stop, from the second tap of a double tap. */
		STOP,
		/** Let go over the world while aiming: what lies under the finger decides, see {@link #aimed}. */
		AIM,
		/** Let go back on the button after aiming: nothing happens. */
		CANCEL
	}

	/** What a finger let go over the world while aiming asks for. */
	enum Aim {
		ENEMY, DENY, GROUND
	}

	private long doubleTapMillis = DOUBLE_TAP_MILLIS;
	private long lastTapMillis = Long.MIN_VALUE / 2;
	private boolean pressed;
	private boolean stopPress;
	private boolean aiming;

	void setDoubleTapMillis(final long millis) {
		this.doubleTapMillis = millis;
	}

	/** A finger comes down on the button. */
	Act down(final long now) {
		this.pressed = true;
		this.aiming = false;
		if ((now - this.lastTapMillis) <= this.doubleTapMillis) {
			this.lastTapMillis = Long.MIN_VALUE / 2;
			this.stopPress = true;
			return Act.STOP;
		}
		this.stopPress = false;
		return Act.NONE;
	}

	/** The finger moved; whether it is over the button now. Off the button the press aims. */
	void move(final boolean onButton) {
		if (!this.pressed || this.stopPress) {
			return;
		}
		if (!onButton) {
			this.aiming = true;
		}
	}

	/** The finger lifts; whether it is over the button. */
	Act up(final long now, final boolean onButton) {
		if (!this.pressed) {
			return Act.NONE;
		}
		this.pressed = false;
		final boolean wasAiming = this.aiming;
		this.aiming = false;
		if (this.stopPress) {
			this.stopPress = false;
			return Act.NONE;
		}
		if (onButton) {
			if (wasAiming) {
				return Act.CANCEL;
			}
			this.lastTapMillis = now;
			return Act.ATTACK;
		}
		return wasAiming ? Act.AIM : Act.CANCEL;
	}

	/** The finger was taken away, as when the scheme is left. */
	void cancel() {
		this.pressed = false;
		this.aiming = false;
		this.stopPress = false;
	}

	/** Whether the finger is aiming now: off the button since it came down. */
	boolean aiming() {
		return this.pressed && this.aiming;
	}

	/**
	 * What lies under the finger let go while aiming asks for. An enemy is attacked; an ally the Deny button may deny
	 * (see {@link ArenaAttackPick#deniable}) is denied with the same attack order (the game lets a unit attack its
	 * allies with it); anything else, the hero himself, an allied hero or a healthy ally included, makes the hero
	 * attack-move to the point.
	 */
	static Aim aimed(final boolean unitUnder, final boolean self, final boolean enemy, final boolean deniable) {
		if (!unitUnder || self) {
			return Aim.GROUND;
		}
		if (enemy) {
			return Aim.ENEMY;
		}
		return deniable ? Aim.DENY : Aim.GROUND;
	}
}
