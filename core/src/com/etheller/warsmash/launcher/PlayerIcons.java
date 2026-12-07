package com.etheller.warsmash.launcher;

import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

/**
 * The player icons a profile can choose: the tier icons of the first game (tier 1 to 5) and of the expansion (tier 2x to
 * 6x) for each race, and the tournament icons the campaign mastery unlocks. An icon is unlocked by the weighted wins of
 * its race series (a race's own icons) or by the mastery tier (the tournament ones); the art of each is the same
 * unit's square picture, as the game keeps no square art of the icons themselves.
 */
public final class PlayerIcons {
	/** The race number of the tournament icons, after the race series 0 (random), 1 human, 2 orc, 3 undead, 4 night elf. */
	public static final int TOURNEY = 5;
	/** The weighted wins that unlock tier 1 to 5 of the first game. */
	private static final double[] FIRST_WINS = { 0, 25, 250, 500, 1500 };
	/** The weighted wins that unlock tier 2x to 6x of the expansion. */
	private static final double[] EXPANSION_WINS = { 25, 150, 350, 750, 1500 };
	/** The mastery tier that unlocks the first tournament icon; each next one asks for the tier after it. */
	public static final int FIRST_TOURNEY_TIER = 3;

	private static final String[] RACE_KEYS = { "random", "human", "orc", "undead", "nightelf", "tourney" };

	/** {@code key|Reforged portrait number or 0|HD command button or empty|Classic command button or empty}. */
	private static final String[] ROWS = {
		"tier1-human|0|BTNPeasant|BTNPeasant", "tier2-human|69||BTNFootman", "tier3-human|0|BTNKnight|BTNKnight",
		"tier4-human|71||BTNHeroArchMage", "tier5-human|72||BTNMedivh",
		"tier1-orc|68||BTNPeon", "tier2-orc|73||BTNGrunt", "tier3-orc|74||BTNTauren", "tier4-orc|75||BTNHeroFarSeer",
		"tier5-orc|76||BTNThrall",
		"tier1-undead|0|BTNAcolyte|BTNAcolyte", "tier2-undead|81||BTNGhoul", "tier3-undead|82||BTNAbomination",
		"tier4-undead|83||BTNHeroLich", "tier5-undead|84||BTNTichondrius",
		"tier1-nightelf|4||BTNWisp", "tier2-nightelf|77||BTNArcher", "tier3-nightelf|78||BTNDruidOfTheClaw",
		"tier4-nightelf|79||BTNPriestessOfTheMoon", "tier5-nightelf|80||BTNFurion",
		"tier2-random|85||BTNBlueDragonSpawn", "tier3-random|86||BTNAzureDragon", "tier4-random|87||BTNRedDragon",
		"tier5-random|88||BTNBlackDragon",
		"tier2x-human|89||", "tier3x-human|90||BTNSorceress", "tier4x-human|91||BTNSpellBreaker",
		"tier5x-human|92||BTNHeroBloodElfPrince", "tier6x-human|0|BTNBloodMage2|BTNBloodMage2",
		"tier2x-orc|94||BTNHeadhunter", "tier3x-orc|95||BTNShaman", "tier4x-orc|96||BTNSpiritWalker",
		"tier5x-orc|97||BTNShadowHunter", "tier6x-orc|98||BTNRexxar",
		"tier2x-undead|104||BTNCryptFiend", "tier3x-undead|105||BTNBanshee", "tier4x-undead|106||BTNDestroyer",
		"tier5x-undead|107||BTNHeroCryptLord", "tier6x-undead|108||BTNBansheeRanger",
		"tier2x-nightelf|99||BTNHuntress", "tier3x-nightelf|100||BTNDruidOfTheTalon", "tier4x-nightelf|101||BTNDryad",
		"tier5x-nightelf|0|BTNHeroWarden|BTNHeroWarden", "tier6x-nightelf|103||BTNWarden2",
		"tier2x-random|109||BTNNagaMyrmidon", "tier3x-random|110||BTNSeaWitch", "tier4x-random|111||BTNSeaTurtleRed",
		"tier5x-random|112||BTNNagaSeaWitch", "tier6x-random|113||BTNEvilIllidan",
		"tier2x-tourney|116||", "tier3x-tourney|117||", "tier4x-tourney|118||", "tier5x-tourney|119||",
		"tier6x-tourney|120||" };

