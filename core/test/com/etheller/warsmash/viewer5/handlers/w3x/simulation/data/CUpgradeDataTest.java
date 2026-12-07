package com.etheller.warsmash.viewer5.handlers.w3x.simulation.data;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.nio.charset.StandardCharsets;

import org.junit.jupiter.api.Test;

import com.etheller.warsmash.units.DataTable;
import com.etheller.warsmash.units.StandardObjectData.WarcraftData;
import com.etheller.warsmash.util.War3ID;
import com.etheller.warsmash.viewer5.handlers.w3x.simulation.CUpgradeType;
import com.etheller.warsmash.viewer5.handlers.w3x.simulation.CUpgradeType.UpgradeLevel;

class CUpgradeDataTest {
	private static DataTable table(final String txt) throws IOException {
		final DataTable table = new DataTable(null);
		table.readTXT(new ByteArrayInputStream(txt.getBytes(StandardCharsets.UTF_8)), true);
		return table;
	}

	private static CUpgradeType load(final String txt) throws IOException {
		final WarcraftData data = new WarcraftData(null);
		data.add(table(txt), "UpgradeData", true);
		// a table without the upgrade, as the race func and strings files of another race
		data.add(table("[Rxxx]\nName=Other\n"), "OtherUpgradeStrings", false);
		return new CUpgradeData(null, data, null, 1).getType(War3ID.fromString("R00J"));
	}

	@Test
	void counterUpgradeOfMillionsOfLevelsKeepsOnlyItsOwnLevels() throws IOException {
		final CUpgradeType type = load("[R00J]\nmaxlevel=9999999\nName=First,Second\nRequires=hbar\nRequires1=hcas\n"
				+ "Requiresamount1=2\nRequires3=htow\n");
		assertEquals(9999999, type.getLevelCount());
		assertEquals("First", type.getLevel(0).getName());
		assertEquals(1, type.getLevel(0).getRequirements().size());
		assertEquals("Second", type.getLevel(1).getName());
		assertEquals(2, type.getLevel(1).getRequirements().get(0).getRequiredLevel());
		assertEquals(0, type.getLevel(2).getRequirements().size());
		assertEquals("htow", type.getLevel(3).getRequirements().get(0).getRequirement().asStringValue());
		final UpgradeLevel later = type.getLevel(9999998);
		assertEquals("Second", later.getName());
		assertEquals(0, later.getRequirements().size());
		assertNull(type.getLevel(9999999));
	}

	@Test
	void everyLevelIsKeptWhenAllHaveOwnData() throws IOException {
		final CUpgradeType type = load("[R00J]\nmaxlevel=2\nName=First,Second,Third\nRequires1=hcas\n");
		assertEquals("Second", type.getLevel(1).getName());
		assertEquals(1, type.getLevel(1).getRequirements().size());
		assertNull(type.getLevel(2));
	}
}
