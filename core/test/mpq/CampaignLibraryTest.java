package mpq;

import static org.junit.jupiter.api.Assertions.*;

import java.io.ByteArrayInputStream;
import java.io.File;
import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.util.Arrays;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.TimeUnit;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import com.etheller.warsmash.datasources.FolderDataSource;
import com.etheller.warsmash.launcher.GameCatalog;
import com.etheller.warsmash.launcher.GameCatalog.Campaigns;
import com.etheller.warsmash.units.DataTable;
import com.etheller.warsmash.util.ArgbImage;
import com.etheller.warsmash.util.StringBundle;
import com.etheller.warsmash.viewer5.handlers.w3x.ui.menu.CampaignCatalog.Entry;

class CampaignLibraryTest {
	@TempDir File root;

	private GameCatalog open() throws Exception {
		DataTable ini = new DataTable(StringBundle.EMPTY);
		String config = "[DataSources]\nType00=Folder\nPath00=" + root + "\n[CustomContent]\nFolder=" + root + "\n";
		ini.readTXT(new ByteArrayInputStream(config.getBytes(StandardCharsets.UTF_8)), true);
		return new GameCatalog(ini, GameCatalog.dataKey(ini), new File(root, "Save"), () -> "Player",
				new File(root, "maps.txt"), Runnable::run, new FolderDataSource(root.toPath()));
	}

	private static void string(ByteBuffer b, String s) {
		b.put(s.getBytes(StandardCharsets.UTF_8)).put((byte) 0);
	}

	private static byte[] pack(int chapters, boolean badPreview) {
		ByteBuffer b = ByteBuffer.allocate(8192).order(ByteOrder.LITTLE_ENDIAN);
		b.putInt(1).putInt(3).putInt(6059);
		for (String s : new String[] { "Library", "Normal", "Player", "Test" }) string(b, s);
		b.putInt(2).putInt(-1).putShort((short) 0).putInt(-1).put((byte) 0);
		b.putInt(1).putFloat(1000).putFloat(8000).putFloat(.5f).putInt(-1).putInt(2).putInt(chapters);
		for (int i = 0; i < chapters; i++) {
			b.putInt(1);
			string(b, "Chapter " + i);
			string(b, "Mission");
			string(b, "Map.w3x");
		}
		b.putInt(1);
		string(b, "");
		string(b, "Map.w3x");
		MPQArchiveTest.Builder map = new MPQArchiveTest.Builder(8);
		byte[] tga = new byte[18 + 256 * 4 * 3];
		tga[2] = 2;
		tga[13] = 1;
		tga[14] = 4;
		tga[16] = 24;
		if (badPreview) tga[13] = tga[15] = 16;
		map.chain("war3mapPreview.tga", 0, map.file(tga));
		MPQArchiveTest.Builder campaign = new MPQArchiveTest.Builder(8);
		campaign.chain("war3campaign.w3f", 0, campaign.file(Arrays.copyOf(b.array(), b.position())));
		campaign.chain("Map.w3x", 0, campaign.file(map.build(new byte[0])));
		return campaign.build(new byte[0]);
	}

	private static Campaigns read(GameCatalog catalog, boolean library, String name) throws Exception {
		CompletableFuture<Campaigns> result = new CompletableFuture<>();
		catalog.campaignList(library, name, () -> true, result::complete);
		return result.get(10, TimeUnit.SECONDS);
	}

	private static ArgbImage preview(GameCatalog catalog, Entry entry) throws Exception {
		CompletableFuture<ArgbImage> image = new CompletableFuture<>();
		catalog.thumbnail(entry, 0, () -> true, image::complete);
		return image.get(5, TimeUnit.SECONDS);
	}

	@Test void largeLibraryAndRepeatedReturns() throws Exception {
		File ui = new File(root, "UI"), folder = new File(root, "Campaigns");
		assertTrue(ui.mkdirs());
		assertTrue(folder.mkdirs());
		String skins = "[Main]\r\nSkins=Orc,Human\r\n[Default]\r\nCampaignFile_V0=UI\\Story.txt\r\n"
				+ "CampaignFile_V1=UI\\Story.txt\r\n[Orc]\r\n[Human]\r\n";
		String story = "[Index]\r\nCampaignList=Human\r\n[Human]\r\nHeader=Human\r\nName=Alliance\r\n"
				+ "DefaultOpen=1\r\nMission0=One,A,Campaign\\Human01.w3m\r\n";
		Files.write(new File(ui, "war3skins.txt").toPath(), skins.getBytes(StandardCharsets.UTF_8));
		Files.write(new File(ui, "Story.txt").toPath(), story.getBytes(StandardCharsets.UTF_8));
		Files.write(new File(folder, "broken.w3n").toPath(), new byte[32]);
		byte[] chapter = pack(4, false);
		for (int i = 1; i <= 100; i++) {
			Files.write(new File(folder, i + ".w3n").toPath(), i == 1 ? pack(64, false) : i == 2 ? pack(1, true) : chapter);
			if (i != 1 && i != 60 && i != 100) continue;
			GameCatalog catalog = open();
			try {
				Campaigns list = read(catalog, true, null);
				assertEquals(i, list.custom.size());
				assertTrue(list.customPictures.isEmpty());
				Entry entry = list.customCampaign("1.w3n");
				assertEquals(64, entry.getMissions(false).size());
				assertNull(list.missionPicture(entry, 0));
				ArgbImage image = preview(catalog, entry);
				assertNotNull(image);
				assertEquals(128, image.getWidth());
				assertEquals(2, image.getHeight());
				if (i > 1) assertNull(preview(catalog, list.customCampaign("2.w3n")));
			}
			finally { catalog.close(); }
		}
		for (int i = 0; i < 10; i++) {
			GameCatalog catalog = open();
			try {
				assertTrue(read(catalog, false, null).custom.isEmpty());
				Campaigns one = read(catalog, false, "1.w3n");
				assertEquals(1, one.custom.size());
				assertTrue(one.includes("1.w3n"));
				assertFalse(one.includes(null));
				CompletableFuture<Campaigns> canceled = new CompletableFuture<>();
				catalog.campaignList(true, null, () -> false, canceled::complete);
				assertNull(canceled.get(5, TimeUnit.SECONDS));
			}
			finally { catalog.close(); }
		}
	}
}
