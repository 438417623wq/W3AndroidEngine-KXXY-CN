package com.etheller.warsmash.viewer5.handlers.w3x.simulation.pathing;

import java.lang.reflect.Field;

import com.etheller.warsmash.util.Log;
import com.etheller.warsmash.viewer5.handlers.w3x.environment.PathingGrid;
import com.etheller.warsmash.viewer5.handlers.w3x.simulation.CSimulation;
import com.etheller.warsmash.viewer5.handlers.w3x.simulation.CUnit;
import com.etheller.warsmash.viewer5.handlers.w3x.simulation.abilities.targeting.AbilityTarget;
import com.etheller.warsmash.viewer5.handlers.w3x.simulation.behaviors.CBehavior;
import com.etheller.warsmash.viewer5.handlers.w3x.simulation.behaviors.CBehaviorMove;

/**
 * Reads what a unit's walk looks like to the path search, for the debug view of paths. It only reads, and only while
 * the simulation is held: nothing it touches changes what the simulation does. The region corridor of a search is
 * kept in the processor only while that search runs, so it is copied when a read meets it and stays until the unit's
 * goal changes.
 */
public final class PathDebugProbe {
	public static final int MAX_POINTS = 256;
	public static final int MAX_BLOCKED = 1024;
	public static final int MAX_CORRIDOR = 16384;
	/** The cells round the unit that are looked at for blocked ground, in each direction. */
	public static final int BLOCKED_RADIUS = 10;
	/** The corridor is looked at on every second cell at least; each point stands for a block of stride x stride cells. */
	public static final int CORRIDOR_STRIDE = 2;
	private static final int CORRIDOR_LOOKS = 40000;
	private static final int CORRIDOR_MARGIN = 40;

	private static Field corridorField;
	private static boolean corridorFieldTried;

	private PathDebugProbe() {
	}

	/** What one read found about one unit. The arrays are kept between reads. */
	public static final class Sample {
		public int handle;
		public float unitX;
		public float unitY;
		public float collision;
		public boolean walking;
		public boolean searching;
		public boolean hasGoal;
		public float goalX;
		public float goalY;
		public int pathCount;
		public final float[] path = new float[MAX_POINTS * 2];
		public int blockedCount;
		public final float[] blocked = new float[MAX_BLOCKED * 2];
		public int corridorCount;
		public final float[] corridor = new float[MAX_CORRIDOR * 2];
		/** The goal the kept corridor was found for. */
		public float corridorGoalX = Float.NaN;
		public float corridorGoalY = Float.NaN;
		/** Whether this read met a search running with a corridor. */
		public boolean corridorLive;
		/** The cells between two points of the corridor. */
		public int corridorStride = CORRIDOR_STRIDE;
		/** Counts the paths found for this unit's goal as far as the reads could see. */
		public int recomputes;
		private final float[] previous = new float[MAX_POINTS * 2];
		private int previousCount;
		private boolean previousSearching;
		private boolean previousWalking;
		private boolean read;

		public void clear() {
			this.handle = 0;
			this.walking = false;
			this.searching = false;
			this.hasGoal = false;
			this.pathCount = 0;
			this.blockedCount = 0;
			this.corridorCount = 0;
			this.corridorLive = false;
			this.corridorGoalX = Float.NaN;
			this.corridorGoalY = Float.NaN;
			this.previousCount = 0;
			this.previousSearching = false;
			this.previousWalking = false;
			this.read = false;
			this.recomputes = 0;
		}
	}

	/**
	 * Reads the unit into the sample.
	 *
	 * @return whether the path was found again since the last read of this sample: a search that ended, or a way that
	 *         is not what is left of the way before it
	 */
	public static boolean read(final CSimulation simulation, final CUnit unit, final Sample out,
			final boolean withBlocked) {
		if (out.handle != unit.getHandleId()) {
			out.clear();
			out.handle = unit.getHandleId();
		}
		out.unitX = unit.getX();
		out.unitY = unit.getY();
		out.collision = unit.getUnitType().getCollisionSize();
		final CBehavior current = unit.getCurrentBehavior();
		final CBehaviorMove move = (current instanceof CBehaviorMove) ? (CBehaviorMove) current : null;
		out.walking = move != null;
		out.searching = (move != null) && move.isPathfindingActive();
		out.hasGoal = false;
		out.pathCount = 0;
		if (move != null) {
			final AbilityTarget goal = move.getTarget();
			if (goal != null) {
				out.hasGoal = true;
				out.goalX = goal.getX();
				out.goalY = goal.getY();
			}
			out.pathCount = unit.copyPathPoints(out.path, 0, MAX_POINTS);
		}
		if ((out.corridorGoalX != out.goalX) || (out.corridorGoalY != out.goalY) || !out.hasGoal) {
			out.corridorCount = 0;
			out.corridorGoalX = out.hasGoal ? out.goalX : Float.NaN;
			out.corridorGoalY = out.hasGoal ? out.goalY : Float.NaN;
		}
		out.corridorLive = false;
		// a search is queued behind others for some ticks before it is marked active, with no way yet
		if (out.searching || (out.walking && (out.pathCount == 0))) {
			readCorridor(simulation, unit, out);
		}
		out.blockedCount = 0;
		if (withBlocked) {
			readBlocked(simulation, unit, out);
		}
		final boolean again = changed(out);
		if (again) {
			out.recomputes++;
		}
		System.arraycopy(out.path, 0, out.previous, 0, out.pathCount * 2);
		out.previousCount = out.pathCount;
		out.previousSearching = out.searching;
		out.previousWalking = out.walking;
		out.read = true;
		return again;
	}

