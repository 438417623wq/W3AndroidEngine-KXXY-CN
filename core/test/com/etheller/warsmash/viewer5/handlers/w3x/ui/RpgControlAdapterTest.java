package com.etheller.warsmash.viewer5.handlers.w3x.ui;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNotSame;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.List;

import org.junit.jupiter.api.Test;

import com.badlogic.gdx.files.FileHandle;
import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.g2d.BitmapFont;
import com.badlogic.gdx.graphics.g2d.BitmapFont.BitmapFontData;
import com.badlogic.gdx.graphics.g2d.TextureRegion;
import com.badlogic.gdx.graphics.g2d.freetype.FreeTypeFontGenerator;
import com.badlogic.gdx.utils.viewport.FitViewport;
import com.etheller.warsmash.input.touch.ControlScheme;
import com.etheller.warsmash.input.touch.RpgHudLayout;
import com.etheller.warsmash.input.touch.RtsOverlayState;
import com.etheller.warsmash.parsers.fdf.FontGeneratorHolder;
import com.etheller.warsmash.parsers.fdf.GameUI;
import com.etheller.warsmash.parsers.fdf.frames.SimpleFrame;
import com.etheller.warsmash.parsers.fdf.frames.UIFrame;
import com.etheller.warsmash.testing.TestObjects;
import com.etheller.warsmash.viewer5.handlers.w3x.War3MapViewer;

class RpgControlAdapterTest {

	@Test
	void allSchemeTransitionsReleaseTheirDetachedRenderSession() {
		final MeleeUI ui = TestObjects.allocate(MeleeUI.class);
		TestObjects.set(ui, "war3MapViewer", TestObjects.allocate(War3MapViewer.class));
		TestObjects.set(ui, "commands", new MeleeUICommands(ui));
		TestObjects.set(ui, "input", new MeleeUIInput(ui));
		ui.tooltipFrame = new SimpleFrame("tooltip", null);
		final RpgControlAdapter adapter = new RpgControlAdapter(ui);
		try {
			for (final ControlScheme from : ControlScheme.values()) {
				for (final ControlScheme to : ControlScheme.values()) {
					if (from == to) continue;
					for (int repeat = 0; repeat < 5; repeat++) {
						adapter.changeScheme(from);
						adapter.changeScheme(null);
						assertNull(ui.rpg);
						adapter.changeScheme(to);
						assertEquals(to.isRpgLike(), ui.rpg != null);
					}
				}
			}
		}
		finally { adapter.close(); }
	}

	private static final class RecordingFont extends BitmapFont {
		int disposals;

		RecordingFont() {
			super(new BitmapFontData(), new TextureRegion(), false);
			getData().capHeight = 20;
		}

		@Override
		public void dispose() {
			this.disposals++;
		}
	}

	private static final class RecordingGenerator extends FreeTypeFontGenerator {
		List<RecordingFont> created;

		private RecordingGenerator() {
			super((FileHandle) null);
		}

		@Override
		public BitmapFont generateFont(final FreeTypeFontParameter parameter) {
			final RecordingFont font = new RecordingFont();
			this.created.add(font);
			return font;
		}

		@Override
		public void dispose() {
		}
	}

	@Test
	void rpgSchemeParsingAndDefaultsMatchDesign() {
		assertEquals(ControlScheme.RPG, ControlScheme.parse("Rpg", ControlScheme.TOUCH));
		assertEquals(ControlScheme.RPG, ControlScheme.parse("rpg", ControlScheme.TOUCH));
		assertTrue(ControlScheme.RPG.usesFingers());
		assertTrue(ControlScheme.RPG.usesMobileControls());
		assertTrue(ControlScheme.CUSTOM.usesFingers());
		assertTrue(ControlScheme.CUSTOM.usesMobileControls());
		assertTrue(ControlScheme.CUSTOM.isRpgLike());
		assertFalse(ControlScheme.AUTO_LR.isRpgLike());
		assertFalse(ControlScheme.RTS.usesMobileControls());
		assertFalse(ControlScheme.TOUCH.usesMobileControls());

		final RtsOverlayState state = RtsOverlayState.get();
		assertEquals(2.63f, RtsOverlayState.DEFAULT_RPG_JOYSTICK_SCALE, 0.001f);
		assertEquals(0.02f, RtsOverlayState.DEFAULT_RPG_JOYSTICK_DEADZONE, 0.001f);
		assertEquals(3.0f, RtsOverlayState.DEFAULT_RPG_FOLLOW_HOLD_SEC, 0.001f);
		final float oldScale = state.rpgJoystickScale();
		final float oldDz = state.rpgJoystickDeadzone();
		final float oldHold = state.rpgFollowHoldSec();
		final String oldCmds = state.rpgCustomCommands();
		try {
			state.setRpgJoystickScale(99f);
			assertEquals(RtsOverlayState.MAX_RPG_JOYSTICK_SCALE, state.rpgJoystickScale(), 0.001f);
			state.setRpgJoystickDeadzone(-1f);
			assertEquals(RtsOverlayState.MIN_RPG_JOYSTICK_DEADZONE, state.rpgJoystickDeadzone(), 0.001f);
			state.setRpgFollowHoldSec(99f);
			assertEquals(RtsOverlayState.MAX_RPG_FOLLOW_HOLD_SEC, state.rpgFollowHoldSec(), 0.001f);
			state.setRpgCustomCommands("  ");
			assertEquals(RtsOverlayState.DEFAULT_RPG_CUSTOM_COMMANDS, state.rpgCustomCommands());
		}
		finally {
			state.setRpgJoystickScale(oldScale);
			state.setRpgJoystickDeadzone(oldDz);
			state.setRpgFollowHoldSec(oldHold);
			state.setRpgCustomCommands(oldCmds);
		}
	}

