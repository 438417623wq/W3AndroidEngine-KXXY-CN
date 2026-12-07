package com.etheller.warsmash.viewer5.handlers.w3x.simulation;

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
 * The walk that leaves out the units of some owners meets the others in the order of the plain walk, whatever
 * happened to the units and their owners since the tree was filled.
 */
class CWorldCollisionOwnerSkipTest {
	private static final float SIZE = 2048f;

	private static CUnit unit(final float x, final float y, final int owner) {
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
		TestObjects.set(unit, "playerIndex", owner);
		unit.setX(x);
		unit.setY(y);
		return unit;
	}

	private static boolean skipped(final int skip, final CUnit unit) {
		return (unit.getPlayerIndex() < CWorldCollision.MAX_OWNER_MASK_BIT) && ((skip & (1 << unit.getPlayerIndex())) != 0);
	}

	private static void check(final CWorldCollision collision, final Random random, final int checks) {
		for (int check = 0; check < checks; check++) {
			final float w = 20 + (random.nextFloat() * 900);
			final Rectangle rect = new Rectangle(random.nextFloat() * SIZE, random.nextFloat() * SIZE, w,
					20 + (random.nextFloat() * 900));
			final int skip = random.nextInt(1 << 8) | (random.nextBoolean() ? 1 << 31 : 0);
			final List<CUnit> expected = new ArrayList<>();
			collision.enumUnitsInRect(rect, (unit) -> {
				if (!skipped(skip & ~(1 << 31), unit)) {
					expected.add(unit);
				}
				return false;
			});
			final List<CUnit> actual = new ArrayList<>();
			collision.enumUnitsInRectReadOnly(rect, (unit) -> {
				if (!skipped(skip & ~(1 << 31), unit)) {
					actual.add(unit);
				}
				return false;
			}, skip);
			assertEquals(expected, actual);
		}
	}

	@Test
	void skippingWalkKeepsOrderThroughMovesRemovalsAndOwnerChanges() {
		final Random random = new Random(7);
		final CWorldCollision collision = new CWorldCollision(new Rectangle(0, 0, SIZE, SIZE), 64f);
		final List<CUnit> units = new ArrayList<>();
		for (int i = 0; i < 700; i++) {
			// Half of them stacked on a few points, so that leaves fill up with one owner.
			final boolean stacked = random.nextBoolean();
			final float x = stacked ? 300 + (random.nextInt(4) * 450) : random.nextFloat() * SIZE;
			final float y = stacked ? 400 + (random.nextInt(3) * 500) : random.nextFloat() * SIZE;
			final int owner = stacked ? random.nextInt(3) : random.nextInt(8);
			final CUnit unit = unit(x, y, random.nextInt(60) == 0 ? 40 : owner);
			units.add(unit);
			collision.addUnit(unit);
		}
		check(collision, random, 300);
		for (int round = 0; round < 6; round++) {
			for (int i = 0; i < 150; i++) {
				final CUnit unit = units.get(random.nextInt(units.size()));
				final float x = Math.max(1, Math.min(SIZE - 1, unit.getX() + (random.nextFloat() * 200) - 100));
				final float y = Math.max(1, Math.min(SIZE - 1, unit.getY() + (random.nextFloat() * 200) - 100));
				final float prevX = unit.getX();
				final float prevY = unit.getY();
				unit.setX(x);
				unit.setY(y);
				collision.translate(unit, x - prevX, y - prevY);
			}
			for (int i = 0; i < 40; i++) {
				final CUnit unit = units.get(random.nextInt(units.size()));
				TestObjects.set(unit, "playerIndex", random.nextInt(8));
			}
			collision.ownerChanged();
			for (int i = 0; i < 20; i++) {
				final CUnit unit = units.remove(random.nextInt(units.size()));
				collision.removeUnit(unit);
			}
			check(collision, random, 150);
		}
	}
}
