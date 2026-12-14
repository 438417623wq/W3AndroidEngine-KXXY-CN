package com.etheller.warsmash.parsers.jass.ai;

import java.util.Arrays;

import com.etheller.warsmash.util.WarsmashConstants;
import com.etheller.warsmash.viewer5.handlers.w3x.environment.PathingGrid;
import com.etheller.warsmash.viewer5.handlers.w3x.environment.PathingGrid.PathingFlags;

/**
 * How far a ground unit has to walk from the computer player's town to a place. One search through the pathing cells
 * runs outward from the town; a question carries it on as far as the place asked about, and between questions a few
 * cells per game step are settled ahead (warm), so that a question seldom finds work left to do and no game step pays
 * for a whole map. The terrain is read again after a while, as trees fall and buildings rise: the new search is
 * made ahead in the background and takes over when it is complete.
 */
final class AIWalking {
	private static final float CELL = 32f;
	/** dx, dy and the cells a step passes through, which all have to be open. */
	private static final int[][] STEPS = { { 1, 0 }, { -1, 0 }, { 0, 1 }, { 0, -1 }, { 1, 1, 1, 0, 0, 1 },
			{ 1, -1, 1, 0, 0, -1 }, { -1, 1, -1, 0, 0, 1 }, { -1, -1, -1, 0, 0, -1 }, { 2, 1, 1, 0, 1, 1 },
			{ 2, -1, 1, 0, 1, -1 }, { -2, 1, -1, 0, -1, 1 }, { -2, -1, -1, 0, -1, -1 }, { 1, 2, 0, 1, 1, 1 },
			{ 1, -2, 0, -1, 1, -1 }, { -1, 2, 0, 1, -1, 1 }, { -1, -2, 0, -1, -1, -1 } };
	private static final float[] STEP_COSTS = new float[STEPS.length];
	static {
		for (int i = 0; i < STEPS.length; i++) {
			STEP_COSTS[i] = CELL * (float) StrictMath.hypot(STEPS[i][0], STEPS[i][1]);
		}
	}
	private static final int NEAREST_OPEN_CELLS = 3;
	/** A town stands on blocked cells, the walk starts at the open cell nearest its centre. */
	private static final int HOME_OPEN_CELLS = 8;

	/** A town that moved less than this has the same walking distances for every purpose of the computer player. */
	private static final float HOME_SLACK = 256f;
	private static final int REFRESH_TICKS = (int) (60f / WarsmashConstants.SIMULATION_STEP_TIME);
	/** Cells one background step settles, and how many game steps lie between the steps of one computer player. */
	private static final int WARM_CELLS = 1000;
	private static final int WARM_PERIOD = 4;
	/** The first search is made ahead from this step on (a computer player later for each player index, so that they do not start together), and a refresh this long before the old search is due. */
	private static final int WARM_START_TICKS = 600;
	private static final int WARM_LEAD_TICKS = 400;
	/** The first slices of a search are small (the code is not yet compiled), growing by this much up to {@link #WARM_CELLS}. */
	private static final int WARM_RAMP = 100;
	/** Before the first search starts, cells of a throwaway search that make the code hot, and the cells cleaned per step after it. */
	private static final int BURN_CELLS = 24000;
	private static final int BURN_SLICE = 250;
	private static final int CLEAN_CELLS = 100000;

	private final PathingGrid grid;
	private float homeX;
	private float homeY;
	private final int width;
	private final int height;
	private int builtTick;
	/** The overlay version when the search began; what changed after it is in the grid's change log. */
	private int builtVersion;
	private int startCell;
	/** The last step a question was asked in; a search nobody asks for is not refreshed. */
	private int askedTick;
	private int slices;
	/** Cells before this index hold the unreached state, the rest may still hold a finished search. */
	private int cleanFrom;
	private int burnLeft;
	private final float[] distances;
	private final boolean[] settled;
	private final Heap heap;

	private AIWalking(final PathingGrid grid, final float homeX, final float homeY, final int tick,
			final AIWalking previous) {
		this.grid = grid;
		this.homeX = homeX;
		this.homeY = homeY;
		this.builtTick = tick;
		this.askedTick = tick;
		this.width = grid.getWidth();
		this.height = grid.getHeight();
		final boolean reuse = (previous != null) && (previous.grid == grid)
				&& (previous.distances.length == (this.width * this.height));
		this.distances = reuse ? previous.distances : new float[this.width * this.height];
		this.settled = reuse ? previous.settled : new boolean[this.distances.length];
		final int from = reuse ? previous.cleanFrom : 0;
		Arrays.fill(this.distances, from, this.distances.length, Float.MAX_VALUE);
		Arrays.fill(this.settled, from, this.distances.length, false);
		this.heap = reuse ? previous.heap : new Heap(heapCapacity(this.width, this.height));
		this.heap.size = 0;
		this.builtVersion = grid.getOverlayVersion();
		final int start = nearestOpen(this.grid.getCellX(homeX), this.grid.getCellY(homeY), HOME_OPEN_CELLS);
		this.startCell = start;
		if (start >= 0) {
			this.distances[start] = 0;
			this.heap.push(0, start);
		}
	}

