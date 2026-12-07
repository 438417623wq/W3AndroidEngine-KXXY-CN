package com.etheller.warsmash.launcher;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.File;
import java.util.Arrays;
import java.util.Collections;

import org.junit.jupiter.api.Test;

import com.etheller.warsmash.launcher.SetupWindow.Act;

/** The windows of the game import: which buttons each has, where the art comes from, and what a build shows. */
class SetupWindowsTest {
	private static final long GB = 1L << 30;
	private static final GameSetupText.Texts TEXTS = (name, arguments) -> arguments.length == 0 ? name
			: name + Arrays.toString(arguments);

	private static GameSetup.Found found(final String kind) {
		return new GameSetup.Found(kind, "1.27.1.7085", "roc+tft", "enUS", Collections.<String>emptyList(), GB, GB,
				Collections.<GameSetup.Problem>emptyList(), new File("game"));
	}

	private static GameImport planned(final long needed, final long free, final int workers) {
		final GameImport flow = new GameImport(true);
		flow.planning(new File("game"));
		flow.planned(new GameImport.Plan("mpq", "1.27.1.7085", "esES", 100, GB, 0, 0, needed), free, 4 * GB, workers);
		return flow;
	}

	@Test
	void theFirstStartHasNoCancelOnTheSearchAndTheEmptyWindow() {
		assertFalse(SetupWindows.searching(TEXTS, false, 0.2).has(Act.CANCEL));
		assertFalse(SetupWindows.absent(TEXTS, false).has(Act.CANCEL));
		assertTrue(SetupWindows.searching(TEXTS, true, 0.2).has(Act.CANCEL));
		assertTrue(SetupWindows.absent(TEXTS, true).has(Act.CANCEL));
		assertTrue(SetupWindows.absent(TEXTS, false).has(Act.CHOOSE_FOLDER));
	}

	@Test
	void theWindowsThatRefuseAFolderAlwaysCanBeCancelled() {
		assertTrue(SetupWindows.tftRequired(TEXTS).has(Act.CANCEL));
		assertTrue(SetupWindows.tftRequired(TEXTS).has(Act.CHOOSE_FOLDER));
		assertTrue(SetupWindows.noFiles(TEXTS, "x").has(Act.CANCEL));
		assertTrue(SetupWindows.unreadable(TEXTS).has(Act.CANCEL));
		assertEquals(SetupWindow.Art.INSTALLED, SetupWindows.tftRequired(TEXTS).art);
	}

	@Test
	void aFoundGameKeepsAnotherFolderAndTakesTheFoundArt() {
		final SetupWindow casc = SetupWindows.found(found("casc"), "Games", TEXTS);
		assertTrue(casc.has(Act.ANOTHER_FOLDER));
		// The link stands before the next step's button, so that it is drawn left of it.
		assertTrue(casc.buttons().get(0).link);
		assertTrue(casc.buttons().get(0).right);
		assertFalse(casc.buttons().get(1).link);
		assertTrue(casc.has(Act.CONTINUE));
		assertFalse(casc.has(Act.IMPORT));
		assertEquals(SetupWindow.Art.FOUND, casc.art);
		final SetupWindow mpq = SetupWindows.found(found("mpq"), "Games", TEXTS);
		assertTrue(mpq.has(Act.IMPORT));
		assertFalse(mpq.has(Act.CONTINUE));
		assertEquals(2, mpq.lines().size());
		assertFalse(mpq.game.isEmpty());
	}

	@Test
	void aMovedGameAsksOnlyForAnotherFolderAndIsDrawnFromTheInstalledGame() {
		final SetupWindow moved = SetupWindows.moved(TEXTS, false);
		assertEquals("setup_moved_title", moved.title);
		assertEquals("setup_broken_title", SetupWindows.moved(TEXTS, true).title);
		assertEquals(1, moved.buttons().size());
		assertEquals(SetupWindow.Art.INSTALLED, moved.art);
	}

	@Test
	void aGameWithoutAVersionIsShownByItsEdition() {
		final GameImport.Plan tft = new GameImport.Plan("mpq", "unknown", "esES", "roc+tft", 100, GB, 0, 0, GB);
		assertEquals("import_source[setup_edition_tft, Español]", SetupWindows.source(tft, TEXTS));
		final GameImport.Plan roc = new GameImport.Plan("mpq", "", "esES", "roc", 100, GB, 0, 0, GB);
		assertEquals("import_source[setup_edition_roc, Español]", SetupWindows.source(roc, TEXTS));
		final GameImport.Plan old = new GameImport.Plan("mpq", "unknown", "", 100, GB, 0, 0, GB);
		assertEquals("import_source[setup_edition_tft, ?]", SetupWindows.source(old, TEXTS));
		final GameImport.Plan none = new GameImport.Plan("", "unknown", "", 100, GB, 0, 0, GB);
		assertEquals("import_source[?, ?]", SetupWindows.source(none, TEXTS));
	}

	@Test
	void aBuildShowsItsPercentFilesAndTimeLeft() {
		final GameImport flow = planned(2 * GB, 10 * GB, 3);
		flow.start();
		flow.progressed(new GameImport.Progress(GameImport.Progress.COPY, 0.46, 40, GB / 2, ""));
		final SetupWindow window = SetupWindows.importing(flow, new SetupWindows.ImportState(), TEXTS);
		assertEquals("setup_title", window.title);
		assertEquals("import_percent[46]", window.steps().get(1).percent);
		assertTrue(window.steps().get(0).done());
		assertFalse(window.steps().get(1).done());
		assertTrue(window.noteLeft.startsWith("import_files["));
		assertTrue(window.noteRight.startsWith("import_left["));
		assertTrue(window.has(Act.CANCEL));
	}

