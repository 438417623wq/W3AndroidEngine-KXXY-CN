package com.etheller.warsmash.android;

import static org.junit.Assert.*;

import java.io.File;
import java.util.List;

import org.junit.Rule;
import org.junit.Test;
import org.junit.rules.TemporaryFolder;

import com.etheller.warsmash.launcher.CustomContent;

public class ImportBatchTest {
	@Rule public final TemporaryFolder temp = new TemporaryFolder();

	@Test public void caseAndSanitizedDuplicatesRespectSkipOrReplace() throws Exception {
		final File root = this.temp.getRoot();
		assertTrue(CustomContent.ensureStructure(root));
		this.temp.newFile("Maps/Custom/Existing.W3X");
		this.temp.newFile("Campaigns/Story.w3n");
		final ImportBatch<Integer> batch = new ImportBatch<>(root);
		batch.add(1, "existing.w3x");
		batch.add(2, "STORY.W3N");
		batch.add(3, "新:图.w3m");
		batch.add(4, "新_图.w3m");
		assertEquals(List.of("Existing.W3X", "Story.w3n", "新_图.w3m"), batch.conflicts);
		for (int i : new int[] { 0, 1 }) {
			assertTrue(batch.skip(batch.items.get(i), false));
			assertFalse(batch.skip(batch.items.get(i), true));
		}
		assertTrue(batch.items.get(1).campaign);
		assertFalse(batch.skip(batch.items.get(3), false));
		batch.imported(batch.items.get(2));
		assertTrue(batch.skip(batch.items.get(3), false));
		assertFalse(batch.skip(batch.items.get(3), true));
	}

	@Test public void mixedBatchKeepsSuccessfulFilesInPickerOrder() {
		final ImportBatch<Integer> batch = new ImportBatch<>(this.temp.getRoot());
		for (String name : List.of("A.W3X", "failed.w3x", "B.w3m", "Story.w3n")) {
			batch.add(batch.items.size(), name);
		}
		batch.imported(batch.items.get(0));
		batch.failed("failed.w3x");
		batch.imported(batch.items.get(2));
		batch.imported(batch.items.get(3));
		assertEquals(List.of("Maps\\Custom\\A.W3X", "Maps\\Custom\\B.w3m"), batch.maps);
		assertEquals(List.of("Story.w3n"), batch.campaigns);
		assertEquals(1, batch.failed);
	}
}
