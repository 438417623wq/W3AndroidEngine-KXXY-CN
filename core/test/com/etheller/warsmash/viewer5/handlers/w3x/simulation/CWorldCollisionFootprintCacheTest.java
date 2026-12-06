package com.etheller.warsmash.viewer5.handlers.w3x.simulation;

import static org.junit.jupiter.api.Assertions.*;

import java.io.IOException;
import java.util.List;
import java.util.Random;
import java.util.Set;

import org.junit.jupiter.api.Test;

import com.badlogic.gdx.math.Rectangle;
import com.etheller.warsmash.parsers.w3x.wpm.War3MapWpm;
import com.etheller.warsmash.testing.TestObjects;
import com.etheller.warsmash.viewer5.handlers.w3x.environment.PathingGrid;
import com.etheller.warsmash.viewer5.handlers.w3x.environment.PathingGrid.MovementType;
import com.etheller.warsmash.viewer5.handlers.w3x.simulation.behaviors.CBehaviorMove;

class CWorldCollisionFootprintCacheTest {
    @Test
    void endedPhaseReleasesBothSlotsAndRemovedUnitsDoNotReturn() throws Exception {
        CWorldCollision world = collision(); PathingGrid pathing = grid();
        CUnit first = unit(400,400,MovementType.FOOT,16), second = unit(400,400,MovementType.FOOT,16);
        world.addUnit(first); world.addUnit(second);
        world.beginPathingPhase(); query(world,pathing,400,400,2,null,null,MovementType.FOOT);
        Object cache = TestObjects.get(world,"groundFootprintCache");
        assertTrue(java.util.Arrays.asList((Object[])TestObjects.get(cache,"cellUnit1")).contains(second));
        world.endPathingPhase(); assertNoReferences(cache);
        world.removeUnit(second);
        world.beginPathingPhase(); query(world,pathing,400,400,2,null,null,MovementType.FOOT);
        assertFalse(java.util.Arrays.asList((Object[])TestObjects.get(cache,"cellUnit1")).contains(second));
        world.endPathingPhase(); assertNoReferences(cache); world.removeUnit(first);
        for(int i=0;i<10;i++) {
            world.beginPathingPhase(); query(world,pathing,400,400,2,null,null,MovementType.FOOT);
            world.endPathingPhase(); assertNoReferences(cache);
        }
    }

    private static void assertNoReferences(Object cache) {
        for(String field:List.of("cellUnit0","cellUnit1")) {
            for(Object unit:(Object[])TestObjects.get(cache,field)) assertNull(unit);
        }
    }

    private static final int SIZE = 64;

    private static PathingGrid grid() throws IOException {
        final War3MapWpm wpm = new War3MapWpm(null);
        wpm.getSize()[0] = SIZE;
        wpm.getSize()[1] = SIZE;
        wpm.setPathing(new short[SIZE * SIZE]);
        return new PathingGrid(wpm, new float[] { 0, 0 });
    }

    private static CWorldCollision collision() {
        return new CWorldCollision(new Rectangle(0, 0, SIZE * 32, SIZE * 32), 64);
    }

    private static CUnit unit(final float x, final float y, final MovementType movement, final float size) {
        final CUnitType type = TestObjects.allocate(CUnitType.class);
        TestObjects.set(type, "collisionSize", size);
        TestObjects.set(type, "movementType", movement);
        final CUnit unit = TestObjects.allocate(CUnit.class);
        TestObjects.set(unit, "unitType", type);
        TestObjects.set(unit, "life", 100f);
        TestObjects.set(unit, "placement", new CUnitPlacementState());
        TestObjects.set(unit, "death", new CUnitDeathState());
        TestObjects.set(unit, "movement", new CUnitMovementState());
        TestObjects.set(unit, "moveBehavior", TestObjects.allocate(CBehaviorMove.class));
        unit.setX(x);
        unit.setY(y);
        return unit;
    }

    private static boolean query(final CWorldCollision collision, final PathingGrid grid, final float x,
            final float y, final int cells, final CUnit a, final CUnit b, final MovementType type) {
        return collision.intersectsFootprintOtherThan(grid, x, y, cells, a, b, type, Integer.MIN_VALUE);
    }

    private static void equivalent(final CWorldCollision collision, final PathingGrid grid, final float x,
            final float y, final int cells, final CUnit a, final CUnit b, final MovementType type) {
        final boolean expected = query(collision, grid, x, y, cells, a, b, type);
        collision.beginPathingPhase();
        try {
            assertEquals(expected, query(collision, grid, x, y, cells, a, b, type),
                    () -> type + " at " + x + "," + y + " footprint " + cells);
        } finally {
            collision.endPathingPhase();
        }
    }

