package com.etheller.warsmash.viewer5.handlers.w3x.ui;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.util.Arrays;
import java.util.List;

import org.junit.jupiter.api.Test;

class MeleeUIInputScriptSelectionTest {
	@Test
	void scriptSelectionKeepsTheOrderTheScriptGaveIt() {
		final List<Object> selected = Arrays.<Object>asList("peasant", "peasant", "footman");
		assertEquals(Arrays.asList("peasant", "peasant", "footman"), MeleeUIInput.instancesOf(selected, String.class));
	}

	@Test
	void scriptSelectionDropsWhatIsNoUnit() {
		final List<Object> selected = Arrays.<Object>asList("footman", 7, "peasant");
		assertEquals(Arrays.asList("footman", "peasant"), MeleeUIInput.instancesOf(selected, String.class));
	}
}
