package com.etheller.warsmash.viewer5.handlers.w3x.simulation;
import static org.junit.jupiter.api.Assertions.*;
import java.io.IOException;
import org.junit.jupiter.api.Test;
import com.badlogic.gdx.math.Rectangle;
import com.etheller.warsmash.parsers.w3x.wpm.War3MapWpm;
import com.etheller.warsmash.testing.TestObjects;
import com.etheller.warsmash.viewer5.handlers.w3x.environment.PathingGrid;
import com.etheller.warsmash.viewer5.handlers.w3x.environment.PathingGrid.MovementType;
import com.etheller.warsmash.viewer5.handlers.w3x.simulation.behaviors.CBehaviorMove;
class CWorldCollisionFootprintTest {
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


    @Test void removedBlockerAndPathingGridAreNotRetainedByNextQuery() throws Exception {
        CWorldCollision world=collision(); PathingGrid grid=grid();
        CUnit unit=unit(400,400,MovementType.FOOT,16); world.addUnit(unit);
        assertTrue(query(world,grid,400,400,2,null,null,MovementType.FOOT));
        assertSame(unit,world.getFootprintBlocker());
        Object intersector=TestObjects.get(world,"anyUnitExceptTwoIntersector");
        assertNull(TestObjects.get(intersector,"footprintGrid"));
        world.removeUnit(unit);
        assertFalse(query(world,grid,400,400,2,null,null,MovementType.FOOT));
        assertNull(world.getFootprintBlocker());
    }
    @Test void translatedUnitBlocksOnlyItsNewPosition() throws Exception {
        CWorldCollision world=collision(); PathingGrid grid=grid();
        CUnit unit=unit(300,300,MovementType.FOOT,16); world.addUnit(unit);
        unit.setX(600); unit.setY(600); world.translate(unit,300,300);
        assertFalse(query(world,grid,300,300,2,null,null,MovementType.FOOT));
        assertTrue(query(world,grid,600,600,2,null,null,MovementType.FOOT));
    }
    @Test void amphibiousQueryCanIgnoreTwoUnitsAcrossBothTrees() throws Exception {
        CWorldCollision world=collision(); PathingGrid grid=grid();
        CUnit a=unit(400,400,MovementType.AMPHIBIOUS,16),b=unit(400,400,MovementType.FOOT,16);
        world.addUnit(a); world.addUnit(b);
        assertFalse(query(world,grid,400,400,2,a,b,MovementType.AMPHIBIOUS));
        CUnit c=unit(400,400,MovementType.FLOAT,16); world.addUnit(c);
        assertTrue(query(world,grid,400,400,2,a,b,MovementType.AMPHIBIOUS));
        assertSame(c,world.getFootprintBlocker());
    }
}
