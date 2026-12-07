package com.etheller.warsmash.units;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.nio.charset.StandardCharsets;

import org.junit.jupiter.api.Test;

import com.etheller.warsmash.util.StringBundle;

/** Damaged tables end in a named error or lose only what is damaged. */
class DataTableDamagedTest {
	private static ByteArrayInputStream stream(final String text) {
		return new ByteArrayInputStream(text.getBytes(StandardCharsets.UTF_8));
	}

	@Test
	void aTextFieldBeforeTheFirstSectionIsSkipped() throws Exception {
		final DataTable table = new DataTable(StringBundle.EMPTY);
		table.readTXT(stream("Name=lost\r\n[hfoo]\r\nName=Footman\r\n"), true);
		assertEquals("Footman", table.get("hfoo").getField("Name"));
	}

	@Test
	void aCutSlkTableIsAnIOException() {
		final DataTable table = new DataTable(StringBundle.EMPTY);
		assertThrows(IOException.class, () -> table.readSLK(stream("ID;PWXL;N;E\r\n")));
	}
}
