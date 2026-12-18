package com.etheller.warsmash.input.touch;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

class RpgHudLayoutTest {
	private static final float EPSILON = 0.001f;
	private static final String[] SKILLS = { RpgHudLayout.MOD_SKILL_1, RpgHudLayout.MOD_SKILL_2,
			RpgHudLayout.MOD_SKILL_3, RpgHudLayout.MOD_SKILL_4 };
	private static final RpgHudLayout.ModuleConfig LEGACY_COMBAT =
			new RpgHudLayout.ModuleConfig(-0.08f, 0.06f, 1.2f, 0.65f, false);
	// Literal thirteen-module fixture: the current writer must not supply the missing skills.
	private static final String LEGACY_JSON = "{\"v\":1,\"modules\":{"
			+ "\"minimap\":{},\"units\":{},\"topActions\":{},\"topResources\":{},\"topMenu\":{},"
			+ "\"inventory\":{},\"npc\":{},\"joystick\":{},\"classicStats\":{},\"pickup\":{},"
			+ "\"stop\":{\"dx\":0.15,\"dy\":-0.16,\"s\":0.75,\"a\":0.45,\"v\":false},"
			+ "\"hold\":{\"dx\":-0.31,\"dy\":0.29,\"s\":1.35,\"a\":0.85,\"v\":true},"
			+ "\"combat\":{\"dx\":-0.08,\"dy\":0.06,\"s\":1.2,\"a\":0.65,\"v\":false}},"
			+ "\"commands\":[{\"id\":\"cmd_saved\",\"l\":\"Saved\",\"c\":\"-suiji\","
			+ "\"x\":0.42,\"y\":0.31,\"s\":1.1,\"a\":0.6,\"v\":false}]}";

	@Test
	void legacyCombatMigratesToEverySkillWithoutChangingStopHoldOrCustomCommands() {
		final RpgHudLayout migrated = RpgHudLayout.read(LEGACY_JSON);
		assertNotNull(migrated);
		final RpgHudLayout roundTrip = RpgHudLayout.read(migrated.toJson());
		assertNotNull(roundTrip);
		assertEquals(4, RpgHudLayout.SKILL_SLOT_COUNT);
		for (final RpgHudLayout layout : new RpgHudLayout[] { migrated, roundTrip }) {
			assertEquals(32 + RpgControls.parents().size(), layout.modules().size());
			assertConfig(layout, RpgHudLayout.MOD_COMBAT, LEGACY_COMBAT);
			for (int slot = 0; slot < SKILLS.length; slot++) {
				assertEquals(SKILLS[slot], RpgHudLayout.skillModuleId(slot));
				assertConfig(layout, SKILLS[slot], LEGACY_COMBAT);
			}
			assertConfig(layout, RpgHudLayout.MOD_STOP,
					new RpgHudLayout.ModuleConfig(0.15f, -0.16f, 0.75f, 0.45f, false));
			assertConfig(layout, RpgHudLayout.MOD_HOLD,
					new RpgHudLayout.ModuleConfig(-0.31f, 0.29f, 1.35f, 0.85f, true));
			assertEquals(1, layout.commands().size());
			final RpgHudLayout.CommandButton command = layout.commands().get(0);
			assertEquals("cmd_saved", command.id);
			assertEquals("Saved", command.label);
			assertEquals("-suiji", command.command);
			assertEquals(0.42f, command.xFrac, EPSILON);
			assertEquals(0.31f, command.yFrac, EPSILON);
			assertEquals(1.1f, command.scale, EPSILON);
			assertEquals(0.6f, command.alpha, EPSILON);
			assertEquals(false, command.visible);
		}
	}

