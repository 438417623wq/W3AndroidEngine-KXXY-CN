package com.etheller.warsmash.launcher.lan;

import java.util.HashMap;
import java.util.Map;

/**
 * Which Reforged profile portrait shows the same character as which classic command button, so that a player whose
 * device lacks the other skin's picture sees the nearest one of its own. A pair is the Reforged number (from 1, as in
 * {@code r:17}) and the classic button's name (as in {@code c:BTNArthas}). The two-way pairs show the same picture:
 * the stylised Reforged portraits (p068 on) repeat the classic button art and were matched by picture similarity and
 * checked by eye. The one-way pairs follow the names the game gives its Reforged portraits (the profile portrait
 * collection): the same character where the other skin has it, else the same unit, else the same race and role. A
 * portrait with no such match (ships, machines, dragons, beasts, title art) has no pair and shows the initial instead
 * of a misleading face.
 */
final class LanPortraitTable {
	/** {@code "r:<number>", "<button name>"}, one pair after another. */
	private static final String[] PAIRS = {
		"r:7", "BTNArthas", "r:68", "BTNPeon", "r:69", "BTNFootman", "r:70", "BTNKnight",
		"r:71", "BTNHeroArchMage", "r:72", "BTNMedivh", "r:73", "BTNGrunt", "r:74", "BTNTauren",
		"r:75", "BTNHeroFarSeer", "r:76", "BTNThrall", "r:77", "BTNArcher", "r:78", "BTNDruidOfTheClaw",
		"r:79", "BTNPriestessOfTheMoon", "r:80", "BTNFurion", "r:81", "BTNGhoul", "r:82", "BTNAbomination",
		"r:83", "BTNHeroLich", "r:84", "BTNTichondrius", "r:89", "BTNRifleman", "r:90", "BTNSorceress",
		"r:91", "BTNSpellBreaker", "r:92", "BTNHeroBloodElfPrince", "r:93", "BTNJaina", "r:94", "BTNHeadhunter",
		"r:95", "BTNShaman", "r:96", "BTNSpiritWalker", "r:97", "BTNShadowHunter", "r:98", "BTNRexxar",
		"r:99", "BTNHuntress", "r:100", "BTNDruidOfTheTalon", "r:101", "BTNDryad", "r:102", "BTNKeeperOfTheGrove",
		"r:103", "BTNWarden2", "r:104", "BTNCryptFiend", "r:105", "BTNBanshee", "r:106", "BTNDestroyer",
		"r:107", "BTNHeroCryptLord", "r:108", "BTNBansheeRanger", "r:109", "BTNNagaMyrmidon",
		"r:112", "BTNNagaSeaWitch", "r:113", "BTNEvilIllidan", "r:116", "BTNFelguard", "r:117", "BTNInfernal",
		"r:118", "BTNDoomGuard", "r:119", "BTNPitLord", "r:120", "BTNArchimonde" };

