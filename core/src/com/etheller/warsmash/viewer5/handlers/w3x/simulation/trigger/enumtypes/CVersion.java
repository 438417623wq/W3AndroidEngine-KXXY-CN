package com.etheller.warsmash.viewer5.handlers.w3x.simulation.trigger.enumtypes;

import com.etheller.interpreter.ast.util.CHandle;

public enum CVersion implements CHandle {
	REIGN_OF_CHAOS,
	FROZEN_THRONE;

	public static final CVersion[] VALUES = values();

	/** Script versions name the two game editions, not the newer object-data revisions. */
	public static CVersion fromGameDataVersion(final int version) {
		return version <= 0 ? REIGN_OF_CHAOS : FROZEN_THRONE;
	}

	@Override
	public int getHandleId() {
		return ordinal();
	}
}