	@Test
	void aPausedBuildShowsWhyAndNoTimeLeft() {
		final GameImport flow = planned(2 * GB, 10 * GB, 3);
		flow.start();
		flow.progressed(new GameImport.Progress(GameImport.Progress.COPY, 0.2, 10, GB / 4, ""));
		flow.device(45, false, 80);
		final SetupWindow window = SetupWindows.importing(flow, new SetupWindows.ImportState(), TEXTS);
		assertEquals(SetupWindow.Row.STATUS, window.lines().get(0).row);
		assertEquals("import_paused_hot", window.lines().get(0).text);
		assertEquals("", window.noteRight);
	}

	@Test
	void tooLittleSpaceStopsWithRetryAndTheMissingAmount() {
		final GameImport flow = planned(3 * GB, GB, 3);
		final SetupWindow window = SetupWindows.importing(flow, new SetupWindows.ImportState(), TEXTS);
		assertEquals("import_no_space_title", window.title);
		assertTrue(window.has(Act.RETRY));
		assertTrue(window.has(Act.CANCEL));
		assertTrue(window.lines().get(0).text.startsWith("import_no_space_line["));
	}

	@Test
	void aStoppedBuildOffersToStartOverOrGoOn() {
		final GameImport flow = new GameImport(false);
		flow.planning(new File("game"));
		flow.planned(new GameImport.Plan("mpq", "1.27.1.7085", "esES", 100, GB, 40, GB / 2, GB), 10 * GB, 4 * GB, 3);
		final SetupWindow window = SetupWindows.importing(flow, new SetupWindows.ImportState(), TEXTS);
		assertEquals("import_stopped_title", window.title);
		assertTrue(window.has(Act.START_OVER));
		assertTrue(window.has(Act.RESUME));
	}

	@Test
	void theDoneWindowOffersTheOriginalsOnlyWhileTheyAreThere() {
		final GameImport flow = planned(2 * GB, 10 * GB, 3);
		flow.start();
		flow.written();
		flow.committed();
		final SetupWindows.ImportState state = new SetupWindows.ImportState();
		assertFalse(SetupWindows.importing(flow, state, TEXTS).has(Act.ASK_DELETE_ORIGINALS));
		state.originalsCount = 14;
		state.originalsBytes = GB;
		final SetupWindow done = SetupWindows.importing(flow, state, TEXTS);
		assertTrue(done.has(Act.ASK_DELETE_ORIGINALS));
		assertTrue(done.has(Act.PLAY));
		state.askingDelete = true;
		final SetupWindow asking = SetupWindows.importing(flow, state, TEXTS);
		assertTrue(asking.has(Act.KEEP_ORIGINALS));
		assertTrue(asking.has(Act.DELETE_ORIGINALS));
		state.askingDelete = false;
		state.freedBytes = GB;
		assertFalse(SetupWindows.importing(flow, state, TEXTS).has(Act.ASK_DELETE_ORIGINALS));
	}

	@Test
	void aFailureShowsErrorWithCloseAndRetryExceptTheFrozenThroneRefusal() {
		final GameImport bad = planned(GB, 10 * GB, 3);
		bad.start();
		bad.fail(GameImport.Failure.READ_FAILED, "War3x.mpq");
		final SetupWindow error = SetupWindows.importing(bad, new SetupWindows.ImportState(), TEXTS);
		assertEquals("import_failed_title", error.title);
		assertEquals("import_fail_read[War3x.mpq]", error.lines().get(0).text);
		assertTrue(error.has(Act.CLOSE));
		assertTrue(error.has(Act.RETRY));
		assertTrue(error.has(Act.REPORT));
		final GameImport tft = new GameImport(false);
		tft.planning(new File("game"));
		tft.fail(GameImport.Failure.TFT_REQUIRED, "");
		final SetupWindow refused = SetupWindows.importing(tft, new SetupWindows.ImportState(), TEXTS);
		assertEquals("setup_tft_title", refused.title);
		assertTrue(refused.has(Act.CANCEL));
		assertFalse(refused.has(Act.RETRY));
	}

	@Test
	void everyWaitingWindowShowsAPartDoneAndItsPercent() {
		final SetupWindow looking = SetupWindows.searching(TEXTS, false, 0.34);
		assertEquals(0.34, looking.steps().get(0).fraction, 1e-9);
		assertEquals("import_percent[34]", looking.steps().get(0).percent);
		final SetupWindow checking = SetupWindows.checking(found("casc"), TEXTS, 1.7);
		assertEquals(2, checking.steps().size());
		assertTrue(checking.steps().get(1).done());
		assertEquals("import_percent[100]", checking.steps().get(1).percent);
		final GameImport planning = new GameImport(false);
		planning.planning(new File("game"));
		final SetupWindow planned = SetupWindows.importing(planning, new SetupWindows.ImportState(), TEXTS);
		assertEquals(2, planned.steps().size());
		assertTrue(planned.steps().get(1).percent.startsWith("import_percent["));
	}

	@Test
	void noWindowForAnIdleFlowOrAStoppedOne() {
		final GameImport flow = new GameImport(false);
		assertNull(SetupWindows.importing(flow, new SetupWindows.ImportState(), TEXTS));
		flow.planning(new File("game"));
		flow.cancel();
		assertNull(SetupWindows.importing(flow, new SetupWindows.ImportState(), TEXTS));
	}
}
