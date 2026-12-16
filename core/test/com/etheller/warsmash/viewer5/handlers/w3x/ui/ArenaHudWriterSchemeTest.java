package com.etheller.warsmash.viewer5.handlers.w3x.ui;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;

import java.util.concurrent.atomic.AtomicInteger;

import org.junit.jupiter.api.Test;

import com.etheller.warsmash.viewer5.handlers.w3x.simthread.UiFrameState;
import com.etheller.warsmash.viewer5.handlers.w3x.simulation.CSimulation;
import com.etheller.warsmash.viewer5.handlers.w3x.simulation.players.CPlayer;
import com.etheller.warsmash.viewer5.handlers.w3x.simulation.players.CPlayerUnitOrderListener;

class ArenaHudWriterSchemeTest {
	@Test
	void withoutTheSchemeNeitherTheHeroNorTheMinionsAreTouched() {
		final ArenaHudWriter writer = new ArenaHudWriter();
		final AtomicInteger heroReads = new AtomicInteger();
		writer.setMinions(new ArenaMinions(new ArenaMinions.Host() {
			@Override
			public CSimulation simulation() {
				throw new AssertionError("minions must not run");
			}

			@Override
			public CPlayer localPlayer() {
				throw new AssertionError("minions must not run");
			}

			@Override
			public CPlayerUnitOrderListener orders() {
				throw new AssertionError("minions must not run");
			}

			@Override
			public void held(final Runnable action) {
				throw new AssertionError("minions must not run");
			}
		}));
		writer.setHero(() -> {
			heroReads.incrementAndGet();
			return null;
		}, 0, 0);
		writer.setSchemeOn(false);
		writer.setOn(false);
		final UiFrameState state = new UiFrameState();
		writer.fill(null, state);
		assertEquals(0, heroReads.get());
		assertEquals(0, state.arena.schemeHero);
		assertFalse(state.arena.written);
	}
}
