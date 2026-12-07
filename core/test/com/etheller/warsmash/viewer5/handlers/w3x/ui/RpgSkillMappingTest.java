package com.etheller.warsmash.viewer5.handlers.w3x.ui;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.HashMap;
import java.util.Map;

import org.junit.jupiter.api.Test;

import com.etheller.warsmash.testing.TestObjects;
import com.etheller.warsmash.util.War3ID;
import com.etheller.warsmash.viewer5.handlers.w3x.War3MapViewer;
import com.etheller.warsmash.viewer5.handlers.w3x.rendersim.ability.AbilityDataUI;
import com.etheller.warsmash.viewer5.handlers.w3x.rendersim.ability.AbilityUI;
import com.etheller.warsmash.viewer5.handlers.w3x.rendersim.ability.IconUI;
import com.etheller.warsmash.viewer5.handlers.w3x.simulation.CUnit;
import com.etheller.warsmash.viewer5.handlers.w3x.simulation.abilities.CAbility;
import com.etheller.warsmash.viewer5.handlers.w3x.simulation.abilities.CAbilityGenericDoNothing;
import com.etheller.warsmash.viewer5.handlers.w3x.simulation.abilities.blight.CAbilityBlight;
import com.etheller.warsmash.viewer5.handlers.w3x.simulation.abilities.hero.CAbilityHero;
import com.etheller.warsmash.viewer5.handlers.w3x.simulation.orders.OrderIds;

class RpgSkillMappingTest {
	private static final War3ID SKILL_A = War3ID.fromString("A001");
	private static final War3ID SKILL_B = War3ID.fromString("A002");
	private static final War3ID SKILL_C = War3ID.fromString("A003");
	private static final War3ID SKILL_D = War3ID.fromString("A004");
	private static final War3ID SKILL_E = War3ID.fromString("A005");
	private static final War3ID EXTRA_A = War3ID.fromString("E001");
	private static final War3ID EXTRA_B = War3ID.fromString("E002");

	@Test
	void unlearnedHeroSkillDoesNotBorrowAnotherSkillsButton() {
		final Fixture fixture = new Fixture(SKILL_A, SKILL_B);
		final CommandCardIcon learnedB = fixture.learnWithButton(SKILL_B, 0, 2);

		assertNull(fixture.skillButton(0), "Unlearned A must not fall back to B's only command button");
		assertSame(learnedB, fixture.skillButton(1));
		assertNull(fixture.skillButton(2), "B must not also appear as an extra skill");
		assertNull(fixture.skillButton(3));
		assertEquals(1, fixture.pageCount());
	}

	@Test
	void learnedPassiveWithoutACommandButtonKeepsAnEmptySlot() {
		final Fixture fixture = new Fixture(SKILL_A, SKILL_B);
		fixture.hero.getAbilities().add(new CAbilityBlight(fixture.nextHandleId++, SKILL_A, SKILL_A,
				true, 0f, 0f, 1f));
		final CommandCardIcon learnedB = fixture.learnWithButton(SKILL_B, 0, 2);

		assertNull(fixture.skillButton(0), "A learned passive cannot borrow B's active command button");
		assertSame(learnedB, fixture.skillButton(1));
		assertNull(fixture.skillButton(2));
	}

	@Test
	void heroSkillsUseLearnUiRowAndColumnOrderLikeMoba() {
		final Fixture fixture = new Fixture(SKILL_C, SKILL_A, SKILL_B);
		// Object-data order, active-icon order and learn-icon order intentionally disagree.
		fixture.skillUi(SKILL_A, 3, 0, 2, 2);
		fixture.skillUi(SKILL_B, 0, 1, 0, 0);
		fixture.skillUi(SKILL_C, 1, 1, 1, 0);
		final CommandCardIcon buttonC = fixture.learnWithButton(SKILL_C, 1, 0);
		final CommandCardIcon buttonB = fixture.learnWithButton(SKILL_B, 0, 0);
		final CommandCardIcon buttonA = fixture.learnWithButton(SKILL_A, 2, 2);
		final MeleeUIMoba moba = new MeleeUIMoba(fixture.ui);
		final CommandCardIcon[] expected = { buttonA, buttonB, buttonC };

		for (int slot = 0; slot < expected.length; slot++) {
			assertSame(expected[slot], fixture.skillButton(slot), "RPG learn slot " + slot);
			assertSame(moba.skillButton(fixture.hero, slot), fixture.skillButton(slot), "MOBA slot " + slot);
		}
		assertNull(fixture.skillButton(3));
		assertEquals(1, fixture.pageCount());
	}

	@Test
	void extraSkillsFollowAllHeroSlotsAcrossPagesWithoutRepeatingHeroButtons() {
		final Fixture fixture = new Fixture(SKILL_A, SKILL_B, SKILL_C);
		final CommandCardIcon learnedB = fixture.learnWithButton(SKILL_B, 0, 2);
		final CommandCardIcon extraA = fixture.learnWithButton(EXTRA_A, 1, 2);
		final CommandCardIcon extraB = fixture.learnWithButton(EXTRA_B, 2, 2);

		assertEquals(2, fixture.pageCount(), "Three hero slots plus two extras need two pages");
		assertNull(fixture.skillButton(0));
		assertSame(learnedB, fixture.skillButton(1));
		assertNull(fixture.skillButton(2));
		assertSame(extraA, fixture.skillButton(3), "The first extra follows even unlearned hero slots");

		fixture.page(1);
		assertSame(extraB, fixture.skillButton(0));
		assertNull(fixture.skillButton(1), "Neither hero nor extra buttons may be repeated");
		assertNull(fixture.skillButton(2));
		assertNull(fixture.skillButton(3));
	}

