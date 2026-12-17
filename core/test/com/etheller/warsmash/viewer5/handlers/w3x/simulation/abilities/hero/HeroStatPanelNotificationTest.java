package com.etheller.warsmash.viewer5.handlers.w3x.simulation.abilities.hero;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.util.ArrayList;
import java.util.EnumSet;
import java.util.List;

import org.junit.jupiter.api.Test;

import com.etheller.warsmash.testing.TestObjects;
import com.etheller.warsmash.util.War3ID;
import com.etheller.warsmash.viewer5.handlers.w3x.simulation.CGameplayConstants;
import com.etheller.warsmash.viewer5.handlers.w3x.simulation.CSimulation;
import com.etheller.warsmash.viewer5.handlers.w3x.simulation.CUnit;
import com.etheller.warsmash.viewer5.handlers.w3x.simulation.CUnitClassification;
import com.etheller.warsmash.viewer5.handlers.w3x.simulation.CUnitType;
import com.etheller.warsmash.viewer5.handlers.w3x.simulation.combat.CTargetType;

class HeroStatPanelNotificationTest {
	private static final class ObservedUnit extends CUnit {
		final List<Float> lifeAtRefresh = new ArrayList<>();

		ObservedUnit(final CUnitType type) {
			super(42, 1, 0f, 0f, 80f, War3ID.fromString("Hpal"), 0f, 30f, 100, 0f, 50, 270, 522, 0, type);
		}

		@Override
		public void internalPublishHeroStatsChanged() {
			super.internalPublishHeroStatsChanged();
			this.lifeAtRefresh.add(getLife());
		}
	}

	@Test
	void scriptSettersPublishAfterDerivingStatsButDoNotRefreshAgainForTheSameBase() {
		final CGameplayConstants constants = TestObjects.allocate(CGameplayConstants.class);
		TestObjects.set(constants, "strHitPointBonus", 2f);
		TestObjects.set(constants, "agiDefenseBonus", 0.5f);
		final CSimulation game = TestObjects.allocate(CSimulation.class);
		TestObjects.set(game, "gameplayConstants", constants);
		final CUnitType type = TestObjects.allocate(CUnitType.class);
		TestObjects.set(type, "defenseType", com.etheller.warsmash.viewer5.handlers.w3x.simulation.combat.CDefenseType.NORMAL);
		TestObjects.set(type, "primaryAttribute", CPrimaryAttribute.STRENGTH);
		TestObjects.set(type, "heroProperNames", List.of());
		TestObjects.set(type, "classifications", EnumSet.noneOf(CUnitClassification.class));
		TestObjects.set(type, "targetedAs", EnumSet.noneOf(CTargetType.class));
		final ObservedUnit unit = new ObservedUnit(type);
		unit.setUnitSpecificAttacks(List.of());
		final CAbilityHero hero = new CAbilityHero(43, List.of());
		hero.onAdd(game, unit);

		for (int tick = 0; tick < 3; tick++) {
			hero.setStrengthBaseRaisingMaximums(game, unit, 10);
			hero.setAgilityBaseRaisingMaximums(game, unit, 4);
			hero.setIntelligenceBaseRaisingMaximums(game, unit, 5);
		}
		assertEquals(10, hero.getStrength().getCurrent());
		assertEquals(4, hero.getAgility().getCurrent());
		assertEquals(5, hero.getIntelligence().getCurrent());
		assertEquals(120, unit.getMaximumLife());
		assertEquals(2, unit.getCurrentDefenseDisplay());
		assertEquals(50, unit.getMaximumMana());
		assertEquals(List.of(100f, 100f, 100f), unit.lifeAtRefresh);
	}
}
