package com.etheller.warsmash.viewer5.handlers.w3x.ui;

import java.util.List;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.graphics.GL20;
import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.g2d.SpriteBatch;
import com.badlogic.gdx.graphics.glutils.ShapeRenderer;
import com.badlogic.gdx.graphics.glutils.ShapeRenderer.ShapeType;
import com.badlogic.gdx.math.Vector2;
import com.badlogic.gdx.math.Vector3;
import com.badlogic.gdx.utils.TimeUtils;
import com.etheller.warsmash.util.DebugPaths;
import com.etheller.warsmash.util.Log;
import com.etheller.warsmash.viewer5.Camera;
import com.etheller.warsmash.viewer5.handlers.w3x.rendersim.RenderUnit;
import com.etheller.warsmash.viewer5.handlers.w3x.simulation.CUnit;
import com.etheller.warsmash.viewer5.handlers.w3x.simulation.pathing.PathDebugProbe;

/**
 * The debug view of paths of a test build (see {@link DebugPaths}): for each selected unit, the way it walks as a line
 * on the ground through all its waypoints to a marker at the goal, the region corridor the search kept to, the cells
 * round the first unit that it cannot enter, and a flash of the line when the way was found again. The simulation is
 * read a few times a second while it is held; the draw in between uses what was read.
 */
final class PathDebugOverlay {
	private static final int MAX_UNITS = 12;
	private static final long SAMPLE_MILLIS = 150;
	private static final long DUMP_SAMPLE_MILLIS = 50;
	private static final long FLASH_MILLIS = 700;
	private static final float LINE = 0.0042f;
	private static final float LIFT = 6f;
	private static final int CIRCLE_SEGMENTS = 20;

	private static final Color UNDERLAY = new Color(0f, 0f, 0f, 0.75f);
	private static final Color PATH = new Color(0f, 0.95f, 1f, 1f);
	private static final Color FLASH = new Color(1f, 1f, 1f, 1f);
	private static final Color GOAL = new Color(1f, 0.1f, 0.85f, 1f);
	private static final Color CORRIDOR = new Color(1f, 0.85f, 0f, 0.13f);
	private static final Color BLOCKED = new Color(1f, 0.15f, 0.05f, 0.42f);
	private static final Color BLOCKED_EDGE = new Color(0f, 0f, 0f, 0.55f);

	private final MeleeUI ui;
	private final PathDebugProbe.Sample[] samples = new PathDebugProbe.Sample[MAX_UNITS];
	private final long[] flashStart = new long[MAX_UNITS];
	private final float[] dumpedGoalX = new float[MAX_UNITS];
	private final float[] dumpedGoalY = new float[MAX_UNITS];
	private final int[] dumpedCorridor = new int[MAX_UNITS];
	private final StringBuilder line = new StringBuilder(256);
	private final Runnable sampler = this::sample;
	private final Vector2 point = new Vector2();
	private final Vector2 edge = new Vector2();
	private final Vector2 previous = new Vector2();
	private final Vector3 world = new Vector3();
	private ShapeRenderer shapes;
	private int count;
	private long lastSample;
	private long now;
	private boolean searching;

	PathDebugOverlay(final MeleeUI ui) {
		this.ui = ui;
		for (int i = 0; i < MAX_UNITS; i++) {
			this.samples[i] = new PathDebugProbe.Sample();
			this.dumpedGoalX[i] = Float.NaN;
			this.dumpedGoalY[i] = Float.NaN;
		}
	}

	void dispose() {
		if (this.shapes != null) {
			this.shapes.dispose();
			this.shapes = null;
		}
	}

	/** Draws under the interface, in the interface's own pass; the batch is running and is left running. */
	void render(final SpriteBatch batch) {
		this.now = TimeUtils.millis();
		// a way being searched is looked at on every frame: the corridor of a search is there only while it runs
		if (this.searching || ((this.now - this.lastSample) >= (DebugPaths.isDump() ? DUMP_SAMPLE_MILLIS : SAMPLE_MILLIS))) {
			this.lastSample = this.now;
			if (!this.ui.war3MapViewer.tryWhileSimulationHeld(this.sampler)) {
				// a step runs now: look again on the next frame
				this.lastSample = 0;
			}
		}
		if (this.count == 0) {
			return;
		}
		if (this.shapes == null) {
			this.shapes = new ShapeRenderer(8192);
		}
		batch.end();
		this.shapes.setProjectionMatrix(batch.getProjectionMatrix());
		Gdx.gl.glEnable(GL20.GL_BLEND);
		Gdx.gl.glBlendFunc(GL20.GL_SRC_ALPHA, GL20.GL_ONE_MINUS_SRC_ALPHA);
		this.shapes.begin(ShapeType.Filled);
		for (int i = 0; i < this.count; i++) {
			final PathDebugProbe.Sample sample = this.samples[i];
			drawCells(sample.corridor, sample.corridorCount, sample.corridorStride * 16f, CORRIDOR);
			if (i == 0) {
				drawCells(sample.blocked, sample.blockedCount, 16f, BLOCKED);
			}
		}
		for (int i = 0; i < this.count; i++) {
			drawPath(this.samples[i], this.now - this.flashStart[i]);
		}
		this.shapes.end();
		this.shapes.begin(ShapeType.Line);
		if (this.count > 0) {
			drawCells(this.samples[0].blocked, this.samples[0].blockedCount, 16f, BLOCKED_EDGE);
		}
		this.shapes.end();
		Gdx.gl.glDisable(GL20.GL_BLEND);
		batch.begin();
	}

