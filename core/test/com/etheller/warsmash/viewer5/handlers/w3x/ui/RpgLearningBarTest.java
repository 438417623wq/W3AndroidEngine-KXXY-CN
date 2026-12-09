package com.etheller.warsmash.viewer5.handlers.w3x.ui;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.Map;
import java.util.Set;

import org.junit.jupiter.api.Test;

import com.etheller.warsmash.testing.TestObjects;
import com.etheller.warsmash.util.War3ID;
import com.etheller.warsmash.viewer5.handlers.w3x.War3MapViewer;
import com.etheller.warsmash.viewer5.handlers.w3x.rendersim.ability.AbilityDataUI;
import com.etheller.warsmash.viewer5.handlers.w3x.simulation.CSimulation;
import com.etheller.warsmash.viewer5.handlers.w3x.simulation.CUnit;
import com.etheller.warsmash.viewer5.handlers.w3x.simulation.abilities.CAbility;
import com.etheller.warsmash.viewer5.handlers.w3x.simulation.abilities.CAbilityDisableType;
import com.etheller.warsmash.viewer5.handlers.w3x.simulation.abilities.blight.CAbilityBlight;
import com.etheller.warsmash.viewer5.handlers.w3x.simulation.abilities.generic.CLevelingAbility;
import com.etheller.warsmash.viewer5.handlers.w3x.simulation.abilities.hero.CAbilityHero;
import com.etheller.warsmash.viewer5.handlers.w3x.simulation.abilities.types.CAbilityType;
import com.etheller.warsmash.viewer5.handlers.w3x.simulation.abilities.types.CAbilityTypeLevelData;
import com.etheller.warsmash.viewer5.handlers.w3x.simulation.data.CAbilityData;

class RpgLearningBarTest {
	private static final War3ID SKILL = War3ID.fromString("A001");
	private static final War3ID OTHER = War3ID.fromString("A002");

	@Test
	void pointsWithoutEligibleSkillsStayClosedUntilEligibilityChanges() {
		final MeleeUIRpg.LearningState state = new MeleeUIRpg.LearningState();
		state.update(1, Set.of(), false, true);
		state.update(2, Set.of(), false, true);
		assertFalse(state.open);
		assertFalse(state.pending);
		state.update(2, Set.of(SKILL), false, true);
		assertTrue(state.open);
	}

	@Test
	void manualCollapseWaitsForANewEligibleSkillOrSpendablePoint() {
		final MeleeUIRpg.LearningState state = new MeleeUIRpg.LearningState();
		state.update(1, Set.of(SKILL), false, true);
		state.open = false;
		state.update(1, Set.of(SKILL), false, true);
		assertFalse(state.open);
		state.update(1, Set.of(SKILL, OTHER), false, true);
		assertTrue(state.open);
		state.open = false;
		state.update(2, Set.of(SKILL, OTHER), false, true);
		assertTrue(state.open);
	}

	@Test
	void pendingExpansionWaitsForGestureAndCancelsWhenEligibilityDisappears() {
		final MeleeUIRpg.LearningState state = new MeleeUIRpg.LearningState();
		state.update(1, Set.of(SKILL), true, true);
		assertFalse(state.open);
		assertTrue(state.pending);
		state.update(1, Set.of(), false, true);
		assertFalse(state.open);
		assertFalse(state.pending);
		state.update(1, Set.of(SKILL), true, true);
		state.update(1, Set.of(SKILL), false, true);
		assertTrue(state.open);
		state.update(0, Set.of(), false, true);
		assertFalse(state.open);
	}

	@Test
	void disabledAutoOpenCancelsPendingAndManualOpeningStillWorksWithoutPoints() {
		final MeleeUIRpg.LearningState state = new MeleeUIRpg.LearningState();
		state.update(1, Set.of(SKILL), true, true);
		state.update(1, Set.of(SKILL), false, false);
		assertFalse(state.open);
		assertFalse(state.pending);
		state.update(0, Set.of(), false, false);
		state.open = true;
		state.update(0, Set.of(), false, true);
		assertTrue(state.open);
	}

	@Test
	void eligibilityUsesEngineLevelMaximumPointsAndDisabledChecks() {
		final CSimulation game = TestObjects.allocate(CSimulation.class);
		final SkillData data = TestObjects.allocate(SkillData.class);
		data.supported = true;
		TestObjects.set(game, "abilityData", data);
		final AbilityDataUI icons = TestObjects.allocate(AbilityDataUI.class);
		TestObjects.set(icons, "rawcodeToUI", Map.of());
		TestObjects.set(icons, "unbuiltAbilityAliases", new HashMap<>());
		final War3MapViewer viewer = TestObjects.allocate(War3MapViewer.class);
		TestObjects.set(viewer, "simulation", game);
		TestObjects.set(viewer, "abilityDataUI", icons);
		final MeleeUI ui = TestObjects.allocate(MeleeUI.class);
		TestObjects.set(ui, "war3MapViewer", viewer);
		final MeleeUIRpg rpg = new MeleeUIRpg(ui);
		final CUnit hero = TestObjects.allocate(CUnit.class);
		TestObjects.set(hero, "abilities", new ArrayList<CAbility>());
		final CAbilityHero heroData = new CAbilityHero(1, Collections.singletonList(SKILL));
		hero.getAbilities().add(heroData);
		heroData.setSkillPoints(2);
		TestObjects.set(heroData, "heroLevel", 1);
		data.requiredLevel = 3;
		assertFalse(canLearn(rpg, hero));
		TestObjects.set(heroData, "heroLevel", 3);
		assertTrue(canLearn(rpg, hero));
		final CAbilityBlight learned = new CAbilityBlight(2, SKILL, SKILL, true, 0f, 0f, 1f);
		hero.getAbilities().add(learned);
		assertFalse(canLearn(rpg, hero), "Next rank needs hero level 5");
		TestObjects.set(heroData, "heroLevel", 9);
		assertTrue(canLearn(rpg, hero));
		learned.setLevel(game, hero, 3);
		assertFalse(canLearn(rpg, hero), "Maximum rank cannot receive points");
		learned.setLevel(game, hero, 1);
		heroData.setDisabled(true, CAbilityDisableType.values()[0]);
		assertFalse(canLearn(rpg, hero));
		heroData.setDisabled(false, CAbilityDisableType.values()[0]);
		data.supported = false;
		assertFalse(canLearn(rpg, hero));
		data.supported = true;
		heroData.setSkillPoints(0);
		assertFalse(canLearn(rpg, hero));
	}

	private static boolean canLearn(final MeleeUIRpg rpg, final CUnit hero) {
		return (Boolean) TestObjects.call(rpg, "canLearnSkill", new Class<?>[] { CUnit.class, int.class }, hero, 0);
	}

	private static final class SkillData extends CAbilityData {
		boolean supported;
		int requiredLevel;
		private static final CAbilityType<?> TYPE = new CAbilityType<CAbilityTypeLevelData>(SKILL, SKILL,
				Collections.nCopies(3, null)) {
			@Override public CAbility createAbility(final int handleId) { throw new UnsupportedOperationException(); }
			@Override public void setLevel(final CSimulation game, final CUnit unit,
					final CLevelingAbility ability, final int level) { throw new UnsupportedOperationException(); }
		};

		private SkillData() { super(null, 0, Collections.emptyList()); }
		@Override public CAbilityType<?> getAbilityType(final War3ID alias) { return this.supported ? TYPE : null; }
		@Override public int getHeroRequiredLevel(final CSimulation game, final War3ID alias, final int priorLevel) {
			return this.requiredLevel + priorLevel * 2;
		}
	}
}
