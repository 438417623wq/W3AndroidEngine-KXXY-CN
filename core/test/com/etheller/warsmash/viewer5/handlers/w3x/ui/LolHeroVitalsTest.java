package com.etheller.warsmash.viewer5.handlers.w3x.ui;

import static org.junit.jupiter.api.Assertions.*;

import org.junit.jupiter.api.Test;

import com.etheller.warsmash.input.touch.ControlScheme;
import com.etheller.warsmash.input.touch.RtsOverlayState;
import com.etheller.warsmash.testing.RpgAttackFixture;
import com.etheller.warsmash.testing.TestObjects;
import com.etheller.warsmash.viewer5.handlers.w3x.rendersim.RenderUnit;
import com.etheller.warsmash.viewer5.handlers.w3x.simulation.CUnit;

class LolHeroVitalsTest {
	private final LolHeroVitals v = new LolHeroVitals();
	private final CUnit hero = RpgAttackFixture.makeUnit(1, 0);

	private void life(final float value, final float dt) {
		this.v.update(this.hero, value, 2400, 420, 600, dt);
	}

	@Test void damageUpdatesImmediatelyAndOnlyGoldLingers() {
		life(1872, 0);
		life(1104, 0.01f);
		assertEquals(0.46f, v.hp, 0.0001f);
		assertEquals("1104 / 2400", v.hpText);
		assertEquals("46%", v.percent);
		life(1104, 0.12f);
		assertEquals(0.78f, v.trail, 0.0001f);
		life(1104, 0.11f);
		assertTrue(v.trail > v.hp && v.trail < 0.78f);
		life(1104, 0.33f);
		assertEquals(v.hp, v.trail);
	}

	@Test void repeatedHitsAndPassiveRegenDoNotKeepTheTrailOpen() {
		life(2000, 0);
		life(1300, 0.01f);
		life(1100, 0.10f);
		assertEquals(2000f / 2400, v.trail, 0.0001f);
		for (int i = 1; i <= 13; i++) life(1100 + i, 0.05f);
		assertEquals(v.hp, v.trail);
		assertEquals(0f, v.healTime);
	}

	@Test void healingCancelsGoldAndCombinesShortBursts() {
		life(1800, 0);
		life(800, 0.05f);
		life(1000, 0.05f);
		assertEquals(v.hp, v.trail);
		assertEquals("+200", v.healText);
		life(1010, 0.10f);
		assertEquals("+210", v.healText);
		life(1010, 1f);
		assertEquals(0f, v.healTime);
		life(1020, 0.05f);
		assertEquals("+10", v.healText);
		life(800, 0.05f);
		assertEquals(0f, v.healTime);
	}

	@Test void criticalThresholdAndRevival() {
		life(600, 0);
		assertFalse(v.critical());
		life(599, 0.01f);
		assertTrue(v.critical());
		life(1, 0.01f);
		assertEquals("1%", v.percent);
		life(-7, 0.01f);
		assertFalse(v.critical());
		assertEquals(0f, v.trail);
		life(2400, 0.01f);
		assertEquals(0f, v.healTime);
		assertEquals("100%", v.percent);
	}

	@Test void heroSwitchFormAndReopeningResetTransientEffects() {
		life(2400, 0);
		life(1200, 0.01f);
		v.update(RpgAttackFixture.makeUnit(2, 0), 480, 2400, 0, 0, 0.01f);
		assertEquals(v.hp, v.trail);
		life(1400, 0.01f);
		assertEquals(0f, v.healTime);
		v.update(hero, 1600, 3200, 0, 0, 0.01f);
		assertEquals(0f, v.healTime);
		v.clear();
		assertNull(v.hero);
		v.update(hero, 500, 3200, 0, 0, 0.01f);
		assertEquals(v.hp, v.trail);
	}

	@Test void hugeAndUnavailableResourcesStayBounded() {
		v.update(hero, 1_000_000_000, 2_000_000_000, 100, 0, 0);
		assertEquals("1000000000 / 2000000000", v.hpText);
		assertEquals("10亿/20亿", v.shortHp);
		assertEquals("12.8亿", LolHeroVitals.compact(1283600000));
		assertEquals("20.3万", LolHeroVitals.compact(203987));
		assertEquals(0, v.maxMana);
		assertEquals(0f, v.mana);
		v.update(hero, Float.NaN, 0, Float.NaN, 0, Float.NaN);
		assertEquals(0f, v.hp);
		assertEquals(0f, v.trail);
		v.update(hero, 2800, 2400, 704, 600, 0);
		assertEquals(1f, v.hp);
		assertEquals("600 / 600", v.manaText);
	}

	@Test void onlyTheLocalNonIllusionHeroIsEligible() throws Exception {
		final var unit = RpgAttackFixture.makeUnit(1, 0);
		assertFalse(LolHeroVitals.eligible(unit, 0));
		unit.hero = true;
		final Object state = TestObjects.allocate(CUnit.class.getDeclaredField("illusionState").getType());
		TestObjects.set(unit, "illusionState", state);
		assertTrue(LolHeroVitals.eligible(unit, 0));
		assertFalse(LolHeroVitals.eligible(unit, 1));
		TestObjects.set(state, "illusion", true);
		assertFalse(LolHeroVitals.eligible(unit, 0));
	}

	@Test void onlyLolReplacesTheExactWorldBarAndRespectsTheSwitch() {
		final var ui = TestObjects.allocate(MeleeUI.class);
		final var local = TestObjects.allocate(RenderUnit.class);
		TestObjects.set(local, "simulationUnit", hero);
		final var other = TestObjects.allocate(RenderUnit.class);
		TestObjects.set(other, "simulationUnit", RpgAttackFixture.makeUnit(2, 0));
		final RtsOverlayState state = RtsOverlayState.get();
		final boolean previous = state.healthBars(ControlScheme.CUSTOM);
		try {
			for (final ControlScheme scheme : new ControlScheme[] {ControlScheme.CUSTOM, ControlScheme.RPG}) {
				final var hud = new MeleeUIRpg(ui, scheme);
				final var jade = (LolJadeBars) TestObjects.get(hud, "jade");
				jade.vitals.update(hero, 10, 100, 0, 0, 0);
				state.setHealthBars(ControlScheme.CUSTOM, true);
				assertEquals(scheme == ControlScheme.CUSTOM, hud.takeLolWorldBar(local));
				assertFalse(hud.takeLolWorldBar(other));
				state.setHealthBars(ControlScheme.CUSTOM, false);
				assertFalse(hud.takeLolWorldBar(local));
			}
		}
		finally { state.setHealthBars(ControlScheme.CUSTOM, previous); }
	}
}
