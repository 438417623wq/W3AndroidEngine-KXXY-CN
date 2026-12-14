package com.etheller.warsmash.util;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;

import org.junit.jupiter.api.Test;

import com.badlogic.gdx.math.Rectangle;

/**
 * The tree that keeps what its leaves cover finds, in the same order, what the tree before the cover cache and the
 * whole-node shortcut found, whatever is added and taken out.
 */
class QuadtreeIdentityTest {
	private static final class Obj {
		final int id;
		Rectangle current;
		Rectangle reference;

		Obj(final int id) {
			this.id = id;
		}
	}

	private static Rectangle randomRect(final Random random, final Rectangle world) {
		final int kind = random.nextInt(10);
		if (kind == 0) {
			return new Rectangle(world.x, world.y, world.width, world.height);
		}
		if (kind == 2) {
			return new Rectangle(world.x - 100, world.y - 100, world.width + 200, world.height + 200);
		}
		if (kind == 3) {
			// half of the world, on a quarter border
			return new Rectangle(world.x, world.y + (world.height / 2), world.width, world.height / 2);
		}
		if (kind == 4) {
			// without width or height
			return new Rectangle(world.x + random.nextInt((int) world.width), world.y + random.nextInt((int) world.height),
					random.nextBoolean() ? 0 : 64, 0);
		}
		final int width = 32 + random.nextInt((int) (world.width / (1 + random.nextInt(6))));
		final int height = 32 + random.nextInt((int) (world.height / (1 + random.nextInt(6))));
		return new Rectangle(world.x + random.nextInt((int) world.width) - 200, world.y + random.nextInt((int) world.height) - 200,
				width, height);
	}

	private static String enumerate(final Quadtree<Obj> tree, final Rectangle query) {
		final StringBuilder out = new StringBuilder();
		tree.intersect(query, (QuadtreeIntersector<Obj>) o -> {
			out.append(o.id).append(',');
			return false;
		});
		return out.toString();
	}

	private static String enumerateReference(final ReferenceQuadtree<Obj> tree, final Rectangle query) {
		final StringBuilder out = new StringBuilder();
		tree.intersect(query, (QuadtreeIntersector<Obj>) o -> {
			out.append(o.id).append(',');
			return false;
		});
		return out.toString();
	}

	private void run(final long seed, final boolean keepCoveringLeaves, final Rectangle world, final int operations) {
		final Random random = new Random(seed);
		final Quadtree<Obj> tree = new Quadtree<>(new Rectangle(world), keepCoveringLeaves);
		final ReferenceQuadtree<Obj> reference = new ReferenceQuadtree<>(new Rectangle(world), keepCoveringLeaves);
		final List<Obj> inTree = new ArrayList<>();
		int nextId = 0;
		for (int op = 0; op < operations; op++) {
			final int what = random.nextInt(10);
			if ((what < 6) || inTree.isEmpty()) {
				final Obj obj = new Obj(nextId++);
				final Rectangle rect = randomRect(random, world);
				obj.current = new Rectangle(rect);
				obj.reference = new Rectangle(rect);
				tree.add(obj, obj.current);
				reference.add(obj, obj.reference);
				inTree.add(obj);
			}
			else if (what < 9) {
				final Obj obj = inTree.remove(random.nextInt(inTree.size()));
				tree.remove(obj, obj.current);
				reference.remove(obj, obj.reference);
			}
			else {
				final Obj obj = inTree.get(random.nextInt(inTree.size()));
				final float dx = random.nextInt(600) - 300;
				final float dy = random.nextInt(600) - 300;
				tree.translate(obj, obj.current, dx, dy);
				reference.translate(obj, obj.reference, dx, dy);
			}
			if ((op % 25) == 0) {
				assertEquals(reference.nodeCount(), tree.nodeCount(), "nodes after " + op + " operations, seed " + seed);
				for (int q = 0; q < 6; q++) {
					final Rectangle query = ((q == 0) && ((op % 200) == 0)) ? new Rectangle(world)
							: new Rectangle(world.x + random.nextInt((int) world.width), world.y + random.nextInt((int) world.height),
									1 + random.nextInt(900), 1 + random.nextInt(900));
					assertEquals(enumerateReference(reference, query), enumerate(tree, query),
							"query " + query + " after " + op + " operations, seed " + seed);
				}
			}
		}
	}

	@Test
	void sameAsBeforeWhenLeavesKeepCovering() {
		for (long seed = 1; seed <= 4; seed++) {
			run(seed, true, new Rectangle(-6016, -6016, 12032, 12032), 450);
			run(seed + 100, true, new Rectangle(-1024, -1024, 2048, 2048), 450);
		}
	}

	@Test
	void sameAsBeforeWhenLeavesDoNotKeepCovering() {
		for (long seed = 1; seed <= 3; seed++) {
			run(seed, false, new Rectangle(-6016, -6016, 12032, 12032), 350);
		}
	}
}
