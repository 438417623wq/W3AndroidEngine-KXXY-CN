package com.etheller.warsmash.viewer5.handlers.w3x.ui;

import static org.junit.jupiter.api.Assertions.*;

import java.util.List;
import org.junit.jupiter.api.Test;
import com.etheller.warsmash.testing.RpgAttackFixture;
import com.etheller.warsmash.testing.TestObjects;
import com.etheller.warsmash.viewer5.handlers.w3x.simulation.abilities.hero.CAbilityHero;
import com.etheller.warsmash.viewer5.handlers.w3x.simulation.abilities.hero.CPrimaryAttribute;

class RpgPrimaryStatTest {
	@Test void everyPrimaryMarksExactlyOneColumnAndDoesNotReadAttributeTotals() {
		final var hud = new RpgPrimaryStat();
		for (final var primary : CPrimaryAttribute.values()) {
			final var unit = RpgAttackFixture.makeUnit(1, 0);
			TestObjects.set(unit, "abilities", List.of(TestObjects.allocate(CAbilityHero.class)));
			TestObjects.set(unit.getUnitType(), "primaryAttribute", primary);
			hud.show(unit, 0);
			for (final var column : CPrimaryAttribute.values()) assertEquals(column == primary, hud.marks(column));
		}
	}

	@Test void noticeFadesOnceAndResetsOnHeroFormOrNonHeroSelection() {
		final var hud = new RpgPrimaryStat();
		final var hero = RpgAttackFixture.makeUnit(1, 0);
		final var next = RpgAttackFixture.makeUnit(2, 0);
		final var shop = RpgAttackFixture.makeUnit(3, 0);
		TestObjects.set(shop, "abilities", List.of());
		for (final var unit : List.of(hero, next)) {
			TestObjects.set(unit, "abilities", List.of(TestObjects.allocate(CAbilityHero.class)));
			TestObjects.set(unit.getUnitType(), "primaryAttribute", CPrimaryAttribute.INTELLIGENCE);
		}
		hud.show(hero, 0);
		hud.show(hero, 500_000_000L);
		assertEquals(0.5f, hud.noticeRemaining(500_000_000L));
		assertEquals(0f, hud.noticeRemaining(2_000_000_000L));
		hud.show(next, 2_000_000_000L);
		assertEquals(1f, hud.noticeRemaining(2_000_000_000L));
		TestObjects.set(next.getUnitType(), "primaryAttribute", CPrimaryAttribute.AGILITY);
		hud.show(next, 3_000_000_000L);
		assertTrue(hud.marks(CPrimaryAttribute.AGILITY));
		assertEquals(1f, hud.noticeRemaining(3_000_000_000L));
		hud.show(shop, 3_100_000_000L);
		assertFalse(hud.marks(CPrimaryAttribute.AGILITY));
		assertEquals(0f, hud.noticeRemaining(3_100_000_000L));
	}
}
