package com.etheller.warsmash.viewer5.handlers.w3x.ui;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;

import org.junit.jupiter.api.Test;

import com.etheller.warsmash.viewer5.handlers.w3x.simthread.ui.PlayerPanelState;

/**
 * The classic resource bar is refreshed by polling the presented frame's player panel. Two things have to stay
 * wired: the per-frame poll call in MeleeUI.update, and the panel's written flag so a player with nothing of
 * everything still reads as a real zero rather than an unwritten panel.
 */
class ResourceBarWiringTest {

	private static String readSource(final String relative) throws IOException {
		for (final String root : new String[] { "src", "../core/src", "core/src" }) {
			final Path path = Paths.get(root, relative);
			if (Files.isRegularFile(path)) {
				return new String(Files.readAllBytes(path), StandardCharsets.UTF_8);
			}
		}
		throw new IOException("source not found: " + relative);
	}

	@Test
	void meleeUiUpdatePollsTheResourceBarEveryFrame() throws IOException {
		final String source = readSource(
				"com/etheller/warsmash/viewer5/handlers/w3x/ui/MeleeUI.java");
		final int update = source.indexOf("public void update(final float deltaTime)");
		assertTrue(update >= 0, "MeleeUI.update not found");
		final int bodyStart = source.indexOf("showScoreScreenAfterLeave();", update);
		final int call = source.indexOf("this.menus.pollResourceBar();", bodyStart);
		final int rpg = source.indexOf("this.rpg.update(deltaTime);", bodyStart);
		assertTrue(bodyStart >= 0 && call >= 0, "MeleeUI.update must call menus.pollResourceBar()");
		assertTrue(rpg < 0 || call < rpg, "resource bar poll must run before the RPG HUD update");
	}

	@Test
	void panelIsJudgedWrittenByItsFlagNotByItsNumbers() throws IOException {
		final String source = readSource(
				"com/etheller/warsmash/viewer5/handlers/w3x/ui/MeleeUIMenus.java");
		final int panel = source.indexOf("private PlayerPanelState panel()");
		assertTrue(panel >= 0, "panel() not found");
		final String body = source.substring(panel, source.indexOf('}', source.indexOf("return panel;", panel)) + 1);
		assertTrue(body.contains("!panel.written"), "panel() must use the written flag");
		assertFalse(body.contains("panel.gold == 0"), "panel() must not treat all-zero resources as unwritten");
	}

	@Test
	void theWrittenFlagFollowsClearAndCopy() {
		final PlayerPanelState written = new PlayerPanelState();
		assertFalse(written.written, "a fresh panel is not written");
		written.playerIndex = 2;
		written.gold = 0;
		written.lumber = 0;
		written.foodUsed = 0;
		written.foodCap = 0;
		written.written = true;
		final PlayerPanelState read = new PlayerPanelState();
		read.copyFrom(written);
		assertTrue(read.written, "an all-zero panel that was written stays written after the copy");
		assertEquals(2, read.playerIndex);
		read.clear();
		assertFalse(read.written, "clear() marks the frame as carrying no panel");
	}
}