	/** Arrays for a search that is not yet wanted; they are made clean and hot ahead of it (see {@link #prepare}). */
	private AIWalking(final PathingGrid grid, final int tick) {
		this.grid = grid;
		this.builtTick = tick;
		this.askedTick = tick;
		this.width = grid.getWidth();
		this.height = grid.getHeight();
		this.distances = new float[this.width * this.height];
		this.settled = new boolean[this.distances.length];
		this.heap = new Heap(heapCapacity(this.width, this.height));
	}

	private static int heapCapacity(final int width, final int height) {
		return Math.max(1024, 8 * (width + height));
	}

	private boolean near(final float x, final float y) {
		return (Math.abs(this.homeX - x) <= HOME_SLACK) && (Math.abs(this.homeY - y) <= HOME_SLACK);
	}

	private boolean complete() {
		return this.heap.size == 0;
	}

	/** The search made ahead takes the place of the one in use. */
	private static void takeOver(final AIController ai, final AIWalking next) {
		ai.walkingSpare = ai.walking;
		ai.walking = next;
		ai.walkingNext = null;
	}

	/** Arrays of a search nobody uses any more, or new ones. */
	private static AIWalking spare(final AIController ai, final PathingGrid grid) {
		final AIWalking spare = ai.walkingSpare;
		ai.walkingSpare = null;
		return (spare != null) && (spare.grid == grid) ? spare : null;
	}

	static AIWalking of(final AIController ai, final float homeX, final float homeY) {
		final PathingGrid grid = ai.simulation.getPathingGrid();
		final int tick = ai.simulation.getGameTurnTick();
		ai.walkingAsked = true;
		AIWalking walking = ai.walking;
		final AIWalking next = ai.walkingNext;
		if ((next != null) && (next.grid == grid) && next.near(homeX, homeY)
				&& ((walking == null) || (walking.grid != grid) || !walking.near(homeX, homeY)
						|| (((tick - walking.builtTick) > REFRESH_TICKS) && next.complete()))) {
			takeOver(ai, next);
			walking = next;
		}
		if ((walking == null) || (walking.grid != grid) || !walking.near(homeX, homeY)
				|| ((tick - walking.builtTick) > (2 * REFRESH_TICKS))) {
			if ((walking != null) && (walking.grid == grid) && walking.revalidate(tick, homeX, homeY)) {
				walking.askedTick = tick;
				return walking;
			}
			final AIWalking spare = spare(ai, grid);
			ai.walking = new AIWalking(grid, homeX, homeY, tick, spare != null ? spare : walking);
			walking = ai.walking;
		}
		walking.askedTick = tick;
		return walking;
	}

	/**
	 * Called every game step of a computer player: settles a few cells of the search ahead of the questions, and
	 * starts the search that will replace the one in use when the town has moved or the terrain is due to be read again.
	 */
	static void warm(final AIController ai) {
		if (((ai.ticks + ai.playerIndex) % WARM_PERIOD) != 0) {
			return;
		}
		final PathingGrid grid = ai.simulation.getPathingGrid();
		if (grid == null) {
			return;
		}
		prepare(ai, grid);
		if (((ai.ticks < (WARM_START_TICKS + (20 * ai.playerIndex))) && !ai.walkingAsked)
				|| !ai.attackCaptain.isHomeSet()) {
			return;
		}
		final int tick = ai.simulation.getGameTurnTick();
		final float homeX = ai.attackCaptain.getHomeX();
		final float homeY = ai.attackCaptain.getHomeY();
		final AIWalking walking = ai.walking;
		final AIWalking next = ai.walkingNext;
		if ((walking == null) || (walking.grid != grid)) {
			ai.walking = new AIWalking(grid, homeX, homeY, tick, spare(ai, grid));
			ai.walking.settle(ai.walking.nextSlice());
		}
		else if ((next != null) && (next.grid == grid)) {
			next.settle(next.nextSlice());
			if (next.complete() && next.near(homeX, homeY)
					&& (!walking.near(homeX, homeY) || ((tick - walking.builtTick) > REFRESH_TICKS))) {
				takeOver(ai, next);
			}
		}
		else if (!walking.near(homeX, homeY) || (((tick - walking.builtTick) >= (REFRESH_TICKS - WARM_LEAD_TICKS))
				&& ((tick - walking.askedTick) < (2 * REFRESH_TICKS)))) {
			if (walking.revalidate(tick, homeX, homeY)) {
				return;
			}
			ai.walkingNext = new AIWalking(grid, homeX, homeY, tick, spare(ai, grid));
			ai.walkingNext.settle(ai.walkingNext.nextSlice());
		}
		else if (!walking.complete()) {
			walking.settle(walking.nextSlice());
		}
	}

