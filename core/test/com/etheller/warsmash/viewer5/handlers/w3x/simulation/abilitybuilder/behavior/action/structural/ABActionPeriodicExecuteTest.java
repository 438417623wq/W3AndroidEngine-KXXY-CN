package com.etheller.warsmash.viewer5.handlers.w3x.simulation.abilitybuilder.behavior.action.structural;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.util.Collections;
import java.util.HashMap;
import java.util.Map;
import java.util.concurrent.atomic.AtomicInteger;

import org.junit.jupiter.api.Test;

import com.etheller.warsmash.testing.TestObjects;
import com.etheller.warsmash.util.WarsmashConstants;
import com.etheller.warsmash.viewer5.handlers.w3x.simulation.CSimulation;
import com.etheller.warsmash.viewer5.handlers.w3x.simulation.CUnit;
import com.etheller.warsmash.viewer5.handlers.w3x.simulation.abilitybuilder.behavior.callback.floatcallbacks.ABFloatCallback;
import com.etheller.warsmash.viewer5.handlers.w3x.simulation.abilitybuilder.core.ABAction;
import com.etheller.warsmash.viewer5.handlers.w3x.simulation.abilitybuilder.core.ABLocalStoreKeys;

public class ABActionPeriodicExecuteTest {
	@Test
	public void periodsOwedAfterTheChannelEndedAreNotRun() {
		final CSimulation sim = TestObjects.allocate(CSimulation.class);
		TestObjects.set(sim, "gameTurnTick", 10);
		final AtomicInteger calls = new AtomicInteger();
		final ABAction action = new ABAction() {
			@Override
			public void runAction(final CSimulation game, final CUnit caster, final Map<String, Object> localStore,
					final int castId) {
				if (calls.incrementAndGet() == 3) {
					localStore.put(ABLocalStoreKeys.CHANNELING, false);
				}
			}
		};
		final ABActionPeriodicExecute periodic = new ABActionPeriodicExecute();
		TestObjects.set(periodic, "periodicActions", Collections.singletonList(action));
		TestObjects.set(periodic, "delaySeconds", new ABFloatCallback() {
			@Override
			public Float callback(final CSimulation game, final CUnit caster, final Map<String, Object> localStore,
					final int castId) {
				return WarsmashConstants.SIMULATION_STEP_TIME;
			}
		});
		final Map<String, Object> store = new HashMap<>();
		store.put(ABLocalStoreKeys.CHANNELING, true);
		// six periods are owed (ticks 5 to 10), the channel ends in the third
		store.put(ABLocalStoreKeys.PERIODICNEXTTICK + 1, 5.0);

		periodic.runAction(sim, null, store, 1);
		assertEquals(3, calls.get());
	}
}