	/** One player icon. */
	public static final class Icon {
		public final String key;
		/** 0 random, 1 human, 2 orc, 3 undead, 4 night elf, {@link PlayerIcons#TOURNEY}. */
		public final int race;
		/** The expansion's icons (tier 2x to 6x) rather than the first game's. */
		public final boolean expansion;
		/** 1 to 5 of the first game, 2 to 6 of the expansion. */
		public final int tier;
		/** The Reforged portrait number (from 1) that is the icon's picture, or 0 when an HD command button is. */
		public final int portrait;
		/** The command button of the HD graphics that is the picture when there is no portrait, or null. */
		public final String hdButton;
		/** The command button of the classic graphics that is the picture, or null when the classic skin has none. */
		public final String classicButton;

		Icon(final String key, final int race, final boolean expansion, final int tier, final int portrait,
				final String hdButton, final String classicButton) {
			this.key = key;
			this.race = race;
			this.expansion = expansion;
			this.tier = tier;
			this.portrait = portrait;
			this.hdButton = hdButton;
			this.classicButton = classicButton;
		}

		/** The weighted wins of the race series that unlock the icon; 0 for a tournament icon, which wins do not unlock. */
		public double winsNeeded() {
			if (this.race == TOURNEY) {
				return 0;
			}
			return this.expansion ? EXPANSION_WINS[this.tier - 2] : FIRST_WINS[this.tier - 1];
		}

		/** The campaign mastery tier a tournament icon asks for; 0 for any other. */
		public int masteryNeeded() {
			return this.race == TOURNEY ? FIRST_TOURNEY_TIER + (this.tier - 2) : 0;
		}

		/** Whether the weighted wins by series and the mastery tier unlock it. */
		public boolean unlocked(final double[] seriesWins, final int masteryTier) {
			if (this.race == TOURNEY) {
				return masteryTier >= masteryNeeded();
			}
			return seriesWins[this.race] + 1e-9 >= winsNeeded();
		}
	}

	private static final List<Icon> ALL = build();

	private PlayerIcons() {
	}

	private static List<Icon> build() {
		final List<Icon> icons = new ArrayList<>();
		for (final String row : ROWS) {
			final String[] part = row.split("\\|", -1);
			final String key = part[0];
			final boolean expansion = key.startsWith("tier") && key.substring(4, key.indexOf('-')).endsWith("x");
			final String race = key.substring(key.indexOf('-') + 1);
			int raceNumber = TOURNEY;
			for (int i = 0; i < RACE_KEYS.length; i++) {
				if (RACE_KEYS[i].equals(race)) {
					raceNumber = i;
				}
			}
			final String number = key.substring(4, key.indexOf('-'));
			final int tier = Integer.parseInt(expansion ? number.substring(0, number.length() - 1) : number);
			icons.add(new Icon(key, raceNumber, expansion, tier, Integer.parseInt(part[1]),
					part[2].isEmpty() ? null : part[2], part[3].isEmpty() ? null : part[3]));
		}
		return Collections.unmodifiableList(icons);
	}

	public static List<Icon> all() {
		return ALL;
	}

	/** The icons of one race in an edition, by tier; the tournament icons are of the expansion only. */
	public static List<Icon> row(final boolean expansion, final int race) {
		final List<Icon> row = new ArrayList<>();
		for (final Icon icon : ALL) {
			if ((icon.race == race) && (icon.expansion == expansion)) {
				row.add(icon);
			}
		}
		return row;
	}

