package com.etheller.warsmash.launcher;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.ByteArrayOutputStream;
import java.io.File;
import java.io.IOException;
import java.io.OutputStream;
import java.net.InetAddress;
import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.util.List;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.zip.ZipEntry;
import java.util.zip.ZipOutputStream;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import com.sun.net.httpserver.HttpServer;

/** The maps the player takes from the map sites: names, what is accepted, the limits and the unpacking. */
class MapDownloadsTest {
	@TempDir
	File temp;

	@Test
	void theNameComesFromTheAnswerThenFromTheAddressAndHasNoFolder() {
		assertEquals("Island Defense.w3x",
				MapDownloads.fileName("https://x.example/a/b", "attachment; filename=\"Island Defense.w3x\""));
		assertEquals("Wür.w3x",
				MapDownloads.fileName("https://x.example/a/b", "attachment; filename*=UTF-8''W%C3%BCr.w3x"));
		assertEquals("plain.w3m", MapDownloads.fileName("https://x.example/a/plain.w3m?token=1", null));
		assertEquals("evil.w3x", MapDownloads.fileName("https://x.example/", "attachment; filename=\"..\\..\\evil.w3x\""));
		assertEquals("passwd.w3x",
				MapDownloads.fileName("https://x.example/", "attachment; filename=\"../../etc/passwd.w3x\""));
		assertEquals("a_b_c.w3x", MapDownloads.fileName("https://x.example/", "attachment; filename=\"a:b*c.w3x\""));
		assertEquals("hidden.w3x", MapDownloads.fileName("https://x.example/", "attachment; filename=\".hidden.w3x\""));
		assertEquals("", MapDownloads.fileName("https://x.example/", null));
	}

	@Test
	void onlyMapsCampaignsAndArchivesAreInstallable() {
		assertTrue(MapDownloads.isInstallable("a.w3x"));
		assertTrue(MapDownloads.isInstallable("a.W3M"));
		assertTrue(MapDownloads.isInstallable("a.w3n"));
		assertTrue(MapDownloads.isInstallable("a.zip"));
		assertFalse(MapDownloads.isInstallable("a.exe"));
		assertFalse(MapDownloads.isInstallable("a.w3x.exe"));
		assertFalse(MapDownloads.isInstallable(".zip"));
		assertFalse(MapDownloads.isInstallable(null));
	}

	@Test
	void aMapArchiveIsToldByItsHeader() throws IOException {
		final byte[] raw = new byte[2048];
		System.arraycopy(new byte[] { 'M', 'P', 'Q', 0x1A }, 0, raw, 0, 4);
		assertTrue(MapDownloads.looksLikeMap(raw, raw.length));

		final byte[] wrapped = new byte[2048];
		System.arraycopy(new byte[] { 'H', 'M', '3', 'W' }, 0, wrapped, 0, 4);
		System.arraycopy(new byte[] { 'M', 'P', 'Q', 0x1A }, 0, wrapped, 512, 4);
		assertTrue(MapDownloads.looksLikeMap(wrapped, wrapped.length));

		final byte[] noArchive = new byte[2048];
		System.arraycopy(new byte[] { 'H', 'M', '3', 'W' }, 0, noArchive, 0, 4);
		assertFalse(MapDownloads.looksLikeMap(noArchive, noArchive.length));
		assertFalse(MapDownloads.looksLikeMap("<html>".getBytes(StandardCharsets.UTF_8), 6));
		assertFalse(MapDownloads.looksLikeMap(new byte[2], 2));
		final File file = new File(this.temp, "a.w3x");
		Files.write(file.toPath(), wrapped);
		assertTrue(MapDownloads.looksLikeMap(file));
		assertFalse(MapDownloads.looksLikeMap(new File(this.temp, "none.w3x")));
	}

