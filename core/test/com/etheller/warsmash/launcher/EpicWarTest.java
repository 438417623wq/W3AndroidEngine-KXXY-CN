package com.etheller.warsmash.launcher;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Paths;

import org.junit.jupiter.api.Assumptions;
import org.junit.jupiter.api.Test;

/** The reading of EpicWar's result pages: from a trimmed copy of a real page and, when given, a whole saved one. */
class EpicWarTest {
	private static final String PAGE = "<div><div><div><div><a href=\"/maps/358502/\"><img src=\"x\" alt=\"DotA AI v6.90G ENG v4.3e HD\" width=\"128\" height=\"128\"/></a></div><div><a href=\"/maps/358502/\"><div style=\"--p:10\" title=\"10 player slots\"></div></a><a href=\"/maps/358502/\">DotA AI v6.90G ENG v4.3e HD</a><div>by <span>DKRION</span></div><div><a rel=\"nofollow\" href=\"https://www.epicwar.com/maps/358502/download/?token=T&amp;time=1\">DotA AI v6.90G ENG v4.3e HD.w3x</a> <!-- -->(<!-- -->48.42 MB<!-- -->)</div></div><div><span>Category: </span>Hero Defense</div><div><span>Date: </span>9 Dec 2026</div><div><span>Rating: </span><span>5<!-- --> Good</span> <span>2<!-- --> Bad</span></div><div><span>Downloads: </span>849</div></div><div><div><a href=\"/maps/358501/\"><img src=\"x\" alt=\"Tom &amp; Jerry&#x27;s &quot;Arena&quot;\" width=\"128\" height=\"128\"/></a></div><div><a href=\"/maps/358501/\"><div style=\"--p:1\" title=\"1 player slot\"></div></a><a href=\"/maps/358501/\">x</a><div>by <span>A &amp; B</span></div><div><a rel=\"nofollow\" href=\"https://www.epicwar.com/maps/358501/download/?token=T&amp;time=1\">../Arena.w3x</a> <!-- -->(<!-- -->7.76 MB<!-- -->)</div></div><div><span>Category: </span>Arena</div><div><span>Date: </span>9 Dec 2026</div><div><span>Downloads: </span>1,248</div></div></div><a href=\"/maps/?n=dota&amp;page=2\">Next</a></div>";

	@Test
	void theMapsOfAResultPageAreRead() {
		final EpicWar.Page page = EpicWar.parse(PAGE, 1);
		assertEquals(2, page.results.size());
		assertTrue(page.hasNext);
		final EpicWar.Result first = page.results.get(0);
		assertEquals(358502, first.id);
		assertEquals("DotA AI v6.90G ENG v4.3e HD", first.title);
		assertEquals("DKRION", first.author);
		assertEquals(10, first.players);
		assertEquals("DotA AI v6.90G ENG v4.3e HD.w3x", first.fileName);
		assertEquals("48.42 MB", first.size);
		assertEquals("Hero Defense", first.category);
		assertEquals("9 Dec 2026", first.date);
		assertEquals("849", first.downloads);
		assertEquals("https://www.epicwar.com/maps/358502/", first.pageUrl());
		final EpicWar.Result second = page.results.get(1);
		assertEquals("Tom & Jerry's \"Arena\"", second.title);
		assertEquals("A & B", second.author);
		assertEquals(1, second.players);
		assertEquals("Arena.w3x", second.fileName);
		assertEquals("1,248", second.downloads);
	}

	@Test
	void noDownloadAddressOfTheSiteIsKept() {
		final EpicWar.Page page = EpicWar.parse(PAGE, 1);
		for (final EpicWar.Result result : page.results) {
			assertFalse(result.pageUrl().contains("download"));
			assertFalse(result.fileName.contains("token"));
		}
	}

	@Test
	void aPageWithNoMapsGivesNone() {
		final EpicWar.Page page = EpicWar.parse("<html><body>No maps found</body></html>", 1);
		assertTrue(page.results.isEmpty());
		assertFalse(page.hasNext);
	}

	@Test
	void theSearchAddressCarriesTheWordsTheOrderAndThePage() {
		assertEquals("https://www.epicwar.com/maps/?n=island+defense", EpicWar.searchUrl(" island defense ", null, 1));
		assertEquals("https://www.epicwar.com/maps/?sort=downloads&order=desc&n=dota&page=3",
				EpicWar.searchUrl("dota", EpicWar.Sort.DOWNLOADS, 3));
		assertEquals("https://www.epicwar.com/maps/?n=a%26b%3Dc", EpicWar.searchUrl("a&b=c", EpicWar.Sort.RELEVANCE, 1));
		assertEquals("https://www.epicwar.com/maps/?n=", EpicWar.searchUrl(null, null, 1));
	}

	@Test
	void aWholeSavedPageIsRead() throws IOException {
		final String sample = System.getenv("EPICWAR_SAMPLE");
		Assumptions.assumeTrue(sample != null);
		final String html = new String(Files.readAllBytes(Paths.get(sample)), StandardCharsets.UTF_8);
		final EpicWar.Page page = EpicWar.parse(html, 1);
		assertEquals(20, page.results.size());
		for (final EpicWar.Result result : page.results) {
			assertTrue(result.id > 0);
			assertFalse(result.title.isEmpty());
			assertTrue(result.players > 0);
			assertFalse(result.fileName.isEmpty());
			assertFalse(result.size.isEmpty());
			assertFalse(result.downloads.isEmpty());
		}
	}

	private static final String ROBOTS = "User-Agent: *\nAllow: /\nDisallow: /api/\nDisallow: /maps/*/download/\nDisallow: /maps/upload/\n";

	@Test
	void theRobotsRulesAreFollowed() {
		assertTrue(MapSources.robotsAllow(ROBOTS, "/maps/?n=dota"));
		assertTrue(MapSources.robotsAllow(ROBOTS, "/maps/114029/"));
		assertFalse(MapSources.robotsAllow(ROBOTS, "/maps/114029/download/?token=1"));
		assertFalse(MapSources.robotsAllow(ROBOTS, "/api/x"));
		assertFalse(MapSources.robotsAllow("User-agent: *\nDisallow: /\n", "/maps/?n=a"));
		assertTrue(MapSources.robotsAllow("User-agent: *\nDisallow: /\nAllow: /maps/\n", "/maps/?n=a"));
		assertTrue(MapSources.robotsAllow("User-agent: other\nDisallow: /\n", "/maps/?n=a"));
		assertTrue(MapSources.robotsAllow("", "/maps/"));
	}

	@Test
	void aSourceIsTurnedOffInOnePlace() {
		for (final MapSources source : MapSources.values()) {
			assertEquals(source.enabled && MapSources.FEATURE_ON, source.unavailableText() == null);
		}
	}
}