	private int nextSlice() {
		this.slices++;
		return Math.min(WARM_CELLS, WARM_RAMP * this.slices);
	}

	/**
	 * Keeps arrays ready for the next search, a little each step: made and cleaned, for the first search also run through
	 * a few thousand cells of a throwaway search so that the code is compiled by the time it counts. A retired search's
	 * arrays are cleaned the same way.
	 */
	private static void prepare(final AIController ai, final PathingGrid grid) {
		AIWalking spare = ai.walkingSpare;
		if (spare == null) {
			if (ai.walkingNext == null) {
				ai.walkingSpare = new AIWalking(grid, ai.simulation.getGameTurnTick());
				ai.walkingSpare.burnLeft = (ai.walking == null) ? -1 : 0;
			}
			return;
		}
		if (spare.grid != grid) {
			ai.walkingSpare = null;
			return;
		}
		if (spare.burnLeft > 0) {
			spare.ensureFresh();
			final int cells = Math.min(BURN_SLICE, spare.burnLeft);
			spare.settle(cells);
			spare.burnLeft = spare.heap.size == 0 ? 0 : spare.burnLeft - cells;
			spare.cleanFrom = 0;
		}
		else if (spare.cleanFrom < spare.distances.length) {
			final int end = Math.min(spare.distances.length, spare.cleanFrom + CLEAN_CELLS);
			Arrays.fill(spare.distances, spare.cleanFrom, end, Float.MAX_VALUE);
			Arrays.fill(spare.settled, spare.cleanFrom, end, false);
			spare.cleanFrom = end;
			spare.heap.size = 0;
		}
		else if (spare.burnLeft < 0) {
			spare.burnLeft = spare.seedBurn();
		}
	}

	/** Starts a throwaway search at an open cell of the map's middle parts, if there is one. @return its cell budget */
	private int seedBurn() {
		// The middle of the map, then its four inner corners (in quarters).
		final int[] quarters = { 2, 2, 1, 1, 3, 1, 1, 3, 3, 3 };
		for (int i = 0; i < quarters.length; i += 2) {
			final int start = nearestOpen((this.width * quarters[i]) / 4, (this.height * quarters[i + 1]) / 4,
					HOME_OPEN_CELLS);
			if (start >= 0) {
				this.distances[start] = 0;
				this.heap.push(0, start);
				this.cleanFrom = 0;
				return BURN_CELLS;
			}
		}
		return 0;
	}

	private boolean open(final int cx, final int cy) {
		return (cx >= 0) && (cy >= 0) && (cx < this.width) && (cy < this.height)
				&& ((this.grid.getCellPathing(cx, cy) & PathingFlags.UNWALKABLE) == 0);
	}

	/** open for a cell known to be inside the map, with the overlay already read up to date ({@link #ensureFresh}). */
	private boolean openInside(final int cx, final int cy) {
		return (this.grid.getCellPathingInside(cx, cy) & PathingFlags.UNWALKABLE) == 0;
	}

	/** The grid lays its overlay down again on the first read after a removal: once here, not at every cell. */
	private void ensureFresh() {
		if ((this.width > 0) && (this.height > 0)) {
			this.grid.getCellPathing(0, 0);
		}
	}

	/** Carries the search on until the cell is final or nothing is left to reach. */
	private void advanceTo(final int target) {
		ensureFresh();
		while (!this.settled[target] && settleNext()) {
			// next cell
		}
	}

	/** Carries the search on by up to the number of cells. */
	private void settle(final int cells) {
		ensureFresh();
		for (int i = 0; (i < cells) && settleNext(); i++) {
			// next cell
		}
	}

