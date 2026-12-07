package com.etheller.warsmash.units;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.ByteArrayInputStream;
import java.nio.charset.StandardCharsets;
import java.util.Arrays;

import org.junit.jupiter.api.Test;

import com.etheller.warsmash.util.StringBundle;

/** A list field given on two lines of one section is one list, as in the Temple of the Damned of the 1.31 files. */
class DataTableRepeatedListTest {
	private static ByteArrayInputStream stream(final String text) {
		return new ByteArrayInputStream(text.getBytes(StandardCharsets.UTF_8));
	}

	@Test
	void researchesOnTwoLinesAreOneList() throws Exception {
		final DataTable table = new DataTable(StringBundle.EMPTY);
		table.readTXT(stream("[utod]\r\nRequires=unp1,ugrv\r\nResearches=Rune,Ruba\r\nTrains=unec,uban\r\n"
				+ "Buttonpos=2,1\r\nResearches=Rusm\r\n"), true);
		assertEquals(Arrays.asList("Rune", "Ruba", "Rusm"), table.get("utod").getFieldAsList("Researches"));
		assertEquals(Arrays.asList("unp1", "ugrv"), table.get("utod").getFieldAsList("Requires"));
	}

	@Test
	void theSecondFileStartsTheListAgain() throws Exception {
		final DataTable table = new DataTable(StringBundle.EMPTY);
		table.readTXT(stream("[utod]\r\nResearches=Rune,Ruba\r\nResearches=Rusm\r\n"), true);
		table.readTXT(stream("[utod]\r\nResearches=Rune\r\n"), true);
		assertEquals(Arrays.asList("Rune"), table.get("utod").getFieldAsList("Researches"));
	}

	@Test
	void aMultiLevelUpgradeKeepsItsEmptyFirstRequirement() throws Exception {
		final DataTable table = new DataTable(StringBundle.EMPTY);
		table.readTXT(stream("[Rune]\r\nArt=a.blp,b.blp\r\nButtonpos=0,2\r\nRequirescount=2\r\nRequires=\r\n"
				+ "Requires1=unp2\r\n"), true);
		final GameObject rune = table.get("Rune");
		final java.util.List<String> first = rune.getFieldAsList("Requires");
		assertTrue((first == null) || first.stream().allMatch(String::isEmpty));
		assertEquals(Arrays.asList("unp2"), rune.getFieldAsList("Requires1"));
		assertEquals(Arrays.asList("a.blp", "b.blp"), rune.getFieldAsList("Art"));
	}
}