	@Test
	void subMenuUsesCurrentCommandsWithoutMixingInHeroSlots() {
		final Fixture fixture = new Fixture(SKILL_A, SKILL_B, SKILL_C, SKILL_D, SKILL_E);
		final CommandCardIcon learnedB = fixture.learnWithButton(SKILL_B, 0, 2);
		assertEquals(2, fixture.pageCount());
		fixture.ui.commandCard[2][0] = null;
		fixture.ui.subMenuOrderIdStack.add(900001);
		// Submenu commands need not be handles of abilities on the hero (for example, a spellbook).
		final CommandCardIcon submenuSkill = commandButton(999, 900999);
		final CommandCardIcon back = commandButton(0, OrderIds.cancel);
		TestObjects.set(back, "menuButton", true);
		fixture.ui.commandCard[2][0] = submenuSkill;
		fixture.ui.commandCard[2][1] = back;

		assertEquals(1, fixture.pageCount(), "Hero slots must not create blank submenu pages");
		assertSame(submenuSkill, fixture.skillButton(0));
		assertSame(back, fixture.skillButton(1));
		assertNull(fixture.skillButton(2));
		assertNull(fixture.skillButton(3));

		fixture.ui.subMenuOrderIdStack.clear();
		fixture.ui.commandCard[2][0] = learnedB;
		fixture.ui.commandCard[2][1] = null;
		assertEquals(2, fixture.pageCount());
		assertNull(fixture.skillButton(0));
		assertSame(learnedB, fixture.skillButton(1));
		assertNull(fixture.skillButton(2));
	}

	private static CommandCardIcon commandButton(final int handleId, final int orderId) {
		final CommandCardIcon button = TestObjects.allocate(CommandCardIcon.class);
		TestObjects.set(button, "abilityHandleId", handleId);
		TestObjects.set(button, "orderId", orderId);
		return button;
	}

	private static final class Fixture {
		final MeleeUI ui = TestObjects.allocate(MeleeUI.class);
		final CUnit hero = TestObjects.allocate(CUnit.class);
		final Map<War3ID, AbilityUI> abilityUis = new HashMap<>();
		final MeleeUIRpg rpg;
		int nextHandleId = 100;

		Fixture(final War3ID... skills) {
			final AbilityDataUI abilityData = TestObjects.allocate(AbilityDataUI.class);
			TestObjects.set(abilityData, "rawcodeToUI", this.abilityUis);
			final War3MapViewer viewer = TestObjects.allocate(War3MapViewer.class);
			TestObjects.set(viewer, "abilityDataUI", abilityData);
			TestObjects.set(this.ui, "war3MapViewer", viewer);
			TestObjects.set(this.ui, "commandCard",
					new CommandCardIcon[MeleeUI.COMMAND_CARD_HEIGHT][MeleeUI.COMMAND_CARD_WIDTH]);
			TestObjects.set(this.ui, "subMenuOrderIdStack", new ArrayList<Integer>());
			TestObjects.set(this.hero, "abilities", new ArrayList<CAbility>());
			this.hero.getAbilities().add(new CAbilityHero(1, Arrays.asList(skills)));
			for (int i = 0; i < skills.length; i++) {
				final int x = i % MeleeUI.COMMAND_CARD_WIDTH;
				final int y = i / MeleeUI.COMMAND_CARD_WIDTH;
				skillUi(skills[i], x, y, x, y);
			}
			this.rpg = new MeleeUIRpg(this.ui);
		}

		void skillUi(final War3ID id, final int learnX, final int learnY, final int activeX, final int activeY) {
			final AbilityUI abilityUi = TestObjects.allocate(AbilityUI.class);
			TestObjects.set(abilityUi, "learnIconUI", new IconUI(null, null, learnX, learnY, "", "", '\0'));
			TestObjects.set(abilityUi, "onIconUIs",
					Collections.singletonList(new IconUI(null, null, activeX, activeY, "", "", '\0')));
			this.abilityUis.put(id, abilityUi);
		}

		CommandCardIcon learnWithButton(final War3ID id, final int x, final int y) {
			final CAbility ability = new CAbilityGenericDoNothing(id, id, this.nextHandleId++);
			this.hero.getAbilities().add(ability);
			final CommandCardIcon button = commandButton(ability.getHandleId(), 900000 + ability.getHandleId());
			this.ui.commandCard[y][x] = button;
			return button;
		}

		CommandCardIcon skillButton(final int slot) {
			return (CommandCardIcon) TestObjects.call(this.rpg, "resolveSkillButton",
					new Class<?>[] { CUnit.class, int.class }, this.hero, slot);
		}

		int pageCount() {
			return (Integer) TestObjects.call(this.rpg, "skillPageCount", new Class<?>[] { CUnit.class }, this.hero);
		}

		void page(final int page) {
			TestObjects.set(this.rpg, "skillPage", page);
		}
	}
}
