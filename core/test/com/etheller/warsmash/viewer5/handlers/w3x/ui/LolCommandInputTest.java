package com.etheller.warsmash.viewer5.handlers.w3x.ui;

import static org.junit.jupiter.api.Assertions.*;
import org.junit.jupiter.api.Test;
import com.badlogic.gdx.Input;
import com.etheller.warsmash.input.touch.ControlScheme;
import com.etheller.warsmash.input.touch.RpgHudLayout;
import com.etheller.warsmash.testing.TestObjects;

class LolCommandInputTest {
	@Test
	void touchHudResolvesLiveCellsWithoutReadingTheAbilityLearningOrder() {
		final MeleeUI ui = TestObjects.allocate(MeleeUI.class);
		final CommandCardIcon[][] card = new CommandCardIcon[3][4];
		TestObjects.set(ui, "commandCard", card);
		final com.etheller.warsmash.viewer5.handlers.w3x.simulation.CUnit hero = TestObjects.allocate(
				com.etheller.warsmash.viewer5.handlers.w3x.simulation.CUnit.class);
		final com.etheller.warsmash.viewer5.handlers.w3x.rendersim.RenderUnit render = TestObjects.allocate(
				com.etheller.warsmash.viewer5.handlers.w3x.rendersim.RenderUnit.class);
		TestObjects.set(render, "simulationUnit", hero);
		ui.selectedUnit = render;
		final MeleeUIRpg hud = new MeleeUIRpg(ui, ControlScheme.CUSTOM);
		final Button first = new Button(), second = new Button(), third = new Button();
		for (final Button stage : new Button[] {first, second, third}) {
			card[2][0] = stage;
			assertSame(stage, hud.resolveSkillButton(hero, 0));
		}
		card[2][0] = null;
		assertNull(hud.resolveSkillButton(hero, 0));
		card[1][0] = first;
		assertSame(first, hud.resolveSkillButton(hero, 4));
		ui.selectedUnit = null;
		assertNull(hud.resolveSkillButton(hero, 4), "A different unit's card cannot be used for the hero");
		assertNull(hud.resolveSkillButton(hero, 8));
	}
	private static class Button extends CommandCardIcon {
		int clicks;
		boolean usable = true;
		Runnable action;
		Button() { super("test", null, null); }
		@Override public boolean isUsable() { return this.usable; }
		@Override public void onClick(final int button) {
			assertEquals(Input.Buttons.LEFT, button);
			this.clicks++;
			if (this.action != null) this.action.run();
		}
	}

	@Test
	void qDispatchesTheCurrentStageAndNeverAnOldTopRowHotkey() {
		final CommandCardIcon[][] card = new CommandCardIcon[3][4];
		final Button top = new Button(), first = new Button(), second = new Button(), third = new Button();
		TestObjects.set(top, "hotkey", 'Q');
		TestObjects.set(first, "hotkey", 'Z');
		TestObjects.set(second, "hotkey", 'X');
		TestObjects.set(third, "hotkey", 'T');
		card[0][0] = top;
		card[2][0] = first;
		first.action = () -> card[2][0] = second;
		second.action = () -> card[2][0] = third;
		assertTrue(MeleeUIInput.pressLolCell(card, Input.Keys.Q));
		assertTrue(MeleeUIInput.pressLolCell(card, Input.Keys.Q));
		assertTrue(MeleeUIInput.pressLolCell(card, Input.Keys.Q));
		assertEquals(1, first.clicks);
		assertEquals(1, second.clicks);
		assertEquals(1, third.clicks);
		assertEquals(0, top.clicks);
		assertSame(top, card[0][0]);
	}

