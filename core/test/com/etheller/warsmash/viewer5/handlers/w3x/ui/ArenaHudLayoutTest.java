package com.etheller.warsmash.viewer5.handlers.w3x.ui;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

class ArenaHudLayoutTest {
	/** Screens of the targets: a tablet, a phone and a wide phone, as pixels and pixels per inch. */
	private static final float[][] SCREENS = { { 2960, 1848, 359 }, { 1600, 720, 400 }, { 2400, 1080, 420 },
			{ 1600, 720, 96 }, { 2960, 1848, 96 } };

	@Test
	void tabletsAndPhonesAreToldApart() {
		assertTrue(ArenaHudLayout.isTablet(2960, 1848, 359));
		assertFalse(ArenaHudLayout.isTablet(1600, 720, 400));
		assertFalse(ArenaHudLayout.isTablet(2400, 1080, 420));
		assertTrue(ArenaHudLayout.isTablet(2960, 1848, 96), "a desktop window of tablet shape");
	}

	@Test
	void buttonsAreBigEnoughForAThumbAndNothingOverlaps() {
		for (final float[] screen : SCREENS) {
			final ArenaHudLayout layout = new ArenaHudLayout();
			layout.layout(screen[0], screen[1], screen[2]);
			final float min = 48 * layout.dp / 2;
			assertTrue(layout.attack[2] >= min, "attack radius");
			for (int i = 0; i < ArenaHudLayout.ABILITY_SLOTS; i++) {
				assertTrue((2 * layout.abilities[i][2]) >= (44 * layout.dp), "spell button " + i);
				assertFalse(circles(layout.abilities[i], layout.attack), "spell " + i + " on attack");
				for (int j = i + 1; j < ArenaHudLayout.ABILITY_SLOTS; j++) {
					assertFalse(circles(layout.abilities[i], layout.abilities[j]), "spells " + i + ", " + j);
				}
				assertTrue(onScreen(layout.abilities[i], screen), "spell " + i + " on screen");
			}
			assertTrue((layout.attribute[0] + layout.attribute[2]) < (layout.block[0]),
					"attribute bonus left of the block at " + screen[0]);
			assertTrue(layout.portrait[0] > (layout.minimap[0] + layout.minimap[2]), "portrait right of minimap");
			assertEquals(layout.inventory[0][1] + layout.inventory[0][3], layout.portrait[1] + layout.portrait[3],
					0.01f, "portrait top level with the inventory top");
			assertEquals(layout.mana[1], layout.portrait[1], 0.01f, "portrait bottom level with the mana bar");
			assertEquals(layout.xp[2], layout.hp[2], 0.01f, "experience bar as long as the health bar");
			assertEquals(layout.xp[2], layout.mana[2], 0.01f, "experience bar as long as the mana bar");
			assertTrue(layout.xp[1] >= layout.hp[1] + layout.hp[3], "experience bar above the health bar");
			assertTrue(layout.xp[3] < layout.hp[3] / 2, "experience bar thinner than the health bar");
			assertTrue(layout.inventory[0][1] > layout.xp[1] + layout.xp[3], "inventory above the experience bar");
			assertTrue(layout.portrait[0] + layout.portrait[2] + layout.frameRing < layout.hp[0], "portrait and its frame left of the bars");
			assertTrue(layout.portrait[1] >= layout.frameRing, "portrait frame on the screen");
		}
	}

	@Test
	void minionButtonsStandClearOfEverythingElse() {
		for (final float[] screen : SCREENS) {
			for (final float gap : new float[] { 1f, 1.33f }) {
				final ArenaHudLayout layout = new ArenaHudLayout();
				layout.layout(screen[0], screen[1], screen[2], gap);
				for (int i = 0; i < ArenaHudLayout.MINION_SLOTS; i++) {
					final float[] near = layout.minions[i];
					final float[] far = layout.minionsFar[i];
					assertTrue((2 * near[2]) >= (48 * layout.dp) - 0.01f, "minion button size");
					assertTrue(onScreen(near, screen) && onScreen(far, screen), "minion " + i + " on screen at " + screen[0]);
					assertFalse(circles(near, layout.attack) || circles(far, layout.attack), "minion " + i + " on attack");
					assertFalse(circles(near, layout.attribute) || circles(far, layout.attribute),
							"minion " + i + " on the attribute bonus at " + screen[0]);
					for (int j = 0; j < ArenaHudLayout.ABILITY_SLOTS; j++) {
						assertFalse(circles(far, layout.abilities[j]), "far minion " + i + " on spell " + j);
						if (j < ArenaHudLayout.INNER_SLOTS) {
							assertFalse(circles(near, layout.abilities[j]), "minion " + i + " on spell " + j);
						}
					}
					for (int k = 0; k < ArenaHudLayout.INVENTORY_SLOTS; k++) {
						assertFalse(boxCircle(layout.inventory[k], near) || boxCircle(layout.inventory[k], far),
								"minion " + i + " on item slot " + k + " at " + screen[0]);
					}
				}
			}
		}
	}

