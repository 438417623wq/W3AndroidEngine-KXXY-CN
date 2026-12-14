package com.etheller.warsmash.viewer5.handlers.w3x.simthread;

import com.etheller.interpreter.ast.util.AllocatedHandle;
import com.etheller.interpreter.ast.util.CAllocatedHandle;
import com.etheller.warsmash.viewer5.handlers.w3x.simulation.util.SimulationRenderComponentLightningMovable;

/**
 * What a script's lightning handle is while the simulation runs on its own thread: it exists at once and the render
 * thread makes the lightning when the frame holding the creating command is played. What the script can read back
 * (removed, color) is kept here and changes only through the script's own calls, so it does not depend on frame timing.
 */
public final class PendingLightning extends AllocatedHandle implements SimulationRenderComponentLightningMovable {
	private final RenderCommands commands;
	private volatile SimulationRenderComponentLightningMovable lightning;
	private boolean removed;
	private float[] color;
	private final String lightningName;
	/** Both ends: x, y, z; a height of NaN is the ground there, which only the drawing side can read. */
	private final float[] points;
	private final boolean checkVisibility;

	public PendingLightning(final RenderCommands commands, final String lightningName, final float[] points,
			final boolean checkVisibility) {
		this.commands = commands;
		this.lightningName = lightningName;
		this.points = points;
		this.checkVisibility = checkVisibility;
	}

	public String lightningName() {
		return this.lightningName;
	}

	/** Where the script last put the lightning; the same array is not handed out twice. */
	public float[] points() {
		return this.points.clone();
	}

	public boolean isCheckVisibility() {
		return this.checkVisibility;
	}

	/** Render thread: the lightning the creating command made. */
	public void attach(final SimulationRenderComponentLightningMovable made) {
		if ((made instanceof CAllocatedHandle) && (((CAllocatedHandle) made).getHandleId() == 0)) {
			((CAllocatedHandle) made).setHandleId(getHandleId());
		}
		this.lightning = made;
	}

	public SimulationRenderComponentLightningMovable made() {
		return this.lightning;
	}

	@Override
	public void remove() {
		this.removed = true;
		this.commands.send(() -> {
			final SimulationRenderComponentLightningMovable made = this.lightning;
			if (made != null) {
				made.remove();
			}
		});
	}

	@Override
	public void setColor(final float r, final float g, final float b, final float a) {
		this.color = new float[] { r, g, b, a };
		this.commands.send(() -> {
			final SimulationRenderComponentLightningMovable made = this.lightning;
			if (made != null) {
				made.setColor(r, g, b, a);
			}
		});
	}

	@Override
	public float[] getColor() {
		return this.color;
	}

	@Override
	public void move(final float x1, final float y1, final float x2, final float y2) {
		setPoints(x1, y1, Float.NaN, x2, y2, Float.NaN);
		this.commands.send(() -> {
			final SimulationRenderComponentLightningMovable made = this.lightning;
			if (made != null) {
				made.move(x1, y1, x2, y2);
			}
		});
	}

	@Override
	public void move(final float x1, final float y1, final float z1, final float x2, final float y2, final float z2) {
		setPoints(x1, y1, z1, x2, y2, z2);
		this.commands.send(() -> {
			final SimulationRenderComponentLightningMovable made = this.lightning;
			if (made != null) {
				made.move(x1, y1, z1, x2, y2, z2);
			}
		});
	}

	private void setPoints(final float x1, final float y1, final float z1, final float x2, final float y2,
			final float z2) {
		this.points[0] = x1;
		this.points[1] = y1;
		this.points[2] = z1;
		this.points[3] = x2;
		this.points[4] = y2;
		this.points[5] = z2;
	}

	@Override
	public boolean isRemoved() {
		return this.removed;
	}
}
