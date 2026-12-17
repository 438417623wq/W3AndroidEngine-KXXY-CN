package mpq;

import static org.junit.jupiter.api.Assertions.*;

import java.io.ByteArrayInputStream;
import java.io.File;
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
import com.etheller.warsmash.launcher.CustomCampaigns;
import com.etheller.warsmash.launcher.CustomContent;
import com.etheller.warsmash.launcher.GameCatalog;
import com.etheller.warsmash.launcher.LibraryRemoval;
import com.etheller.warsmash.units.DataTable;
import com.etheller.warsmash.units.Element;
import com.etheller.warsmash.util.StringBundle;

class LibraryTransferTest {
	@TempDir Path temp;

	private static byte[] archive(final String entry, final byte[] payload) {
		final MPQArchiveTest.Builder builder = new MPQArchiveTest.Builder(16);
		builder.chain(entry, 0, builder.file(payload));
		return builder.build(new byte[0]);
	}

	private static byte[] map() {
		final ByteBuffer info = ByteBuffer.allocate(160).order(ByteOrder.LITTLE_ENDIAN);
		info.putInt(18).putInt(0).putInt(6059).put("Arena\0\0\0\0".getBytes(StandardCharsets.UTF_8));
		info.put(new byte[56]).putInt(0).put((byte) 'A'); // camera, bounds, size, flags, tileset
		info.putInt(0).put(new byte[3]).putInt(0).put(new byte[3]); // loading and prologue
		info.putInt(1).put(new byte[33]).putInt(0); // one player, no forces
		return archive("war3map.w3i", info.array());
	}

	private static byte[] campaign() {
		final ByteBuffer info = ByteBuffer.allocate(192).order(ByteOrder.LITTLE_ENDIAN);
		info.putInt(1).putInt(3).putInt(6059).put("Story\0\0\0\0".getBytes(StandardCharsets.UTF_8));
		info.putInt(0).putInt(-1).putShort((short) 0).putInt(-1).put((byte) 0).put(new byte[24]);
		info.putInt(1).putInt(1).put("One\0Start\0A.w3x\0".getBytes(StandardCharsets.UTF_8));
		info.putInt(1).put("\0A.w3x\0".getBytes(StandardCharsets.UTF_8));
		return archive("war3campaign.w3f", java.util.Arrays.copyOf(info.array(), info.position()));
	}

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

	@Test void mapAndCampaignSurviveExportDeleteAndReimport() throws Exception {
		final byte[] map = map();
		final byte[] campaign = campaign();
		final File root = this.temp.toFile();
		final File a = CustomContent.importMap(root, "A.w3x", new ByteArrayInputStream(map));
		final File b = CustomCampaigns.importCampaign(root, "Story.w3n", new ByteArrayInputStream(campaign));
		final GameCatalog catalog = catalog();
		try {
			for (boolean story : new boolean[] { false, true }) {
				final String path = story ? "Story.w3n" : "Maps\\Custom\\A.w3x";
				final CompletableFuture<List<String>> exported = new CompletableFuture<>();
				catalog.exportFiles(List.of("../unsafe.w3n", path), story,
						(name, stream) -> Files.copy(stream, this.temp.resolve(name)), exported::complete);
				assertEquals(List.of("unsafe.w3n"), exported.get(10, TimeUnit.SECONDS));
				final CompletableFuture<List<LibraryRemoval>> preview = new CompletableFuture<>();
				catalog.previewRemoval(List.of(path), story, preview::complete);
				assertTrue(preview.get(10, TimeUnit.SECONDS).get(0).deleteFile());
			}
		}
		finally { catalog.close(); }
		assertFalse(a.exists() || b.exists());
		CustomContent.importMap(root, a.getName(), Files.newInputStream(this.temp.resolve(a.getName())));
		try (var in = Files.newInputStream(this.temp.resolve(b.getName()))) {
			CustomCampaigns.importCampaign(root, b.getName(), in);
		}
		assertThrows(CustomContent.ImportException.class, () -> CustomContent.importMap(root, a.getName(),
				new ByteArrayInputStream(new byte[0])));
		assertThrows(CustomContent.ImportException.class, () -> CustomCampaigns.importCampaign(root, b.getName(),
				new ByteArrayInputStream(new byte[0])));
		assertArrayEquals(map, Files.readAllBytes(a.toPath()));
		assertArrayEquals(campaign, Files.readAllBytes(b.toPath()));
		assertEquals(List.of(b), CustomCampaigns.list(root));
		final GameCatalog reopened = catalog();
		try {
			final CompletableFuture<List<GameCatalog.MapEntry>> result = new CompletableFuture<>();
			reopened.maps(result::complete);
			assertEquals("Maps\\Custom\\A.w3x", result.get(10, TimeUnit.SECONDS).get(0).path);
		}
		finally { reopened.close(); }
	}
}
