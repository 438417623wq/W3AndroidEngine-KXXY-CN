package com.etheller.warsmash.launcher;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.File;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.util.Arrays;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import com.etheller.warsmash.datasources.FolderDataSource;
import com.etheller.warsmash.viewer5.handlers.w3x.ui.menu.CampaignCatalog;

class CampaignKeysTest {
	@TempDir
	File temp;

	private static final String CLASSIC = "[Index]\r\nCampaignList=\"Tutorial\",\"Human\",\"Orc\"\r\n"
			+ "[Tutorial]\r\nHeader=\"T\"\r\nName=\"T\"\r\nDefaultOpen=1\r\n"
			+ "Mission0=\"C1\",\"P1\",\"Campaign/Classic/ROC/Prologue01.w3m\"\r\n"
			+ "Mission1=\"C2\",\"P2\",\"Campaign/Classic/ROC/Prologue02.w3m\"\r\n"
			+ "[Human]\r\nHeader=\"H\"\r\nName=\"H\"\r\nDefaultOpen=0\r\n"
			+ "Mission0=\"C1\",\"H1\",\"Campaign/Classic/ROC/Human01.w3m\"\r\n"
			+ "Mission1=\"C2\",\"H2\",\"Campaign/Classic/ROC/Human02.w3m\"\r\n"
			+ "Mission2=\"I\",\"HI\",\"Campaign/Classic/ROC/Human02Interlude.w3m\"\r\n"
			+ "Mission3=\"C3\",\"H3\",\"Campaign/Classic/ROC/Human03.w3m\"\r\n"
			+ "Mission4=\"F\",\"HM\",\"Doodads/Cinematic/Fight.mdl\"\r\n"
			+ "[Orc]\r\nHeader=\"O\"\r\nName=\"O\"\r\nDefaultOpen=0\r\n"
			+ "Mission0=\"C1\",\"O1\",\"Campaign/Classic/ROC/Orc01.w3m\"\r\n"
			+ "Mission1=\"C2\",\"O2\",\"Campaign/Classic/Shared.w3m\"\r\n"
			+ "Mission2=\"C3\",\"O3\",\"Campaign/Classic/Shared.w3m\"\r\n";

	private static final String REFORGED = "[Index]\r\nCampaignList=\"Tutorial\",\"Human\",\"Orc\"\r\n"
			+ "[Tutorial]\r\nHeader=\"T\"\r\nName=\"T\"\r\nDefaultOpen=1\r\n"
			+ "Mission0=\"C1\",\"P1\",\"Campaign/Reforged/ROC/Prologue01.w3x\"\r\n"
			+ "Mission1=\"C2\",\"P2\",\"Campaign/Reforged/ROC/Prologue02.w3x\"\r\n"
			+ "Mission2=\"C3\",\"P3\",\"Campaign/Reforged/ROC/Prologue03.w3x\"\r\n"
			+ "[Human]\r\nHeader=\"H\"\r\nName=\"H\"\r\nDefaultOpen=0\r\n"
			+ "Mission0=\"C1\",\"H1\",\"Campaign/Reforged/ROC/Human01.w3x\"\r\n"
			+ "Mission1=\"C2\",\"H2\",\"Campaign/Reforged/ROC/Human02.w3x\"\r\n"
			+ "Mission2=\"I\",\"HI\",\"Campaign/Reforged/ROC/Human02Interlude.w3x\"\r\n"
			+ "Mission3=\"C3\",\"H3\",\"Campaign/Reforged/ROC/Human03.w3x\"\r\n"
			+ "Mission4=\"F\",\"HM\",\"Doodads/Cinematic/Fight.mdl\"\r\n"
			+ "[Orc]\r\nHeader=\"O\"\r\nName=\"O\"\r\nDefaultOpen=0\r\n"
			+ "Mission0=\"C1\",\"O1\",\"Campaign/Reforged/ROC/Orc01.w3x\"\r\n"
			+ "Mission1=\"C2\",\"O2\",\"Campaign/Reforged/Shared.w3x\"\r\n"
			+ "Mission2=\"C3\",\"O3\",\"Campaign/Reforged/Shared.w3x\"\r\n";

	private static void write(final File root, final String path, final String text) throws IOException {
		final File file = new File(root, path);
		file.getParentFile().mkdirs();
		Files.write(file.toPath(), text.getBytes(StandardCharsets.UTF_8));
	}

	/** A campaign list of two editions: the Tutorial (number 0), Human (1) with an interlude and a cinematic, Orc (2). */
	static CampaignCatalog catalog(final File root) throws IOException {
		write(root, "UI/CampaignInfoClassic.txt", CLASSIC);
		write(root, "UI/CampaignInfoReforged.txt", REFORGED);
		for (final String map : new String[] { "ROC/Prologue01", "ROC/Prologue02", "ROC/Prologue03", "ROC/Human01",
				"ROC/Human02", "ROC/Human02Interlude", "ROC/Human03", "ROC/Orc01", "Shared" }) {
			write(root, "Campaign/Reforged/" + map + ".w3x", "map");
		}
		return CampaignCatalog.load(new FolderDataSource(root.toPath()), "UI\\CampaignInfo.txt");
	}

