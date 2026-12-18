package com.etheller.warsmash.viewer5.handlers.w3x;

import static com.etheller.warsmash.testing.TestObjects.*;
import static org.junit.jupiter.api.Assertions.*;

import java.util.ArrayDeque;
import java.util.HashMap;
import java.util.List;
import java.util.function.BooleanSupplier;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import com.badlogic.gdx.files.FileHandle;
import com.etheller.warsmash.lan.LockstepTurnManager;
import com.etheller.warsmash.networking.GameTurnManager;
import com.etheller.warsmash.viewer5.TextureLoadQueue;
import com.etheller.warsmash.viewer5.handlers.w3x.simthread.*;
import com.etheller.warsmash.viewer5.handlers.w3x.simulation.CSimulation;

class SerialOpeningTest {
	private SimThreadMode previous;
	private War3MapViewer viewer;
	private MapViewerSimThread thread;
	private Game game;

	private static class Game extends CSimulation {
		SimFrameRing ring;
		int tick;
		Thread worker;

		private Game() {
			super(null, 0, 0, null, null, null, null, null, null, null, null, null, null, null, null, null, null, null);
		}

		@Override public int getGameTurnTick() { return tick; }
		@Override public void update() {
			worker = Thread.currentThread();
			tick++;
			publish();
		}
		void publish() {
			final SimFrame frame = ring.beginWrite();
			assertNotNull(frame);
			frame.tick = tick;
			frame.gameTimeMillis = tick * 50L;
			ring.publish();
		}
	}

	@BeforeEach void setUp() {
		previous = SimThreadMode.current();
		SimThreadMode.set(SimThreadMode.SERIAL);
		viewer = allocate(War3MapViewer.class);
		viewer.anyReady = true;
		viewer.fastForwardTarget = -1;
		viewer.gameTurnManager = GameTurnManager.LOCAL;
		set(viewer, "dynamicShadowManager", allocate(DynamicShadowManager.class));
		set(viewer, "typePrewarm", new MapViewerTypePrewarm());
		set(viewer, "itemToRenderPeer", new HashMap<>());
		set(viewer, "widgets", new War3MapViewer.WidgetList());
		set(viewer, "scenes", List.of());
		set(viewer, "pendingModels", new ArrayDeque<>());
		set(viewer, "deferredTextureLoads", new TextureLoadQueue(null, 1, 1024));
		set(viewer, "pathingPartsPending", new ArrayDeque<>());
		set(viewer, "scriptDialogPause", (BooleanSupplier) () -> false);
		thread = new MapViewerSimThread(viewer, null);
		set(viewer, "simThread", thread);
		game = allocate(Game.class);
		viewer.simulation = game;
		game.ring = (SimFrameRing) get(thread, "ring");
		game.publish();
		thread.attach(game);
	}

	@AfterEach void tearDown() {
		try {
			if (thread != null) thread.shutdown();
		} finally {
			SimThreadGuard.reset();
			SimThreadMode.set(previous);
		}
	}

	@Test void startupKeepsTheLastFrameAndCompletesEachTurnOnce() {
		viewer.gameTurnManager = new GameTurnManager() {
			int turns;
			public void turnCompleted(int tick) {
				assertSame(game.worker, Thread.currentThread());
				assertEquals(++turns, tick);
				game.publish();
			}
			public int getLatestCompletedTurn() { return Integer.MAX_VALUE; }
			public void framesSkipped(float skipped) { fail(); }
		};
		assertFalse(viewer.prepareFirstFrameNext());
		for (int i = 1; i <= 8; i++) {
			assertFalse(viewer.prepareFirstFrameNext());
			assertEquals(i, game.tick);
			assertEquals(i, game.ring.latest().tick);
		}
		assertNotSame(Thread.currentThread(), game.worker);
		assertEquals(17, game.ring.publishedCount());
		assertFalse(viewer.prepareFirstFrameNext());
		assertTrue(viewer.prepareFirstFrameNext());
		assertEquals(1f, viewer.getFirstFrameRatio());
		assertTrue((boolean) get(viewer, "openingStepsPlayed"));
		assertEquals(8, viewer.getPresentedTick());
		assertTrue(viewer.prepareFirstFrameNext());
		assertEquals(8, game.tick);
		assertNotNull(game.ring.beginWrite());
	}

	@Test void scriptPauseStopsFurtherSteps() {
		set(viewer, "scriptDialogPause", (BooleanSupplier) () -> game.tick == 1);
		assertEquals(1, thread.playOpeningSteps(1));
		assertEquals(0, thread.playOpeningSteps(1));
		assertEquals(1, game.tick);
	}

	@Test void lanDoesNotAdvanceWhileLoading() {
		viewer.gameTurnManager = allocate(LockstepTurnManager.class);
		assertTrue(viewer.prepareFirstFrameNext());
		assertEquals(0, game.tick);
	}

	@Test void savedGameDoesNotAdvanceWhileLoading() {
		set(viewer, "savedGameToLoad", new FileHandle("save"));
		assertTrue(viewer.prepareFirstFrameNext());
		assertEquals(0, game.tick);
	}

	@Test void neverWaitForeverForUnfinishedArt() {
		set(viewer, "openingAssetWaitStart", 1L);
		assertEquals(true, call(viewer, "finishOpeningAssets", new Class<?>[] { long.class }, 2_000_000_001L));
	}
}
