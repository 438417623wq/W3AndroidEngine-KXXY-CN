package mpq;

import static org.junit.jupiter.api.Assertions.*;
import java.io.*;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.util.*;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import com.etheller.warsmash.datasources.*;
import com.etheller.warsmash.launcher.*;
import com.etheller.warsmash.parsers.w3x.War3Map;
import com.etheller.warsmash.units.*;
import com.etheller.warsmash.util.StringBundle;

class ModAsiArchiveTest {
    @TempDir File root;
    private static final String RESOURCE = "Textures\\resource.txt";
    private static byte[] bytes(String text) { return text.getBytes(StandardCharsets.UTF_8); }
    private static byte[] archive(boolean embedded, String text, int priority) {
        MPQArchiveTest.Builder b = new MPQArchiveTest.Builder(8);
        b.chain(RESOURCE, 0, b.file(bytes(text)));
        b.chain("(priority)", 0, b.file(bytes(Integer.toString(priority))));
        byte[] prefix = new byte[embedded ? 512 : 0];
        if (embedded) { prefix[0] = 'M'; prefix[1] = 'Z'; }
        return b.build(prefix);
    }
    private File install(String name, byte[] data) throws Exception {
        return CustomMods.importMod(root, name, new ByteArrayInputStream(data), data.length);
    }
    private static String read(DataSource source) throws Exception {
        try (InputStream in = source.getResourceAsStream(RESOURCE)) {
            assertNotNull(in);
            return new String(in.readAllBytes(), StandardCharsets.UTF_8);
        }
    }
    private DataTable ini(String name, boolean override) {
        DataTable ini = new DataTable(StringBundle.EMPTY);
        Element content = new Element(CustomContent.SECTION, ini);
        content.setField(CustomContent.KEY_FOLDER, root.getAbsolutePath());
        ini.put(CustomContent.SECTION, content);
        Element mods = new Element(CustomMods.SECTION, ini);
        mods.setField(CustomMods.KEY_ENABLED, "1");
        mods.setField(CustomMods.KEY_ORDER, name.toLowerCase(Locale.ROOT));
        mods.setField(CustomMods.KEY_ACTIVE, name.toUpperCase(Locale.ROOT));
        mods.setField(CustomMods.KEY_OVERRIDE, override ? name : "");
        ini.put(CustomMods.SECTION, mods);
        return ini;
    }
    @Test void importsPlainAndEmbeddedAsiResources() throws Exception {
        for (boolean embedded : new boolean[] { false, true }) {
            File file = install(embedded ? "Embedded.ASI" : "Plain.asi", archive(embedded, "model-data", 10));
            CustomMods.check(file);
            assertEquals(10, CustomMods.readEmbeddedPriority(file));
            assertFalse(CustomMods.suggestsOverrideMap(file));
            MpqDataSource source = CustomMods.openArchive(file);
            try {
                assertNotNull(source);
                assertEquals("model-data", read(source));
            } finally {
                if (source != null) source.close();
            }
        }
        List<CustomMods.ModEntry> entries = CustomMods.listEntries(root, List.of("plain.ASI", "embedded.asi"),
                Set.of("PLAIN.ASI"), Set.of("EMBEDDED.asi"));
        assertEquals("Plain.asi", entries.get(0).name);
        assertTrue(entries.get(0).enabled);
        assertTrue(entries.get(1).overrideMap);
    }
    @Test void standardAndOverrideAsiKeepMapPriorityRules() throws Exception {
        File file = install("Hero.ASI", archive(true, "asi-data", 42));
        assertTrue(CustomMods.suggestsOverrideMap(file));
        File mapDir = new File(root, "map");
        File mapResource = new File(mapDir, "Textures/resource.txt");
        assertTrue(mapResource.getParentFile().mkdirs());
        Files.write(mapResource.toPath(), bytes("map-data"));
        for (boolean override : new boolean[] { false, true }) {
            List<DataSource> layers = new ArrayList<>(), overrides = new ArrayList<>();
            CustomMods.mount(ini(file.getName(), override), layers, overrides);
            assertEquals(1, layers.size());
            assertEquals(override ? 1 : 0, overrides.size());
            assertTrue(layers.get(0).getListfile().isEmpty());
            assertFalse(layers.get(0).has("war3map.w3i"));
            CompoundDataSource game = new CompoundDataSource(layers);
            try {
                game.addMapOverrides(overrides);
                War3Map map = new War3Map(game, mapDir);
                try {
                    assertEquals(override ? "asi-data" : "map-data", read(map));
                } finally {
                    map.close();
                }
            } finally {
                game.close();
            }
        }
    }
    @Test void nativeOnlyAsiIsRejectedWithoutReplacingExistingPack() throws Exception {
        File original = install("Hero.asi", archive(true, "original", 10));
        byte[] saved = Files.readAllBytes(original.toPath());
        byte[] nativeOnly = new byte[1024]; nativeOnly[0] = 'M'; nativeOnly[1] = 'Z';
        CustomContent.ImportException e = assertThrows(CustomContent.ImportException.class,
                () -> install("Hero.asi", nativeOnly));
        assertEquals(CustomContent.Problem.UNREADABLE, e.problem);
        assertArrayEquals(saved, Files.readAllBytes(original.toPath()));
        assertFalse(new File(CustomMods.folder(root), "Hero.asi.part").exists());
        assertThrows(CustomContent.ImportException.class, () -> install("Bad.asi", nativeOnly));
        assertFalse(new File(CustomMods.folder(root), "Bad.asi").exists());
    }
}
