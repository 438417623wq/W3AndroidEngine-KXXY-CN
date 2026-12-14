package com.etheller.warsmash.viewer5.handlers.w3x.simthread;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

import com.etheller.warsmash.util.War3ID;
import com.etheller.warsmash.viewer5.handlers.w3x.simthread.ui.ArenaHudModel;

class ArenaHudModelTest {
	private static final War3ID WATER = War3ID.fromString("AHwe");
	private static final War3ID BLINK = War3ID.fromString("AHbz");
	private static final War3ID FOOTMAN = War3ID.fromString("hfoo");

	private static ArenaHudModel written() {
		final ArenaHudModel model = new ArenaHudModel();
		model.written = true;
		model.unit = 7;
		model.hero = true;
		model.life = 120;
		model.maxLife = 450;
		model.skillCount = 2;
		model.skill[0] = WATER;
		model.skill[1] = BLINK;
		model.skillLevel[0] = 2;
		model.skillLearnable[1] = true;
		model.skillAbility[0] = 99;
		model.selectedCount = 2;
		model.selectedUnit[0] = 7;
		model.selectedUnit[1] = 8;
		model.selectedShare[1] = 0.25f;
		model.skillGroupCount = 1;
		model.skillGroupSkill[0] = WATER;
		model.skillGroupCountOf[0] = 2;
		model.typeGroupCount = 1;
		model.typeGroupType[0] = FOOTMAN;
		model.typeGroupName[0] = "Footman";
		model.typeGroupCountOf[0] = 3;
		model.typeGroupUnits[0][2] = 41;
		return model;
	}

	@Test
	void aCopyHoldsWhatWasWritten() {
		final ArenaHudModel copy = new ArenaHudModel();
		copy.copyFrom(written());
		assertTrue(copy.written);
		assertEquals(7, copy.unit);
		assertEquals(120, copy.life);
		assertEquals(WATER, copy.skill[0]);
		assertEquals(99, copy.skillAbility[0]);
		assertTrue(copy.skillLearnable[1]);
		assertEquals(0.25f, copy.selectedShare[1], 0f);
		assertEquals(2, copy.skillGroupCountOf[0]);
		assertEquals("Footman", copy.typeGroupName[0]);
		assertEquals(41, copy.typeGroupUnits[0][2]);
	}

	@Test
	void aCopyOfAnUnwrittenModelShowsNothing() {
		final ArenaHudModel copy = new ArenaHudModel();
		copy.copyFrom(written());
		copy.copyFrom(new ArenaHudModel());
		assertFalse(copy.written);
	}

	@Test
	void groupsAreFoundByTheirSkillOrType() {
		final ArenaHudModel model = written();
		assertEquals(0, model.skillGroupOf(WATER));
		assertEquals(-1, model.skillGroupOf(BLINK));
		assertEquals(-1, model.skillGroupOf(null));
		assertEquals(0, model.typeGroupOf(FOOTMAN));
		assertEquals(-1, model.typeGroupOf(WATER));
	}

	@Test
	void clearingForgetsTheUnitAndTheButtons() {
		final ArenaHudModel model = written();
		model.clear();
		assertFalse(model.written);
		assertEquals(0, model.unit);
		assertEquals(0, model.skillCount);
		assertEquals(0, model.selectedCount);
		assertEquals(-1, model.skillGroupOf(WATER));
		assertEquals(-1, model.typeGroupOf(FOOTMAN));
	}

	@Test
	void aVariantFollowsTheSkillByListPlaceNotByHandle() {
		final ArenaHudModel model = new ArenaHudModel();
		model.skillCount = 2;
		model.skillAbility[0] = 500;
		model.skillAbility[1] = 20;
		model.abilityCount = 4;
		model.abilityHandle[0] = 500;
		model.abilityHandle[1] = 3;
		model.abilityHandle[2] = 20;
		model.abilityHandle[3] = 900;
		assertTrue(model.followsSkill(0, 3));
		assertFalse(model.followsSkill(0, 900));
		assertFalse(model.followsSkill(0, 20));
		assertFalse(model.followsSkill(0, 4));
		assertTrue(model.followsSkill(1, 900));
		assertFalse(model.followsSkill(1, 3));
	}

	@Test
	void anUnlearnedSkillHasNoFollowers() {
		final ArenaHudModel model = new ArenaHudModel();
		model.skillCount = 1;
		model.abilityCount = 2;
		model.abilityHandle[0] = 1;
		model.abilityHandle[1] = 2;
		assertFalse(model.followsSkill(0, 2));
	}
}
