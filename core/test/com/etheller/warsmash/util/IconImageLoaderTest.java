package com.etheller.warsmash.util;

import static org.junit.jupiter.api.Assertions.*;

import java.awt.image.BufferedImage;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

import javax.imageio.ImageIO;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import com.badlogic.gdx.utils.GdxNativesLoader;
import com.etheller.warsmash.datasources.CompoundDataSource;
import com.etheller.warsmash.datasources.FolderDataSource;
import com.etheller.warsmash.datasources.DataSource;
import com.etheller.warsmash.parsers.fdf.GameUI;
import com.etheller.warsmash.testing.TestObjects;
import com.etheller.warsmash.viewer5.handlers.w3x.rendersim.ability.IconTexture;

class IconImageLoaderTest {
	@TempDir Path folder;
	private static final class ClosingFolder extends FolderDataSource implements AutoCloseable {
		ClosingFolder(final Path folder) { super(folder); }
	}
	private static final class ClosingCompound extends CompoundDataSource implements AutoCloseable {
		ClosingCompound(final List<DataSource> sources) { super(sources); }
	}

	@BeforeAll
	static void natives() {
		GdxNativesLoader.load();
	}

	private byte[] png(final int argb) throws IOException {
		final BufferedImage image = new BufferedImage(1, 1, BufferedImage.TYPE_INT_ARGB);
		image.setRGB(0, 0, argb);
		final ByteArrayOutputStream out = new ByteArrayOutputStream();
		assertTrue(ImageIO.write(image, "png", out));
		return out.toByteArray();
	}

	private static byte[] tga() {
		final byte[] file = new byte[22];
		file[2] = 2; file[12] = 1; file[14] = 1; file[16] = 32; file[17] = 0x28;
		file[18] = 0x56; file[19] = 0x34; file[20] = 0x12; file[21] = (byte) 0x80;
		return file;
	}

	private static byte[] blp() {
		final ByteBuffer file = ByteBuffer.allocate(1181).order(ByteOrder.LITTLE_ENDIAN);
		file.putInt(0, 0x31504C42); file.putInt(4, 1); file.putInt(12, 1); file.putInt(16, 1);
		file.putInt(28, 1180); file.putInt(92, 1);
		file.put(156, (byte) 0x56); file.put(157, (byte) 0x34); file.put(158, (byte) 0x12);
		return file.array();
	}

	private static byte[] dds() {
		final ByteBuffer file = ByteBuffer.allocate(136).order(ByteOrder.LITTLE_ENDIAN);
		file.putInt(0, 0x20534444); file.putInt(8, 0x20000); file.putInt(12, 4); file.putInt(16, 4);
		file.putInt(28, 1); file.putInt(80, 4); file.putInt(84, 0x31545844); file.putShort(128, (short) 0xF800);
		return file.array();
	}

	private void pixel(final ImageUtils.RgbaImage image, final int red, final int green, final int blue, final int alpha) {
		assertNotNull(image);
		final ByteBuffer rgba = image.getPixels();
		assertEquals(red, rgba.get(0) & 255); assertEquals(green, rgba.get(1) & 255);
		assertEquals(blue, rgba.get(2) & 255); assertEquals(alpha, rgba.get(3) & 255);
	}

	@Test void originalPngPathLoadsWithoutRewritingToBlp() throws Exception {
		Files.write(folder.resolve("Sword.png"), png(0x80123456));
		try (final ClosingFolder data = new ClosingFolder(folder)) {
			// The ordinary UI loader's BLP rewrite cannot locate this imported PNG.
			assertThrows(IllegalStateException.class, () -> ImageUtils.getAnyExtensionRgbaImage(data, "Sword.blp", "icon", false));
			pixel(IconImageLoader.load(data, "Sword.png"), 0x12, 0x34, 0x56, 0x80);
		}
	}

	@Test void pngStoredUnderBlpNameDecodesByContent() throws Exception {
		Files.write(folder.resolve("Sword.blp"), png(0x80123456));
		try (final ClosingFolder data = new ClosingFolder(folder)) {
			pixel(IconImageLoader.load(data, "Sword.blp"), 0x12, 0x34, 0x56, 0x80);
		}
	}

	@Test void tgaStoredUnderBlpNamePreservesColorAndAlpha() throws Exception {
		Files.write(folder.resolve("Sword.blp"), tga());
		try (final ClosingFolder data = new ClosingFolder(folder)) {
			pixel(IconImageLoader.load(data, "Sword.blp"), 0x12, 0x34, 0x56, 0x80);
		}
	}

