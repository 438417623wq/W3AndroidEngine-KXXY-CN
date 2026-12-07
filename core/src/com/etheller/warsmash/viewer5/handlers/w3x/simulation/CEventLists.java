package com.etheller.warsmash.viewer5.handlers.w3x.simulation;

import java.util.List;

import com.etheller.interpreter.ast.util.EventLists;

/** The registrations of an event, walked as they were when the event fired (see {@link EventLists}). */
public final class CEventLists {
	private CEventLists() {
	}

	public static <E> Iterable<E> firing(final List<E> registered) {
		return EventLists.firing(registered);
	}
}
