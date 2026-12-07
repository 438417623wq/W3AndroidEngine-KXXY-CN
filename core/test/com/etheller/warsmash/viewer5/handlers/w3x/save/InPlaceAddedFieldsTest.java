package com.etheller.warsmash.viewer5.handlers.w3x.save;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Random;
import java.util.Set;

import org.junit.jupiter.api.Test;

import com.etheller.warsmash.parsers.w3x.wpm.War3MapWpm;
import com.etheller.warsmash.testing.TestObjects;
import com.etheller.warsmash.util.ArgbImage;
import com.etheller.warsmash.viewer5.handlers.w3x.environment.PathingGrid;
import com.etheller.warsmash.viewer5.handlers.w3x.environment.PathingGrid.RemovablePathingMapInstance;
import com.etheller.warsmash.viewer5.handlers.w3x.simulation.CSimulation;

/**
 * The simulation and the pathing grid of the loading game are read in place. A save from before a field existed brings
 * none of it, and what the loading game holds there must not stand for the saved game.
 */
class InPlaceAddedFieldsTest {
	private static final int SIZE = 64;

	private static PathingGrid grid() throws IOException {
		final War3MapWpm wpm = new War3MapWpm(null);
		wpm.getSize()[0] = SIZE;
		wpm.getSize()[1] = SIZE;
		wpm.setPathing(new short[SIZE * SIZE]);
		return new PathingGrid(wpm, new float[] { 0, 0 });
	}

	private static ArgbImage block() {
		final int[] pixels = new int[16];
		java.util.Arrays.fill(pixels, 0xFFFF0000);
		return new ArgbImage(4, 4, pixels);
	}

	private static RemovablePathingMapInstance placed(final PathingGrid grid, final float x, final float y) {
		final RemovablePathingMapInstance instance = grid.createRemovablePathingOverlayTexture(x, y, 0, block());
		instance.add();
		return instance;
	}

	private static final String[] ADDED_SINCE_FIRST_SAVES = { "overlayStale", "removedCells", "removedCount",
			"instanceBlocks", "refreshStamp", "changeVersions", "changeCells", "changesLogged",
			"changesDroppedVersion", "changesSuppressed", "scriptFlags" };

	@SuppressWarnings("unchecked")
	private static int indexedInstances(final PathingGrid grid, final Set<Object> instances) {
		int found = 0;
		for (final List<Object> inBlock : ((Map<Long, List<Object>>) TestObjects.get(grid, "instanceBlocks")).values()) {
			for (final Object instance : inBlock) {
				instances.add(instance);
				found++;
			}
		}
		return found;
	}

	@Test
	void anOldSavesPathingInstancesAreIndexedAndNothingOfTheLoadingGameWaits() throws Exception {
		final PathingGrid saved = grid();
		placed(saved, 200, 200);
		final InPlaceOldSave old = InPlaceOldSave.of(saved, "pathing").without(PathingGrid.class,
				ADDED_SINCE_FIRST_SAVES);

		// The loading game placed something of its own and took another away again, which is not yet laid down.
		final PathingGrid target = grid();
		placed(target, 1000, 1000);
		placed(target, 1500, 1500).remove();
		assertTrue((Boolean) TestObjects.get(target, "overlayStale"));
		assertTrue(((Integer) TestObjects.get(target, "removedCount")) > 0);
		final int versionBefore = target.getOverlayVersion();

		assertSame(target, old.loadInto(target, "pathing"));

		assertFalse((Boolean) TestObjects.get(target, "overlayStale"));
		assertEquals(0, (Integer) TestObjects.get(target, "removedCount"));
		final Set<Object> indexed = new HashSet<>();
		final int entries = indexedInstances(target, indexed);
		assertEquals(1, indexed.size(), "the instances the index reaches");
		assertTrue(entries >= 1);
		assertSame(((Set<?>) TestObjects.get(target, "dynamicPathingInstances")).iterator().next(),
				indexed.iterator().next());
		// A reader that knew the grid before the load learns nothing of what changed: it works everything out again.
		assertEquals(-1, target.collectOverlayChanges(versionBefore, new int[16]));
		assertEquals(-1, target.collectOverlayChanges(target.getOverlayVersion() - 1, new int[16]));
		assertEquals(0, target.collectOverlayChanges(target.getOverlayVersion(), new int[16]));
		assertNull(TestObjects.get(target, "scriptFlags"));
	}