	@Test
	void editedSkillRoundTripsIndependentlyAndLaterCombatEditsDoNotRemigrateSkills() {
		final RpgHudLayout migrated = RpgHudLayout.read(LEGACY_JSON);
		assertNotNull(migrated);
		final RpgHudLayout.ModuleConfig edited = new RpgHudLayout.ModuleConfig(0.23f, -0.18f, 0.8f, 0.9f, true);
		final RpgHudLayout restored = RpgHudLayout.read(migrated.withModule(SKILLS[1], edited).toJson());
		assertNotNull(restored);
		assertConfig(restored, RpgHudLayout.MOD_COMBAT, LEGACY_COMBAT);
		final RpgHudLayout.ModuleConfig combat = new RpgHudLayout.ModuleConfig(0.4f, -0.2f, 1.4f, 0.3f, true);
		final RpgHudLayout changedCombat = RpgHudLayout.read(
				restored.withModule(RpgHudLayout.MOD_COMBAT, combat).toJson());
		assertNotNull(changedCombat);
		assertConfig(changedCombat, RpgHudLayout.MOD_COMBAT, combat);
		for (int slot = 0; slot < SKILLS.length; slot++) {
			assertConfig(migrated, SKILLS[slot], LEGACY_COMBAT);
			assertConfig(restored, SKILLS[slot], slot == 1 ? edited : LEGACY_COMBAT);
			assertConfig(changedCombat, SKILLS[slot], slot == 1 ? edited : LEGACY_COMBAT);
		}
	}

	@Test
	void defaultAndMigratedGeometryMatchLegacyArcAcrossWidthsAndHeights() {
		final RpgHudLayout migrated = RpgHudLayout.read(LEGACY_JSON);
		assertNotNull(migrated);
		final RpgHudLayout[] layouts = { RpgHudLayout.defaultLayout(), migrated };
		final RpgHudLayout.ModuleConfig[] configs = { RpgHudLayout.ModuleConfig.defaults(), LEGACY_COMBAT };
		final float[] angles = { 186f, 154f, 122f, 88f };
		final float[][] sizes = { { 1280f, 720f }, { 1920f, 720f }, { 1280f, 960f }, { 720f, 1280f } };
		final float[] actual = new float[3];
		for (int layoutIndex = 0; layoutIndex < layouts.length; layoutIndex++) {
			final RpgHudLayout.ModuleConfig config = configs[layoutIndex];
			for (final float[] size : sizes) {
				final float width = size[0];
				final float height = size[1];
				final float unit = Math.min(width, height) * config.scale;
				// Original combat anchor plus the four skill offsets; these cases do not touch an edge.
				final float combatX = width - (unit * 0.195f) + (config.dx * width);
				final float combatY = (unit * 0.182f) + (config.dy * height);
				for (int slot = 0; slot < SKILLS.length; slot++) {
					layouts[layoutIndex].skillGeometry(slot, width, height, actual);
					final double angle = Math.toRadians(angles[slot]);
					final String context = "layout " + layoutIndex + ", slot " + slot + ", " + width + "x" + height;
					assertEquals(combatX + (float) Math.cos(angle) * unit * 0.302f, actual[0], EPSILON, context);
					assertEquals(combatY + (float) Math.sin(angle) * unit * 0.302f, actual[1], EPSILON, context);
					assertEquals(unit * (slot == 3 ? 0.065f : 0.058f), actual[2], EPSILON, context);
				}
			}
		}
	}

	@Test
	void extremeOffsetsKeepAllSkillsInsideScreenWithRadiusMargin() {
		final float[][] sizes = { { 1280f, 720f }, { 720f, 1280f }, { 720f, 720f } };
		final float[] actual = new float[3];
		for (final float[] size : sizes) {
			for (final float scale : new float[] { RpgHudLayout.MIN_SCALE, RpgHudLayout.MAX_SCALE }) {
				for (final float dx : new float[] { -1f, 1f }) {
					for (final float dy : new float[] { -1f, 1f }) {
						for (int slot = 0; slot < SKILLS.length; slot++) {
							final RpgHudLayout layout = RpgHudLayout.defaultLayout().withModule(SKILLS[slot],
									new RpgHudLayout.ModuleConfig(dx, dy, scale, 1f, true));
							layout.skillGeometry(slot, size[0], size[1], actual);
							final float radius = Math.min(size[0], size[1]) * scale * (slot == 3 ? 0.065f : 0.058f);
							final float margin = radius * 1.15f;
							final String context = "slot " + slot + ", " + size[0] + "x" + size[1]
									+ ", scale " + scale + ", offset " + dx + "," + dy;
							assertEquals(radius, actual[2], EPSILON, context);
							assertTrue(actual[0] >= margin - EPSILON && actual[0] <= size[0] - margin + EPSILON, context);
							assertTrue(actual[1] >= margin - EPSILON && actual[1] <= size[1] - margin + EPSILON, context);
							// Positive X and negative Y always saturate; square screens cover the opposite edges.
							if (dx > 0 || size[0] == size[1]) {
								assertEquals(dx > 0 ? size[0] - margin : margin, actual[0], EPSILON, context);
							}
							if (dy < 0 || (size[0] == size[1] && slot > 0)) {
								assertEquals(dy < 0 ? margin : size[1] - margin, actual[1], EPSILON, context);
							}
						}
					}
				}
			}
		}
	}

