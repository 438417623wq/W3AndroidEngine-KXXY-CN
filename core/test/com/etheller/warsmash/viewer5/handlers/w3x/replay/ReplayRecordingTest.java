package com.etheller.warsmash.viewer5.handlers.w3x.replay;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Collections;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import com.badlogic.gdx.files.FileHandle;
import com.etheller.warsmash.testing.TestObjects;
import com.etheller.warsmash.viewer5.handlers.w3x.simulation.CSimulation;
import com.etheller.warsmash.viewer5.handlers.w3x.simulation.SimulationChecksum;
import com.etheller.warsmash.viewer5.handlers.w3x.simulation.campaign.CGameCache;
import com.etheller.warsmash.viewer5.handlers.w3x.simulation.replay.CReplayHeader;
import com.etheller.warsmash.viewer5.handlers.w3x.simulation.trigger.enumtypes.CMapDifficulty;

/** A game that ends leaves, also when its replay cannot be put where replays are kept. */
class ReplayRecordingTest {
	@AfterEach
	void restoreDisk() {
		CGameCache.setDisk(null);
	}

	private static ReplayRecording recording(final FileHandle written, final FileHandle target) throws IOException {
		final CSimulation game = TestObjects.allocate(CSimulation.class);
		final CReplayHeader header = new CReplayHeader("test", "abc1234", false, "Maps/Test.w3x", 0x1234abcd, 4096,
				0x5eed, 1L, 1337, 0, 1.0f, CMapDifficulty.NORMAL, 16, Collections.emptyList(), null);
		return new ReplayRecording(game, header, written, target, SimulationChecksum.sliced(16));
	}

	@Test
	void aFinishedReplayMovesToItsPlace(@TempDir final Path dir) throws IOException {
		final FileHandle written = new FileHandle(dir.resolve("Replay/TempReplay.wsr").toFile());
		final FileHandle target = new FileHandle(dir.resolve("Replay/LastReplay.wsr").toFile());
		final ReplayRecording recording = recording(written, target);
		recording.gameEnded();
		recording.close();
		assertTrue(target.exists());
		assertFalse(written.exists());
		assertTrue(recording.isSaved());
	}

	@Test
	void aReplayThatCannotBeMovedIsLostAndTheGameStillCloses(@TempDir final Path dir) throws IOException {
		final FileHandle written = new FileHandle(dir.resolve("Replay/TempReplay.wsr").toFile());
		// The place of replays is behind a file, so nothing can be written there.
		final Path blocked = Files.write(dir.resolve("blocked"), new byte[] { 1 });
		final FileHandle target = new FileHandle(blocked.resolve("LastReplay.wsr").toFile());
		final ReplayRecording recording = recording(written, target);
		recording.gameEnded();
		assertDoesNotThrow(recording::close);
		assertFalse(recording.isSaved());
		assertNull(recording.keptFile());
		assertNull(recording.saveAs("copy"));
		assertFalse(written.exists());
	}
}
