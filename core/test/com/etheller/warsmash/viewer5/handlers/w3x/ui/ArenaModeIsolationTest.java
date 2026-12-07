package com.etheller.warsmash.viewer5.handlers.w3x.ui;

import static org.junit.jupiter.api.Assertions.*;

import java.lang.reflect.Proxy;
import java.util.concurrent.atomic.AtomicInteger;

import org.junit.jupiter.api.Test;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.Input;
import com.badlogic.gdx.InputAdapter;
import com.etheller.warsmash.input.touch.ControlScheme;
import com.etheller.warsmash.input.touch.TouchInputRouter;
import com.etheller.warsmash.input.touch.TouchLayout;
import com.etheller.warsmash.input.touch.TouchSettings;
import com.etheller.warsmash.testing.TestObjects;
import com.etheller.warsmash.viewer5.handlers.w3x.War3MapViewer;
import com.etheller.warsmash.viewer5.handlers.w3x.replay.ReplayPlayback;

class ArenaModeIsolationTest {
	@Test
	void hudCameraAndBoardGateRequiresNativeArenaAndStopsDuringTransitions() {
		final Input previousInput = Gdx.input;
		final TouchInputRouter previousRouter = TouchInputRouter.installedRouter();
		final InputAdapter screen = new InputAdapter();
		Gdx.input = (Input) Proxy.newProxyInstance(Input.class.getClassLoader(), new Class<?>[] { Input.class },
				(proxy, method, args) -> method.getName().equals("getInputProcessor") ? screen : null);
		try {
			final MeleeUI ui = TestObjects.allocate(MeleeUI.class);
			final War3MapViewer viewer = TestObjects.allocate(War3MapViewer.class);
			TestObjects.set(ui, "war3MapViewer", viewer);
			for (final ControlScheme scheme : ControlScheme.values()) {
				for (final TouchLayout layout : TouchLayout.values()) {
					final TouchInputRouter router = new TouchInputRouter(TouchSettings.defaults(1f, scheme), () -> 1000L, false);
					TouchInputRouter.install(router);
					router.setTouchLayout(layout);
					router.drain();
					assertEquals((scheme == ControlScheme.TOUCH) && (layout == TouchLayout.HERO_ARENA),
							ui.arenaSchemeOn(), scheme + " / " + layout);
					router.setScheme(ControlScheme.MOBA);
					assertFalse(ui.arenaSchemeOn(), "Stop before the next drain, too");
				}
			}
			final TouchInputRouter router = new TouchInputRouter(TouchSettings.defaults(1f, ControlScheme.TOUCH), () -> 1000L, false);
			TouchInputRouter.install(router);
			router.setTouchLayout(TouchLayout.HERO_ARENA);
			router.drain();
			TestObjects.set(viewer, "replaySession", TestObjects.allocate(ReplayPlayback.class));
			assertFalse(ui.arenaSchemeOn(), "Replays cannot activate arena controls");
		}
		finally {
			Gdx.input = previousInput;
			TouchInputRouter.install(previousRouter);
		}
	}

	@Test
	void leavingArenaClearsFollowLockAndHeldHeroAndStopsTheOldStickOnce() {
		final MeleeUI ui = TestObjects.allocate(MeleeUI.class);
		TestObjects.set(ui, "mobaAdapter", new MobaControlAdapter(ui));
		TestObjects.set(ui, "rpgAdapter", new RpgControlAdapter(ui));
		final ArenaTargetLock lock = new ArenaTargetLock();
		lock.attacked(42);
		TestObjects.set(ui, "arenaLock", lock);
		TestObjects.set(ui, "arenaHeldSlot", 3);
		ui.arenaFollow = true;
		final AtomicInteger stops = new AtomicInteger();
		final HeroStick stick = new HeroStick(new HeroStick.Orders() {
			public void move(final float x, final float y) { }
			public void stop() {
				assertEquals(0, lock.target(), "An exit must not resume a previous attack");
				stops.incrementAndGet();
			}
		});
		stick.update(1000, 1, 0, 0, 0);
		TestObjects.set(ui, "stick", stick);
		ui.controlSchemeChanged(null);
		ui.controlSchemeChanged(ControlScheme.RTS);
		assertFalse(ui.arenaFollow);
		assertEquals(-1, TestObjects.get(ui, "arenaHeldSlot"));
		assertNull(TestObjects.get(ui, "stick"));
		assertEquals(1, stops.get());
	}
}
