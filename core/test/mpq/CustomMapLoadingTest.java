package mpq;

import static org.junit.jupiter.api.Assertions.*;

import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.TimeUnit;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import com.etheller.warsmash.datasources.MapsFolderDataSource;
import com.etheller.warsmash.launcher.CustomContent;
import com.etheller.warsmash.launcher.GameCatalog;
import com.etheller.warsmash.units.DataTable;
import com.etheller.warsmash.units.Element;
import com.etheller.warsmash.util.StringBundle;

class CustomMapLoadingTest {
	@TempDir Path temp;

	private GameCatalog catalog() {
		final DataTable ini = new DataTable(StringBundle.EMPTY);
		ini.put("DataSources", new Element("DataSources", ini));
		final Element content = new Element(CustomContent.SECTION, ini);
		content.setField(CustomContent.KEY_FOLDER, this.temp.toString());
		ini.put(CustomContent.SECTION, content);
		CustomContent.apply(ini);
		return new GameCatalog(ini, "test", this.temp.toFile(), () -> "Player", this.temp.resolve("maps.txt").toFile(),
				Runnable::run, new MapsFolderDataSource(this.temp));
	}

	private static byte[] map(int width, int height) {
		final ByteBuffer info = ByteBuffer.allocate(160).order(ByteOrder.LITTLE_ENDIAN);
		info.putInt(18).putInt(0).putInt(6059).put("Arena\0\0\0\0".getBytes(StandardCharsets.UTF_8));
		info.put(new byte[56]).putInt(0).put((byte) 'A'); // camera, bounds, size, flags, tileset
		info.putInt(0).put(new byte[3]).putInt(0).put(new byte[3]); // loading and prologue
		info.putInt(1).put(new byte[33]).putInt(0); // one player, no forces
		MPQArchiveTest.Builder b = new MPQArchiveTest.Builder(16);
		b.chain("war3map.w3i", 0, b.file(info.array()));
		if (width > 0) {
			byte[] pixels = new byte[18 + (width > 1024 ? 0 : width * height * 3)];
			ByteBuffer.wrap(pixels).order(ByteOrder.LITTLE_ENDIAN).put(2, (byte) 2)
					.putShort(12, (short) width).putShort(14, (short) height).put(16, (byte) 24);
			b.chain("war3mapPreview.tga", 0, b.file(pixels));
		}
		return b.build(new byte[0]);
	}

	private List<GameCatalog.MapEntry> list(GameCatalog catalog) throws Exception {
		CompletableFuture<List<GameCatalog.MapEntry>> result = new CompletableFuture<>();
		catalog.maps(() -> true, result::complete);
		return result.get(45, TimeUnit.SECONDS);
	}

	private GameCatalog.MapDetails details(GameCatalog catalog, String file, boolean active) throws Exception {
		CompletableFuture<GameCatalog.MapDetails> result = new CompletableFuture<>();
		catalog.mapDetails("Maps\\Custom\\" + file, 128, () -> active, result::complete);
		return result.get(10, TimeUnit.SECONDS);
	}

	@Test void largeLibraryRepeatedReturnsAndPreviewFallback() throws Exception {
		Path maps = Files.createDirectories(temp.resolve("Maps/Custom"));
		byte[] basic = map(0, 0);
		Files.write(maps.resolve("1.w3x"), map(512, 32));
		Files.write(maps.resolve("2.w3x"), map(4096, 4096));
		Files.write(maps.resolve("broken.w3x"), new byte[24]);
		for (int i = 3; i <= 1000; i++) {
			Files.write(maps.resolve(i + ".w3x"), basic);
			if (i != 60 && i != 300 && i != 1000) continue;
			GameCatalog catalog = catalog();
			try {
				assertEquals(i, list(catalog).size());
				assertEquals(1, catalog.skippedMaps().size());
				assertNull(details(catalog, "1.w3x", false));
				GameCatalog.MapDetails one = details(catalog, "1.w3x", true);
				assertNotNull(one);
				assertEquals(128, one.minimap.getWidth());
				assertEquals(8, one.minimap.getHeight());
				assertEquals(1, one.slots.size());
				GameCatalog.MapDetails two = details(catalog, "2.w3x", true);
				assertEquals("Arena", two.name);
				assertNull(two.minimap);
			} finally { catalog.close(); }
		}
		for (int i = 0; i < 10; i++) {
			GameCatalog catalog = catalog();
			try {
				assertEquals(1000, list(catalog).size());
				assertNotNull(details(catalog, "1.w3x", true).minimap);
			} finally { catalog.close(); }
		}
	}

	@Test void canceledScanLeavesPreviousCacheIntact() throws Exception {
		Path maps = Files.createDirectories(temp.resolve("Maps/Custom"));
		byte[] basic = map(0, 0);
		Files.write(maps.resolve("1.w3x"), basic);
		GameCatalog first = catalog();
		try { assertEquals(1, list(first).size()); } finally { first.close(); }
		Path cache = temp.resolve("maps.txt");
		byte[] old = Files.readAllBytes(cache);
		for (int i = 2; i <= 60; i++) Files.write(maps.resolve(i + ".w3x"), basic);
		GameCatalog second = catalog();
		try {
			CompletableFuture<List<GameCatalog.MapEntry>> result = new CompletableFuture<>();
			java.util.concurrent.atomic.AtomicInteger remaining = new java.util.concurrent.atomic.AtomicInteger(85);
			second.maps(() -> remaining.decrementAndGet() > 0, result::complete);
			assertNull(result.get(10, TimeUnit.SECONDS));
			assertArrayEquals(old, Files.readAllBytes(cache));
			assertEquals(60, list(second).size());
		} finally { second.close(); }
	}
}
