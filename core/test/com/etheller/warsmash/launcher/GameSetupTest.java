package com.etheller.warsmash.launcher;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.File;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.atomic.AtomicInteger;

import org.junit.jupiter.api.Test;

/** What the first window does with a folder: use a CASC game where it is, import an MPQ one, refuse the rest. */
class GameSetupTest {
	private static final File FOLDER = new File("Warcraft III");

	private static GameSetup.Found game(final String kind, final String version, final String edition,
			final GameSetup.Problem... problems) {
		return new GameSetup.Found(kind, version, edition, "enUS", Arrays.asList("sd", "hd"), 34L << 30, 34L << 30,
				Arrays.asList(problems), FOLDER);
	}

	private static final GameSetup.Problem TFT = new GameSetup.Problem(GameSetup.Issue.TFT_REQUIRED, true, 0,
			"This game has Reign of Chaos only.");
	private static final GameSetup.Problem NOT_DOWNLOADED = new GameSetup.Problem(GameSetup.Issue.NOT_DOWNLOADED,
			false, 12, "12 files are not downloaded yet.");
	private static final GameSetup.Problem DAMAGED = new GameSetup.Problem(GameSetup.Issue.HASH_MISMATCH, true, 3,
			"3 files are damaged.");

	private static class Fake implements GameSetup.Backend {
		GameSetup.Found found;
		GameSetup.Failed failure;
		List<GameSetup.Problem> left = Collections.emptyList();
		final AtomicInteger checks = new AtomicInteger();

		@Override
		public GameSetup.Found inspect(final File folder) throws GameSetup.Failed {
			if (this.failure != null) {
				throw this.failure;
			}
			return this.found;
		}

		@Override
		public List<GameSetup.Problem> check(final File folder, final File target) {
			this.checks.incrementAndGet();
			return this.left;
		}

		@Override
		public List<GameSetup.Problem> checkAgain(final File target) {
			this.checks.incrementAndGet();
			return this.left;
		}
	}

	private static GameSetup inspected(final Fake backend) throws InterruptedException {
		final GameSetup setup = new GameSetup(backend);
		setup.inspect(FOLDER);
		setup.await();
		return setup;
	}

	@Test
	void aCascGameIsUsedWhereItIsAndNeedsNoImport() throws InterruptedException {
		final Fake backend = new Fake();
		backend.found = game("casc", "1.32.10.19151", "roc+tft");
		final GameSetup setup = inspected(backend);
		assertEquals(GameSetup.Phase.FOUND, setup.phase());
		assertFalse(setup.found().needsImport());
		setup.useWhereItIs(new File("data"));
		setup.await();
		assertEquals(GameSetup.Phase.READY, setup.phase());
		assertEquals(1, backend.checks.get());
	}

	@Test
	void anMpqGameIsImportedNotPointedAt() throws InterruptedException {
		final Fake backend = new Fake();
		backend.found = game("mpq", "1.27.1.7085", "roc+tft");
		final GameSetup setup = inspected(backend);
		assertEquals(GameSetup.Phase.FOUND, setup.phase());
		assertTrue(setup.found().needsImport());
		setup.useWhereItIs(new File("data"));
		setup.await();
		assertEquals(GameSetup.Phase.FOUND, setup.phase());
		assertEquals(0, backend.checks.get());
	}

	@Test
	void anOldGameWithoutTheFrozenThroneIsRefusedWithItsReason() throws InterruptedException {
		final Fake backend = new Fake();
		backend.found = game("mpq", "1.26.0.6401", "roc", TFT);
		final GameSetup setup = inspected(backend);
		assertEquals(GameSetup.Phase.BLOCKED, setup.phase());
		assertTrue(setup.found().tftRequired());
		assertEquals(1, setup.found().blockingProblems().size());
		assertEquals(GameSetup.Issue.TFT_REQUIRED, setup.problems().get(0).issue);
		setup.useWhereItIs(new File("data"));
		setup.await();
		assertEquals(GameSetup.Phase.BLOCKED, setup.phase());
		assertEquals(0, backend.checks.get());
	}

	@Test
	void aProblemThatDoesNotBlockStillLetsTheGameThrough() throws InterruptedException {
		final Fake backend = new Fake();
		backend.found = game("casc", "1.32.10.19151", "roc+tft", NOT_DOWNLOADED);
		final GameSetup setup = inspected(backend);
		assertEquals(GameSetup.Phase.FOUND, setup.phase());
		assertFalse(setup.found().blocked());
		assertFalse(setup.found().tftRequired());
	}

	@Test
	void damagedFilesFoundByTheCheckBlockTheGame() throws InterruptedException {
		final Fake backend = new Fake();
		backend.found = game("casc", "1.32.10.19151", "roc+tft");
		backend.left = new ArrayList<>(Arrays.asList(DAMAGED));
		final GameSetup setup = inspected(backend);
		setup.useWhereItIs(new File("data"));
		setup.await();
		assertEquals(GameSetup.Phase.BLOCKED, setup.phase());
		assertEquals(GameSetup.Issue.HASH_MISMATCH, setup.problems().get(0).issue);
	}

	@Test
	void aGameCheckedAgainIsNamedByTheCheck() throws InterruptedException {
		final CountDownLatch release = new CountDownLatch(1);
		final Fake backend = new Fake() {
			@Override
			public List<GameSetup.Problem> checkAgain(final File target) {
				try {
					release.await();
				}
				catch (final InterruptedException e) {
					Thread.currentThread().interrupt();
				}
				return super.checkAgain(target);
			}

			@Override
			public GameSetup.Found described() {
				return this.found;
			}
		};
		backend.found = game("casc", "1.32.10.19151", "roc+tft");
		final GameSetup setup = new GameSetup(backend);
		setup.checkAgain(new File("data"));
		assertEquals(GameSetup.Phase.CHECKING, setup.phase());
		assertEquals(backend.found, setup.found());
		release.countDown();
		setup.await();
		assertEquals(GameSetup.Phase.READY, setup.phase());
		assertEquals(null, setup.found());
	}

	@Test
	void aFolderWithoutAGameSaysSo() throws InterruptedException {
		final Fake backend = new Fake();
		backend.failure = new GameSetup.Failed(true, "NOT_AN_INSTALL", null);
		final GameSetup setup = inspected(backend);
		assertEquals(GameSetup.Phase.FAILED, setup.phase());
		assertTrue(setup.notAGame());
	}

	@Test
	void anotherFolderStartsOver() throws InterruptedException {
		final Fake backend = new Fake();
		backend.found = game("mpq", "1.26.0.6401", "roc", TFT);
		final GameSetup setup = inspected(backend);
		setup.reset();
		assertEquals(GameSetup.Phase.IDLE, setup.phase());
		assertEquals(null, setup.found());
	}

	@Test
	void theWindowWordsTheVersionAndTheGraphics() {
		final GameSetup.Found found = game("casc", "1.32.10.19151", "roc+tft");
		assertEquals("1.32.10", found.shortVersion());
		assertEquals(Arrays.asList("Classic", "HD"), found.graphicsNames());
		assertEquals("", game("mpq", "unknown", "roc").shortVersion());
	}
}