	@Test
	void allLearningSkillsFitWithoutOverlapInEveryExpansionDirection() {
		for (final int count : new int[] { 1, 4, 9, 13, 64 }) {
			for (int direction = 0; direction < 3; direction++) {
				for (final float[] screen : new float[][] { { 1280, 720 }, { 720, 1280 } }) {
					for (final float offset : new float[] { -0.85f, 0, 0.85f }) {
						final RpgHudLayout layout = RpgHudLayout.defaultLayout()
								.withLearning(new RpgHudLayout.LearningConfig(4, direction, 0.12f, true))
								.withModule(RpgHudLayout.MOD_LEARN_BAR,
										new RpgHudLayout.ModuleConfig(offset, offset, 1.45f, 1f, true));
						final float[] bar = new float[4];
						layout.learningGeometry(RpgHudLayout.MOD_LEARN_BAR, count, screen[0], screen[1], bar);
						final float[][] cells = new float[count][4];
						for (int i = 0; i < count; i++) {
							final float[] cell = cells[i];
							layout.learningCellGeometry(i, count, screen[0], screen[1], cell);
							assertTrue(cell[2] > 0 && cell[3] > 0);
							assertTrue(cell[0] >= bar[0] - EPSILON && cell[1] >= bar[1] - EPSILON);
							assertTrue(cell[0] + cell[2] <= bar[0] + bar[2] + EPSILON);
							assertTrue(cell[1] + cell[3] <= bar[1] + bar[3] + EPSILON);
							assertTrue(cell[0] >= -EPSILON && cell[1] >= -EPSILON);
							assertTrue(cell[0] + cell[2] <= screen[0] + EPSILON);
							assertTrue(cell[1] + cell[3] <= screen[1] + EPSILON);
							for (int j = 0; j < i; j++) {
								final float[] other = cells[j];
								assertTrue(cell[0] + cell[2] <= other[0] + EPSILON
										|| other[0] + other[2] <= cell[0] + EPSILON
										|| cell[1] + cell[3] <= other[1] + EPSILON
										|| other[1] + other[3] <= cell[1] + EPSILON);
							}
						}
					}
				}
			}
		}
	}

	@Test
	void learningSettingsRoundTripAndOlderLayoutsGetDefaults() {
		final RpgHudLayout legacy = RpgHudLayout.read(LEGACY_JSON);
		assertEquals(4, legacy.learning().pageSize);
		assertTrue(legacy.learning().autoOpen);
		final RpgHudLayout restored = RpgHudLayout.read(legacy
				.withLearning(new RpgHudLayout.LearningConfig(6, 2, 0.3f, false)).toJson());
		assertEquals(6, restored.learning().pageSize);
		assertEquals(2, restored.learning().direction);
		assertEquals(0.3f, restored.learning().spacing, EPSILON);
		assertEquals(false, restored.learning().autoOpen);
	}

	@Test
	void targetLockAspectRatioRoundTripsAndLegacyLayoutsDefaultToNaturalSize() {
		final RpgHudLayout legacy = RpgHudLayout.read(LEGACY_JSON);
		assertNotNull(legacy);
		final RpgHudLayout.ModuleConfig legacyTarget = legacy.module(RpgHudLayout.MOD_TARGET_LOCK);
		assertEquals(1f, legacyTarget.widthScale, EPSILON);
		assertEquals(1f, legacyTarget.heightScale, EPSILON);

		final RpgHudLayout.ModuleConfig resized = new RpgHudLayout.ModuleConfig(0.12f, -0.08f, 1.1f, 0.9f, true,
				1.75f, 0.65f);
		final RpgHudLayout restored = RpgHudLayout.read(legacy
				.withModule(RpgHudLayout.MOD_TARGET_LOCK, resized).toJson());
		assertNotNull(restored);
		assertConfig(restored, RpgHudLayout.MOD_TARGET_LOCK, resized);
	}