	@Test
	void theKeyIsEditionSectionAndTwoDigits() {
		assertEquals("reforged:HumanEx:03", CampaignKeys.key("reforged", "HumanEx", 2));
		assertEquals("classic:Tutorial:10", CampaignKeys.key("classic", "Tutorial", 9));
		assertEquals(CampaignKeys.key("reforged", "Human", 0), AchievementRules.missionKey("reforged", "Human", 0));
		assertTrue(CampaignKeys.isCanonical("reforged:HumanEx:03"));
		assertFalse(CampaignKeys.isCanonical("classic:c3:Maps/c1.w3x"));
		assertFalse(CampaignKeys.isCanonical("custom:My.w3n:a.w3x"));
		assertFalse(CampaignKeys.isCanonical("(2)Test.w3x"));
		assertFalse(CampaignKeys.isCanonical("reforged:campaign/human/human01"));
		assertEquals("Human", ProfileGame.sectionOf("reforged:Human:02"));
		assertEquals("reforged:Human", ProfileGame.campaignOf("reforged:Human:02"));
		assertEquals(1, ProfileGame.missionIndexOf("reforged:Human:02"));
		assertEquals(-1, ProfileGame.missionIndexOf("custom:My.w3n:a.w3x"));
	}

	@Test
	void aMapOfEitherEditionIsAMissionOfTheCatalog() throws IOException {
		final CampaignCatalog catalog = catalog(this.temp);
		assertEquals("reforged:Tutorial:03",
				CampaignKeys.of(catalog, true, 0, "campaign/reforged/roc/prologue03"));
		assertEquals("classic:Tutorial:02", CampaignKeys.of(catalog, false, 0, "Campaign\\Classic\\ROC\\Prologue02.w3m"));
		// The campaign's number is only a help; without it the path is enough.
		assertEquals("classic:Human:04", CampaignKeys.of(catalog, false, -1, "campaign/classic/roc/human03"));
		assertNull(CampaignKeys.of(catalog, false, -1, "campaign/classic/roc/nothing"));
		assertNull(CampaignKeys.of(null, false, -1, "campaign/classic/roc/human03"));
	}

	@Test
	void aMapTwoMissionsShareIsNotTakenForOneOfThem() throws IOException {
		final CampaignCatalog catalog = catalog(this.temp);
		assertNull(CampaignKeys.of(catalog, true, 2, "campaign/reforged/shared"));
		assertNull(CampaignKeys.of(catalog, true, -1, "campaign/reforged/shared"));
	}

	@Test
	void olderKeysAreMadeIntoTheKey() throws IOException {
		final CampaignCatalog catalog = catalog(this.temp);
		// What the engine wrote: the edition and the map's path in lower case.
		assertEquals("reforged:Human:02", CampaignKeys.canonical(catalog, "reforged:campaign/reforged/roc/human02", 1));
		assertEquals("classic:Human:04", CampaignKeys.canonical(catalog, "classic:campaign/classic/roc/human03", -2));
		assertEquals("classic:Tutorial:01", CampaignKeys.canonical(catalog, "classic:campaign/classic/roc/prologue01", 0));
		// What the progress made of a row without a key: the campaign's number and the map column.
		assertEquals("classic:Human:03",
				CampaignKeys.canonical(catalog, "classic:c1:Campaign/Classic/ROC/Human02Interlude.w3m", -1));
		// A map file of the log that names the file only.
		assertEquals("classic:Human:01", CampaignKeys.canonical(catalog, "classic:c1:Human01.w3m", -1));
	}

	@Test
	void keysThatAreOrCannotBeMadeStayAsTheyAre() throws IOException {
		final CampaignCatalog catalog = catalog(this.temp);
		for (final String key : new String[] { "reforged:Human:02", "custom:My.w3n:a.w3x", "(2)Test.w3x", "",
				"reforged:campaign/reforged/roc/unknown", "classic:c9:Elsewhere.w3m" }) {
			assertEquals(key, CampaignKeys.canonical(catalog, key, 1));
		}
		assertEquals("classic:campaign/classic/roc/human03",
				CampaignKeys.canonical(null, "classic:campaign/classic/roc/human03", 1));
	}

	@Test
	void theMissionsOfAChapterAreFoundByTheirMaps() throws IOException {
		final CampaignCatalog catalog = catalog(this.temp);
		// The list of the achievements names the chapters, not the interlude between them.
		assertArrayEquals(new int[] { 0, 1, 3 }, CampaignKeys.missionsOf(catalog, "Human", Arrays.asList(
				"Campaign\\Reforged\\ROC\\Human01.w3x", "Campaign\\Reforged\\ROC\\Human02.w3x",
				"Campaign\\Reforged\\ROC\\Human03.w3x")));
		assertNull(CampaignKeys.missionsOf(catalog, "Human", Arrays.asList("Campaign\\Reforged\\ROC\\Human09.w3x")));
		assertNull(CampaignKeys.missionsOf(catalog, "Nothing", Arrays.asList("Campaign\\Reforged\\ROC\\Human01.w3x")));
	}

	@Test
	void theMissionsAChapterHasDoNotCountItsCinematics() throws IOException {
		final CampaignCatalog catalog = catalog(this.temp);
		assertEquals(Integer.valueOf(4), AchievementRules.missionCounts(catalog).get("classic:Human"));
		assertEquals(Integer.valueOf(4), AchievementRules.missionCounts(catalog).get("reforged:Human"));
		assertEquals(Integer.valueOf(2), AchievementRules.missionCounts(catalog).get("classic:Tutorial"));
		assertEquals(Integer.valueOf(3), AchievementRules.missionCounts(catalog).get("reforged:Tutorial"));
	}
}