	/**
	 * {@code "r:<number>", "<button name>"}: the classic button for each Reforged portrait without a two-way pair. Not
	 * listed (no pair): r:5, 15, 24, 26, 51, 60, 61, 85 to 88, 111, 114, 131 to 133, 145, 158, 160, 161, 168 to 177,
	 * 179 to 181, 183, 184, 199, 200, 203 to 207.
	 */
	private static final String[] REFORGED_TO_CLASSIC = {
		"r:1", "BTNAcolyte", "r:2", "BTNPeasant", "r:3", "BTNPeon", "r:4", "BTNWisp", "r:6", "BTNMedivh",
		"r:8", "BTNJaina", "r:9", "BTNKelThuzad", "r:10", "BTNKelThuzad", "r:11", "BTNThrall", "r:12", "BTNChaosGrom",
		"r:13", "BTNPriestessOfTheMoon", "r:14", "BTNFurion", "r:16", "BTNMedivh", "r:17", "BTNWarden2",
		"r:18", "BTNEvilIllidan", "r:19", "BTNHeroBloodElfPrince", "r:20", "BTNNagaSeaWitch", "r:21", "BTNHeroCryptLord",
		"r:22", "BTNBansheeRanger", "r:23", "BTNRexxar", "r:25", "BTNArthas", "r:27", "BTNFootman",
		"r:28", "BTNRifleman", "r:29", "BTNSorceress", "r:30", "BTNGryphonRider", "r:31", "BTNHeroArchMage",
		"r:32", "BTNHeroMountainKing",
		"r:33", "BTNGrunt", "r:34", "BTNHeadhunter", "r:35", "BTNSpiritWalker", "r:36", "BTNWyvernRider",
		"r:37", "BTNShadowHunter", "r:38", "BTNHeroBlademaster", "r:39", "BTNGhoul", "r:40", "BTNCryptFiend",
		"r:41", "BTNBanshee", "r:42", "BTNFrostWyrm", "r:43", "BTNHeroDreadlord", "r:44", "BTNHeroDeathKnight",
		"r:45", "BTNArcher", "r:46", "BTNHuntress", "r:47", "BTNDruidOfTheClaw", "r:48", "BTNChimaera",
		"r:49", "BTNKeeperOfTheGrove", "r:50", "BTNHeroDemonHunter", "r:52", "BTNWitchDoctor", "r:53", "BTNOgreMagi",
		"r:54", "BTNHeroTinker", "r:55", "BTNHeroAvatarOfFlame", "r:56", "BTNPandarenBrewmaster", "r:57", "BTNAkama",
		"r:58", "BTNArcher", "r:59", "BTNSpellBreaker", "r:62", "BTNHeroFarSeer", "r:110", "BTNNagaSeaWitch",
		"r:115", "BTNHeroTaurenChieftain", "r:121", "BTNFelguard", "r:122", "BTNInfernal", "r:123", "BTNDoomGuard",
		"r:124", "BTNPitLord", "r:125", "BTNArchimonde", "r:126", "BTNHeroDeathKnight", "r:127", "BTNHeroPaladin",
		"r:128", "BTNPriestessOfTheMoon", "r:129", "BTNGrunt", "r:130", "BTNHeroLich", "r:134", "BTNHeroDeathKnight",
		"r:135", "BTNHeroArchMage", "r:136", "BTNHeroTinker", "r:137", "BTNMortarTeam", "r:138", "BTNOgreMagi",
		"r:139", "BTNHeroPaladin", "r:140", "BTNPeon", "r:141", "BTNPeasant", "r:142", "BTNHeroPaladin",
		"r:143", "BTNOgreMagi", "r:144", "BTNHeroArchMage", "r:146", "BTNGryphonRider", "r:147", "BTNChaosGrom",
		"r:148", "BTNHeroDeathKnight", "r:149", "BTNFootman", "r:150", "BTNRanger", "r:151", "BTNGrunt",
		"r:152", "BTNDoomGuard", "r:153", "BTNOgreMagi", "r:154", "BTNHeadhunter", "r:155", "BTNHeroPaladin",
		"r:156", "BTNShaman", "r:157", "BTNKnight", "r:159", "BTNGryphonRider", "r:162", "BTNHeadhunter",
		"r:163", "BTNRanger", "r:164", "BTNHeadhunter", "r:165", "BTNRanger", "r:166", "BTNGrunt", "r:167", "BTNFootman",
		"r:178", "BTNDoomGuard", "r:182", "BTNHeroAvatarOfFlame", "r:185", "BTNOgreMagi", "r:186", "BTNNecromancer",
		"r:187", "BTNPriest", "r:188", "BTNHeadhunter", "r:189", "BTNRanger", "r:190", "BTNRaider", "r:191", "BTNKnight",
		"r:192", "BTNPeon", "r:193", "BTNShaman", "r:194", "BTNSorceress", "r:195", "BTNGrunt", "r:196", "BTNFootman",
		"r:197", "BTNMedivh", "r:198", "BTNKnight", "r:201", "BTNBanditLord", "r:202", "BTNPeasant",
		"r:208", "BTNBanditLord", "r:209", "BTNBansheeRanger" };