	@Test
	void aFileThatIsNotAMapIsNotInstalledAndLeavesNothing() throws IOException {
		final File root = new File(this.temp, "content");
		assertTrue(root.mkdirs());
		final File html = new File(this.temp, "page.w3x");
		Files.write(html.toPath(), "<html>Cloudflare</html>".getBytes(StandardCharsets.UTF_8));
		final CustomContent.ImportException e = assertThrows(CustomContent.ImportException.class,
				() -> MapDownloads.install(root, html, "page.w3x"));
		assertEquals(CustomContent.Problem.UNREADABLE, e.problem);
		final File[] left = new File(root, CustomContent.DOWNLOAD_FOLDER).listFiles();
		assertTrue((left == null) || (left.length == 0));

		final File exe = new File(this.temp, "tool.exe");
		Files.write(exe.toPath(), new byte[] { 'M', 'Z' });
		assertEquals(CustomContent.Problem.NOT_A_MAP_NAME, assertThrows(CustomContent.ImportException.class,
				() -> MapDownloads.install(root, exe, "tool.exe")).problem);
	}

	@Test
	void anArchiveNeverWritesOutsideTheDownloadedFolder() throws IOException {
		final File root = new File(this.temp, "content");
		assertTrue(root.mkdirs());
		final File zip = new File(this.temp, "pack.zip");
		try (ZipOutputStream out = new ZipOutputStream(Files.newOutputStream(zip.toPath()))) {
			out.putNextEntry(new ZipEntry("../../escaped.w3x"));
			out.write("not a map".getBytes(StandardCharsets.UTF_8));
			out.closeEntry();
			out.putNextEntry(new ZipEntry("/abs/evil.w3x"));
			out.write("not a map".getBytes(StandardCharsets.UTF_8));
			out.closeEntry();
			out.putNextEntry(new ZipEntry("readme.exe"));
			out.write("MZ".getBytes(StandardCharsets.UTF_8));
			out.closeEntry();
		}
		assertThrows(CustomContent.ImportException.class, () -> MapDownloads.install(root, zip, "pack.zip"));
		assertFalse(new File(this.temp, "escaped.w3x").exists());
		assertFalse(new File(this.temp.getParentFile(), "escaped.w3x").exists());
		assertFalse(new File(root, "evil.w3x").exists());
		assertFalse(new File(root, CustomContent.DOWNLOAD_FOLDER + "/escaped.w3x").exists());
		assertFalse(new File(this.temp, "pack.zip.entry").exists());
	}

	@Test
	void anArchiveWithNoMapInItIsRefused() throws IOException {
		final File root = new File(this.temp, "content");
		assertTrue(root.mkdirs());
		final File zip = new File(this.temp, "docs.zip");
		try (ZipOutputStream out = new ZipOutputStream(Files.newOutputStream(zip.toPath()))) {
			out.putNextEntry(new ZipEntry("readme.txt"));
			out.write("hello".getBytes(StandardCharsets.UTF_8));
			out.closeEntry();
		}
		assertEquals(CustomContent.Problem.NOT_A_MAP_NAME, assertThrows(CustomContent.ImportException.class,
				() -> MapDownloads.install(root, zip, "docs.zip")).problem);
	}

	@Test
	void onlyWebAddressesOfTheSitesAreFetched() {
		assertThrows(IOException.class, () -> MapDownloads.checked("file:///etc/passwd"));
		assertThrows(IOException.class, () -> MapDownloads.checked("ftp://x.example/a.w3x"));
		assertThrows(IOException.class, () -> MapDownloads.checked("http://x.example/a.w3x"));
		assertThrows(IOException.class, () -> MapDownloads.checked("javascript:alert(1)"));
	}

