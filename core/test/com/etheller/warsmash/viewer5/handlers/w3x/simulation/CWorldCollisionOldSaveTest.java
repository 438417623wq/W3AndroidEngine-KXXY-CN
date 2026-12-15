package com.etheller.warsmash.viewer5.handlers.w3x.simulation;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;
import java.util.Set;

import org.junit.jupiter.api.Test;

import com.badlogic.gdx.math.Rectangle;
import com.etheller.warsmash.testing.TestObjects;
import com.etheller.warsmash.viewer5.handlers.w3x.environment.PathingGrid.MovementType;
import com.etheller.warsmash.viewer5.handlers.w3x.simulation.behaviors.CBehaviorMove;

/** A save made before the dying tree, the owner masks and the walker existed still has a working collision world. */
class CWorldCollisionOldSaveTest {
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

	private static void strip(final Object tree) {
		if (tree == null) {
			return;
		}
		TestObjects.set(tree, "masks", null);
		for (final String child : new String[] { "northeast", "northwest", "southwest", "southeast" }) {
			strip(TestObjects.get(tree, child));
		}
	}

	private static final class PlainRules implements com.etheller.warsmash.viewer5.handlers.w3x.save.SavedObjectGraph.Rules {
		@Override
		public String externalName(final Object object) {
			return null;
		}

		@Override
		public boolean isInPlace(final Object object) {
			return false;
		}

		@Override
		public boolean isDropped(final Object object) {
			return false;
		}

		@Override
		public Object replace(final Object object) {
			return object;
		}

		@Override
		public Object resolveExternal(final String name) {
			return null;
		}

		@Override
		public void reportDropped(final Class<?> holder, final String field, final Object object) {
		}
	}

	@Test
	void theWorldWorksAfterASaveAndALoad() throws java.io.IOException {
		final Random random = new Random(5);
		final CWorldCollision collision = new CWorldCollision(new Rectangle(0, 0, SIZE, SIZE), 64f);
		for (int i = 0; i < 100; i++) {
			collision.addUnit(unit(random.nextFloat() * SIZE, random.nextFloat() * SIZE, random.nextInt(8)));
		}
		final java.io.ByteArrayOutputStream bodyBytes = new java.io.ByteArrayOutputStream();
		final com.etheller.warsmash.viewer5.handlers.w3x.save.SavedObjectGraph.Writer writer;
		try (java.io.DataOutputStream bodies = new java.io.DataOutputStream(bodyBytes)) {
			writer = new com.etheller.warsmash.viewer5.handlers.w3x.save.SavedObjectGraph.Writer(new PlainRules(),
					bodies);
			writer.writeRoot(collision);
		}
		final byte[] table = writer.finishTable();
		final CWorldCollision loaded;
		try (java.io.DataInputStream bodies = new java.io.DataInputStream(
				new java.io.ByteArrayInputStream(bodyBytes.toByteArray()))) {
			loaded = (CWorldCollision) new com.etheller.warsmash.viewer5.handlers.w3x.save.SavedObjectGraph.Reader(
					new PlainRules(), table, bodies).readRoot();
		}
		final Rectangle all = new Rectangle(0, 0, SIZE, SIZE);
		final List<CUnit> found = new ArrayList<>();
		loaded.enumUnitsInRectReadOnly(all, (unit) -> {
			found.add(unit);
			return false;
		}, 0xF);
		loaded.enumUnitsInRectReadOnly(all, (unit) -> false, 0xF);
		loaded.ownerChanged();
		final CUnit extra = unit(100, 100, 1);
		loaded.addUnit(extra);
		loaded.removeUnit(extra);
	}

	@Test
	void fieldsTheSaveLackedAreMadeAgain() {
		final Random random = new Random(3);
		final CWorldCollision collision = new CWorldCollision(new Rectangle(0, 0, SIZE, SIZE), 64f);
		final List<CUnit> units = new ArrayList<>();
		for (int i = 0; i < 300; i++) {
			final CUnit unit = unit(random.nextFloat() * SIZE, random.nextFloat() * SIZE, random.nextInt(8));
			units.add(unit);
			collision.addUnit(unit);
		}
		TestObjects.set(collision, "dyingUnitCollision", null);
		strip(TestObjects.get(collision, "anyUnitEnumerableCollision"));

		// This fork keeps the flat footprint cache instead of the owner masks and the walker, so a save made before
		// those carries no field of theirs to make again.
		collision.initAddedFields(Set.of("dyingUnitCollision"));

		assertNotNull(TestObjects.get(collision, "dyingUnitCollision"));
		final Rectangle all = new Rectangle(0, 0, SIZE, SIZE);
		final List<CUnit> plain = new ArrayList<>();
		collision.enumUnitsInRect(all, (unit) -> {
			plain.add(unit);
			return false;
		});
		final List<CUnit> skipping = new ArrayList<>();
		collision.enumUnitsInRectReadOnly(all, (unit) -> {
			skipping.add(unit);
			return false;
		}, 0);
		assertEquals(plain, skipping);
		collision.ownerChanged();
		// A unit that moves in, out and in again goes through every tree of the world.
		final CUnit extra = unit(100, 100, 1);
		collision.addUnit(extra);
		collision.removeUnit(extra);
		collision.addUnit(extra);
	}
}
