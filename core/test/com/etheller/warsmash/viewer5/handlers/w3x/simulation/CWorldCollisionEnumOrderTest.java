package com.etheller.warsmash.viewer5.handlers.w3x.simulation;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;

import org.junit.jupiter.api.Test;

import com.badlogic.gdx.math.Rectangle;
import com.etheller.warsmash.testing.TestObjects;
import com.etheller.warsmash.viewer5.handlers.w3x.environment.PathingGrid.MovementType;
import com.etheller.warsmash.viewer5.handlers.w3x.simulation.behaviors.CBehaviorMove;

/**
 * The enumeration scripts use meets each unit once, in the order of the walk of the tree, and a unit hidden or
 * removed while the callbacks run is treated as the enumeration always did.
 */
class CWorldCollisionEnumOrderTest {
	private static final float SIZE = 2048f;

	private static CUnit unit(final float x, final float y) {
		final CUnitType type = TestObjects.allocate(CUnitType.class);
		TestObjects.set(type, "collisionSize", 16f);
		TestObjects.set(type, "movementType", MovementType.FOOT);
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

	private static List<CUnit> fill(final CWorldCollision collision, final int count) {
		final Random random = new Random(11);
		final List<CUnit> units = new ArrayList<>();
		for (int i = 0; i < count; i++) {
			final boolean stacked = (i % 3) == 0;
			final float x = stacked ? 300 + (random.nextInt(4) * 450) : random.nextFloat() * SIZE;
			final float y = stacked ? 400 + (random.nextInt(3) * 500) : random.nextFloat() * SIZE;
			final CUnit unit = unit(x, y);
			units.add(unit);
			collision.addUnit(unit);
		}
		return units;
	}

	private static int[] order(final CWorldCollision collision, final List<CUnit> units, final Rectangle rect) {
		final List<Integer> found = new ArrayList<>();
		collision.enumUnitsOrCorpsesInRect(rect, (unit) -> {
			found.add(units.indexOf(unit));
			return false;
		});
		return found.stream().mapToInt(Integer::intValue).toArray();
	}

	@Test
	void everyUnitIsMetOnceAndInTheOrderOfTheReadOnlyWalk() {
		final CWorldCollision collision = new CWorldCollision(new Rectangle(0, 0, SIZE, SIZE), 64f);
		final List<CUnit> units = fill(collision, 400);
		final Rectangle all = new Rectangle(-100, -100, SIZE + 200, SIZE + 200);
		final int[] actual = order(collision, units, all);
		assertEquals(units.size(), actual.length);
		assertEquals(units.size(), java.util.Arrays.stream(actual).distinct().count());
		final List<Integer> walk = new ArrayList<>();
		collision.enumUnitsInRectReadOnly(all, (unit) -> {
			walk.add(units.indexOf(unit));
			return false;
		}, 0);
		assertArrayEquals(walk.stream().mapToInt(Integer::intValue).toArray(), actual);
		for (int i = 0; i < 25; i++) {
			final Random random = new Random(i);
			final Rectangle rect = new Rectangle(random.nextFloat() * SIZE, random.nextFloat() * SIZE,
					20 + (random.nextFloat() * 1200), 20 + (random.nextFloat() * 1200));
			final List<Integer> part = new ArrayList<>();
			collision.enumUnitsInRectReadOnly(rect, (unit) -> {
				part.add(units.indexOf(unit));
				return false;
			}, 0);
			assertArrayEquals(part.stream().mapToInt(Integer::intValue).toArray(), order(collision, units, rect));
		}
	}

	@Test
	void theOrderOfAFixedLayoutStaysWhatItWas() {
		final CWorldCollision collision = new CWorldCollision(new Rectangle(0, 0, SIZE, SIZE), 64f);
		final List<CUnit> units = fill(collision, 40);
		assertArrayEquals(ORDER_ALL_40, order(collision, units, new Rectangle(0, 0, SIZE, SIZE)));
		assertArrayEquals(ORDER_PART_40, order(collision, units, new Rectangle(300, 400, 900, 900)));
	}

	@Test
	void aUnitHiddenBeforeItsTurnIsSkippedButOneRemovedMeanwhileIsStillMet() {
		final CWorldCollision collision = new CWorldCollision(new Rectangle(0, 0, SIZE, SIZE), 64f);
		final List<CUnit> units = fill(collision, 40);
		final Rectangle all = new Rectangle(0, 0, SIZE, SIZE);
		final int[] normal = order(collision, units, all);
		final CUnit first = units.get(normal[0]);
		final CUnit hiddenOnly = units.get(normal[1]);
		final CUnit removed = units.get(normal[2]);
		final CUnit last = units.get(normal[normal.length - 1]);
		final List<Integer> met = new ArrayList<>();
		collision.enumUnitsOrCorpsesInRect(all, (unit) -> {
			met.add(units.indexOf(unit));
			if (unit == first) {
				// Hidden, still in the tree: not met. Removed (hidden and out of the tree): met all the same.
				TestObjects.set(hiddenOnly, "hidden", true);
				TestObjects.set(removed, "hidden", true);
				collision.removeUnit(removed);
				TestObjects.set(last, "unenumerable", true);
			}
			return false;
		});
		final List<Integer> expected = new ArrayList<>();
		for (final int index : normal) {
			if ((units.get(index) != hiddenOnly) && (units.get(index) != last)) {
				expected.add(index);
			}
		}
		assertEquals(expected, met);
	}

	private static final int[] ORDER_ALL_40 = { 16, 29, 31, 35, 7, 11, 0, 14, 37, 23, 34, 3, 5, 10, 12, 6, 17, 19, 33, 4, 28, 18,
			26, 1, 8, 24, 27, 30, 36, 39, 13, 25, 32, 2, 15, 38, 21, 22, 9, 20 };
	private static final int[] ORDER_PART_40 = { 17, 19, 33, 4, 28, 18, 1, 8, 24, 27, 30, 36, 39, 15, 21 };
}
