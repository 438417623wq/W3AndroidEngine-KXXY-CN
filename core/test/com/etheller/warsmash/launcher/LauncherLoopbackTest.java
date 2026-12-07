package com.etheller.warsmash.launcher;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;

import org.junit.jupiter.api.Test;

import com.etheller.warsmash.units.DataTable;
import com.etheller.warsmash.units.Element;
import com.etheller.warsmash.util.StringBundle;

class LauncherLoopbackTest {
	private static GameCatalog.MapDetails twoPlayerMap() {
		final GameCatalog.MapDetails details = new GameCatalog.MapDetails("Maps/Test.w3x");
		details.slots.add(new GameCatalog.Slot(0, 1, 0, "A"));
		details.slots.add(new GameCatalog.Slot(1, 1, 0, "B"));
		return details;
	}

	@Test
	void lobbyKeepsTheSlotsOfTheLastGame() {
		final GameCatalog.MapDetails details = twoPlayerMap();
		final CustomGame first = new CustomGame();
		first.chooseSlots(details);
		assertEquals(CustomGame.SLOT_COMPUTER_NORMAL, first.slotTypes[1]);
		first.setType(details, 1, CustomGame.SLOT_COMPUTER_NEWBIE);
		first.slotRaces[1] = 3;
		first.slotTeams[1] = 5;
		first.slotColors[1] = 9;
		final CustomGame second = new CustomGame();
		second.chooseSlots(details);
		assertTrue(second.restoreSlots(details, first.slotsState()));
		assertEquals(CustomGame.SLOT_COMPUTER_NEWBIE, second.slotTypes[1]);
		assertEquals(3, second.slotRaces[1]);
		assertEquals(5, second.slotTeams[1]);
		assertEquals(9, second.slotColors[1]);
		assertEquals(CustomGame.SLOT_YOU, second.slotTypes[0]);
	}

	@Test
	void lobbyIgnoresSettingsThatDoNotFitTheMap() {
		final GameCatalog.MapDetails details = twoPlayerMap();
		final CustomGame lobby = new CustomGame();
		lobby.chooseSlots(details);
		assertFalse(lobby.restoreSlots(details, null));
		assertFalse(lobby.restoreSlots(details, "-1,0,-1,0"));
		assertFalse(lobby.restoreSlots(details, "x,0,-1,0;3,0,-1,0"));
		assertFalse(lobby.restoreSlots(details, "0,0,-1,0;3,0,-1,0"));
		assertEquals(CustomGame.SLOT_COMPUTER_NORMAL, lobby.slotTypes[1]);
	}

	@Test
	void statisticsCountTheGamesTheListShows() {
		final ProfileGame custom = new ProfileGame();
		custom.source = ProfileGame.SOURCE_CAMPAIGN;
		custom.result = "victory";
		custom.customCampaign = true;
		final ProfileGame own = new ProfileGame();
		own.source = ProfileGame.SOURCE_CAMPAIGN;
		own.result = "defeat";
		final ArrayList<ProfileGame> games = new ArrayList<>();
		games.add(custom);
		games.add(own);
		assertEquals(2, ProfileLogic.filtered(games, ProfileLogic.CAMPAIGN).size());
		final int[] count = ProfileLogic.count(games, null, ProfileLogic.CAMPAIGN);
		assertEquals(2, count[0]);
		assertEquals(1, count[1]);
	}

	@Test
	void artKeyIgnoresThePlayersMapsSource() throws IOException {
		final String game = "[DataSources]\nType00=CASC\nPath00=\"/data/game\"\nCount=1\n";
		final String withMaps = "[DataSources]\nType00=CASC\nPath00=\"/data/game\"\nType01=Maps\nPath01=/data/maps\nCount=2\n";
		assertEquals(key(game), key(withMaps));
		assertEquals("|CASC:/data/game", key(game));
	}

	private static String key(final String text) throws IOException {
		final DataTable ini = new DataTable(StringBundle.EMPTY);
		ini.readTXT(new ByteArrayInputStream(text.getBytes(StandardCharsets.UTF_8)), true);
		final Element sources = ini.get("DataSources");
		return CustomContent.gameSourcesKey(sources);
	}
}
