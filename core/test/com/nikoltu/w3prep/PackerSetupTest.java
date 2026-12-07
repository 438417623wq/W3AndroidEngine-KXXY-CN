package com.nikoltu.w3prep;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.File;
import java.util.Arrays;
import java.util.Collections;

import org.junit.jupiter.api.Test;

import com.etheller.warsmash.launcher.GameSetup;
import com.etheller.warsmash.launcher.PackerSetup;

/**
 * The packer's description of a game as the launcher takes it. This sits in the library's package because the
 * description has no public constructor: the launcher only ever gets one from {@link W3Packer#describe}.
 */
class PackerSetupTest {
	private static SourceInfo info(final String kind, final String edition, final SourceInfo.Problem... problems) {
		return new SourceInfo(kind, "1.27.1.7085", null, null, "esES", Collections.singletonList("esES"), edition,
				Collections.singletonList(new SourceInfo.GraphicsSetInfo("sd", 10, 1000, 1000)), "", 10, 1000, 1000,
				Arrays.asList(problems));
	}

	@Test
	void anOldGameWithoutTheFrozenThroneIsFoundBlockedAsTftRequired() {
		final SourceInfo roc = info("mpq", "roc", new SourceInfo.Problem(SourceInfo.Problem.Code.TFT_REQUIRED, true, 0,
				"This game has Reign of Chaos only."));
		assertTrue(roc.isBlocked());
		final GameSetup.Found found = PackerSetup.found(roc, new File("war3"));
		assertTrue(found.blocked());
		assertTrue(found.tftRequired());
		assertTrue(found.needsImport());
		assertEquals("roc", found.edition);
		assertEquals(GameSetup.Issue.TFT_REQUIRED, found.blockingProblems().get(0).issue);
	}

	@Test
	void aFrozenThroneGameIsNotBlocked() {
		final GameSetup.Found found = PackerSetup.found(info("mpq", "roc+tft"), new File("war3"));
		assertFalse(found.blocked());
		assertFalse(found.tftRequired());
		assertEquals("1.27.1", found.shortVersion());
		assertEquals("esES", found.locale);
		assertEquals(Arrays.asList("sd"), found.sets);
	}

	@Test
	void everyProblemButUnreadableNamesHasAnIssueOfItsOwn() {
		for (final SourceInfo.Problem.Code code : SourceInfo.Problem.Code.values()) {
			final GameSetup.Problem problem = PackerSetup
					.problems(Collections.singletonList(new SourceInfo.Problem(code, true, 1, "x"))).get(0);
			if (code == SourceInfo.Problem.Code.UNREADABLE_NAMES) {
				assertEquals(GameSetup.Issue.OTHER, problem.issue);
			}
			else {
				assertFalse(problem.issue == GameSetup.Issue.OTHER, code.toString());
			}
		}
	}
}
