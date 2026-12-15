package com.etheller.warsmash.viewer5.handlers.w3x.simthread;

import static org.junit.jupiter.api.Assertions.*;

import java.util.ArrayList;
import java.util.List;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.Timeout;

@Timeout(5)
class SerialSimThreadTest {
    @AfterEach
    void resetThreadOwnership() {
        SimThreadGuard.reset();
    }

    @Test
    void renderCallbacksAndHudScansSeeCompletedUnitMutations() {
        final Thread render = Thread.currentThread();
        final SerialSimThread simulation = new SerialSimThread();
        final List<Integer> units = new ArrayList<>();
        try {
            for (int step = 0; step < 100; step++) {
                final int id = step;
                simulation.run(() -> {
                    assertTrue(simulation.isSimThread());
                    units.add(id);
                    final int count = simulation.callOnRender(() -> {
                        assertSame(render, Thread.currentThread());
                        int seen = 0;
                        for (final Integer unit : units) {
                            assertNotNull(unit);
                            seen++;
                        }
                        return seen;
                    });
                    assertEquals(id + 1, count);
                });
                assertEquals(step + 1, units.size());
                int expected = 0;
                for (final Integer unit : units) {
                    assertEquals(expected++, unit.intValue());
                }
            }
        }
        finally {
            simulation.stop();
        }
    }

    @Test
    void failedStepReachesRenderAndDoesNotBlockNextStep() {
        final SerialSimThread simulation = new SerialSimThread();
        final IllegalStateException failure = new IllegalStateException("map step failed");
        try {
            assertSame(failure, assertThrows(IllegalStateException.class, () -> simulation.run(() -> {
                throw failure;
            })));
            assertDoesNotThrow(() -> simulation.run(() -> assertTrue(simulation.isSimThread())));
        }
        finally {
            simulation.stop();
        }
    }
}