	@Test
	void secondRowAndReplacedFormUseTheSameFixedCells() {
		final CommandCardIcon[][] card = new CommandCardIcon[3][4];
		final int[] keys = {Input.Keys.G, Input.Keys.C, Input.Keys.F, Input.Keys.D};
		for (int col = 0; col < 4; col++) {
			final Button old = new Button(), replacement = new Button();
			card[1][col] = old;
			assertTrue(MeleeUIInput.pressLolCell(card, keys[col]));
			card[1][col] = replacement;
			assertTrue(MeleeUIInput.pressLolCell(card, keys[col]));
			assertEquals(1, old.clicks);
			assertEquals(1, replacement.clicks);
		}
	}

	@Test
	void emptyHiddenAndPassiveCellsConsumeOnlyTheirOwnReservedKey() {
		final CommandCardIcon[][] card = new CommandCardIcon[3][4];
		assertTrue(MeleeUIInput.pressLolCell(card, Input.Keys.Q));
		final Button passive = new Button();
		passive.usable = false;
		card[2][0] = passive;
		assertTrue(MeleeUIInput.pressLolCell(card, Input.Keys.Q));
		assertEquals(0, passive.clicks);
		passive.usable = true;
		passive.setVisible(false);
		assertTrue(MeleeUIInput.pressLolCell(card, Input.Keys.Q));
		assertEquals(0, passive.clicks);
		assertFalse(MeleeUIInput.pressLolCell(card, Input.Keys.Z));
	}

	@Test
	void migrationRestoresPermanentModulesWithoutChangingTheOriginalRpgLayout() {
		final RpgHudLayout original = RpgHudLayout.defaultLayout()
				.withModule(RpgHudLayout.MOD_SKILL_1, new RpgHudLayout.ModuleConfig(.1f, .2f, 1.2f, .5f, false))
				.withModule(RpgHudLayout.MOD_COMBAT, new RpgHudLayout.ModuleConfig(0, 0, 1, 1, false))
				.withModule(RpgHudLayout.MOD_INVENTORY, new RpgHudLayout.ModuleConfig(0, 0, 1, 1, false));
		final RpgHudLayout migrated = original.forLol();
		assertFalse(original.module(RpgHudLayout.MOD_SKILL_1).visible);
		assertTrue(migrated.module(RpgHudLayout.MOD_SKILL_1).visible);
		assertTrue(migrated.module(RpgHudLayout.MOD_COMBAT).visible);
		assertTrue(migrated.module(RpgHudLayout.MOD_INVENTORY).visible);
		assertEquals(.1f, migrated.module(RpgHudLayout.MOD_SKILL_1).dx);
		assertEquals(.5f, migrated.module(RpgHudLayout.MOD_SKILL_1).alpha);
		assertEquals(ControlScheme.CUSTOM, ControlScheme.parse("LOL", ControlScheme.TOUCH));
		assertEquals(ControlScheme.CUSTOM, ControlScheme.parse("Custom", ControlScheme.TOUCH));
		final MeleeUI ui = TestObjects.allocate(MeleeUI.class);
		assertTrue(new MeleeUIRpg(ui, ControlScheme.CUSTOM).isLolMode());
		assertFalse(new MeleeUIRpg(ui, ControlScheme.RPG).isLolMode());
	}

	@Test
	void extraSkillRowFitsLandscapeScreensWithoutOverlappingItself() {
		for (final float[] screen : new float[][] {{1280,720}, {2400,1080}, {1920,1080}, {1024,768}}) {
			final RpgHudLayout layout = RpgHudLayout.lolDefaultLayout();
			float lastX = -1000, lastR = 0;
			for (int slot = 4; slot < 8; slot++) {
				final float[] p = new float[3];
				layout.lolSkillGeometry(slot, screen[0], screen[1], p);
				assertTrue(p[0] - p[2] >= 0 && p[0] + p[2] <= screen[0]);
				assertTrue(p[1] - p[2] >= 0 && p[1] + p[2] <= screen[1]);
				assertTrue(p[0] - p[2] > lastX + lastR);
				lastX = p[0]; lastR = p[2];
			}
		}
	}
}
