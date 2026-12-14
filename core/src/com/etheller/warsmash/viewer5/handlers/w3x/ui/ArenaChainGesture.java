package com.etheller.warsmash.viewer5.handlers.w3x.ui;

/**
 * The chain gesture of the Hero Arena console: a finger held on a minion's button and dragged off it swipes onto one of
 * the hero's skill buttons that the minions share, and from there onto the target, where letting go has every minion of
 * the button cast the skill. Letting go on the button the finger came from, or on anything that is no target, calls it
 * off. This holds only the rules of the finger's path; the console tells where the finger is and what the skills allow,
 * and does what the outcome says.
 */
final class ArenaChainGesture {
	/** What lies under the finger. */
	enum Over {
		/** The button the gesture started on. */
		SOURCE,
		/** A skill button; the index is given with it. */
		SKILL,
		/** Another part of the console. */
		HUD,
		/** The world, which holds the target. */
		WORLD
	}

	enum Stage {
		IDLE,
		/** The finger is off the button; no skill is chosen, a plain order is aimed. */
		ARMED,
		/** A skill is chosen and the finger looks for its target. */
		TARGET
	}

	/** What letting go does. */
	enum End {
		NONE,
		/** The drag orders the minions to walk or attack, as without the chain. */
		PLAIN,
		CANCEL,
		/** The chosen skill needs no target and was let go of on its button. */
		INSTANT,
		/** The chosen skill goes to the target under the finger. */
		TARGETED
	}

	/** A skill button the finger passes over counts only after it stays this long, or when the finger lets go on it. */
	static final long DWELL_MILLIS = 40;

	private boolean[] offered = new boolean[0];
	private boolean[] ready = new boolean[0];
	private boolean[] instant = new boolean[0];
	private Stage stage = Stage.IDLE;
	private int candidate = -1;
	private long candidateSince;
	private int chosen = -1;
	private boolean onSource;
	private int endSkill = -1;

	/** A gesture begins: the finger left the button it was held on. Every skill is out until it is set. */
	void begin(final int skillCount) {
		if (this.offered.length != skillCount) {
			this.offered = new boolean[skillCount];
			this.ready = new boolean[skillCount];
			this.instant = new boolean[skillCount];
		}
		for (int i = 0; i < skillCount; i++) {
			this.offered[i] = false;
			this.ready[i] = false;
			this.instant[i] = false;
		}
		this.stage = Stage.ARMED;
		this.candidate = -1;
		this.chosen = -1;
		this.onSource = false;
		this.endSkill = -1;
	}

	/**
	 * What the minions have of a skill: whether any of them has it as an ability to cast (offered), whether one of
	 * them could cast it now (ready) and whether it needs no target (instant).
	 */
	void set(final int skill, final boolean offered, final boolean ready, final boolean instant) {
		this.offered[skill] = offered;
		this.ready[skill] = offered && ready;
		this.instant[skill] = offered && instant;
	}

	boolean active() {
		return this.stage != Stage.IDLE;
	}

	Stage stage() {
		return this.stage;
	}

	boolean offered(final int skill) {
		return (skill >= 0) && (skill < this.offered.length) && this.offered[skill];
	}

	boolean ready(final int skill) {
		return (skill >= 0) && (skill < this.ready.length) && this.ready[skill];
	}

	boolean instant(final int skill) {
		return (skill >= 0) && (skill < this.instant.length) && this.instant[skill];
	}

	/** Whether any skill is offered, so that the gesture has anything to show beyond the plain order. */
	boolean anyOffered() {
		for (final boolean value : this.offered) {
			if (value) {
				return true;
			}
		}
		return false;
	}

	/** The skill the finger is over, waiting to be chosen, -1 for none. */
	int candidate() {
		return this.candidate;
	}

	/** The skill chosen, whose target the finger looks for; -1 while none is. */
	int chosen() {
		return this.chosen;
	}

	/** The skill the finger let go on or at, valid after {@link #end}. */
	int endSkill() {
		return this.endSkill;
	}

	/** Whether the finger is back on the button it started from, where letting go calls the gesture off. */
	boolean onSource() {
		return this.onSource;
	}

	/** Where the finger is now; the skill is the index of the skill button for {@link Over#SKILL}. */
	void move(final Over over, final int skill, final long now) {
		if (this.stage == Stage.IDLE) {
			return;
		}
		this.onSource = over == Over.SOURCE;
		switch (over) {
		case SKILL:
			if (offered(skill) && ready(skill)) {
				if (skill != this.candidate) {
					this.candidate = skill;
					this.candidateSince = now;
				}
				// Coming back to a skill takes the choice back: the target is looked for again after leaving it.
				this.stage = Stage.ARMED;
				this.chosen = -1;
			}
			else {
				this.candidate = -1;
			}
			break;
		case SOURCE:
			this.candidate = -1;
			this.stage = Stage.ARMED;
			this.chosen = -1;
			break;
		case WORLD:
			if ((this.stage == Stage.ARMED) && (this.candidate >= 0) && ((now - this.candidateSince) >= DWELL_MILLIS)) {
				this.stage = Stage.TARGET;
				this.chosen = this.candidate;
			}
			this.candidate = -1;
			break;
		default:
			this.candidate = -1;
			break;
		}
	}

	/** The finger lets go. The gesture is over afterwards. */
	End end(final Over over, final int skill) {
		final Stage was = this.stage;
		final int target = this.chosen;
		this.endSkill = -1;
		this.stage = Stage.IDLE;
		this.candidate = -1;
		this.chosen = -1;
		this.onSource = false;
		if (was == Stage.IDLE) {
			return End.NONE;
		}
		switch (over) {
		case SOURCE:
			return End.CANCEL;
		case SKILL:
			if (offered(skill) && ready(skill) && instant(skill)) {
				this.endSkill = skill;
				return End.INSTANT;
			}
			return End.CANCEL;
		case HUD:
			return was == Stage.TARGET ? End.CANCEL : End.PLAIN;
		default:
			if (was == Stage.TARGET) {
				this.endSkill = target;
				return End.TARGETED;
			}
			return End.PLAIN;
		}
	}

	/** Called off from outside, as when the system takes the finger away. */
	void cancel() {
		this.stage = Stage.IDLE;
		this.candidate = -1;
		this.chosen = -1;
		this.onSource = false;
		this.endSkill = -1;
	}
}
