package com.etheller.warsmash.launcher;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.io.File;
import java.util.Arrays;
import java.util.Collections;

import org.junit.jupiter.api.Test;

class GameSetupTextTest {
	private static final GameSetupText.Texts TEXTS = (name, arguments) -> arguments.length == 0 ? name
			: name + Arrays.toString(arguments);

	private static GameSetup.Found found(final String version, final String edition, final String locale,
			final GameSetup.Problem... problems) {
		return new GameSetup.Found("casc", version, edition, locale, Arrays.asList("sd", "hd", "de"), 34_000_000_000L,
				34_000_000_000L, Arrays.asList(problems), new File("x"));
	}

	@Test
	void aReforgedGameIsNamedWithItsVersionAndLanguage() {
		assertEquals("setup_name_reforged[1.32.10] · English (US)", GameSetupText.name(found("1.32.10.19151", "roc+tft", "enUS"), TEXTS));
	}

	@Test
	void aClassicGameAndAnUnknownVersionAreNamedPlainly() {
		assertEquals("setup_name[1.31.1]", GameSetupText.name(found("1.31.1.12164", "roc+tft", ""), TEXTS));
		assertEquals("setup_name_unknown", GameSetupText.name(found("unknown", "roc+tft", ""), TEXTS));
	}

	@Test
	void theCardNamesTheEditionGraphicsSizeAndPlace() {
		final java.util.List<String> card = GameSetupText.card(found("1.32.10.19151", "roc+tft", "enUS"), "Games", TEXTS);
		assertEquals(3, card.size());
		assertEquals("setup_edition_tft · setup_graphics[Classic · HD · DE]", card.get(1));
		assertEquals("34 GB · Games", card.get(2));
	}

	@Test
	void aRefusedGameShowsOnlyItsBlockingProblems() {
		final GameSetup.Problem tft = new GameSetup.Problem(GameSetup.Issue.TFT_REQUIRED, true, 0, "");
		final GameSetup.Problem soft = new GameSetup.Problem(GameSetup.Issue.NOT_DOWNLOADED, false, 4, "");
		final GameSetup.Found refused = found("1.26.0.6401", "roc", "enUS", tft, soft);
		assertEquals("setup_tft_title", GameSetupText.blockedTitle(refused, TEXTS));
		assertEquals(Collections.singletonList("setup_tft_line"),
				GameSetupText.blockedLines(refused.problems, TEXTS));
		assertEquals("setup_blocked_title", GameSetupText.blockedTitle(found("1.30.4", "roc+tft", ""), TEXTS));
	}
}
