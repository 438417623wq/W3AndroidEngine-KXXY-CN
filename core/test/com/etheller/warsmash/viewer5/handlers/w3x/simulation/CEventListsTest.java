package com.etheller.warsmash.viewer5.handlers.w3x.simulation;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

import org.junit.jupiter.api.Test;

public class CEventListsTest {
	@Test
	public void registrationMadeWhileFiringWaitsForTheNextEvent() {
		final List<String> registered = new ArrayList<>(Arrays.asList("a", "b"));
		final List<String> fired = new ArrayList<>();
		for (final String event : CEventLists.firing(registered)) {
			fired.add(event);
			if (event.equals("a")) {
				registered.add("late");
			}
		}
		assertEquals(Arrays.asList("a", "b"), fired);

		fired.clear();
		for (final String event : CEventLists.firing(registered)) {
			fired.add(event);
		}
		assertEquals(Arrays.asList("a", "b", "late"), fired);
	}

	@Test
	public void registrationRemovedWhileFiringDoesNotFire() {
		final List<String> registered = new ArrayList<>(Arrays.asList("a", "b", "c"));
		final List<String> fired = new ArrayList<>();
		for (final String event : CEventLists.firing(registered)) {
			fired.add(event);
			if (event.equals("a")) {
				registered.remove("b");
			}
		}
		assertEquals(Arrays.asList("a", "c"), fired);
	}
}
