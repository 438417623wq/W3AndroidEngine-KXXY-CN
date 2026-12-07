package com.etheller.warsmash.viewer5.handlers.w3x.ui;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.List;

import org.junit.jupiter.api.Test;

class HeroStickTest {
	private final List<String> orders = new ArrayList<>();
	private boolean busy;
	private final HeroStick stick = new HeroStick(new HeroStick.Orders() {
		@Override
		public void move(final float x, final float y) {
			HeroStickTest.this.orders.add("move " + Math.round(x) + "," + Math.round(y));
		}

		@Override
		public void stop() {
			HeroStickTest.this.orders.add("stop");
		}

		@Override
		public boolean busy() {
			return HeroStickTest.this.busy;
		}

		@Override
		public void letGoWhileBusy() {
			HeroStickTest.this.orders.add("let go while busy");
		}
	});

	@Test
	void theFirstLeanMovesTheHeroAheadInThatDirection() {
		this.stick.update(1000, 1, 0, 100, 200);
		assertEquals(List.of("move " + Math.round(100 + HeroStick.LOOKAHEAD) + ",200"), this.orders);
		assertTrue(this.stick.isMoving());
	}

	@Test
	void theDirectionIsNormalizedWhateverTheLengthOfTheLean() {
		this.stick.update(1000, 0, 5, 0, 0);
		assertEquals(List.of("move 0," + Math.round(HeroStick.LOOKAHEAD)), this.orders);
	}

	@Test
	void aSteadyLeanGivesNoNewOrderEveryFrameButOneWhenTheLastAges() {
		this.stick.update(1000, 1, 0, 0, 0);
		for (long t = 1016; t < 1270; t += 16) {
			this.stick.update(t, 1, 0, 5, 0);
		}
		assertEquals(1, this.orders.size());
		this.stick.update(1000 + HeroStick.REISSUE_MS, 1, 0, 90, 0);
		assertEquals(2, this.orders.size());
	}

	@Test
	void aSmallTurnGivesNoOrderAndALargerOneDoes() {
		this.stick.update(1000, 1, 0, 0, 0);
		final double small = Math.toRadians(10);
		this.stick.update(1050, (float) Math.cos(small), (float) Math.sin(small), 0, 0);
		assertEquals(1, this.orders.size());
		final double big = Math.toRadians(20);
		this.stick.update(1150, (float) Math.cos(big), (float) Math.sin(big), 0, 0);
		assertEquals(2, this.orders.size());
	}

	@Test
	void aWildlyWaggedStickStaysUnderTheOrderRateOfAHumanClicker() {
		// 60 frames a second for ten seconds, the finger circling fast: never faster than the minimum gap.
		for (int frame = 0; frame < 600; frame++) {
			final double angle = frame * 0.35;
			this.stick.update(1000 + (frame * 16L), (float) Math.cos(angle), (float) Math.sin(angle), 0, 0);
		}
		assertTrue(this.orders.size() <= (10000 / HeroStick.MIN_GAP_MS) + 1, "orders: " + this.orders.size());
	}

	@Test
	void aSteadyLeanOverTenSecondsGivesAboutThreeOrdersASecond() {
		for (int frame = 0; frame < 625; frame++) {
			this.stick.update(1000 + (frame * 16L), 0, 1, 0, 0);
		}
		assertTrue(this.orders.size() >= 30 && this.orders.size() <= 40, "orders: " + this.orders.size());
	}

	@Test
	void comingBackToTheMiddleOrLettingGoStopsTheHeroOnce() {
		this.stick.update(1000, 1, 0, 0, 0);
		this.stick.update(1100, 0, 0, 0, 0);
		assertEquals(List.of("move " + Math.round(HeroStick.LOOKAHEAD) + ",0", "stop"), this.orders);
		this.stick.release();
		this.stick.update(1200, 0, 0, 0, 0);
		assertEquals(2, this.orders.size());
		assertFalse(this.stick.isMoving());
	}

	@Test
	void aStickThatNeverMovedGivesNoStop() {
		this.stick.release();
		assertEquals(List.of(), this.orders);
	}

	@Test
	void leaningAgainAfterAStopMovesAtOnce() {
		this.stick.update(1000, 1, 0, 0, 0);
		this.stick.release();
		this.stick.update(1010, 1, 0, 0, 0);
		assertEquals(3, this.orders.size());
	}

	/** A spell picked with the other finger while the stick drives: no move order cuts its cast, steady as the lean is. */
	@Test
	void aSpellGivenWhileTheStickDrivesIsNotCutByTheNextMoveOrder() {
		this.stick.update(1000, 1, 0, 0, 0);
		this.busy = true;
		for (long t = 1016; t < 3000; t += 16) {
			final double wobble = Math.toRadians(25 * Math.sin(t / 100.0));
			this.stick.update(t, (float) Math.cos(wobble), (float) Math.sin(wobble), 50, 0);
		}
		assertEquals(1, this.orders.size(), "orders: " + this.orders);
		this.busy = false;
		this.stick.update(3016, 1, 0, 400, 0);
		assertEquals(List.of("move " + Math.round(HeroStick.LOOKAHEAD) + ",0",
				"move " + Math.round(400 + HeroStick.LOOKAHEAD) + ",0"), this.orders, "the stick takes the hero back");
	}

	@Test
	void aClearTurnOfTheStickTakesTheHeroAwayFromTheOtherOrder() {
		this.stick.update(1000, 1, 0, 0, 0);
		this.busy = true;
		this.stick.update(1200, 0, 1, 0, 0);
		assertEquals(List.of("move " + Math.round(HeroStick.LOOKAHEAD) + ",0", "move 0," + Math.round(HeroStick.LOOKAHEAD)),
				this.orders);
	}

	@Test
	void lettingGoInTheMiddleOfTheOtherOrderGivesNoStop() {
		this.stick.update(1000, 1, 0, 0, 0);
		this.busy = true;
		this.stick.release();
		assertEquals("let go while busy", this.orders.get(this.orders.size() - 1));
		assertFalse(this.orders.contains("stop"));
		assertFalse(this.stick.isMoving());
		this.stick.update(1300, 1, 0, 0, 0);
		assertEquals(3, this.orders.size(), "a new lean moves at once, as always");
	}
}