	/** A walk eats its first points away, so the new way is the old one from some point on, unchanged. */
	private static boolean changed(final Sample s) {
		if (s.pathCount == 0) {
			return false;
		}
		if (!s.read) {
			return false;
		}
		if (!s.previousWalking || (s.previousCount == 0)) {
			return true;
		}
		if (s.previousSearching && !s.searching) {
			return true;
		}
		final float x = s.path[0];
		final float y = s.path[1];
		for (int start = 0; start < s.previousCount; start++) {
			if ((s.previous[start * 2] == x) && (s.previous[(start * 2) + 1] == y)) {
				final int left = s.previousCount - start;
				if (left != s.pathCount) {
					return true;
				}
				for (int i = 1; i < left; i++) {
					if ((s.previous[(start + i) * 2] != s.path[i * 2])
							|| (s.previous[((start + i) * 2) + 1] != s.path[(i * 2) + 1])) {
						return true;
					}
				}
				return false;
			}
		}
		return true;
	}

	private static void readBlocked(final CSimulation simulation, final CUnit unit, final Sample out) {
		final PathingGrid grid = simulation.getPathingGrid();
		final int cx = grid.getCellX(out.unitX);
		final int cy = grid.getCellY(out.unitY);
		final int width = grid.getWidth();
		final int height = grid.getHeight();
		final PathingGrid.MovementType type = unit.getMovementType();
		final float collision = out.collision;
		int count = 0;
		for (int y = Math.max(0, cy - BLOCKED_RADIUS); (y <= Math.min(height - 1, cy + BLOCKED_RADIUS))
				&& (count < MAX_BLOCKED); y++) {
			for (int x = Math.max(0, cx - BLOCKED_RADIUS); (x <= Math.min(width - 1, cx + BLOCKED_RADIUS))
					&& (count < MAX_BLOCKED); x++) {
				if (!grid.isCellPathable(x, y, type, collision)) {
					out.blocked[count * 2] = grid.getWorldX(x);
					out.blocked[(count * 2) + 1] = grid.getWorldY(y);
					count++;
				}
			}
		}
		out.blockedCount = count;
	}

	private static void readCorridor(final CSimulation simulation, final CUnit unit, final Sample out) {
		final CPathfindingProcessor[] processors = simulation.getPathfindingProcessors();
		if ((processors == null) || (unit.getPlayerIndex() >= processors.length)
				|| (processors[unit.getPlayerIndex()] == null)) {
			return;
		}
		final RegionGraph regions = corridorOf(processors[unit.getPlayerIndex()]);
		if (regions == null) {
			return;
		}
		final PathingGrid grid = simulation.getPathingGrid();
		final int width = grid.getWidth();
		final int height = grid.getHeight();
		final int minX = Math.max(0, Math.min(grid.getCellX(out.unitX), grid.getCellX(out.goalX)) - CORRIDOR_MARGIN);
		final int maxX = Math.min(width - 1,
				Math.max(grid.getCellX(out.unitX), grid.getCellX(out.goalX)) + CORRIDOR_MARGIN);
		final int minY = Math.max(0, Math.min(grid.getCellY(out.unitY), grid.getCellY(out.goalY)) - CORRIDOR_MARGIN);
		final int maxY = Math.min(height - 1,
				Math.max(grid.getCellY(out.unitY), grid.getCellY(out.goalY)) + CORRIDOR_MARGIN);
		int stride = CORRIDOR_STRIDE;
		while ((((maxX - minX) / stride) + 1) * (((maxY - minY) / stride) + 1) > CORRIDOR_LOOKS) {
			stride++;
		}
		out.corridorStride = stride;
		int count = 0;
		for (int y = minY; (y <= maxY) && (count < MAX_CORRIDOR); y += stride) {
			for (int x = minX; (x <= maxX) && (count < MAX_CORRIDOR); x += stride) {
				if (regions.inCorridor(x, y)) {
					out.corridor[count * 2] = grid.getWorldX(x);
					out.corridor[(count * 2) + 1] = grid.getWorldY(y);
					count++;
				}
			}
		}
		out.corridorCount = count;
		out.corridorLive = true;
	}

	/** The corridor of the search the processor is running now; the field is private to the processor. */
	private static RegionGraph corridorOf(final CPathfindingProcessor processor) {
		if (!corridorFieldTried) {
			corridorFieldTried = true;
			try {
				final Field field = CPathfindingProcessor.class.getDeclaredField("regionCorridor");
				field.setAccessible(true);
				corridorField = field;
			}
			catch (final ReflectiveOperationException | RuntimeException e) {
				Log.info("Path debug: the region corridor cannot be read: " + e);
			}
		}
		if (corridorField == null) {
			return null;
		}
		try {
			return (RegionGraph) corridorField.get(processor);
		}
		catch (final IllegalAccessException e) {
			corridorField = null;
			return null;
		}
	}

	/** One line for a log: where the unit is, what it walks to, the ways points and the corridor cells. */
	public static void describe(final Sample s, final StringBuilder out) {
		out.append("unit=").append(s.handle).append(" at=").append(Math.round(s.unitX)).append(',')
				.append(Math.round(s.unitY)).append(s.searching ? " search" : (s.walking ? " walk" : " idle"));
		if (s.hasGoal) {
			out.append(" goal=").append(Math.round(s.goalX)).append(',').append(Math.round(s.goalY));
		}
		out.append(" points=").append(s.pathCount).append(" path=");
		for (int i = 0; i < s.pathCount; i++) {
			if (i > 0) {
				out.append(';');
			}
			out.append(Math.round(s.path[i * 2])).append(',').append(Math.round(s.path[(i * 2) + 1]));
		}
		out.append(" corridor=").append(s.corridorCount).append(" blocked=").append(s.blockedCount);
	}
}