	private void sample() {
		final List<RenderUnit> selected = this.ui.selectedUnits;
		int n = 0;
		boolean hot = false;
		for (int i = 0; (i < selected.size()) && (n < MAX_UNITS); i++) {
			final CUnit unit = selected.get(i).getSimulationUnit();
			if ((unit == null) || unit.isDead() || unit.isHidden()) {
				continue;
			}
			final PathDebugProbe.Sample sample = this.samples[n];
			final boolean again = PathDebugProbe.read(this.ui.war3MapViewer.simulation, unit, sample, n == 0);
			hot |= sample.searching || (sample.walking && (sample.pathCount == 0));
			if (again) {
				this.flashStart[n] = this.now;
			}
			if (DebugPaths.isDump()) {
				dump(n, sample, again);
			}
			n++;
		}
		this.count = n;
		this.searching = hot;
	}

	private void dump(final int slot, final PathDebugProbe.Sample sample, final boolean again) {
		final boolean newGoal = (sample.goalX != this.dumpedGoalX[slot]) || (sample.goalY != this.dumpedGoalY[slot]);
		final boolean newCorridor = sample.corridorCount != this.dumpedCorridor[slot];
		this.dumpedCorridor[slot] = sample.corridorCount;
		if (!again && !newGoal && !newCorridor) {
			return;
		}
		this.dumpedGoalX[slot] = sample.hasGoal ? sample.goalX : Float.NaN;
		this.dumpedGoalY[slot] = sample.hasGoal ? sample.goalY : Float.NaN;
		this.line.setLength(0);
		this.line.append("PATHDEBUG ").append(again ? "found " : (newGoal ? "goal " : "corridor "));
		PathDebugProbe.describe(sample, this.line);
		Log.info(this.line.toString());
	}

	/** The ground point on screen, in the interface's units; false when it lies behind the camera. */
	private boolean project(final float x, final float y, final Vector2 out) {
		final float z = this.ui.war3MapViewer.getFlyHeightBase(false, x, y) + LIFT;
		this.world.set(x, y, z);
		final Camera camera = this.ui.war3MapViewer.worldScene.camera;
		final float[] m = camera.viewProjectionMatrix.val;
		final boolean ahead = ((m[3] * x) + (m[7] * y) + (m[11] * z) + m[15]) > 0.01f;
		camera.worldToScreen(out, this.world);
		this.ui.uiViewport.unproject(out);
		return ahead;
	}

	/** Squares of the half size (world units) round each centre, by the size they have on screen there. */
	private void drawCells(final float[] centres, final int cells, final float half, final Color color) {
		if (cells == 0) {
			return;
		}
		this.shapes.setColor(color);
		for (int i = 0; i < cells; i++) {
			final float x = centres[i * 2];
			final float y = centres[(i * 2) + 1];
			if (!project(x, y, this.point) | !project(x + half, y, this.edge)) {
				continue;
			}
			final float size = Math.max(1f, Math.abs(this.edge.x - this.point.x));
			this.shapes.rect(this.point.x - size, this.point.y - size, size * 2, size * 2);
		}
	}

	private void drawPath(final PathDebugProbe.Sample sample, final long sinceFlash) {
		if (!sample.walking) {
			return;
		}
		final float width = this.ui.uiViewport.getWorldHeight() * LINE;
		final boolean flashing = sinceFlash < FLASH_MILLIS;
		final float flash = flashing ? 1f - (sinceFlash / (float) FLASH_MILLIS) : 0f;
		boolean lastAhead = project(sample.unitX, sample.unitY, this.previous);
		float lastX = this.previous.x;
		float lastY = this.previous.y;
		for (int i = 0; i < sample.pathCount; i++) {
			final boolean ahead = project(sample.path[i * 2], sample.path[(i * 2) + 1], this.point);
			if (ahead && lastAhead) {
				segment(lastX, lastY, this.point.x, this.point.y, width, flash);
			}
			lastAhead = ahead;
			lastX = this.point.x;
			lastY = this.point.y;
		}
		if (sample.hasGoal) {
			final boolean goalAhead = project(sample.goalX, sample.goalY, this.point);
			if (goalAhead && (sample.pathCount > 0)) {
				final float endX = sample.path[((sample.pathCount - 1) * 2)];
				final float endY = sample.path[((sample.pathCount - 1) * 2) + 1];
				if ((Math.abs(endX - sample.goalX) > 1f) || (Math.abs(endY - sample.goalY) > 1f)) {
					if (project(endX, endY, this.edge)) {
						segment(this.edge.x, this.edge.y, this.point.x, this.point.y, width * 0.6f, 0f);
					}
				}
			}
			if (goalAhead) {
				marker(this.point.x, this.point.y, width * 3f, flash);
			}
		}
	}

	/** A line with a dark edge, so that it reads on light and dark ground alike; white while the flash lasts. */
	private void segment(final float x1, final float y1, final float x2, final float y2, final float width,
			final float flash) {
		this.shapes.setColor(UNDERLAY);
		this.shapes.rectLine(x1, y1, x2, y2, width * (1.7f + flash));
		this.shapes.setColor(flash > 0f ? FLASH : PATH);
		this.shapes.rectLine(x1, y1, x2, y2, width * (1f + (flash * 0.8f)));
	}

	private void marker(final float x, final float y, final float radius, final float flash) {
		this.shapes.setColor(UNDERLAY);
		this.shapes.circle(x, y, radius * 1.35f, CIRCLE_SEGMENTS);
		this.shapes.setColor(flash > 0f ? FLASH : GOAL);
		this.shapes.circle(x, y, radius, CIRCLE_SEGMENTS);
		this.shapes.setColor(UNDERLAY);
		this.shapes.circle(x, y, radius * 0.45f, CIRCLE_SEGMENTS);
	}
}