	private HttpServer serve(final byte[] body, final String redirectFrom) throws IOException {
		final HttpServer server = HttpServer.create(new InetSocketAddress(InetAddress.getLoopbackAddress(), 0), 0);
		server.createContext("/map.w3x", exchange -> {
			exchange.getResponseHeaders().add("Content-Disposition", "attachment; filename=\"Served Map.w3x\"");
			exchange.sendResponseHeaders(200, body.length);
			try (OutputStream out = exchange.getResponseBody()) {
				out.write(body);
			}
		});
		server.createContext("/go", exchange -> {
			exchange.getResponseHeaders().add("Location", "/map.w3x");
			exchange.sendResponseHeaders(302, -1);
			exchange.close();
		});
		server.start();
		return server;
	}

	@Test
	void aDownloadFollowsARedirectReportsProgressAndNamesTheFile() throws IOException {
		final byte[] body = new byte[300000];
		final HttpServer server = serve(body, null);
		try {
			final File to = new File(this.temp, "dl/x.part");
			final long[] last = new long[2];
			final String name = MapDownloads.download("http://127.0.0.1:" + server.getAddress().getPort() + "/go", null,
					to, () -> false, (done, total) -> {
						last[0] = done;
						last[1] = total;
					});
			assertEquals("Served Map.w3x", name);
			assertEquals(body.length, to.length());
			assertEquals(body.length, last[0]);
			assertEquals(body.length, last[1]);
		}
		finally {
			server.stop(0);
		}
	}

	@Test
	void aCancelledDownloadLeavesNoFile() throws IOException {
		final HttpServer server = serve(new byte[300000], null);
		try {
			final File to = new File(this.temp, "x.part");
			final AtomicBoolean stop = new AtomicBoolean(true);
			assertThrows(MapDownloads.Cancelled.class, () -> MapDownloads.download(
					"http://127.0.0.1:" + server.getAddress().getPort() + "/map.w3x", null, to, stop::get, null));
			assertFalse(to.exists());
		}
		finally {
			server.stop(0);
		}
	}

	@Test
	void aMissingPageIsAnErrorAndLeavesNoFile() throws IOException {
		final HttpServer server = serve(new byte[1], null);
		try {
			final File to = new File(this.temp, "x.part");
			assertThrows(IOException.class, () -> MapDownloads.download(
					"http://127.0.0.1:" + server.getAddress().getPort() + "/nothing", null, to, () -> false, null));
			assertFalse(to.exists());
		}
		finally {
			server.stop(0);
		}
	}

	@Test
	void theWatcherTakesAStableNewMapFileOnceAndNothingElse() throws IOException {
		final File downloads = new File(this.temp, "Downloads");
		assertTrue(downloads.mkdirs());
		final File old = new File(downloads, "old.w3x");
		Files.write(old.toPath(), new byte[] { 1, 2, 3 });
		assertTrue(old.setLastModified(System.currentTimeMillis() - 3_600_000));
		final DownloadsWatcher watcher = new DownloadsWatcher(downloads, System.currentTimeMillis());
		final File fresh = new File(downloads, "fresh.w3x");
		Files.write(fresh.toPath(), new byte[] { 1, 2, 3 });
		Files.write(new File(downloads, "notes.txt").toPath(), new byte[] { 1 });
		Files.write(new File(downloads, "tool.exe").toPath(), new byte[] { 1 });
		Files.write(new File(downloads, "half.w3x.part").toPath(), new byte[] { 1 });
		final List<File> first = watcher.poll();
		assertTrue(first.isEmpty(), "A size seen once is not stable yet");
		final List<File> second = watcher.poll();
		assertEquals(1, second.size());
		assertEquals("fresh.w3x", second.get(0).getName());
		assertTrue(watcher.poll().isEmpty());
	}

