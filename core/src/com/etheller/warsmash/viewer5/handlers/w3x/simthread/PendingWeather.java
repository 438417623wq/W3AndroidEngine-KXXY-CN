package com.etheller.warsmash.viewer5.handlers.w3x.simthread;

import com.etheller.warsmash.util.War3ID;
import com.etheller.warsmash.viewer5.handlers.w3x.simulation.util.SimulationRenderComponentWeather;

/**
 * What a script's weather effect handle is while the simulation runs on its own thread: the handle exists at once and
 * the render thread makes the weather when the frame holding the creating command is played. What the script can read
 * back (removed) and what a saved game needs to make the weather again (type, area, enabled) is kept here and changes
 * only through the script's own calls, so it does not depend on frame timing; the render side follows by commands that
 * play after the creating one.
 */
public final class PendingWeather implements SimulationRenderComponentWeather {
	private final RenderCommands commands;
	private final War3ID weatherId;
	private final float[] rect;
	private volatile SimulationRenderComponentWeather weather;
	private boolean enabled;
	private boolean removed;

	public PendingWeather(final RenderCommands commands, final War3ID weatherId, final float minX, final float minY,
			final float maxX, final float maxY) {
		this.commands = commands;
		this.weatherId = weatherId;
		this.rect = new float[] { minX, minY, maxX, maxY };
	}

	/** Render thread: the weather the creating command made. */
	public void attach(final SimulationRenderComponentWeather made) {
		this.weather = made;
	}

	public SimulationRenderComponentWeather made() {
		return this.weather;
	}

	public War3ID weatherId() {
		return this.weatherId;
	}

	public float[] rect() {
		return this.rect.clone();
	}

	public boolean isEnabled() {
		return this.enabled;
	}

	@Override
	public void setEnabled(final boolean enabled) {
		this.enabled = enabled;
		this.commands.send(() -> {
			final SimulationRenderComponentWeather made = this.weather;
			if (made != null) {
				made.setEnabled(enabled);
			}
		});
	}

	@Override
	public void remove() {
		this.removed = true;
		this.commands.send(() -> {
			final SimulationRenderComponentWeather made = this.weather;
			if (made != null) {
				made.remove();
			}
		});
	}

	@Override
	public boolean isRemoved() {
		return this.removed;
	}
}