	@Test
	void takingAnInstanceOutAfterAnOldLoadLaysDownOnlyTheSavedOnes() throws Exception {
		final PathingGrid saved = grid();
		final RemovablePathingMapInstance keep = placed(saved, 200, 200);
		final RemovablePathingMapInstance drop = placed(saved, 800, 800);
		final InPlaceOldSave old = InPlaceOldSave.of(saved, "pathing").without(PathingGrid.class,
				ADDED_SINCE_FIRST_SAVES);
		final PathingGrid target = grid();
		placed(target, 800, 800);
		old.loadInto(target, "pathing");

		RemovablePathingMapInstance loadedDrop = null;
		RemovablePathingMapInstance loadedKeep = null;
		for (final Object instance : (Set<?>) TestObjects.get(target, "dynamicPathingInstances")) {
			final float x = (Float) TestObjects.get(instance, "positionX");
			if (x > 500) {
				loadedDrop = (RemovablePathingMapInstance) instance;
			}
			else {
				loadedKeep = (RemovablePathingMapInstance) instance;
			}
		}
		assertNotNull(loadedDrop);
		assertNotNull(loadedKeep);
		final byte[] overlay = (byte[]) TestObjects.get(target, "dynamicPathingOverlay");
		final int cellKeep = target.getCellY(200) * target.getWidth() + target.getCellX(200);
		final int cellDrop = target.getCellY(800) * target.getWidth() + target.getCellX(800);
		assertTrue(overlay[cellKeep] != 0);
		assertTrue(overlay[cellDrop] != 0);

		loadedDrop.remove();
		// Reads the overlay, which lays down what is left.
		target.getCellPathing(0, 0);
		assertTrue(overlay[cellDrop] == 0, "the removed instance's cell is open again");
		assertTrue(overlay[cellKeep] != 0, "the saved instance that stays still blocks");
	}

	@Test
	void aSimulationFromBeforeTheCombatStreamTakesItFromItsMainStream() throws Exception {
		final CSimulation saved = TestObjects.allocate(CSimulation.class);
		TestObjects.set(saved, "gameTurnTick", 40);
		TestObjects.set(saved, "seededRandom", new Random(77));
		final InPlaceOldSave old = InPlaceOldSave.of(saved, "simulation").without(CSimulation.class, "combatRandom",
				"started", "startUnitCount");

		final CSimulation target = TestObjects.allocate(CSimulation.class);
		final Random newGamesStream = new Random(5);
		TestObjects.set(target, "combatRandom", newGamesStream);
		TestObjects.set(target, "seededRandom", new Random(1));
		TestObjects.set(target, "gameTurnTick", 0);
		old.loadInto(target, "simulation");

		assertEquals(40, TestObjects.get(target, "gameTurnTick"));
		assertNull(TestObjects.get(target, "combatRandom"));
		
		// Made from the saved main stream the first time it is asked for, as for a save from before it existed.
		assertNotNull(target.getCombatRandom());
		assertTrue(target.getCombatRandom() != newGamesStream);
		// The loaded game is far past the first steps, in which the map's own units are made.
		assertEquals(true, TestObjects.get(target, "started"));
	}

	@Test
	void aSimulationSavedWithinTheFirstStepsIsStillAtTheMapStart() throws Exception {
		final CSimulation saved = TestObjects.allocate(CSimulation.class);
		TestObjects.set(saved, "gameTurnTick", 1);
		TestObjects.set(saved, "seededRandom", new Random(77));
		final InPlaceOldSave old = InPlaceOldSave.of(saved, "simulation").without(CSimulation.class, "started");
		final CSimulation target = TestObjects.allocate(CSimulation.class);
		TestObjects.set(target, "seededRandom", new Random(1));
		old.loadInto(target, "simulation");
		assertEquals(false, TestObjects.get(target, "started"));
	}

	@Test
	void aSimulationOfTheCurrentFormatKeepsWhatItSaved() throws Exception {
		final CSimulation saved = TestObjects.allocate(CSimulation.class);
		final Random combat = new Random(9);
		TestObjects.set(saved, "gameTurnTick", 40);
		TestObjects.set(saved, "combatRandom", combat);
		TestObjects.set(saved, "seededRandom", new Random(77));
		TestObjects.set(saved, "started", false);
		final InPlaceOldSave current = InPlaceOldSave.of(saved, "simulation");
		final CSimulation target = TestObjects.allocate(CSimulation.class);
		TestObjects.set(target, "seededRandom", new Random(1));
		TestObjects.set(target, "started", true);
		current.loadInto(target, "simulation");
		assertNotNull(TestObjects.get(target, "combatRandom"));
		assertEquals(false, TestObjects.get(target, "started"));
	}
}