	@Test void damagedBlpDoesNotPreventSameNameTgaFallback() throws Exception {
		Files.write(folder.resolve("Sword.blp"), new byte[0]);
		Files.write(folder.resolve("Sword.tga"), tga());
		try (final ClosingFolder data = new ClosingFolder(folder)) {
			pixel(IconImageLoader.load(data, "Sword.blp"), 0x12, 0x34, 0x56, 0x80);
		}
	}

	@Test void normalizedImportPathFindsOriginalBlp() throws Exception {
		Files.createDirectories(folder.resolve("war3mapImported"));
		Files.write(folder.resolve("war3mapImported/Sword.blp"), blp());
		try (final ClosingFolder data = new ClosingFolder(folder)) {
			pixel(IconImageLoader.load(data, " C:/map//war3mapImported//Sword.blp "), 0x12, 0x34, 0x56, 255);
		}
	}

	@Test void directDdsAndBlpNamesBothDecodeDds() throws Exception {
		Files.write(folder.resolve("Sword.dds"), dds());
		try (final ClosingFolder data = new ClosingFolder(folder)) {
			pixel(IconImageLoader.load(data, "Sword.dds"), 255, 0, 0, 255);
			pixel(IconImageLoader.load(data, "Sword.blp"), 255, 0, 0, 255);
		}
	}

	@Test void mapPngTakesPriorityOverBaseBlpEvenForBlpReference() throws Exception {
		final Path base = Files.createDirectory(folder.resolve("base"));
		final Path map = Files.createDirectory(folder.resolve("map"));
		Files.write(base.resolve("Sword.blp"), blp());
		Files.write(map.resolve("Sword.png"), png(0xFF00FF00));
		try (final ClosingCompound data = new ClosingCompound(List.of(new FolderDataSource(base), new FolderDataSource(map)))) {
			pixel(IconImageLoader.load(data, "Sword.blp"), 0, 255, 0, 255);
		}
	}

	@Test void packagedBlpFallbackIsActuallyDecoded() throws Exception {
		Files.createDirectories(folder.resolve("_de.w3mod/Icons"));
		Files.write(folder.resolve("_de.w3mod/Icons/Sword.blp"), blp());
		try (final ClosingFolder data = new ClosingFolder(folder)) {
			pixel(IconImageLoader.load(data, "Icons/Sword.blp"), 0x12, 0x34, 0x56, 255);
		}
	}

	@Test void sourceRevisionRetriesPreviouslyMissingIconWithoutPollingEveryFrame() throws Exception {
		class RevisableFolder extends FolderDataSource {
			int stamp, lookups;
			RevisableFolder() { super(folder); }
			@Override public int revision() { return stamp; }
			@Override public boolean has(final String path) { lookups++; return super.has(path); }
		}
		final RevisableFolder data = new RevisableFolder();
		final GameUI ui = TestObjects.allocate(GameUI.class);
		TestObjects.set(ui, "dataSource", data);
		TestObjects.set(ui, "iconTextures", new java.util.HashMap<>());
		TestObjects.set(ui, "failedIcons", new java.util.HashSet<>());
		final IconTexture icon = new IconTexture(ui, "Lost.blp");
		assertNull(icon.get());
		final int firstLookups = data.lookups;
		assertTrue(firstLookups > 0);
		assertNull(icon.get());
		assertEquals(firstLookups, data.lookups);
		data.stamp++;
		assertNull(icon.get());
		assertTrue(data.lookups > firstLookups);
		data.close();
	}

	@Test void missingAndDamagedIconsHaveNamedErrorsAndEmptyArtStaysEmpty() throws Exception {
		Files.write(folder.resolve("Sword.blp"), new byte[0]);
		try (final ClosingFolder data = new ClosingFolder(folder)) {
			assertTrue(assertThrows(IOException.class, () -> IconImageLoader.load(data, "Lost.blp")).getMessage().contains("Lost.blp"));
			assertTrue(assertThrows(IOException.class, () -> IconImageLoader.load(data, "Sword.blp")).getMessage().contains("Sword.blp"));
			assertNull(IconImageLoader.load(data, " "));
			assertNull(new IconTexture(null, "").get());
		}
	}
}
