package com.etheller.warsmash.launcher.lan;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

import com.etheller.warsmash.launcher.SkinArt;

import net.warsmash.lan.protocol.LanData;
import net.warsmash.lan.protocol.LanMessages;
import net.warsmash.lan.protocol.LanProtocol;

class LanPortraitIdTest {
	/** The last portrait the Reforged data has (p209). */
	private static final int LAST_REFORGED = 209;
	/** Reforged portraits that have no classic match by name (ships, machines, dragons, beasts, title art). */
	private static final java.util.Set<Integer> REFORGED_WITHOUT_PAIR = new java.util.HashSet<>(java.util.Arrays.asList(
			5, 15, 24, 26, 51, 60, 61, 85, 86, 87, 88, 111, 114, 131, 132, 133, 145, 158, 160, 161, 168, 169, 170, 171,
			172, 173, 174, 175, 176, 177, 179, 180, 181, 183, 184, 199, 200, 203, 204, 205, 206, 207));
	/** Classic buttons that have no Reforged match by name. */
	private static final java.util.Set<String> CLASSIC_WITHOUT_PAIR = new java.util.HashSet<>(java.util.Arrays.asList(
			"BTNGarithos", "BTNDragonHawk", "BTNSteamTank", "BTNTrollBatRider", "BTNGargoyle", "BTNMountainGiant",
			"BTNHippogriffRider", "BTNFaerieDragon", "BTNHeroAlchemist", "BTNMurloc", "BTNSatyr", "BTNFurbolg",
			"BTNCentaurKhan", "BTNHarpyQueen", "BTNGnollKing"));

	@Test
	void aClassicPortraitIsNamedByItsButton() {
		final String id = LanPortraitId.encode(1, false);
		assertEquals("c:BTNArthas", id);
		assertEquals(1, LanPortraitId.decode(id, false));
	}

	@Test
	void everyClassicPortraitRoundTripsAndFitsTheWire() {
		for (int i = 0; i < SkinArt.portraitCount(false); i++) {
			final String id = LanPortraitId.encode(i, false);
			assertTrue(id.length() <= LanProtocol.MAX_PORTRAIT, id);
			assertEquals(i, LanPortraitId.decode(id, false));
		}
	}

	@Test
	void aReforgedPortraitIsNamedByItsNumberFromOne() {
		assertEquals("r:17", LanPortraitId.encode(16, true));
		assertEquals(16, LanPortraitId.decode("r:17", true));
		assertEquals(0, LanPortraitId.decode("r:1", true));
		assertEquals(-1, LanPortraitId.decode("r:0", true));
		assertEquals(-1, LanPortraitId.decode("r:" + (SkinArt.portraitCount(true) + 1), true));
	}

	@Test
	void theOtherSkinsPortraitIsShownAsItsPair() {
		assertEquals(138, LanPortraitId.decode(LanPortraitId.encode(0, false), true));
		assertEquals(LanPortraitId.decode("c:BTNWisp", false),
				LanPortraitId.decode(LanPortraitId.encode(3, true), false));
		assertNotEquals("", LanPortraitId.encode(0, false));
	}

	@Test
	void everyReforgedPortraitHasAClassicPairUnlessNoneMatches() {
		for (int number = 1; number <= LAST_REFORGED; number++) {
			if ((number >= 63) && (number <= 67)) {
				continue; // the game data has no p063 to p067
			}
			final int pair = LanPortraitId.decode("r:" + number, false);
			if (REFORGED_WITHOUT_PAIR.contains(number)) {
				assertEquals(-1, pair, "r:" + number);
			}
			else {
				assertNotEquals(-1, pair, "r:" + number);
			}
		}
	}

	@Test
	void everyClassicPortraitHasAReforgedPairUnlessNoneMatches() {
		for (int i = 0; i < SkinArt.portraitCount(false); i++) {
			final String id = LanPortraitId.encode(i, false);
			final int pair = LanPortraitId.decode(id, true);
			if (CLASSIC_WITHOUT_PAIR.contains(id.substring(2))) {
				assertEquals(-1, pair, id);
			}
			else {
				assertTrue((pair >= 0) && (pair < LAST_REFORGED) && ((pair < 62) || (pair > 66)), id + " -> " + pair);
			}
		}
	}

	@Test
	void theChosenPictureIsPreparedInTheOtherSkinToo() {
		assertEquals("portrait-reforged-160.png", LanPortraitId.file("r:160", false));
		assertEquals(SkinArt.portraitFile(159), LanPortraitId.file("r:160", true));
		assertEquals("portrait-classic-00.png", LanPortraitId.file("c:BTNHeroPaladin", true));
		assertEquals(SkinArt.portraitFile(0), LanPortraitId.file("c:BTNHeroPaladin", false));
		assertEquals(SkinArt.portraitFile(7), LanPortraitId.file("7", true));
		assertNull(LanPortraitId.file("c:NoSuchButton", true));
		assertNull(LanPortraitId.file("", false));
		assertNull(LanPortraitId.file(null, true));
		for (final boolean reforged : new boolean[] { false, true }) {
			final java.util.Set<String> names = new java.util.HashSet<>();
			for (final SkinArt.Item item : SkinArt.items(reforged)) {
				names.add(item.name);
			}
			for (int i = 0; i < SkinArt.portraitCount(!reforged); i++) {
				assertTrue(names.contains(SkinArt.portraitFile(!reforged, i, reforged)), "skin " + reforged + " " + i);
			}
		}
	}