	/**
	 * {@code "<button name>", "r:<number>"}: the Reforged portrait for each classic one without a two-way pair. Not
	 * listed (no pair): Garithos, DragonHawk, SteamTank, TrollBatRider, Gargoyle, MountainGiant, HippogriffRider,
	 * FaerieDragon, HeroAlchemist, Murloc, Satyr, Furbolg, CentaurKhan, HarpyQueen, GnollKing.
	 */
	private static final String[] CLASSIC_TO_REFORGED = {
		"BTNHeroPaladin", "r:139", "BTNHeroBlademaster", "r:38", "BTNHeroDeathKnight", "r:44",
		"BTNHeroMountainKing", "r:32", "BTNKelThuzad", "r:9", "BTNPriest", "r:187", "BTNGryphonRider", "r:30",
		"BTNMortarTeam", "r:137", "BTNPeasant", "r:2", "BTNHeroTaurenChieftain", "r:115", "BTNChaosGrom", "r:12",
		"BTNRaider", "r:190", "BTNWitchDoctor", "r:52", "BTNWyvernRider", "r:36", "BTNHeroDreadlord", "r:43",
		"BTNNecromancer", "r:186", "BTNFrostWyrm", "r:42", "BTNAcolyte", "r:1", "BTNHeroDemonHunter", "r:50",
		"BTNHeroMoonPriestess", "r:13", "BTNHeroWarden", "r:17", "BTNChimaera", "r:48", "BTNWisp", "r:4",
		"BTNHeroTinker", "r:54", "BTNHeroAvatarOfFlame", "r:55", "BTNPandarenBrewmaster", "r:56",
		"BTNBeastmaster", "r:23", "BTNMannoroth", "r:124", "BTNAkama", "r:57", "BTNOgreMagi", "r:138",
		"BTNBanditLord", "r:201", "BTNRanger", "r:163" };

	private static final Map<Integer, String> CLASSIC_FOR_REFORGED = new HashMap<>();
	private static final Map<String, Integer> REFORGED_FOR_CLASSIC = new HashMap<>();

	static {
		add(PAIRS);
		for (int i = 0; i + 1 < REFORGED_TO_CLASSIC.length; i += 2) {
			CLASSIC_FOR_REFORGED.putIfAbsent(Integer.parseInt(REFORGED_TO_CLASSIC[i].substring(2)),
					REFORGED_TO_CLASSIC[i + 1]);
		}
		for (int i = 0; i + 1 < CLASSIC_TO_REFORGED.length; i += 2) {
			REFORGED_FOR_CLASSIC.putIfAbsent(CLASSIC_TO_REFORGED[i],
					Integer.parseInt(CLASSIC_TO_REFORGED[i + 1].substring(2)));
		}
	}

	private LanPortraitTable() {
	}

	private static void add(final String[] pairs) {
		for (int i = 0; i + 1 < pairs.length; i += 2) {
			final int number = Integer.parseInt(pairs[i].substring(2));
			CLASSIC_FOR_REFORGED.putIfAbsent(number, pairs[i + 1]);
			REFORGED_FOR_CLASSIC.putIfAbsent(pairs[i + 1], number);
		}
	}

	static String[] pairs() {
		return PAIRS.clone();
	}

	/** The classic button that shows the Reforged portrait, or null. */
	static String classicFor(final int reforgedNumber) {
		return CLASSIC_FOR_REFORGED.get(reforgedNumber);
	}

	/** The Reforged number (from 1) of the portrait that shows the classic button, or 0. */
	static int reforgedFor(final String classicKey) {
		final Integer number = REFORGED_FOR_CLASSIC.get(classicKey);
		return number == null ? 0 : number;
	}
}