	@Test
	void denyIsSmallerThanAttackAndStandsClearOfTheOtherButtons() {
		for (final float[] screen : SCREENS) {
			for (final float gap : new float[] { 1f, 1.33f }) {
				final ArenaHudLayout layout = new ArenaHudLayout();
				layout.layout(screen[0], screen[1], screen[2], gap);
				final float slack = 4 * layout.dp;
				assertTrue(layout.deny[2] < layout.attack[2], "smaller than attack");
				assertTrue((2 * layout.deny[2]) >= (40 * layout.dp), "big enough for a thumb");
				assertTrue(onScreen(layout.deny, screen), "on screen at " + screen[0]);
				assertTrue(layout.deny[0] < layout.attack[0], "left of attack");
				assertFalse(touchAreasOverlap(layout.deny, layout.attack, slack), "touch areas of deny and attack overlap");
				for (int i = 0; i < ArenaHudLayout.ABILITY_SLOTS; i++) {
					assertFalse(touchAreasOverlap(layout.deny, layout.abilities[i], slack), "deny touches spell " + i);
				}
				for (int i = 0; i < ArenaHudLayout.MINION_SLOTS; i++) {
					assertFalse(circles(layout.deny, layout.minions[i]) || circles(layout.deny, layout.minionsFar[i]),
							"deny on minion " + i);
				}
				assertTrue((layout.attribute[0] + layout.attribute[2]) < (layout.deny[0] - layout.deny[2]),
						"deny right of the attribute bonus");
			}
		}
	}

	@Test
	void denyMovesAndScalesWithTheBlock() {
		final ArenaHudLayout layout = new ArenaHudLayout();
		layout.layout(2960, 1848, 359);
		final float dx = layout.attack[0] - layout.deny[0];
		final float radius = layout.deny[2];
		layout.placeBlock(new float[] { 100, 200, layout.blockUsual[2] * 1.5f, layout.blockUsual[3] * 1.5f });
		assertEquals(dx * 1.5f, layout.attack[0] - layout.deny[0], 1e-2f);
		assertEquals(radius * 1.5f, layout.deny[2], 1e-3f);
	}

	/** Whether the touch areas, the circles and the slack round each, overlap. */
	private static boolean touchAreasOverlap(final float[] a, final float[] b, final float slack) {
		return Math.hypot(a[0] - b[0], a[1] - b[1]) < (a[2] + b[2] + (2 * slack));
	}

	private static boolean boxCircle(final float[] box, final float[] circle) {
		final float nx = Math.max(box[0], Math.min(circle[0], box[0] + box[2]));
		final float ny = Math.max(box[1], Math.min(circle[1], box[1] + box[3]));
		final float dx = circle[0] - nx;
		final float dy = circle[1] - ny;
		return ((dx * dx) + (dy * dy)) < (circle[2] * circle[2]);
	}

	@Test
	void theBlockKeepsItsShapeWhenMovedAndScaled() {
		final ArenaHudLayout layout = new ArenaHudLayout();
		layout.layout(2960, 1848, 359);
		final float dx = layout.abilities[0][0] - layout.attack[0];
		final float radius = layout.attack[2];
		final float[] placed = { 100, 200, layout.blockUsual[2] * 1.5f, layout.blockUsual[3] * 1.5f };
		layout.placeBlock(placed);
		assertEquals(1.5f, layout.blockScale, 1e-4f);
		assertEquals(radius * 1.5f, layout.attack[2], 1e-3f);
		assertEquals(dx * 1.5f, layout.abilities[0][0] - layout.attack[0], 1e-2f);
		assertEquals(placed[0] + placed[2], layout.attack[0] + layout.attack[2], 1e-2f);
	}

	@Test
	void theWidestSkillSpacingKeepsEverySpellButtonOnTheScreen() {
		for (final float[] screen : SCREENS) {
			final ArenaHudLayout layout = new ArenaHudLayout();
			layout.layout(screen[0], screen[1], screen[2], 1.33f);
			for (int i = 0; i < ArenaHudLayout.INNER_SLOTS; i++) {
				assertTrue(onScreen(layout.abilities[i], screen), "spell " + i + " on screen at " + screen[0]);
			}
		}
	}

	@Test
	void aBuildingsGridIsFourByThreeSquaresInTheBlocksCorner() {
		final ArenaHudLayout layout = new ArenaHudLayout();
		layout.layout(1600, 720, 400);
		final float[] first = layout.grid[0];
		final float[] last = layout.grid[(ArenaHudLayout.GRID_COLUMNS * ArenaHudLayout.GRID_ROWS) - 1];
		assertEquals(layout.block[0] + layout.block[2], last[0] + last[2], 0.01f, "right edge is the block's");
		assertEquals(layout.block[1], last[1], 0.01f, "bottom is the block's");
		assertTrue(first[1] > last[1], "first row on top");
		assertTrue(first[0] < last[0], "first column left");
		assertEquals(first[2], first[3], 0f, "squares");
	}

	private static boolean circles(final float[] a, final float[] b) {
		return Math.hypot(a[0] - b[0], a[1] - b[1]) < (a[2] + b[2]);
	}

	@Test
	void onlyThePlusOfALearnedSkillLearns() {
		final float[] circle = { 100, 100, 40 };
		assertTrue(HeroArenaHud.onPlus(circle, 130, 130));
		assertFalse(HeroArenaHud.onPlus(circle, 100, 100));
		assertFalse(HeroArenaHud.onPlus(circle, 70, 130));
		assertFalse(HeroArenaHud.onPlus(circle, 130, 70));
	}

	private static boolean onScreen(final float[] c, final float[] screen) {
		return ((c[0] - c[2]) >= 0) && ((c[0] + c[2]) <= screen[0]) && ((c[1] - c[2]) >= 0)
				&& ((c[1] + c[2]) <= screen[1]);
	}
}
