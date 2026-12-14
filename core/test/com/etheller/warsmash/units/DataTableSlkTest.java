package com.etheller.warsmash.units;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

import java.io.ByteArrayInputStream;
import java.nio.charset.StandardCharsets;

import org.junit.jupiter.api.Test;

import com.etheller.warsmash.util.StringBundle;

/**
 * SLK files as the game ships them, and as map optimizers write them (rows in alternating directions, a row's key
 * cell last).
 */
class DataTableSlkTest {
	@Test
	void repeatedHeaderWithCellCoordinatesDoesNotBecomeAUnit() throws Exception {
		final DataTable table = read("ID;PWXL;N;E", "B;X2;Y3;D0", "C;X1;Y1;K\"unitAbilID\"",
				"C;X2;K\"abilList\"", "C;X1;Y2;K\"unitAbilID\"", "C;X2;K\"abilList\"",
				"C;X1;Y3;K\"hfoo\"", "C;X2;K\"Adef\"", "E");
		assertNull(table.get("unitAbilID"));
		assertEquals("Adef", table.get("hfoo").getField("abilList"));
	}

	@Test
	void excelCoordinatesAndRepeatedHeaderDoNotCreateFakeUnits() throws Exception {
		final DataTable table = read("ID;PWXL;N;E", "B;Y4;X2;D0 0 3 1", "F;W1 1 9",
				"F;Y1;X1", "C;K\"unitWeapID\"", "F;X2", "C;K\"rangeN1\"",
				"F;Y2;X1", "C;K\"unitWeapID\"", "F;X2", "C;K\"rangeN1\"",
				"F;Y3;X1", "C;K\"hfoo\"", "F;X2", "C;K100",
				"F;Y4;X1", "C;K\"hrif\"", "F;X2", "C;K400", "E");
		assertEquals(2, table.keySet().size());
		assertNull(table.get("unitWeapID"));
		assertEquals("100", table.get("hfoo").getField("rangeN1"));
		assertEquals("400", table.get("hrif").getField("rangeN1"));
	}

	@Test
	void optimizedKeyOnlyBuffTableKeepsEveryAlias() throws Exception {
		final DataTable table = read("ID;PWXL;N;E", "B;X1;Y4;D0",
				"C;X1;Y1;K\"alias\"", "C;Y2;K\"AEsd\"", "C;Y3;K\"AEtr\"", "C;Y4;K\"BCbf\"", "E");
		assertEquals(3, table.keySet().size());
		assertEquals("AEsd", table.get("AEsd").getId());
		assertEquals("AEtr", table.get("AEtr").getId());
		assertEquals("BCbf", table.get("BCbf").getId());
	}

	@Test
	void cachedFormulaAfterAValueDoesNotSpoilIt() throws Exception {
		// Excel cells carry a cached formula after the value; a map's upgrade levels read from them as none.
		final DataTable table = read("ID;PWXL;N;E", "B;Y4;X3;D0", //
				"C;X1;Y1;K\"upgradeid\"", "C;X2;K\"goldbase\"", "C;X3;K\"maxlevel\"", //
				"C;X1;Y2;K\"R0A1\"", "C;X2;K60;E(R[-20]C)", "C;X3;K8;E(R[-20]C)", //
				"C;X1;Y3;K\"R0A2\"", "C;X2;K\"a;b\"", "C;X3;K4", //
				"E");
		assertEquals("60", table.get("R0A1").getField("goldbase"));
		assertEquals("8", table.get("R0A1").getField("maxlevel"));
		assertEquals(8, table.get("R0A1").getFieldAsInteger("maxlevel", 0));
		assertEquals("a;b", table.get("R0A2").getField("goldbase"));
		assertEquals(4, table.get("R0A2").getFieldAsInteger("maxlevel", 0));

		// The same rows with Excel column records, which the reader places by coordinates.
		final DataTable byCoordinates = read("ID;PWXL;N;E", "B;Y2;X3;D0", //
				"F;Y1;X1", "C;K\"upgradeid\"", "F;X2", "C;K\"goldbase\"", "F;X3", "C;K\"maxlevel\"", //
				"C;Y2;X1;K\"R0A1\"", "C;X2;K60;E(R[-20]C)", "C;X3;K8;E(R[-20]C)", //
				"E");
		assertEquals("60", byCoordinates.get("R0A1").getField("goldbase"));
		assertEquals(8, byCoordinates.get("R0A1").getFieldAsInteger("maxlevel", 0));
	}

	private static DataTable read(final String... records) throws Exception {
		final DataTable table = new DataTable(StringBundle.EMPTY);
		table.readSLK(new ByteArrayInputStream(String.join("\r\n", records).getBytes(StandardCharsets.UTF_8)));
		return table;
	}

	@Test
	void rowsWrittenBackwardsKeepTheirCells() throws Exception {
		final DataTable table = read("ID;PWXL;N;E", "B;X4;Y4;D0", //
				"C;X1;Y1;K\"unitBalanceID\"", "C;X2;K\"HP\"", "C;X3;K\"spd\"", "C;X4;K\"type\"", //
				"C;X4;Y2;K\"_\"", "C;X3;K270", "C;X2;K420", "C;X1;K\"hfoo\"", //
				"C;Y3;K\"u00Z\"", "C;X2;K220", "C;X4;K\"Peon,undead\"", //
				"C;Y4;K\"x\"", "C;X2;K150", "C;X1;K\"n01F\"", //
				"E");
		assertEquals("420", table.get("hfoo").getField("HP"));
		assertEquals("270", table.get("hfoo").getField("spd"));
		assertEquals("_", table.get("hfoo").getField("type"));
		assertEquals("220", table.get("u00Z").getField("HP"));
		assertEquals("Peon", table.get("u00Z").getField("type", 0));
		assertEquals("undead", table.get("u00Z").getField("type", 1));
		assertEquals("", table.get("u00Z").getField("spd"));
		assertEquals("150", table.get("n01F").getField("HP"));
		assertEquals("x", table.get("n01F").getField("type"));
	}

	@Test
	void gameFilesReadAsBefore() throws Exception {
		// A row without a key (AbilityData.slk has one) still writes into the row before it.
		final DataTable table = read("ID;PWXL;N;E", "B;X3;Y4;D0", //
				"C;X1;Y1;K\"alias\"", "C;X2;K\"Cool1\"", "C;X3;K\"Rng1\"", //
				"C;X1;Y2;K\"ANvc\"", "C;X2;K90", "C;X3;K800", //
				"C;X3;Y3;K\"-\"", //
				"C;X1;Y4;K\"ANin\"", "C;X2;K180", //
				"E");
		assertEquals("90", table.get("ANvc").getField("Cool1"));
		assertEquals("-", table.get("ANvc").getField("Rng1"));
		assertEquals("180", table.get("ANin").getField("Cool1"));
		assertNull(table.get("-"));
	}
}