	@Test
	void controlsAreCreatedOnEntryAndReleasedOnExitWithoutLeakingHook() {
		final MeleeUI ui = TestObjects.allocate(MeleeUI.class);
		TestObjects.set(ui, "war3MapViewer", TestObjects.allocate(War3MapViewer.class));
		final RpgControlAdapter adapter = new RpgControlAdapter(ui);

		adapter.changeScheme(ControlScheme.RTS);
		assertNull(ui.rpg);
		assertNull(TestObjects.get(ui.war3MapViewer, "beforeRenderHook"));

		adapter.changeScheme(ControlScheme.RPG);
		final MeleeUIRpg first = ui.rpg;
		assertNotNull(first);
		assertNotNull(TestObjects.get(ui.war3MapViewer, "beforeRenderHook"));

		adapter.changeScheme(ControlScheme.RPG);
		assertSame(first, ui.rpg, "Repeated RPG notifications must not allocate another controller");

		adapter.close();
		assertNull(ui.rpg);
		assertNull(TestObjects.get(ui.war3MapViewer, "beforeRenderHook"));

		adapter.changeScheme(ControlScheme.RPG);
		assertNotSame(first, ui.rpg, "Disposed RPG controllers must not be reused");
		adapter.close();
	}

	@Test
	void rpgReleasesItsCameraHookForEveryOtherScheme() {
		final MeleeUI ui = TestObjects.allocate(MeleeUI.class);
		TestObjects.set(ui, "war3MapViewer", TestObjects.allocate(War3MapViewer.class));
		TestObjects.set(ui, "commands", new MeleeUICommands(ui));
		TestObjects.set(ui, "input", new MeleeUIInput(ui));
		TestObjects.set(ui, "rpgAdapter", new RpgControlAdapter(ui));
		ui.tooltipFrame = new SimpleFrame("tooltip", null);

		for (final ControlScheme scheme : ControlScheme.values()) {
			if (scheme.isRpgLike()) {
				continue;
			}
			ui.controlSchemeChanged(ControlScheme.RPG);
			assertNotNull(ui.rpg);
			assertNotNull(TestObjects.get(ui.war3MapViewer, "beforeRenderHook"));
			ui.controlSchemeChanged(scheme);
			assertNull(ui.rpg);
			assertNull(TestObjects.get(ui.war3MapViewer, "beforeRenderHook"));
		}
	}

	@Test
	void cinematicsAndModalFramesPreventRpgInput() {
		final MeleeUI ui = TestObjects.allocate(MeleeUI.class);
		TestObjects.set(ui, "scriptDialogs", new ArrayList<>());
		ui.userControlEnabled = true;
		ui.userUIEnabled = true;
		assertTrue(RpgControlAdapter.inputAllowed(ui));
		ui.userControlEnabled = false;
		assertFalse(RpgControlAdapter.inputAllowed(ui));
		ui.userControlEnabled = true;
		ui.userUIEnabled = false;
		assertFalse(RpgControlAdapter.inputAllowed(ui));
		ui.userUIEnabled = true;
		final UIFrame modal = new SimpleFrame("modal", null);
		modal.setVisible(true);
		TestObjects.set(ui, "modalFrames", new UIFrame[] { modal });
		assertFalse(RpgControlAdapter.inputAllowed(ui));
	}