	/** @return false when nothing is left to reach */
	private boolean settleNext() {
		final float[] distances = this.distances;
		final boolean[] settled = this.settled;
		final Heap heap = this.heap;
		final int width = this.width;
		while (heap.size > 0) {
			final float cost = heap.topCost();
			final int cell = heap.pop();
			if ((cost > distances[cell]) || settled[cell]) {
				continue;
			}
			settled[cell] = true;
			final int x = cell % width;
			final int y = cell / width;
			// Two cells from the edge every cell a step looks at is inside the map.
			final boolean inside = (x >= 2) && (y >= 2) && (x < (width - 2)) && (y < (this.height - 2));
			for (int stepIndex = 0; stepIndex < STEPS.length; stepIndex++) {
				final int[] step = STEPS[stepIndex];
				final int nx = x + step[0];
				final int ny = y + step[1];
				if (!inside && ((nx < 0) || (ny < 0) || (nx >= width) || (ny >= this.height))) {
					continue;
				}
				final float next = cost + STEP_COSTS[stepIndex];
				final int neighbor = (ny * width) + nx;
				// A cell already reached as near is no change, however the rest of the step reads.
				if (next >= distances[neighbor]) {
					continue;
				}
				if (inside ? !openInside(nx, ny) : !open(nx, ny)) {
					continue;
				}
				boolean clear = true;
				for (int i = 2; (i < step.length) && clear; i += 2) {
					clear = inside ? openInside(x + step[i], y + step[i + 1]) : open(x + step[i], y + step[i + 1]);
				}
				if (!clear) {
					continue;
				}
				distances[neighbor] = next;
				heap.push(next, neighbor);
			}
			return true;
		}
		return false;
	}

	/**
	 * A finished search stands, as if made again at this step, when nothing in the grid has changed since it began and
	 * the town's open cell is the same. (A change anywhere near the town, a building or a felled tree, shifts the
	 * distances of the cells behind it, so any change makes the search new.)
	 */
	private boolean revalidate(final int tick, final float homeX, final float homeY) {
		if (!complete() || (this.grid.getOverlayVersion() != this.builtVersion)
				|| (nearestOpen(this.grid.getCellX(homeX), this.grid.getCellY(homeY), HOME_OPEN_CELLS) != this.startCell)) {
			return false;
		}
		this.builtTick = tick;
		this.homeX = homeX;
		this.homeY = homeY;
		return true;
	}

	private int nearestOpen(final int cx, final int cy, final int radius) {
		int best = -1;
		int bestDistance = Integer.MAX_VALUE;
		for (int dy = -radius; dy <= radius; dy++) {
			for (int dx = -radius; dx <= radius; dx++) {
				final int d = (dx * dx) + (dy * dy);
				if ((d < bestDistance) && open(cx + dx, cy + dy)) {
					bestDistance = d;
					best = ((cy + dy) * this.width) + cx + dx;
				}
			}
		}
		return best;
	}

	/**
	 * @return the walking distance to the open cell nearest the place, or -1 where no way leads there
	 */
	float distanceTo(final float x, final float y) {
		return distanceTo(x, y, NEAREST_OPEN_CELLS);
	}

	/** @return the same for the open cell nearest the place within radius cells; 0 asks for the place's own cell */
	float distanceTo(final float x, final float y, final int radius) {
		final int cell = nearestOpen(this.grid.getCellX(x), this.grid.getCellY(y), radius);
		if (cell < 0) {
			return -1;
		}
		advanceTo(cell);
		return this.settled[cell] ? this.distances[cell] : -1;
	}

	/** A binary heap of cells ordered by cost. */
	private static final class Heap {
		private float[] costs;
		private int[] cells;
		int size;

		Heap(final int capacity) {
			this.costs = new float[Math.max(capacity, 16)];
			this.cells = new int[this.costs.length];
		}

		float topCost() {
			return this.costs[0];
		}

		void push(final float cost, final int cell) {
			if (this.size == this.costs.length) {
				this.costs = Arrays.copyOf(this.costs, this.size * 2);
				this.cells = Arrays.copyOf(this.cells, this.size * 2);
			}
			int i = this.size++;
			while (i > 0) {
				final int parent = (i - 1) >> 1;
				if (this.costs[parent] <= cost) {
					break;
				}
				this.costs[i] = this.costs[parent];
				this.cells[i] = this.cells[parent];
				i = parent;
			}
			this.costs[i] = cost;
			this.cells[i] = cell;
		}

		int pop() {
			final int top = this.cells[0];
			final float cost = this.costs[--this.size];
			final int cell = this.cells[this.size];
			int i = 0;
			while (true) {
				int child = (2 * i) + 1;
				if (child >= this.size) {
					break;
				}
				if (((child + 1) < this.size) && (this.costs[child + 1] < this.costs[child])) {
					child++;
				}
				if (this.costs[child] >= cost) {
					break;
				}
				this.costs[i] = this.costs[child];
				this.cells[i] = this.cells[child];
				i = child;
			}
			this.costs[i] = cost;
			this.cells[i] = cell;
			return top;
		}
	}
}
