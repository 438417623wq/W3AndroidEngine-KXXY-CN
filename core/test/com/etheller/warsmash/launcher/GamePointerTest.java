package com.etheller.warsmash.launcher;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.File;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

/** The pointer a CASC game is used through: its manifest, what a launch finds, and where the engine reads. */
class GamePointerTest {
	@TempDir
	File temp;
	private File game;
	private File data;

	@BeforeEach
	void folders() {
		this.game = new File(this.temp, "Warcraft III");
		this.data = new File(this.temp, "data");
		this.game.mkdirs();
		this.data.mkdirs();
	}

	private void buildInfo(final String key) throws IOException {
		Files.write(new File(this.game, ".build.info").toPath(),
				("Branch!STRING:0|Active!DEC:1|Build Key!HEX:16|Tags!STRING:0|Version!STRING:0\n" + "us|1|" + key
						+ "|Windows enUS? enUS text?|1.32.10.19151\n").getBytes(StandardCharsets.UTF_8));
	}

	private void pointer(final String location, final String key) throws IOException {
		Files.write(new File(this.data, "w3-package.txt").toPath(),
				("format=2\nkind=pointer\npacker=w3-packer 0.2.0\nrules=classic=1\nsource=casc\nlocation=" + location
						+ "\nbuildKey=" + key + "\ngameVersion=1.32.10.19151\nedition=roc+tft\nlocale=enUS\n"
						+ "locales=enUS,deDE\nsets=sd,hd\nfeatures=reforgedUI\nverified=sample\nproblems=\n")
								.getBytes(StandardCharsets.UTF_8));
	}

	@Test
	void aManifestWithoutAKindHoldsAPackage() throws IOException {
		Files.write(new File(this.data, "w3-package.txt").toPath(),
				"format=2\nsource=mpq\nlocale=esES\n".getBytes(StandardCharsets.UTF_8));
		final DataManifest manifest = DataManifest.read(this.data);
		assertEquals(DataManifest.KIND_PACKAGE, manifest.kind);
		assertFalse(manifest.isPointer());
		assertEquals(GamePointer.State.NOT_A_POINTER, GamePointer.check(this.data));
		assertNull(GamePointer.location(this.data));
	}

	@Test
	void aPointerManifestIsReadWithWhereTheGameIsAndWhatItHeld() throws IOException {
		pointer(this.game.getAbsolutePath().replace('\\', '/'), "aabbccdd00112233");
		final DataManifest manifest = DataManifest.read(this.data);
		assertTrue(manifest.isPointer());
		assertEquals("aabbccdd00112233", manifest.buildKey);
		assertEquals(java.util.Arrays.asList("enUS", "deDE"), manifest.locales);
		assertTrue(manifest.sets.contains("hd"));
		assertEquals("sample", manifest.verified);
		assertEquals(this.game.getAbsoluteFile(), GamePointer.location(this.data).getAbsoluteFile());
	}

	@Test
	void theGameWhereThePointerSaysIsOk() throws IOException {
		buildInfo("aabbccdd00112233");
		pointer(this.game.getAbsolutePath(), "aabbccdd00112233");
		assertEquals(GamePointer.State.OK, GamePointer.check(this.data));
		assertEquals(DataManifest.State.OK, DataManifest.read(this.data).check(this.data, "classic=1", false).state);
	}

	@Test
	void aGameUpdatedByItsLauncherIsToBeCheckedAgain() throws IOException {
		buildInfo("ffffffff00000000");
		pointer(this.game.getAbsolutePath(), "aabbccdd00112233");
		assertEquals(GamePointer.State.UPDATED, GamePointer.check(this.data));
		final DataManifest.Check check = DataManifest.read(this.data).check(this.data, "classic=1", false);
		assertEquals(DataManifest.State.STAGE_OUTDATED, check.state);
		assertEquals("game", check.detail);
	}

	@Test
	void aGameThatIsGoneSendsTheLauncherBackToTheImportScreen() throws IOException {
		pointer(new File(this.temp, "gone").getAbsolutePath(), "aabbccdd00112233");
		assertEquals(GamePointer.State.MOVED, GamePointer.check(this.data));
		final DataManifest.Check check = DataManifest.read(this.data).check(this.data, "classic=1", false);
		assertEquals(DataManifest.State.UNUSABLE, check.state);
		assertEquals(DataManifest.Problem.GAME_MOVED, check.problem);
	}

	@Test
	void aPointerWithoutALocationIsBroken() throws IOException {
		pointer("", "aabbccdd00112233");
		assertEquals(GamePointer.State.BROKEN, GamePointer.check(this.data));
		assertEquals(DataManifest.Problem.POINTER_BROKEN,
				DataManifest.read(this.data).check(this.data, "classic=1", false).problem);
	}

	@Test
	void theEngineIsConfiguredToReadTheGameWhereItIs() throws IOException {
		buildInfo("aabbccdd00112233");
		pointer(this.game.getAbsolutePath(), "aabbccdd00112233");
		final String section = DataFolderCheck.dataSourcesSection(DataFolderCheck.Kind.CASC, this.data);
		assertTrue(section.contains("Path00=\"" + this.game.getAbsolutePath() + "\""), section);
	}
}
