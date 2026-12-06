package com.etheller.warsmash.util;

import static org.junit.jupiter.api.Assertions.assertEquals;
import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import com.etheller.warsmash.datasources.CompoundDataSource;
import com.etheller.warsmash.datasources.FolderDataSource;

class CampaignTerrainTextureTest {
    @TempDir Path folder;

    private static byte[] dds(final int color) {
        final ByteBuffer file = ByteBuffer.allocate(136).order(ByteOrder.LITTLE_ENDIAN);
        file.putInt(0, 0x20534444);
        file.putInt(8, 0x20000);
        file.putInt(12, 4);
        file.putInt(16, 4);
        file.putInt(28, 1);
        file.putInt(80, 4);
        file.putInt(84, 0x31545844);
        file.putShort(128, (short) color);
        return file.array();
    }

    @Test
    void cliffWithOnlyDiffuseDdsLoadsWithoutImageIo() throws Exception {
        final Path texture = folder.resolve("TerrainArt/Misc/Alpha_Cliff0_diffuse.dds");
        Files.createDirectories(texture.getParent());
        Files.write(texture, dds(0xF800));
        final FolderDataSource data = new FolderDataSource(folder);
        try {
            final ImageUtils.RgbaImage image = ImageUtils.getAnyExtensionRgbaImage(data,
                    "TerrainArt\\Misc\\Alpha_Cliff0.blp", "cliff texture", true);
            assertEquals(4, image.getWidth());
            assertEquals(4, image.getHeight());
            assertEquals(255, image.getPixels().get(0) & 255);
        } finally {
            data.close();
        }
    }

    @Test
    void mapTextureKeepsPriorityOverBaseDiffuse() throws Exception {
        final Path base = folder.resolve("base");
        final Path map = folder.resolve("map");
        Files.createDirectories(base);
        Files.createDirectories(map);
        Files.write(base.resolve("cliff_diffuse.dds"), dds(0xF800));
        Files.write(map.resolve("cliff.dds"), dds(0x07E0));
        final CompoundDataSource data = new CompoundDataSource(List.of(
                new FolderDataSource(base), new FolderDataSource(map)));
        try {
            final ImageUtils.RgbaImage image = ImageUtils.getAnyExtensionRgbaImage(data,
                    "cliff.blp", "cliff texture", true);
            assertEquals(0, image.getPixels().get(0) & 255);
            assertEquals(255, image.getPixels().get(1) & 255);
        } finally {
            data.close();
        }
    }
}