	@Test
	void rpgOwnsAndDisposesItsFontWithoutAffectingSharedCache() {
		final RecordingGenerator generator = TestObjects.allocate(RecordingGenerator.class);
		generator.created = new ArrayList<>();
		final FontGeneratorHolder holder = new FontGeneratorHolder("rpg-font-test", generator);
		final GameUI root = TestObjects.allocate(GameUI.class);
		TestObjects.set(root, "fontGenerator", holder);
		TestObjects.set(root, "fontParam", new FreeTypeFontGenerator.FreeTypeFontParameter());
		TestObjects.set(root, "viewport", new FitViewport(1280, 720));

		final MeleeUI ui = TestObjects.allocate(MeleeUI.class);
		ui.rootFrame = root;
		ui.tooltipFrame = new SimpleFrame("tooltip", null);
		TestObjects.set(ui, "commands", new MeleeUICommands(ui));
		TestObjects.set(ui, "input", new MeleeUIInput(ui));
		TestObjects.set(ui, "war3MapViewer", TestObjects.allocate(War3MapViewer.class));
		final RpgControlAdapter adapter = new RpgControlAdapter(ui);
		try {
			final RecordingFont shared = (RecordingFont) root.generateFont(0.036f);
			RecordingFont prev = null;
			for (int i = 0; i < 6; i++) {
				adapter.changeScheme(ControlScheme.RPG);
				TestObjects.set(ui.rpg, "unit", 720f);
				TestObjects.set(ui.rpg, "layoutHeight", 720);
				ui.rpg.makeFont();
				final RecordingFont owned = (RecordingFont) TestObjects.get(ui.rpg, "font");
				assertNotSame(shared, owned);
				assertNotSame(prev, owned);
				owned.getData().setScale(1.8f);
				owned.setColor(Color.YELLOW);
				assertEquals(1f, shared.getData().scaleX);
				assertEquals(Color.WHITE, shared.getColor());
				adapter.changeScheme(ControlScheme.RTS);
				assertEquals(1, owned.disposals);
				assertEquals(0, shared.disposals);
				assertNull(ui.rpg);
				assertSame(shared, root.generateFont(0.036f));
				prev = owned;
			}
		}
		finally {
			adapter.close();
			holder.dispose();
		}
	}

	@Test
	void rpgHudLayoutRoundTripsModulesAndCustomCommandButtons() {
		final RpgHudLayout base = RpgHudLayout.defaultLayout();
		assertEquals(new java.util.HashSet<>(RpgHudLayout.allModuleIds()), base.modules().keySet());
		assertModuleConfig(base, RpgHudLayout.MOD_TARGET_LOCK, RpgHudLayout.ModuleConfig.defaults());
		assertModuleConfig(base, RpgHudLayout.MOD_STOP, RpgHudLayout.ModuleConfig.defaults());
		assertModuleConfig(base, RpgHudLayout.MOD_HOLD, RpgHudLayout.ModuleConfig.defaults());
		assertEquals(0, base.commands().size());
		final List<RpgHudLayout.CommandButton> nextCmds = new ArrayList<>(base.commands());
		nextCmds.add(new RpgHudLayout.CommandButton("cmd_suiji", "随机", "-suiji", 0.45f, 0.30f, 1.2f, 0.85f, true));
		final RpgHudLayout modified = base
				.withModule(RpgHudLayout.MOD_COMBAT, new RpgHudLayout.ModuleConfig(-0.05f, 0.08f, 1.15f, 0.9f, true))
				.withModule(RpgHudLayout.MOD_TOP_RESOURCES, new RpgHudLayout.ModuleConfig(0.1f, -0.02f, 0.9f, 0.7f, false))
				.withCommands(nextCmds);

		final RpgHudLayout restored = RpgHudLayout.read(modified.toJson());
		assertNotNull(restored);
		assertEquals(-0.05f, restored.module(RpgHudLayout.MOD_COMBAT).dx, 0.001f);
		assertEquals(1.15f, restored.module(RpgHudLayout.MOD_COMBAT).scale, 0.001f);
		assertFalse(restored.module(RpgHudLayout.MOD_TOP_RESOURCES).visible);
		assertEquals(1, restored.commands().size());
		final RpgHudLayout.CommandButton added = restored.commands().get(0);
		assertEquals("随机", added.label);
		assertEquals("-suiji", added.command);
		assertEquals(0.45f, added.xFrac, 0.001f);
		assertEquals(0.30f, added.yFrac, 0.001f);
		assertNull(RpgHudLayout.read("not-valid-json"));
	}

