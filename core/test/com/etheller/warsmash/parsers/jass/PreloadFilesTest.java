package com.etheller.warsmash.parsers.jass;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

import org.junit.jupiter.api.Test;

/** Which names a map may give PreloadGenEnd and Preloader: only paths inside the folder of the save codes. */
class PreloadFilesTest {
	@Test
	void backslashesAndSlashesAreTheSame() {
		assertEquals("save/a.txt", PreloadFiles.path("save\\a.txt"));
		assertEquals("save/a.txt", PreloadFiles.path("save/a.txt"));
		assertEquals("a.txt", PreloadFiles.path("a.txt"));
	}

	@Test
	void namesLeavingTheFolderAreRefused() {
		assertNull(PreloadFiles.path(null));
		assertNull(PreloadFiles.path(""));
		assertNull(PreloadFiles.path("..\\x.txt"));
		assertNull(PreloadFiles.path("a/../../x.txt"));
		assertNull(PreloadFiles.path("/etc/x.txt"));
		assertNull(PreloadFiles.path("C:\\x.txt"));
		assertNull(PreloadFiles.path("a//x.txt"));
	}

	@Test
	void aLeadingFolderNameIsTheFolderForReading() {
		assertEquals("a.txt", PreloadFiles.withoutFolder("CustomMapData/a.txt"));
		assertEquals("s/a.txt", PreloadFiles.withoutFolder("custommapdata/s/a.txt"));
		assertNull(PreloadFiles.withoutFolder("a.txt"));
		assertNull(PreloadFiles.withoutFolder("CustomMapData/"));
	}
}