	@Test
	void theWatcherWaitsForAGrowingFile() throws IOException {
		final File downloads = new File(this.temp, "Downloads");
		assertTrue(downloads.mkdirs());
		final DownloadsWatcher watcher = new DownloadsWatcher(downloads, System.currentTimeMillis());
		final File file = new File(downloads, "grow.w3x");
		Files.write(file.toPath(), new byte[10]);
		assertTrue(watcher.poll().isEmpty());
		final ByteArrayOutputStream more = new ByteArrayOutputStream();
		more.write(new byte[20]);
		Files.write(file.toPath(), more.toByteArray());
		assertTrue(watcher.poll().isEmpty());
		assertEquals(1, watcher.poll().size());
	}
	@Test
	void aCampaignMayBeFarLargerThanAMapAndAnArchiveOrUnknownFileGetsTheCampaignLimit() {
		assertEquals(MapDownloads.MAX_BYTES, MapDownloads.limitFor("a.w3x"));
		assertEquals(MapDownloads.MAX_BYTES, MapDownloads.limitFor("a.W3M"));
		assertEquals(MapDownloads.MAX_CAMPAIGN_BYTES, MapDownloads.limitFor("Story.w3n"));
		assertEquals(MapDownloads.MAX_CAMPAIGN_BYTES, MapDownloads.limitFor("pack.zip"));
		assertEquals(MapDownloads.MAX_CAMPAIGN_BYTES, MapDownloads.limitFor(""));
		assertTrue(MapDownloads.MAX_CAMPAIGN_BYTES > (1L << 30), "The biggest campaigns are close to a gigabyte");
	}

	@Test
	void aCampaignOverTheMapLimitIsReadAsACampaignWhileAMapOfThatSizeIsRefused() throws IOException {
		final File root = new File(this.temp, "content");
		assertTrue(root.mkdirs());
		final File big = new File(this.temp, "big.part");
		try (java.io.RandomAccessFile file = new java.io.RandomAccessFile(big, "rw")) {
			file.setLength(MapDownloads.MAX_BYTES + 4096);
		}
		assertEquals(CustomContent.Problem.UNREADABLE, assertThrows(CustomContent.ImportException.class,
				() -> MapDownloads.install(root, big, "Big Story.w3n")).problem, "Reaches the campaign check");
		assertEquals(CustomContent.Problem.IO, assertThrows(CustomContent.ImportException.class,
				() -> MapDownloads.install(root, big, "Big Map.w3x")).problem, "A map has the smaller limit");
		assertFalse(new File(root, CustomCampaigns.FOLDER + "/Big Story.w3n").exists());
	}

	@Test
	void theLimitOfADownloadIsTheCallersAndAnOverlargeOneLeavesNoFile() throws IOException {
		final HttpServer server = serve(new byte[300000], null);
		try {
			final File to = new File(this.temp, "x.part");
			final String address = "http://127.0.0.1:" + server.getAddress().getPort() + "/map.w3x";
			assertThrows(IOException.class, () -> MapDownloads.download(address, null, to, () -> false, null, 1000));
			assertFalse(to.exists());
			assertEquals("Served Map.w3x",
					MapDownloads.download(address, null, to, () -> false, null, MapDownloads.MAX_CAMPAIGN_BYTES));
			assertEquals(300000, to.length());
		}
		finally {
			server.stop(0);
		}
	}

	@Test
	void aNameWithNoExtensionIsFetchedAndTypedByItsBytes() throws IOException {
		assertTrue(MapDownloads.isWorthFetching("download"));
		assertTrue(MapDownloads.isWorthFetching(""));
		assertTrue(MapDownloads.isWorthFetching("Story.w3n"));
		assertFalse(MapDownloads.isWorthFetching("tool.exe"));
		assertFalse(MapDownloads.isWorthFetching("readme.pdf"));
		assertFalse(MapDownloads.isWorthFetching(null));
		final File zip = new File(this.temp, "unnamed");
		try (ZipOutputStream out = new ZipOutputStream(Files.newOutputStream(zip.toPath()))) {
			out.putNextEntry(new ZipEntry("a.w3n"));
			out.write(1);
			out.closeEntry();
		}
		assertEquals("unnamed.zip", MapDownloads.typedName(zip, "unnamed"));
		final byte[] mpq = new byte[1024];
		mpq[0] = 'M';
		mpq[1] = 'P';
		mpq[2] = 'Q';
		mpq[3] = 0x1A;
		final File archive = new File(this.temp, "archive");
		Files.write(archive.toPath(), mpq);
		assertEquals("archive.w3x", MapDownloads.typedName(archive, "archive"), "Not a campaign, so a map");
		final File text = new File(this.temp, "text");
		Files.write(text.toPath(), "hello".getBytes(StandardCharsets.UTF_8));
		assertEquals("text", MapDownloads.typedName(text, "text"));
		assertEquals("Story.w3n", MapDownloads.typedName(text, "Story.w3n"));
		assertEquals("tool.exe", MapDownloads.typedName(text, "tool.exe"));
	}

