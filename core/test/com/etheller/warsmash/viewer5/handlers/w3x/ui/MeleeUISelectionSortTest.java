package com.etheller.warsmash.viewer5.handlers.w3x.ui;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.lang.reflect.Method;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

import org.junit.jupiter.api.Test;

import com.etheller.warsmash.testing.TestObjects;
import com.etheller.warsmash.util.War3ID;
import com.etheller.warsmash.viewer5.handlers.w3x.rendersim.RenderDestructable;
import com.etheller.warsmash.viewer5.handlers.w3x.rendersim.RenderItem;
import com.etheller.warsmash.viewer5.handlers.w3x.rendersim.RenderUnit;
import com.etheller.warsmash.viewer5.handlers.w3x.rendersim.RenderWidget;
import com.etheller.warsmash.viewer5.handlers.w3x.simulation.CUnit;
import com.etheller.warsmash.viewer5.handlers.w3x.simulation.CUnitType;

class MeleeUISelectionSortTest {
	private static RenderUnit unit(final int priority, final int level, final String typeId) {
		final CUnitType type = TestObjects.allocate(CUnitType.class);
		TestObjects.set(type, "priority", priority);
		TestObjects.set(type, "level", level);
		TestObjects.set(type, "typeId", War3ID.fromString(typeId));
		final CUnit unit = TestObjects.allocate(CUnit.class);
		TestObjects.set(unit, "unitType", type);
		final RenderUnit renderUnit = TestObjects.allocate(RenderUnit.class);
		TestObjects.set(renderUnit, "simulationUnit", unit);
		return renderUnit;
	}

	@SuppressWarnings("unchecked")
	private static List<RenderUnit> sorted(final List<RenderWidget> widgets) throws Exception {
		final Method method = MeleeUIInput.class.getDeclaredMethod("sortedUnits", List.class);
		method.setAccessible(true);
		// The sorter reads a unit's type through the frame view of the interface, so it is given one; the view
		// answers from the unit it was last asked about, which is enough to compare two of them.
		final MeleeUI ui = TestObjects.allocate(MeleeUI.class);
		TestObjects.set(ui, "unitView", new UnitFrameView(TestObjects.allocate(
				com.etheller.warsmash.viewer5.handlers.w3x.War3MapViewer.class)));
		final MeleeUIInput input = TestObjects.allocate(MeleeUIInput.class);
		TestObjects.set(input, "ui", ui);
		return (List<RenderUnit>) method.invoke(input, widgets);
	}

	@Test
	void selectingAnItemAlongsideUnitsKeepsOnlyUnitsInTheGroup() throws Exception {
		// Bandit Ridge crash: Shift-clicking a ground item passes a mixed list to the unit sorter.
		final RenderUnit soldier = unit(1, 2, "hfoo");
		final RenderUnit hero = unit(9, 1, "Hamg");
		final RenderItem item = TestObjects.allocate(RenderItem.class);
		final RenderDestructable tree = TestObjects.allocate(RenderDestructable.class);
		assertEquals(Arrays.asList(hero, soldier), sorted(new ArrayList<>(Arrays.asList(soldier, item, hero, tree))));
		assertEquals(Arrays.asList(hero, soldier), sorted(new ArrayList<>(Arrays.asList(item, soldier, tree, hero))));
	}

	@Test
	void selectionsWithoutUnitsHaveNoUnitGroup() throws Exception {
		assertTrue(sorted(new ArrayList<>()).isEmpty());
		assertTrue(sorted(new ArrayList<>(Arrays.asList(TestObjects.allocate(RenderItem.class)))).isEmpty());
		assertTrue(sorted(new ArrayList<>(Arrays.asList(TestObjects.allocate(RenderItem.class),
				TestObjects.allocate(RenderDestructable.class)))).isEmpty());
	}

	@Test
	void unitOrderStillUsesPriorityThenLevelThenTypeAndKeepsTiesStable() throws Exception {
		final RenderUnit first = unit(5, 1, "hfoo");
		final RenderUnit second = unit(5, 1, "hfoo");
		final RenderUnit highLevel = unit(5, 3, "hfoo");
		final RenderUnit highType = unit(5, 1, "hrif");
		final RenderUnit highPriority = unit(9, 1, "Hamg");
		assertEquals(Arrays.asList(highPriority, highLevel, highType, first, second),
				sorted(new ArrayList<>(Arrays.asList(first, highType, second, highLevel, highPriority))));
	}
}
