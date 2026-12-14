package com.etheller.warsmash.compat;

import com.etheller.interpreter.ast.function.JassFunction;
import com.etheller.interpreter.ast.util.JassProgram;
import com.etheller.interpreter.ast.value.JassValue;
import com.etheller.warsmash.util.Log;
import com.etheller.warsmash.viewer5.handlers.w3x.War3MapViewer;
import com.etheller.warsmash.viewer5.handlers.w3x.simulation.CSimulation;
import com.etheller.warsmash.viewer5.handlers.w3x.ui.MeleeUI;
import com.etheller.warsmash.viewer5.handlers.w3x.ui.WarsmashUI;
import com.etheller.warsmash.viewer5.handlers.w3x.ui.toggle.MeleeToggleUI;

/**
 * What a family registers into, and what it reads the game through: the map's script, the viewer it belongs to, the
 * simulation and the interface, each of which may be missing in a test or a headless run. A call the family has no
 * code for is asked for through {@link #stub}, so that the reason is kept in the report in one place.
 */
public final class CompatContext {
	private final JassProgram program;
	private final War3MapViewer viewer;
	private final WarsmashUI ui;
	private final CSimulation simulation;
	private final MapProfile profile;
	private final CompatReport report;
	private int registered;

	CompatContext(final JassProgram program, final War3MapViewer viewer, final WarsmashUI ui,
			final MapProfile profile, final CompatReport report) {
		this.program = program;
		this.viewer = viewer;
		this.ui = ui;
		this.simulation = viewer == null ? null : viewer.simulation;
		this.profile = profile;
		this.report = report;
	}

	public JassProgram program() {
		return this.program;
	}

	public War3MapViewer viewer() {
		return this.viewer;
	}

	public CSimulation simulation() {
		return this.simulation;
	}

	public WarsmashUI ui() {
		return this.ui;
	}

	public MapProfile profile() {
		return this.profile;
	}

	public CompatReport report() {
		return this.report;
	}

	/** The melee interface of this run, whichever of the two UIs the game assembled it behind. */
	public MeleeUI meleeUI() {
		if (this.ui instanceof MeleeToggleUI) {
			return ((MeleeToggleUI) this.ui).getMeleeUI();
		}
		return this.ui instanceof MeleeUI ? (MeleeUI) this.ui : null;
	}

	public void add(final String name, final JassFunction function) {
		this.program.getJassNativeManager().createNative(name, function);
		this.registered++;
	}

	/** How many natives were registered since the last question, so that a family can be counted in the report. */
	int takeRegistered() {
		final int count = this.registered;
		this.registered = 0;
		return count;
	}

	/** A call that answers nothing and says nothing about it: the platform's writes into the game's own memory. */
	public void silentNative(final String name, final String reason) {
		add(name, silent(name, reason));
	}

	/** A call that answers nothing but keeps why, registered under its own name. */
	public void stubNative(final String name, final JassValue value, final String reason) {
		add(name, stub(name, value, reason));
	}

	public JassFunction silent(final String name, final String reason) {
		final Stub stub = this.report.stub(name, reason, null);
		return (arguments, globalScope, triggerScope) -> {
			this.report.stubAsked(stub);
			return stub.answer();
		};
	}

	/**
	 * A call that answers nothing but keeps why: the value its declared type needs, counted in the report, said once in
	 * the log. A profile that does not allow stubs ends the run instead, for a pass that is looking for the gaps.
	 */
	public JassFunction stub(final String name, final JassValue value, final String reason) {
		final Stub stub = this.report.stub(name, reason, value);
		if (this.profile.stubsAllowed()) {
			return (arguments, globalScope, triggerScope) -> {
				this.report.stubAsked(stub);
				return stub.answer();
			};
		}
		return (arguments, globalScope, triggerScope) -> {
			this.report.stubAsked(stub);
			Log.warn("compat: " + this.profile.id() + " does not allow a call without code: " + name + " (" + reason
					+ ")");
			throw new IllegalStateException("compat strict: no platform code for " + name);
		};
	}
}