    @Test
    void cachedQueriesMatchQuadtreeForMixedUnitsAndFootprints() throws IOException {
        final PathingGrid grid = grid();
        final CWorldCollision collision = collision();
        final Random random = new Random(2281);
        final MovementType[] types = { MovementType.FOOT, MovementType.FLOAT, MovementType.AMPHIBIOUS,
                MovementType.FOOT_NO_COLLISION, MovementType.FLY };
        for (int i = 0; i < 100; i++) {
            final CUnit unit = unit(128 + random.nextInt(1700), 128 + random.nextInt(1700),
                    types[i % types.length], new float[] { 0, 8, 16, 32, 64, 96 }[i % 6]);
            if (i % 11 == 0) { TestObjects.set(unit, "hidden", true); }
            if (i % 13 == 0) { unit.movement.noUnitCollision = true; }
            collision.addUnit(unit);
        }
        for (int i = 0; i < 400; i++) {
            equivalent(collision, grid, random.nextInt(2048), random.nextInt(2048), 1 + random.nextInt(7),
                    null, null, (i % 2 == 0) ? MovementType.FOOT : MovementType.AMPHIBIOUS);
        }
    }

    @Test
    void snaredAmphibiousUnitsAreCountedOnceWhenIgnoringTwoUnits() throws IOException {
        final CWorldCollision collision = collision();
        final PathingGrid grid = grid();
        final CUnit a = unit(400, 400, MovementType.AMPHIBIOUS, 16);
        final CUnit b = unit(400, 400, MovementType.FOOT, 16);
        collision.addUnit(a);
        collision.addUnit(b);
        a.movement.moveDisabled = true;
        assertFalse(query(collision, grid, 400, 400, 2, a, b, MovementType.AMPHIBIOUS));
        equivalent(collision, grid, 400, 400, 2, a, b, MovementType.AMPHIBIOUS);
        final CUnit c = unit(400, 400, MovementType.FLOAT, 16);
        collision.addUnit(c);
        assertTrue(query(collision, grid, 400, 400, 2, a, b, MovementType.AMPHIBIOUS));
        equivalent(collision, grid, 400, 400, 2, a, b, MovementType.AMPHIBIOUS);
    }

    @Test
    void disabledUnitRestoredToMovementJoinsCacheAndRemovalInvalidatesNextPhase() throws IOException {
        final CWorldCollision collision = collision();
        final PathingGrid grid = grid();
        final CUnit unit = unit(300, 300, MovementType.FOOT, 16);
        unit.movement.moveDisabled = true;
        collision.addUnit(unit);
        unit.movement.moveDisabled = false;
        unit.setX(600);
        unit.setY(600);
        collision.translate(unit, 300, 300);
        assertTrue(query(collision, grid, 600, 600, 2, null, null, MovementType.FOOT));
        equivalent(collision, grid, 600, 600, 2, null, null, MovementType.FOOT);
        collision.removeUnit(unit);
        equivalent(collision, grid, 600, 600, 2, null, null, MovementType.FOOT);
        assertFalse(query(collision, grid, 600, 600, 2, null, null, MovementType.FOOT));
    }

    @Test
    void oldSaveRebuildsMissingTrackersFromTheExistingTrees() throws IOException {
        final CWorldCollision collision = collision();
        final PathingGrid grid = grid();
        collision.addUnit(unit(400, 400, MovementType.FOOT, 16));
        collision.addUnit(unit(800, 800, MovementType.FLOAT, 16));
        ((List<?>) TestObjects.get(collision, "groundTrackers")).clear();
        ((List<?>) TestObjects.get(collision, "seaTrackers")).clear();
        collision.initAddedFields(Set.of("groundTrackers", "seaTrackers"));
        equivalent(collision, grid, 400, 400, 2, null, null, MovementType.FOOT);
        equivalent(collision, grid, 800, 800, 2, null, null, MovementType.AMPHIBIOUS);
    }

    @Test
    void mapEdgeQueriesRetainQuadtreeRules() throws IOException {
        final CWorldCollision collision = collision();
        final PathingGrid grid = grid();
        collision.addUnit(unit(-40, 400, MovementType.FOOT, 96));
        collision.addUnit(unit(2040, 1000, MovementType.AMPHIBIOUS, 32));
        for (int x = -96; x <= 2112; x += 32) {
            equivalent(collision, grid, x, 400, 3, null, null, MovementType.FOOT);
            equivalent(collision, grid, x, 1000, 3, null, null, MovementType.AMPHIBIOUS);
        }
    }
}