	@Test
	void targetLockGeometryUsesIndependentWidthAndHeightScalesWithinScreen() {
		final RpgHudLayout layout = RpgHudLayout.defaultLayout().withModule(RpgHudLayout.MOD_TARGET_LOCK,
				new RpgHudLayout.ModuleConfig(0.4f, -0.3f, 1f, 1f, true, 1.8f, 0.6f));
		final float[][] screens = { { 1280f, 720f }, { 720f, 1280f }, { 720f, 720f } };
		final float[] bounds = new float[4];
		for (final float[] screen : screens) {
			layout.targetLockGeometry(screen[0], screen[1], bounds);
			assertEquals(Math.min(screen[0], Math.min(screen[0], screen[1]) * 0.68f * 1.8f), bounds[2], EPSILON);
			assertEquals(Math.min(screen[1], Math.min(screen[0], screen[1]) * 0.115f * 0.6f), bounds[3], EPSILON);
			assertTrue(bounds[0] >= 0f && bounds[1] >= 0f);
			assertTrue(bounds[0] + bounds[2] <= screen[0] + EPSILON);
			assertTrue(bounds[1] + bounds[3] <= screen[1] + EPSILON);
		}
	}

	@Test
	void itemSkillClusterPlacesSixOrbsInsideBarAndScreenWithoutOverlap() {
		final float[][] screens = { { 2400f, 1080f }, { 1280f, 720f }, { 720f, 1280f } };
		final float[] bar = new float[4];
		final float[][] orbs = new float[RpgHudLayout.ITEM_SKILL_SLOT_COUNT][3];
		final RpgHudLayout layout = RpgHudLayout.defaultLayout();
		for (final float[] screen : screens) {
			layout.itemSkillBarGeometry(screen[0], screen[1], bar);
			assertTrue(bar[0] >= -EPSILON && bar[1] >= -EPSILON);
			assertTrue(bar[0] + bar[2] <= screen[0] + EPSILON);
			assertTrue(bar[1] + bar[3] <= screen[1] + EPSILON);
			for (int i = 0; i < RpgHudLayout.ITEM_SKILL_SLOT_COUNT; i++) {
				layout.itemSkillCellGeometry(i, screen[0], screen[1], orbs[i]);
				assertTrue(orbs[i][2] > 0f);
				assertTrue(orbs[i][0] - orbs[i][2] >= bar[0] - EPSILON);
				assertTrue(orbs[i][0] + orbs[i][2] <= bar[0] + bar[2] + EPSILON);
				assertTrue(orbs[i][1] - orbs[i][2] >= bar[1] - EPSILON);
				assertTrue(orbs[i][1] + orbs[i][2] <= bar[1] + bar[3] + EPSILON);
				for (int j = 0; j < i; j++) {
					final float dx = orbs[i][0] - orbs[j][0];
					final float dy = orbs[i][1] - orbs[j][1];
					final float minDist = orbs[i][2] + orbs[j][2];
					assertTrue((dx * dx) + (dy * dy) >= (minDist * minDist) - 0.1f);
				}
			}
		}
	}

	private static void assertConfig(final RpgHudLayout layout, final String id,
			final RpgHudLayout.ModuleConfig expected) {
		assertTrue(layout.modules().containsKey(id), id + " must be stored, not supplied by fallback");
		final RpgHudLayout.ModuleConfig actual = layout.module(id);
		assertEquals(expected.dx, actual.dx, EPSILON, id + ".dx");
		assertEquals(expected.dy, actual.dy, EPSILON, id + ".dy");
		assertEquals(expected.scale, actual.scale, EPSILON, id + ".scale");
		assertEquals(expected.widthScale, actual.widthScale, EPSILON, id + ".widthScale");
		assertEquals(expected.heightScale, actual.heightScale, EPSILON, id + ".heightScale");
		assertEquals(expected.alpha, actual.alpha, EPSILON, id + ".alpha");
		assertEquals(expected.visible, actual.visible, id + ".visible");
	}
}