	public static Icon byKey(final String key) {
		if (key != null) {
			for (final Icon icon : ALL) {
				if (icon.key.equals(key)) {
					return icon;
				}
			}
		}
		return null;
	}

	/** The icon whose picture is a Reforged portrait, or null. */
	public static Icon byPortrait(final int portrait) {
		if (portrait > 0) {
			for (final Icon icon : ALL) {
				if (icon.portrait == portrait) {
					return icon;
				}
			}
		}
		return null;
	}

	/** The icon an account shows before it chooses one: the random line, by the tier its wins reach. */
	public static Icon automatic(final int iconTier) {
		final String[] line = { "tier2-random", "tier3-random", "tier4-random", "tier5-random", "tier3x-random" };
		return byKey(line[Math.max(0, Math.min(iconTier - 1, line.length - 1))]);
	}

	/**
	 * Every command button the pictures of the icons, the achievements and their categories name, so that a skin
	 * prepares each once.
	 *
	 * @param reforged the HD graphics' buttons rather than the classic ones
	 */
	public static Set<String> buttons(final boolean reforged) {
		final Set<String> names = new LinkedHashSet<>();
		for (final Icon icon : ALL) {
			final String button = reforged ? icon.hdButton : icon.classicButton;
			if (button != null) {
				names.add(button);
			}
		}
		if (reforged) {
			names.add("BTNSpellBookBLS");
			names.add("BTNBookOfSummoning");
		}
		else {
			names.add("BTNSpellBookBLS");
			names.add("BTNScroll");
			for (int id = 1; id <= 165; id++) {
				final String button = classicButtonOf(id);
				if (button != null) {
					names.add(button);
				}
			}
		}
		return names;
	}

	/**
	 * The classic command button that is the picture of a campaign, chapter or race achievement the icons do not
	 * already stand for, or null.
	 */
	public static String classicButtonOf(final int id) {
		switch (id) {
		case 3:
		case 4:
		case 66:
			return "BTNEvilIllidan";
		case 53:
			return "BTNOrcishTransport";
		case 54:
		case 64:
			return "BTNMedivh";
		case 55:
			return "BTNArthas";
		case 56:
			return "BTNJaina";
		case 57:
			return "BTNKelThuzad";
		case 58:
			return "BTNLichVersion2";
		case 59:
			return "BTNThrall";
		case 60:
			return "BTNHellScream";
		case 61:
			return "BTNPriestessOfTheMoon";
		case 62:
			return "BTNFurion";
		case 65:
			return "BTNHeroWarden";
		case 67:
			return "BTNHeroBloodElfPrince";
		case 68:
			return "BTNNagaSeaWitch";
		case 69:
			return "BTNHeroCryptLord";
		case 70:
			return "BTNBansheeRanger";
		case 71:
			return "BTNBeastMaster";
		case 72:
			return "BTNProudMoore";
		case 74:
			return "BTNCorruptedArthas";
		default:
			break;
		}
		final String[] melee = { "BTNFootman", "BTNRifleman", "BTNSorceress", "BTNGryphonRider", "BTNHeroArchMage",
			"BTNHeroMountainKing", "BTNGrunt", "BTNHeadhunter", "BTNSpiritWalker", "BTNWyvernRider", "BTNShadowHunter",
			"BTNHeroBlademaster", "BTNGhoul", "BTNCryptFiend", "BTNBanshee", "BTNFrostWyrm", "BTNHeroDreadLord",
			"BTNHeroDeathKnight", "BTNArcher", "BTNHuntress", "BTNDruidOfTheClaw", "BTNChimaera",
			"BTNKeeperOfTheGrove", "BTNHeroDemonHunter", "BTNMudGolem", "BTNForestTrollShadowPriest", "BTNOgre",
			"BTNHeroTinker", "BTNHeroAvatarOfFlame", "BTNPandarenBrewmaster" };
		return (id >= 75) && (id <= 104) ? melee[id - 75] : null;
	}
}