	@Test
	void aRarOrSevenZipArchiveIsKnownAsOneTheLauncherCannotOpen() {
		assertTrue(MapDownloads.isUnsupportedArchive("Campaign.rar"));
		assertTrue(MapDownloads.isUnsupportedArchive("Campaign.7Z"));
		assertFalse(MapDownloads.isUnsupportedArchive("Campaign.zip"));
		assertFalse(MapDownloads.isUnsupportedArchive("Campaign.w3n"));
		assertFalse(MapDownloads.isInstallable("Campaign.rar"));
	}

	private byte[] zipOf(final String entry, final byte[] content) throws IOException {
		final ByteArrayOutputStream bytes = new ByteArrayOutputStream();
		try (ZipOutputStream out = new ZipOutputStream(bytes)) {
			out.putNextEntry(new ZipEntry(entry));
			out.write(content);
			out.closeEntry();
		}
		return bytes.toByteArray();
	}

	@Test
	void anArchiveInsideAnArchiveIsOpenedTwoLevelsDeepButNoFurther() throws IOException {
		final File root = new File(this.temp, "content");
		assertTrue(root.mkdirs());
		final byte[] story = "campaign".getBytes(StandardCharsets.UTF_8);
		// The campaign is not valid, so a campaign that was reached is told as unreadable, one that was not as no map.
		final byte[] deep = zipOf("c.zip", zipOf("b.zip", zipOf("a.zip", zipOf("Story.w3n", story))));
		final File reached = new File(this.temp, "reached.zip");
		Files.write(reached.toPath(), zipOf("b.zip", zipOf("a.zip", zipOf("Story.w3n", story))));
		assertEquals(CustomContent.Problem.UNREADABLE, assertThrows(CustomContent.ImportException.class,
				() -> MapDownloads.install(root, reached, "reached.zip")).problem);
		final File tooDeep = new File(this.temp, "deep.zip");
		Files.write(tooDeep.toPath(), deep);
		assertEquals(CustomContent.Problem.NOT_A_MAP_NAME, assertThrows(CustomContent.ImportException.class,
				() -> MapDownloads.install(root, tooDeep, "deep.zip")).problem);
	}

	@Test
	void anArchiveWithAMapAndACampaignTriesEachInItsOwnPlace() throws IOException {
		final File root = new File(this.temp, "content");
		assertTrue(root.mkdirs());
		final File zip = new File(this.temp, "both.zip");
		try (ZipOutputStream out = new ZipOutputStream(Files.newOutputStream(zip.toPath()))) {
			out.putNextEntry(new ZipEntry("Map.w3x"));
			out.write("not a map".getBytes(StandardCharsets.UTF_8));
			out.closeEntry();
			out.putNextEntry(new ZipEntry("docs/Story.w3n"));
			out.write("not a campaign".getBytes(StandardCharsets.UTF_8));
			out.closeEntry();
		}
		// Neither is valid, so both are refused and nothing is kept in either folder or half written.
		assertThrows(CustomContent.ImportException.class, () -> MapDownloads.install(root, zip, "both.zip"));
		assertTrue(CustomCampaigns.list(root).isEmpty());
		final File[] left = new File(root, CustomCampaigns.FOLDER).listFiles();
		assertTrue((left == null) || (left.length == 0));
	}
}
