package com.etheller.warsmash.launcher;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.File;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

class CustomKeysFileTest {
	@TempDir
	Path temp;
	private String preferences;

	@BeforeEach
	void remember() {
		this.preferences = System.getProperty("warsmash.prefs");
		System.clearProperty("warsmash.prefs");
		StorageRoot.set(null);
		CustomKeys.setEarlierFile(null);
	}

	@AfterEach
	void restore() {
		StorageRoot.set(null);
		CustomKeys.setEarlierFile(null);
		if (this.preferences == null) {
			System.clearProperty("warsmash.prefs");
		}
		else {
			System.setProperty("warsmash.prefs", this.preferences);
		}
	}

	@Test
	void withoutAFolderOfTheirOwnTheKeysStayWhereTheyWere() {
		final File own = this.temp.resolve("own/CustomKeys.txt").toFile();
		assertEquals(own, CustomKeys.playerFile(own));
	}

	@Test
	void withAFolderOfTheirOwnTheKeysLieBesideTheProfiles() {
		final File own = this.temp.resolve("own/CustomKeys.txt").toFile();
		final File shared = this.temp.resolve("shared").toFile();
		StorageRoot.set(shared);
		assertEquals(new File(shared, "CustomKeys.txt"), CustomKeys.playerFile(own));
	}

	@Test
	void aRunWithItsOwnPreferencesNeverTakesThePlayersKeys() {
		StorageRoot.set(this.temp.resolve("shared").toFile());
		System.setProperty("warsmash.prefs", this.temp.resolve("run").toString());
		assertEquals(this.temp.resolve("run/CustomKeys.txt").toFile(),
				CustomKeys.playerFile(this.temp.resolve("own/CustomKeys.txt").toFile()));
	}

	@Test
	void theEditorAndTheGameReadAndWriteTheSameFile() throws IOException {
		final File own = this.temp.resolve("own/CustomKeys.txt").toFile();
		StorageRoot.set(this.temp.resolve("shared").toFile());
		final File editorFile = CustomKeys.playerFile(own);
		final File engineFile = CustomKeys.playerFile(own);
		assertEquals(engineFile, editorFile);
		editorFile.getParentFile().mkdirs();
		final CustomKeys written = new CustomKeys(false);
		written.set("CmdMove", CustomKeys.HOTKEY, "G");
		written.write(editorFile);
		assertEquals("G", CustomKeys.read(engineFile, false).key("CmdMove", CustomKeys.HOTKEY, "CmdMove", 0, 0));
		assertFalse(own.exists());
	}

	@Test
	void theEarlierFileIsReadOnlyWhileTheOneInTheFolderIsMissing() throws IOException {
		final File earlier = this.temp.resolve("own/CustomKeys.txt").toFile();
		earlier.getParentFile().mkdirs();
		Files.write(earlier.toPath(), "[CmdMove]\r\nHotkey=G\r\n".getBytes(StandardCharsets.UTF_8));
		final File shared = this.temp.resolve("shared/CustomKeys.txt").toFile();
		CustomKeys.setEarlierFile(earlier);
		assertEquals("G", CustomKeys.read(shared, false).key("CmdMove", CustomKeys.HOTKEY, "CmdMove", 0, 0));
		shared.getParentFile().mkdirs();
		Files.write(shared.toPath(), "[CmdMove]\r\nHotkey=H\r\n".getBytes(StandardCharsets.UTF_8));
		assertEquals("H", CustomKeys.read(shared, false).key("CmdMove", CustomKeys.HOTKEY, "CmdMove", 0, 0));
		CustomKeys.setEarlierFile(null);
		assertTrue(shared.isFile());
	}
}