	@Test
	void theChosenPictureComesFirstThenItsPairThenTheInitial() {
		final java.util.Set<String> has = new java.util.HashSet<>();
		has.add("portrait-reforged-160.png");
		has.add(SkinArt.portraitFile(3));
		assertEquals("portrait-reforged-160.png", LanPortraitId.pick("portrait-reforged-160.png", 3, has::contains));
		assertEquals(SkinArt.portraitFile(3), LanPortraitId.pick("portrait-reforged-161.png", 3, has::contains));
		assertEquals(SkinArt.portraitFile(3), LanPortraitId.pick(null, 3, has::contains));
		assertNull(LanPortraitId.pick("portrait-reforged-161.png", 4, has::contains));
		assertNull(LanPortraitId.pick(null, -1, has::contains));
	}

	@Test
	void everyPairedPortraitShowsOnTheOtherSkinAndBack() {
		final String[] pairs = LanPortraitTable.pairs();
		assertEquals(0, pairs.length % 2);
		final java.util.Set<String> seen = new java.util.HashSet<>();
		for (int i = 0; i < pairs.length; i += 2) {
			assertTrue(pairs[i].startsWith("r:"), pairs[i]);
			assertTrue(seen.add(pairs[i]) && seen.add(pairs[i + 1]), "pair listed twice: " + pairs[i]);
			final int classic = LanPortraitId.decode("c:" + pairs[i + 1], false);
			assertNotEquals(-1, classic, pairs[i + 1] + " is not a classic portrait");
			assertEquals(classic, LanPortraitId.decode(pairs[i], false));
			final int reforged = LanPortraitId.decode(pairs[i], true);
			assertNotEquals(-1, reforged, pairs[i] + " is not a Reforged portrait");
			assertEquals(reforged, LanPortraitId.decode("c:" + pairs[i + 1], true));
		}
	}

	@Test
	void theTableCoversThePortraitsTheOtherSkinCanShow() {
		assertTrue(LanPortraitTable.pairs().length >= 80);
		assertEquals("BTNJaina", LanPortraitTable.classicFor(93));
		assertEquals(93, LanPortraitTable.reforgedFor("BTNJaina"));
		assertEquals("BTNAcolyte", LanPortraitTable.classicFor(1));
		assertEquals(1, LanPortraitTable.reforgedFor("BTNAcolyte"));
		assertNull(LanPortraitTable.classicFor(160));
		assertEquals(0, LanPortraitTable.reforgedFor("BTNMurloc"));
		assertEquals(0, LanPortraitTable.reforgedFor("BTNNoSuchButton"));
		final int jainaClassic = LanPortraitId.decode("c:BTNJaina", false);
		assertEquals(92, LanPortraitId.decode("c:BTNJaina", true));
		assertEquals(jainaClassic, LanPortraitId.decode("r:93", false));
	}

	@Test
	void aPortraitWithoutAPairIsNotShownOnTheOtherSkin() {
		assertEquals(-1, LanPortraitId.decode("c:NoSuchButton", true));
		assertEquals(-1, LanPortraitId.decode("r:0", false));
		assertEquals(-1, LanPortraitId.decode("r:x", false));
		assertEquals(-1, LanPortraitId.decode("r:" + (SkinArt.portraitCount(true) + 1), false));
	}

	@Test
	void numbersOfEarlierBuildsStayReadable() {
		assertEquals(7, LanPortraitId.decode("7", false));
		assertEquals(7, LanPortraitId.decode(" 7 ", true));
		assertEquals(0, LanPortraitId.decode("0", false));
		assertEquals(-1, LanPortraitId.decode("-4", false));
		assertEquals(-1, LanPortraitId.decode("", false));
		assertEquals(-1, LanPortraitId.decode(null, false));
		assertEquals(-1, LanPortraitId.decode("another launcher name", false));
		assertEquals(-1, LanPortraitId.decode("c:NoSuchButton", false));
	}

	@Test
	void noPortraitIsSentForNone() {
		assertEquals("", LanPortraitId.encode(-1, false));
		assertEquals("", LanPortraitId.encode(-1, true));
		assertEquals("", LanPortraitId.encode(SkinArt.portraitCount(true), true));
		assertEquals("", LanPortraitId.encode(10_000, false));
	}

	@Test
	void theLobbyShowsTheIdentityInTheViewersSkin() {
		final LanMessages.LobbyState s = new LanMessages.LobbyState();
		s.ownerId = 0;
		s.map.sha256 = new byte[32];
		for (int i = 0; i < 3; i++) {
			final LanData.SlotInfo slot = new LanData.SlotInfo();
			slot.index = i;
			slot.team = i;
			slot.kind = LanProtocol.SLOT_HUMAN;
			slot.participantId = i;
			slot.name = "P" + i;
			s.slots.add(slot);
		}
		s.portraits.put(0, LanPortraitId.encode(0, false));
		s.portraits.put(1, LanPortraitId.encode(40, true));
		s.portraits.put(2, "5");
		final LanLobbyView classic = LanLobbyView.of(s, 0, null, -1, false);
		assertEquals(0, classic.rows.get(0).portrait);
		assertEquals(SkinArt.portraitFile(0), classic.rows.get(0).portraitFile);
		assertEquals(LanPortraitId.decode("c:BTNBanshee", false), classic.rows.get(1).portrait);
		assertEquals("portrait-reforged-041.png", classic.rows.get(1).portraitFile);
		assertEquals(5, classic.rows.get(2).portrait);
		final LanLobbyView reforged = LanLobbyView.of(s, 0, null, -1, true);
		assertEquals(138, reforged.rows.get(0).portrait);
		assertEquals("portrait-classic-00.png", reforged.rows.get(0).portraitFile);
		assertEquals(40, reforged.rows.get(1).portrait);
		assertEquals(SkinArt.portraitFile(40), reforged.rows.get(1).portraitFile);
		assertEquals(5, reforged.rows.get(2).portrait);
	}
}
