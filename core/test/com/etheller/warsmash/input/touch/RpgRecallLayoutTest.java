package com.etheller.warsmash.input.touch;

import static org.junit.jupiter.api.Assertions.*;
import org.junit.jupiter.api.Test;
import java.util.List;

class RpgRecallLayoutTest {
	@Test void cleanDefaultsKeepRecallAndAllowNewCommands() {
		for (final RpgHudLayout layout : new RpgHudLayout[] { RpgHudLayout.defaultLayout(), RpgHudLayout.lolDefaultLayout() }) {
			assertTrue(layout.commands().isEmpty());
			assertTrue(layout.module(RpgHudLayout.MOD_RECALL).visible);
			final var custom = new RpgHudLayout.CommandButton("cmd_hg", "hg", "hg", .578f, .088f, 1, 1, true);
			assertEquals(1, RpgHudLayout.read(layout.withCommands(List.of(custom)).toJson()).commands().size());
		}
	}

	@Test void migrationRemovesOnlyUntouchedDefaults() {
		final String old = "{\"v\":1,\"commands\":["
				+ "{\"id\":\"cmd_hg\",\"l\":\"hg\",\"c\":\"hg\",\"x\":0.578,\"y\":0.088},"
				+ "{\"id\":\"cmd_qb\",\"l\":\"qb\",\"c\":\"qb\",\"x\":0.632,\"y\":0.088},"
				+ "{\"id\":\"cmd_esc\",\"l\":\"ESC\",\"c\":\"__ESC__\",\"x\":0.578,\"y\":0.172},"
				+ "{\"id\":\"cmd_cx\",\"l\":\"cx\",\"c\":\"cx\",\"x\":0.632,\"y\":0.172}]}";
		assertTrue(RpgHudLayout.read(old).commands().isEmpty());
		final var moved = RpgHudLayout.read(old.replace("0.578,\"y\":0.088", "0.48,\"y\":0.088"));
		assertEquals(1, moved.commands().size());
		assertEquals("cmd_hg", moved.commands().get(0).id);
		assertEquals(.48f, moved.commands().get(0).xFrac, .001f);
		assertEquals(1, RpgHudLayout.read(old.replace("\"l\":\"cx\"", "\"l\":\"查询\"")).commands().size());
		assertEquals(1, RpgHudLayout.read(old.replace("\"id\":\"cmd_hg\"", "\"id\":\"user_hg\"")).commands().size());
	}

	@Test void recallGeometryFitsAtEveryEditorExtreme() {
		for (final float[] size : new float[][] { {1280,720}, {720,1280}, {2400,1080} }) {
			for (final float offset : new float[] { -.85f, 0f, .85f }) {
				final var layout = RpgHudLayout.defaultLayout().withModule(RpgHudLayout.MOD_RECALL,
						new RpgHudLayout.ModuleConfig(offset, offset, 1.45f, .3f, false, 2, 2));
				final float[] rect = new float[4];
				RpgHudLayout.read(layout.toJson()).recallGeometry(size[0], size[1], rect);
				assertTrue(rect[0] >= 0 && rect[1] >= 0);
				assertTrue(rect[0] + rect[2] <= size[0] + .001f);
				assertTrue(rect[1] + rect[3] <= size[1] + .001f);
				assertFalse(RpgHudLayout.read(layout.toJson()).module(RpgHudLayout.MOD_RECALL).visible);
			}
		}
	}
}