	@Test
	void legacyHudLayoutAddsStopAndHoldDefaultsWithoutChangingSavedSettings() {
		// Keep this fixture in the old eleven-module format, independent of the current writer.
		final String legacyJson = "{\"v\":1,\"modules\":{"
				+ "\"minimap\":{},\"units\":{},\"topActions\":{},\"topResources\":{},\"topMenu\":{},"
				+ "\"inventory\":{},\"npc\":{},\"joystick\":{},\"classicStats\":{},"
				+ "\"combat\":{\"dx\":-0.21,\"dy\":0.13,\"s\":1.1,\"a\":0.85,\"v\":false},"
				+ "\"pickup\":{\"dx\":0.32,\"dy\":-0.24,\"s\":0.9,\"a\":0.75,\"v\":false}},"
				+ "\"commands\":[{\"id\":\"cmd_saved\",\"l\":\"Saved\",\"c\":\"-suiji\","
				+ "\"x\":0.42,\"y\":0.31,\"s\":1.2,\"a\":0.6,\"v\":false}]}";
		final RpgHudLayout restored = RpgHudLayout.read(legacyJson);
		assertNotNull(restored);
		assertEquals(new java.util.HashSet<>(RpgHudLayout.allModuleIds()), restored.modules().keySet());
		assertModuleConfig(restored, RpgHudLayout.MOD_STOP, RpgHudLayout.ModuleConfig.defaults());
		assertModuleConfig(restored, RpgHudLayout.MOD_HOLD, RpgHudLayout.ModuleConfig.defaults());
		assertModuleConfig(restored, RpgHudLayout.MOD_COMBAT,
				new RpgHudLayout.ModuleConfig(-0.21f, 0.13f, 1.1f, 0.85f, false));
		assertModuleConfig(restored, RpgHudLayout.MOD_PICKUP,
				new RpgHudLayout.ModuleConfig(0.32f, -0.24f, 0.9f, 0.75f, false));
		assertEquals(1, restored.commands().size());
		final RpgHudLayout.CommandButton saved = restored.commands().get(0);
		assertEquals("cmd_saved", saved.id);
		assertEquals("Saved", saved.label);
		assertEquals("-suiji", saved.command);
		assertEquals(0.42f, saved.xFrac, 0.001f);
		assertEquals(0.31f, saved.yFrac, 0.001f);
		assertEquals(1.2f, saved.scale, 0.001f);
		assertEquals(0.6f, saved.alpha, 0.001f);
		assertFalse(saved.visible);
	}

	@Test
	void stopAndHoldRoundTripIndependentlyOfCombatAndPickup() {
		final RpgHudLayout.ModuleConfig combat = new RpgHudLayout.ModuleConfig(-0.21f, 0.13f, 1.1f, 0.85f, false);
		final RpgHudLayout.ModuleConfig pickup = new RpgHudLayout.ModuleConfig(0.32f, -0.24f, 0.9f, 0.75f, true);
		final RpgHudLayout base = RpgHudLayout.defaultLayout()
				.withModule(RpgHudLayout.MOD_COMBAT, combat)
				.withModule(RpgHudLayout.MOD_PICKUP, pickup);

		for (final boolean stopVisible : new boolean[] { false, true }) {
			final RpgHudLayout.ModuleConfig stop = new RpgHudLayout.ModuleConfig(0.15f, -0.16f, 0.75f, 0.45f,
					stopVisible);
			final RpgHudLayout.ModuleConfig hold = new RpgHudLayout.ModuleConfig(-0.31f, 0.29f, 1.35f, 0.65f,
					!stopVisible);
			final RpgHudLayout modified = base.withModule(RpgHudLayout.MOD_STOP, stop)
					.withModule(RpgHudLayout.MOD_HOLD, hold);
			final RpgHudLayout restored = RpgHudLayout.read(modified.toJson());
			assertNotNull(restored);
			assertEquals(new java.util.HashSet<>(RpgHudLayout.allModuleIds()), restored.modules().keySet());
			assertModuleConfig(restored, RpgHudLayout.MOD_STOP, stop);
			assertModuleConfig(restored, RpgHudLayout.MOD_HOLD, hold);
			assertModuleConfig(restored, RpgHudLayout.MOD_COMBAT, combat);
			assertModuleConfig(restored, RpgHudLayout.MOD_PICKUP, pickup);
		}
		assertModuleConfig(base, RpgHudLayout.MOD_STOP, RpgHudLayout.ModuleConfig.defaults());
		assertModuleConfig(base, RpgHudLayout.MOD_HOLD, RpgHudLayout.ModuleConfig.defaults());
	}

	private static void assertModuleConfig(final RpgHudLayout layout, final String id,
			final RpgHudLayout.ModuleConfig expected) {
		assertTrue(layout.modules().containsKey(id), id + " must be stored, not supplied by module() fallback");
		final RpgHudLayout.ModuleConfig actual = layout.module(id);
		assertEquals(expected.dx, actual.dx, 0.001f, id + ".dx");
		assertEquals(expected.dy, actual.dy, 0.001f, id + ".dy");
		assertEquals(expected.scale, actual.scale, 0.001f, id + ".scale");
		assertEquals(expected.alpha, actual.alpha, 0.001f, id + ".alpha");
		assertEquals(expected.visible, actual.visible, id + ".visible");
	}
}
