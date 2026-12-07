package com.etheller.warsmash.util;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;

import org.junit.jupiter.api.Test;

class MappedDataTest {
	@Test
	void numericFirstColumnIsKeyedByItsText() {
		final MappedData data = new MappedData("ID;P\nC;X1;Y1;K\"ID\"\nC;X2;K\"Name\"\nC;Y2;X1;K7\nC;X2;K\"seven\"\n"
				+ "C;Y3;X1;K2.5\nC;X2;K\"half\"\n");
		assertNotNull(data.getRow("7"));
		assertEquals("seven", data.getRow("7").get("Name"));
		assertEquals("half", data.getRow("2.5").get("Name"));
	}
}
