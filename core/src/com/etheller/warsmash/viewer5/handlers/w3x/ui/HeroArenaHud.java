package com.etheller.warsmash.viewer5.handlers.w3x.ui;

import java.util.List;
import java.util.Locale;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.GL20;
import com.badlogic.gdx.graphics.Pixmap;
import com.badlogic.gdx.graphics.Texture;
import com.badlogic.gdx.graphics.g2d.BitmapFont;
import com.badlogic.gdx.graphics.g2d.GlyphLayout;
import com.badlogic.gdx.graphics.g2d.SpriteBatch;
import com.badlogic.gdx.math.Vector2;
import com.badlogic.gdx.math.Vector3;
import com.badlogic.gdx.utils.Align;
import com.badlogic.gdx.utils.Disposable;
import com.badlogic.gdx.utils.TimeUtils;
import com.badlogic.gdx.utils.viewport.ExtendViewport;
import com.badlogic.gdx.utils.viewport.Viewport;
import com.etheller.warsmash.input.touch.PointerEvent;
import com.etheller.warsmash.input.touch.TouchHudLayout;
import com.etheller.warsmash.input.touch.TouchHudLayout.Element;
import com.etheller.warsmash.util.War3ID;
import com.etheller.warsmash.viewer5.handlers.w3x.rendersim.RenderUnit;
import com.etheller.warsmash.viewer5.handlers.w3x.rendersim.ability.AbilityUI;
import com.etheller.warsmash.viewer5.handlers.w3x.rendersim.ability.IconUI;
import com.etheller.warsmash.viewer5.handlers.w3x.rendersim.ability.UnitIconUI;
import com.etheller.warsmash.viewer5.handlers.w3x.simulation.CGameplayConstants;
import com.etheller.warsmash.viewer5.handlers.w3x.simulation.CSimulation;
import com.etheller.warsmash.viewer5.handlers.w3x.simulation.CUnit;
import com.etheller.warsmash.viewer5.handlers.w3x.simulation.abilities.CAbility;
import com.etheller.warsmash.viewer5.handlers.w3x.simulation.abilities.hero.CAbilityHero;
import com.etheller.warsmash.viewer5.handlers.w3x.simulation.abilities.inventory.CAbilityInventory;
import com.etheller.warsmash.viewer5.handlers.w3x.simulation.data.CAbilityData;
import com.etheller.warsmash.viewer5.handlers.w3x.simulation.orders.OrderIds;
import com.etheller.warsmash.units.GameObject;
import com.etheller.warsmash.viewer5.handlers.w3x.simulation.abilities.GetAbilityByRawcodeVisitor;
import com.etheller.warsmash.viewer5.handlers.w3x.simulation.abilities.generic.CLevelingAbility;

/**
 * The console of the Hero Arena scheme, which takes the place of the classic one: the minimap in the bottom left
 * corner, the selected unit's portrait, bars, inventory and buffs at the bottom middle, and on the right a block of round
 * buttons for the thumb (Attack and the spells) that the player can move and resize. Everything a button does is what
 * the classic console's button does: the same command card and inventory buttons are clicked, so the game sees only
 * ordinary orders. The classic console stays made and is only hidden, so switching schemes is immediate.
 */
final class HeroArenaHud implements Disposable {
	private static final String RING = "UI\\Widgets\\Glues\\GlueScreen-RadioButton-Background.blp";
	private static final String GLOW = "UI\\Console\\Human\\GenericGlow2_32.blp";
	private static final String PORTRAIT_FRAME = "UI\\Console\\Reforged\\observer-portrait-background.blp";
	private static final String HP_FILL = "UI\\Feedback\\HpBarConsole\\human-healthbar-fill.blp";
	private static final String XP_FILL = "UI\\Feedback\\XPBar\\human-bigbar-fill.blp";
	/** The gold plate the bars of a hero stand on over its head in the world; it frames the console bars the same. */
	private static final String HERO_FRAME = "UI\\Feedback\\HeroFrame\\heroframe_background.blp";
	/** The cursor sheet of the Human cursors, 8 by 4 cells: the target cursor marks the locked target and the aim. */
	private static final String CURSOR = "UI\\Cursor\\HumanCursor.dds";
	private static final int CURSOR_COLUMN = 1;
	private static final int CURSOR_ROW = 2;
	private static final int CURSOR_COLUMNS = 8;
	private static final int CURSOR_ROWS = 4;
	private static final String SLOT_FILLER = "UI\\Widgets\\Console\\NightElf\\nightelf-inventory-slotfiller.blp";
	/** The Reforged look: its brighter bar fills. */
	private static final String HP_FILL_REFORGED = "UI\\Feedback\\HpBarConsole\\human-healthbar-fill_Redux_v1.blp";
	/** The frame of one inventory slot: the console frame of one slot of a transport's cargo. */
	private static final String SLOT_BORDER = "UI\\Widgets\\Console\\Human\\human-transport-slot.blp";
	/** The left piece of the race's console, whose bezel round the minimap the classic console draws. */
	private static final String ATTACK_RING = "ReplaceableTextures\\Selection\\SelectionCircleLarge.dds";
	private static final String MINIMAP_TILE = "UI\\Console\\Human\\HumanUITile01.blp";
	private static final String CELL_TILE = "UI\\Console\\Human\\HumanUITile03.blp";
	/**
	 * Where the first inventory cell of the console's third tile lies in its 512 picture (the Reforged pictures are the
	 * same layout larger): left, top, and the side of the cell, in pixels. Every race's tile has it there.
	 */
	private static final float CELL_LEFT = 3f;
	private static final float CELL_TOP = 282f;
	private static final float CELL_SIDE = 73f;
	/** The rim of the cell's own frame, which the item's icon stands inside. */
	private static final float CELL_RIM = 4f;
	/** Where the minimap's black square lies in that picture, as shares of its width and height from the top left. */
	private static final float TILE_LEFT = 0.0366f;
	private static final float TILE_RIGHT = 0.581f;
	private static final float TILE_TOP = 0.4336f;
	private static final float TILE_BOTTOM = 0.973f;
	/** How much of the bezel round that square is used on each side, as shares of the picture. */
	private static final float BEZEL_LEFT = 0.021f;
	private static final float BEZEL_RIGHT = 0.014f;
	private static final float BEZEL_TOP = 0.030f;
	private static final float BEZEL_BOTTOM = 0.012f;
	private static final String NUMBER_OVERLAY = "UI\\Widgets\\Console\\Human\\CommandButton\\human-button-lvls-overlay.blp";
	private static final String ATTACK = "ReplaceableTextures\\CommandButtons\\BTNAttack.blp";
	private static final String CANCEL = "ReplaceableTextures\\CommandButtons\\BTNCancel.blp";
	private static final String TIP_BACKGROUND = "UI\\Widgets\\ToolTips\\Human\\human-tooltip-background.blp";
	/** The ability code of the Attribute Bonus skill, which gets its own button right of the bars. */
	private static final String ATTRIBUTE_BONUS_CODE = "Aamk";
	/** The area of the portrait frame's picture (256 square) that holds the arch, as the Classic fallback frame draws it. */
	private static final float FRAME_U = 172f / 256f;
	private static final float FRAME_V = 204f / 256f;
	/** How far the 3D portrait reaches under the bezel on each side. */
	private static final float PORTRAIT_UNDER_DP = 1.5f;
	private static final float WINDOW_LEFT = 0f;
	private static final float WINDOW_RIGHT = 1f;
	private static final float WINDOW_TOP = 0f;
	private static final float WINDOW_BOTTOM = 1f;
	/** The ring picture's dark disc stops here; the icon is cut to that circle. */
	private static final float RING_INNER = 0.63f;
	/** How much of the icon's picture the round cut takes, so that the icon's own border is left out. */
	private static final float ICON_USED = 0.44f;
	private static final int FAN_SEGMENTS = 32;
	static final long LONG_PRESS_MILLIS = 450;
	static final long ATTACK_FLASH_MILLIS = 450;
	private static final float SLOP_DP = 10;
	private static final Color GOLD = new Color(1f, 0.83f, 0.07f, 1f);
	private static final Color HP_COLOR = new Color(0.1f, 0.85f, 0.1f, 1f);
	private static final Color MANA_COLOR = new Color(0.2f, 0.45f, 1f, 1f);
	private static final Color XP_COLOR = new Color(0.55f, 0.25f, 0.85f, 1f);

	/** What a finger pressed on the console. */
	enum Part {
		NONE, ATTACK, ABILITY, ATTRIBUTE, ITEM, BUFF, PORTRAIT, WINDOW, GRID, ROW, MINION
	}

	/** One round button on the right: a spell of the hero, or a command of another unit. */
	static final class Slot {
		boolean shown;
		Texture texture;
		/** The skill as the hero's list has it, null for a command that is no skill. */
		War3ID skill;
		int abilityHandleId;
		int orderId;
		int level;
		int maxLevel;
		boolean learnable;
		/** Whether the button can be pressed to act: a spell learned and on the card, or a command. */
		boolean usable;
		boolean active;
		boolean autoCast;
		boolean notEnoughMana;
		long cooldownEndMillis;
		float cooldownMax;
		String tip;
		String uberTip;
		String learnTip;
		String learnUberTip;
		String levelText;

		void clear() {
			this.shown = false;
			this.texture = null;
			this.skill = null;
			this.abilityHandleId = 0;
			this.orderId = 0;
			this.level = 0;
			this.maxLevel = 0;
			this.learnable = false;
			this.usable = false;
			this.active = false;
			this.autoCast = false;
			this.notEnoughMana = false;
			this.cooldownEndMillis = 0;
			this.cooldownMax = 0;
			this.tip = null;
			this.uberTip = null;
			this.learnTip = null;
			this.learnUberTip = null;
			this.levelText = null;
		}

		float cooldownLeft(final long now) {
			if ((this.cooldownEndMillis <= now) || (this.cooldownMax <= 0)) {
				return 0;
			}
			return Math.min(1, ((this.cooldownEndMillis - now) / 1000f) / this.cooldownMax);
		}
	}

	private final MeleeUI ui;
	private final ArenaHudLayout layout = new ArenaHudLayout();
	private final float[] screen = new float[5];
	private final float[] usualDesign = new float[4];
	private final float[] placedDesign = new float[4];
	private final float[] placedPixels = new float[4];
	private final Slot attackSlot = new Slot();
	private final Slot attributeSlot = new Slot();
	private final Slot[] slots = new Slot[ArenaHudLayout.ABILITY_SLOTS];
	/** The buttons of minions no skill made, and the unit type each stands for. */
	private final Slot[] minionSlots = new Slot[ArenaHudLayout.MINION_SLOTS];
	private final War3ID[] minionTypes = new War3ID[ArenaHudLayout.MINION_SLOTS];
	private final float[] minionLife = new float[ArenaHudLayout.MINION_SLOTS];
	private final int[] minionCount = new int[ArenaHudLayout.MINION_SLOTS];
	/** While a finger dragged from a minion's button aims: the skill or the unit type of the group it orders. */
	private boolean minionAim;
	private War3ID aimSkill;
	private War3ID aimType;
	private final float[] fan = new float[FAN_SEGMENTS * 20];
	private final float[] radiusQuads = new float[RADIUS_SEGMENTS * 20];
	private final float[] ringQuad = new float[20];
	private final GlyphLayout glyphs = new GlyphLayout();
	private final Color color = new Color();
	private final Vector2 point = new Vector2();
	private final Vector3 worldPoint = new Vector3();
	private Texture white;
	private Texture disc;
	private Texture ring;
	private Texture glow;
	private Texture portraitFrame;
	private Texture hpFill;
	private Texture cursor;
	private final Texture[] raceEdge = new Texture[ArenaFrameRace.COUNT];
	private final Texture[] raceNine = new Texture[ArenaFrameRace.COUNT];
	private Texture xpFill;
	private Texture heroFrame;
	private Texture slotFiller;
	private Texture slotBorder;
	private Texture slotCell;
	private Texture minimapTile;
	private Texture attackRing;
	private Texture deadIcon;
	private War3ID deadIconType;
	private final float[] slotInner = new float[4];
	/** The race of the last unit shown, whose frame the minimap wears. */
	private int minimapRace = ArenaFrameRace.HUMAN;
	private final float[] barsBox = new float[4];
	private final float[] plateBox = new float[4];
	private final ArenaAttackButton attackButton = new ArenaAttackButton();
	/** Where the aiming finger is, in console pixels, and what letting go there would do; null for nothing. */
	private float aimX;
	private float aimY;
	private ArenaAttackButton.Aim aim;
	/** Whether the finger on Attack came down as Attack, not as the Cancel of an aimed spell. */
	private boolean attackPress;
	private Texture numberOverlay;
	private Texture plus;
	private Texture attackIcon;
	private Texture cancelIcon;
	private Texture tipBackground;
	private BitmapFont smallFont;
	private BitmapFont barFont;
	private BitmapFont tipFont;
	private float fontDp;
	private boolean loaded;

	// What the slots were last built for; they are built again only when one of these changes.
	private CUnit builtUnit;
	private int builtCardVersion = -1;
	private int builtSkillPoints = -1;
	private int builtHeroLevel = -1;
	private boolean builtTargeting;
	private int cardVersion;
	private boolean hasHero;
	/** Whether the unit is a building of the player's, whose commands stand in the grid instead of the round buttons. */
	private boolean gridMode;
	/** Where the row of a selection of several starts: the unit it shows first. */
	private int rowOffset;

	private int lastLife = -1;
	private int lastMaxLife = -1;
	private int lastMana = -1;
	private int lastMaxMana = -1;
	private String lifeText = "";
	private String manaText = "";

	private int pointerId = -1;
	private Part pressed = Part.NONE;
	private int pressedIndex = -1;
	private long downMillis;
	private float downX;
	private float downY;
	private boolean carrying;
	private boolean tipShown;
	private long attackFlashMillis;
	private boolean attackHeld;
	private final ArenaShopWindow window;

	HeroArenaHud(final MeleeUI ui) {
		this.ui = ui;
		for (int i = 0; i < this.slots.length; i++) {
			this.slots[i] = new Slot();
		}
		for (int i = 0; i < this.minionSlots.length; i++) {
			this.minionSlots[i] = new Slot();
		}
		this.window = new ArenaShopWindow(ui, this);
	}

	ArenaHudLayout hudLayout() {
		return this.layout;
	}

	ArenaShopWindow window() {
		return this.window;
	}

	/** The command card was filled again: the round buttons are built again on the next frame. */
	void commandCardChanged() {
		this.cardVersion++;
	}

	int cardVersion() {
		return this.cardVersion;
	}

	private void load() {
		if (this.loaded) {
			return;
		}
		this.loaded = true;
		final Pixmap pixmap = new Pixmap(1, 1, Pixmap.Format.RGBA8888);
		pixmap.setColor(Color.WHITE);
		pixmap.fill();
		this.white = new Texture(pixmap);
		pixmap.dispose();
		final Pixmap discMap = new Pixmap(128, 128, Pixmap.Format.RGBA8888);
		discMap.setColor(Color.WHITE);
		discMap.fillCircle(64, 64, 63);
		this.disc = new Texture(discMap);
		this.disc.setFilter(Texture.TextureFilter.Linear, Texture.TextureFilter.Linear);
		discMap.dispose();
		this.plus = plusTexture();
		this.ring = texture(RING);
		this.glow = texture(GLOW);
		this.portraitFrame = texture(PORTRAIT_FRAME);
		final boolean reforged = this.ui.war3MapViewer.isPackageInterface();
		this.hpFill = reforged ? ArenaSkin.firstLoaded(this::texture, HP_FILL_REFORGED, HP_FILL) : texture(HP_FILL);
		this.xpFill = texture(XP_FILL);
		this.heroFrame = skinned("HeroFrameBackground", HERO_FRAME);
		this.cursor = texture(CURSOR);
		for (int race = 0; race < ArenaFrameRace.COUNT; race++) {
			this.raceEdge[race] = texture(ArenaFrameRace.path(race, false));
			this.raceNine[race] = reforged ? cinematicFrame(race) : null;
		}
		// The Reforged console leaves an empty slot dark; the Classic one fills it with its race's art.
		this.slotFiller = reforged ? null : skinned("ConsoleInventoryNoCapacity", SLOT_FILLER);
		this.slotBorder = skinned("CargoBackdrop", SLOT_BORDER);
		this.slotCell = skinned("ConsoleTexture03", CELL_TILE);
		this.minimapTile = skinned("ConsoleTexture01", MINIMAP_TILE);
		this.attackRing = texture(ATTACK_RING);
		this.numberOverlay = texture(NUMBER_OVERLAY);
		this.attackIcon = texture(ATTACK);
		this.cancelIcon = texture(CANCEL);
		this.tipBackground = texture(TIP_BACKGROUND);
	}

	/**
	 * The race's full frame picture of the Reforged data. The plain path gives the Classic strip of the older games
	 * where a Classic file of that name exists, so the graphics packages are asked first, by their folders.
	 */
	private Texture cinematicFrame(final int race) {
		for (final String folder : new String[] { "_hd.w3mod\\", "_de.w3mod\\", "" }) {
			final Texture picture = texture(folder + ArenaFrameRace.path(race, true));
			// A data set without the full picture gives the tile strip of the older games, which is no frame.
			if ((picture != null) && (picture.getWidth() == picture.getHeight())) {
				return picture;
			}
		}
		return null;
	}

	/**
	 * The learn plus: a gold cross with a dark rim on a clear ground. The plus of the stat-up icon keeps that icon's
	 * black square round it, which no crop or blend takes away.
	 */
	private static Texture plusTexture() {
		final int size = 64;
		final int arm = 22;
		final int rim = 4;
		final Pixmap map = new Pixmap(size, size, Pixmap.Format.RGBA8888);
		map.setBlending(Pixmap.Blending.None);
		map.setColor(0, 0, 0, 0);
		map.fill();
		final int low = (size - arm) / 2;
		map.setColor(0.22f, 0.13f, 0.02f, 1f);
		map.fillRectangle(low - rim, 0, arm + (2 * rim), size);
		map.fillRectangle(0, low - rim, size, arm + (2 * rim));
		for (int y = rim; y < (size - rim); y++) {
			// Lighter at the top, as the console's gold is.
			final float t = (float) (y - rim) / (size - (2 * rim));
			map.setColor(1f, 0.9f - (0.28f * t), 0.3f - (0.25f * t), 1f);
			if ((y >= low) && (y < (low + arm))) {
				map.fillRectangle(rim, y, size - (2 * rim), 1);
			}
			else {
				map.fillRectangle(low, y, arm, 1);
			}
		}
		final Texture texture = new Texture(map);
		texture.setFilter(Texture.TextureFilter.Linear, Texture.TextureFilter.Linear);
		map.dispose();
		return texture;
	}

	Texture disc() {
		load();
		return this.disc;
	}

	Texture texture(final String path) {
		return this.ui.rootFrame.loadTexture(path, false);
	}

	/** The picture the skin of the console's race names in the field, or the fallback when it names none. */
	Texture skinned(final String field, final String fallback) {
		final String path = this.ui.rootFrame.trySkinField(field);
		final Texture texture = field.equals(path) ? null : texture(path);
		return texture != null ? texture : texture(fallback);
	}

	Texture white() {
		load();
		return this.white;
	}

	@Override
	public void dispose() {
		if (this.white != null) {
			this.white.dispose();
			this.disc.dispose();
			this.plus.dispose();
		}
		disposeFonts();
		this.window.dispose();
	}

	/** The interface's font generator keeps the fonts it made, so they are only let go of here, never disposed. */
	private void disposeFonts() {
		this.smallFont = null;
		this.barFont = null;
		this.tipFont = null;
	}

	/**
	 * Lays the console out for the screen now and puts the block of round buttons where the player's layout has it.
	 * Called once a frame while the console is shown; it allocates nothing.
	 */
	void layout() {
		load();
		final ExtendViewport viewport = this.ui.uiViewport;
		final Boolean forced = ArenaHudLayout.barsFrameOverride();
		this.layout.raceBars = forced != null ? forced : this.raceNine[ArenaFrameRace.HUMAN] != null;
		this.layout.frameBottomShare = this.raceNine[ArenaFrameRace.HUMAN] != null ? 0.85f : 1f;
		this.layout.layout(viewport.getScreenWidth(), viewport.getScreenHeight(), Gdx.graphics.getPpiY(),
				TouchHudLayout.effective().skillGap());
		blockUsualDesign(this.usualDesign);
		TouchHudLayout.effective().place(Element.ABILITIES, this.usualDesign, this.screen[0], this.screen[1],
				this.screen[3], this.screen[4], this.placedDesign);
		toPixels(this.placedDesign, this.placedPixels);
		this.layout.placeBlock(this.placedPixels);
		if (this.fontDp != this.layout.dp) {
			this.fontDp = this.layout.dp;
			disposeFonts();
			final float perPixel = viewport.getWorldHeight() / Math.max(1, viewport.getScreenHeight());
			this.smallFont = this.ui.rootFrame.generateFontPixels(Math.round(dp(this.layout.tablet ? 12 : 11) * perPixel));
			this.barFont = this.ui.rootFrame.generateFontPixels(Math.round(dp(this.layout.tablet ? 14 : 12) * perPixel));
			this.tipFont = this.ui.rootFrame.generateFontPixels(Math.round(dp(this.layout.tablet ? 15 : 13) * perPixel));
		}
		this.window.layout(this.layout);
	}

	/** The block's usual rectangle in the interface's design units, as the layout and its editor keep it. */
	void blockUsualDesign(final float[] out) {
		HudScreen.bounds(this.ui.uiViewport, this.ui.war3MapViewer.isPackageInterface(), this.screen);
		final float[] usual = this.layout.blockUsual;
		final float perX = (this.screen[1] - this.screen[0]) / Math.max(1, this.layout.width);
		final float perY = this.screen[2] / Math.max(1, this.layout.height);
		out[0] = this.screen[0] + (usual[0] * perX);
		out[1] = usual[1] * perY;
		out[2] = usual[2] * perX;
		out[3] = usual[3] * perY;
	}

	/** The block's usual rectangle for the layout editor, which may open before the console was drawn once. */
	void editorBlockUsual(final float[] out) {
		layout();
		blockUsualDesign(out);
	}

	private void toPixels(final float[] design, final float[] out) {
		final float perX = Math.max(1, this.layout.width) / Math.max(1e-6f, this.screen[1] - this.screen[0]);
		final float perY = Math.max(1, this.layout.height) / Math.max(1e-6f, this.screen[2]);
		out[0] = (design[0] - this.screen[0]) * perX;
		out[1] = design[1] * perY;
		out[2] = design[2] * perX;
		out[3] = design[3] * perY;
	}

	/** The top of the block in design units over a stretch of x in design units, NaN where it is not under it. */
	float blockTopDesign(final float fromX, final float toX) {
		if ((toX < this.placedDesign[0]) || (fromX > (this.placedDesign[0] + this.placedDesign[2]))) {
			return Float.NaN;
		}
		return this.placedDesign[1] + this.placedDesign[3];
	}

	/** The right and the top of the minimap's frame in design units, which the idle worker button stands clear of. */
	void minimapFrameDesign(final float[] out) {
		layout();
		final float[] m = this.layout.minimap;
		final float perY = this.screen[2] / Math.max(1, this.layout.height);
		final float perX = (this.screen[1] - this.screen[0]) / Math.max(1, this.layout.width);
		out[0] = this.screen[0] + ((m[0] + m[2] + dp(8)) * perX);
		out[1] = (m[1] + m[3] + dp(8)) * perY;
	}

	float dp(final float value) {
		return value * this.layout.dp;
	}

	// ---- coordinates: pixels of the viewport with y up, and the interface's world units the batch draws in

	float worldX(final float px) {
		final ExtendViewport viewport = this.ui.uiViewport;
		return (viewport.getCamera().position.x - (viewport.getWorldWidth() / 2))
				+ ((px * viewport.getWorldWidth()) / Math.max(1, viewport.getScreenWidth()));
	}

	float worldY(final float py) {
		final ExtendViewport viewport = this.ui.uiViewport;
		return (viewport.getCamera().position.y - (viewport.getWorldHeight() / 2))
				+ ((py * viewport.getWorldHeight()) / Math.max(1, viewport.getScreenHeight()));
	}

	float worldW(final float px) {
		final ExtendViewport viewport = this.ui.uiViewport;
		return (px * viewport.getWorldWidth()) / Math.max(1, viewport.getScreenWidth());
	}

	float worldH(final float px) {
		final ExtendViewport viewport = this.ui.uiViewport;
		return (px * viewport.getWorldHeight()) / Math.max(1, viewport.getScreenHeight());
	}

	/** A pointer's window pixels (y down) as the console's pixels (y up from the viewport's bottom). */
	float localX(final float screenX) {
		return screenX - this.ui.uiViewport.getScreenX();
	}

	float localY(final float screenY) {
		return (Gdx.graphics.getHeight() - screenY) - this.ui.uiViewport.getScreenY();
	}

	/**
	 * The portrait's window, where the 3D portrait is drawn, in the interface's world units. It reaches a little under
	 * the bezel, which is drawn over it, so that no strip of the world shows between the picture and the frame.
	 */
	com.badlogic.gdx.math.Rectangle portraitBounds(final com.badlogic.gdx.math.Rectangle out) {
		final float[] p = this.layout.portrait;
		final float under = dp(PORTRAIT_UNDER_DP);
		final float left = p[0] + (p[2] * WINDOW_LEFT) - under;
		final float right = p[0] + (p[2] * WINDOW_RIGHT) + under;
		final float bottom = p[1] + (p[3] * (1 - WINDOW_BOTTOM)) - under;
		final float top = p[1] + (p[3] * (1 - WINDOW_TOP)) + under;
		return out.set(worldX(left), worldY(bottom), worldW(right - left), worldH(top - bottom));
	}

	/** The minimap's square in the interface's world units. */
	void minimapBounds(final float[] out) {
		final float[] m = this.layout.minimap;
		out[0] = worldX(m[0]);
		out[1] = worldY(m[1]);
		out[2] = worldW(m[2]);
		out[3] = worldH(m[3]);
	}

	// ---- building the buttons

	private void build(final CUnit unit, final long now) {
		final boolean targeting = this.ui.activeCommand != null;
		final CAbilityHero hero = unit == null ? null : unit.getHeroData();
		final int skillPoints = hero == null ? -1 : hero.getSkillPoints();
		final int heroLevel = hero == null ? -1 : hero.getHeroLevel();
		// The card shows only Cancel while a spell is aimed: the buttons keep what they showed before it.
		if ((unit == this.builtUnit) && (skillPoints == this.builtSkillPoints) && (heroLevel == this.builtHeroLevel)
				&& ((this.cardVersion == this.builtCardVersion) || targeting)) {
			this.builtTargeting = targeting;
			return;
		}
		this.builtUnit = unit;
		this.builtCardVersion = this.cardVersion;
		this.builtSkillPoints = skillPoints;
		this.builtHeroLevel = heroLevel;
		this.builtTargeting = targeting;
		this.attackSlot.clear();
		this.attributeSlot.clear();
		for (final Slot slot : this.slots) {
			slot.clear();
		}
		this.hasHero = false;
		this.gridMode = false;
		if ((unit == null) || !ownedByPlayer(unit)) {
			return;
		}
		if (unit.isBuilding() && (unit.getHeroData() == null)) {
			this.gridMode = true;
			return;
		}
		final CommandCardIcon attack = cardIcon(0, OrderIds.attack);
		if (attack != null) {
			fromIcon(this.attackSlot, attack, now);
		}
		if (hero != null) {
			this.hasHero = true;
			buildHero(unit, hero, now);
		}
		else {
			buildCommands(now);
		}
	}

	private boolean ownedByPlayer(final CUnit unit) {
		return unit.getPlayerIndex() == this.ui.localPlayer.getId();
	}

	private void buildHero(final CUnit unit, final CAbilityHero hero, final long now) {
		final CSimulation game = this.ui.war3MapViewer.simulation;
		final CAbilityData abilityData = game.getAbilityData();
		final List<War3ID> skills = hero.getCurrentSkills(unit);
		int next = 0;
		for (final War3ID skill : skills) {
			final AbilityUI abilityUI = this.ui.war3MapViewer.getAbilityDataUI().getUI(skill);
			final boolean attribute = isAttributeBonus(abilityData, skill);
			final Slot slot = attribute ? this.attributeSlot : next < this.slots.length ? this.slots[next++] : null;
			if (slot == null) {
				continue;
			}
			slot.shown = true;
			slot.skill = skill;
			slot.level = unit.getAbilityLevel(skill);
			slot.maxLevel = Math.max(1, abilityData.getLevelCount(skill));
			final int required = abilityData.getEditorData(skill.asStringValue()) == null ? 0
					: abilityData.getHeroRequiredLevel(game, skill, slot.level);
			slot.learnable = (hero.getSkillPoints() > 0) && (slot.level < slot.maxLevel)
					&& (hero.getHeroLevel() >= required) && hero.isIconShowing();
			final IconUI onIcon = abilityUI == null ? null : abilityUI.getOnIconUI(Math.max(0, slot.level - 1));
			final IconUI learnIcon = abilityUI == null ? null : abilityUI.getLearnIconUI();
			slot.texture = onIcon != null ? onIcon.getIcon() : learnIcon != null ? learnIcon.getIcon() : null;
			if (onIcon != null) {
				slot.tip = onIcon.getToolTip();
				slot.uberTip = onIcon.getUberTip();
			}
			if (learnIcon != null) {
				slot.learnTip = String.format(Locale.ROOT, learnIcon.getToolTip(), slot.level + 1);
				slot.learnUberTip = learnIcon.getUberTip();
			}
			slot.levelText = slot.level > 0 ? slot.level + "/" + slot.maxLevel : null;
			slot.abilityHandleId = hero.getHandleId();
			if (slot.level > 0) {
				final CLevelingAbility learned = unit.getAbility(GetAbilityByRawcodeVisitor.getInstance().reset(skill));
				final CommandCardIcon icon = learned == null ? null : cardIcon(((CAbility) learned).getHandleId(), 0);
				if (icon != null) {
					final Texture texture = slot.texture;
					final String tip = slot.tip;
					final String uberTip = slot.uberTip;
					fromIcon(slot, icon, now);
					// The card's button is the spell's; the slot keeps the level's own icon when the card has none.
					if (slot.texture == null) {
						slot.texture = texture;
					}
					if (slot.tip == null) {
						slot.tip = tip;
						slot.uberTip = uberTip;
					}
				}
			}
		}
	}

	/** A unit that is no hero (a courier, a summon): its commands, without the ones the stick and the taps give. */
	private void buildCommands(final long now) {
		int next = 0;
		for (int row = 0; row < MeleeUI.COMMAND_CARD_HEIGHT; row++) {
			for (int column = 0; column < MeleeUI.COMMAND_CARD_WIDTH; column++) {
				final CommandCardIcon icon = this.ui.commandCard[row][column];
				if (!icon.isVisible() || (icon.getTexture() == null) || (next >= this.slots.length)) {
					continue;
				}
				final int order = icon.getOrderId();
				if (skippedCommand(order) || icon.isMenuButton()) {
					continue;
				}
				// A unit that cannot attack has its first command in the big slot, the rest on the arc.
				final Slot slot = !this.attackSlot.shown ? this.attackSlot : this.slots[next++];
				fromIcon(slot, icon, now);
				slot.shown = true;
			}
		}
	}

	/** Whether the big slot holds a command of the card, as for a unit that cannot attack, not the Attack button. */
	private boolean bigIsCommand() {
		return this.attackSlot.shown && (this.attackSlot.orderId != OrderIds.attack);
	}

	/** Commands the Hero Arena console has no button for: walking and stopping are the stick's, Attack is its own. */
	static boolean skippedCommand(final int orderId) {
		return (orderId == OrderIds.attack) || (orderId == OrderIds.move) || (orderId == OrderIds.stop)
				|| (orderId == OrderIds.holdposition) || (orderId == OrderIds.patrol) || (orderId == OrderIds.smart)
				|| (orderId == OrderIds.skillmenu) || (orderId == OrderIds.cancel) || (orderId == 0);
	}

	private void fromIcon(final Slot slot, final CommandCardIcon icon, final long now) {
		slot.shown = true;
		slot.usable = true;
		slot.texture = icon.getTexture();
		slot.abilityHandleId = icon.getAbilityHandleId();
		slot.orderId = icon.getOrderId();
		slot.active = icon.isActive();
		slot.autoCast = icon.isAutoCastActive();
		slot.notEnoughMana = icon.isNotEnoughMana();
		slot.cooldownMax = icon.getCooldownMax();
		final float left = icon.cooldownLeft(now);
		slot.cooldownEndMillis = now + (long) (left * slot.cooldownMax * 1000);
		slot.tip = icon.getToolTip();
		slot.uberTip = icon.getUberTip();
	}

	/** The visible card button of the ability (any order when 0), or of the order on any ability (when 0). */
	private CommandCardIcon cardIcon(final int abilityHandleId, final int orderId) {
		for (int row = 0; row < MeleeUI.COMMAND_CARD_HEIGHT; row++) {
			for (int column = 0; column < MeleeUI.COMMAND_CARD_WIDTH; column++) {
				final CommandCardIcon icon = this.ui.commandCard[row][column];
				if (!icon.isVisible() || icon.isMenuButton()) {
					continue;
				}
				if (((abilityHandleId == 0) || (icon.getAbilityHandleId() == abilityHandleId))
						&& ((orderId == 0) || (icon.getOrderId() == orderId))) {
					return icon;
				}
			}
		}
		return null;
	}

	/** Whether the skill is the Attribute Bonus kind: the object data's ability of code Aamk. */
	static boolean isAttributeBonus(final CAbilityData abilityData, final War3ID skill) {
		final GameObject data = abilityData.getEditorData(skill.asStringValue());
		return (data != null) && ATTRIBUTE_BONUS_CODE.equals(data.readSLKTag("code"));
	}

	// ---- drawing

	/** Under the 3D portrait and over the minimap: the portrait's frame and the minimap's border. */
	void renderLower(final SpriteBatch batch, final CUnit unit, final com.badlogic.gdx.math.Rectangle mapPicture) {
		if (this.window.isModal()) {
			return;
		}
		if (unit != null) {
			final float[] p = this.layout.portrait;
			this.minimapRace = frameRace(unit);
			if (this.minimapTile != null) {
				// A square window for the 3D portrait, which a dead hero leaves black: its dimmed icon covers that. The
				// race's bezel stands round the window.
				if (unit.isDead()) {
					fill(batch, p, 0.06f, 0.06f, 0.08f, 1f);
					renderDeadPortrait(batch, unit, p);
				}
				if (!raceFrame(batch, frameRace(unit), p)) {
					renderBezel(batch, p, 0.7f * this.layout.minimap[2] / (TILE_RIGHT - TILE_LEFT));
				}
			}
			else if (this.portraitFrame != null) {
				batch.setColor(Color.WHITE);
				batch.draw(this.portraitFrame, worldX(p[0]), worldY(p[1]), worldW(p[2]), worldH(p[3]), 0, FRAME_V,
						FRAME_U, 0);
			}
			else {
				fill(batch, p, 0f, 0f, 0f, 0.6f);
				outline(batch, p, GOLD, dp(1.5f));
			}
		}
		final float[] m = this.layout.minimap;
		// A map that is not square leaves bare bands in the square, where the world would show.
		fillBands(batch, m, mapPicture);
		if (raceFrame(batch, this.minimapRace, m)) {
			// The race frame stands round the map.
		}
		else if (this.minimapTile != null) {
			renderBezel(batch, m, m[2] / (TILE_RIGHT - TILE_LEFT));
		}
		else {
			outline(batch, m, GOLD, dp(2));
		}
	}

	/** Black over the strips of the minimap's square that the map's picture, in interface units, leaves bare. */
	private void fillBands(final SpriteBatch batch, final float[] m, final com.badlogic.gdx.math.Rectangle picture) {
		final float x = worldX(m[0]);
		final float y = worldY(m[1]);
		final float w = worldW(m[2]);
		final float h = worldH(m[3]);
		batch.setColor(Color.BLACK);
		if ((picture == null) || (picture.width <= 0) || (picture.height <= 0)) {
			batch.draw(this.white, x, y, w, h);
		}
		else {
			batch.draw(this.white, x, y, w, Math.max(0, picture.y - y));
			batch.draw(this.white, x, picture.y + picture.height, w, Math.max(0, (y + h) - (picture.y + picture.height)));
			batch.draw(this.white, x, picture.y, Math.max(0, picture.x - x), picture.height);
			batch.draw(this.white, picture.x + picture.width, picture.y,
					Math.max(0, (x + w) - (picture.x + picture.width)), picture.height);
		}
		batch.setColor(Color.WHITE);
	}

	/**
	 * The bezel of the race's console round the minimap's square, cut from the console's own picture: the eight pieces
	 * of its frame stand outside the square, so the map stays whole. The Reforged data lay their larger picture of the
	 * same layout over the Classic one, so the same cut gives either look.
	 */
	private void renderBezel(final SpriteBatch batch, final float[] m, final float scale) {
		final float u0 = TILE_LEFT - BEZEL_LEFT;
		final float u1 = TILE_LEFT;
		final float u2 = TILE_RIGHT;
		final float u3 = TILE_RIGHT + BEZEL_RIGHT;
		final float v0 = TILE_TOP - BEZEL_TOP;
		final float v1 = TILE_TOP;
		final float v2 = TILE_BOTTOM;
		final float v3 = TILE_BOTTOM + BEZEL_BOTTOM;
		// The picture is square, so one scale fits both axes: pixels for one unit of the picture's width.
		final float left = (u1 - u0) * scale;
		final float right = (u3 - u2) * scale;
		final float top = (v1 - v0) * scale;
		final float bottom = (v3 - v2) * scale;
		final float x0 = m[0] - left;
		final float x1 = m[0];
		final float x2 = m[0] + m[2];
		final float x3 = x2 + right;
		final float y0 = m[1] - bottom;
		final float y1 = m[1];
		final float y2 = m[1] + m[3];
		final float y3 = y2 + top;
		// Black under the pieces, so that no clear texel of the picture lets the world through.
		final float[] band = this.plateBox;
		band[0] = x0;
		band[1] = y0;
		band[2] = x3 - x0;
		band[3] = y1 - y0;
		fill(batch, band, 0f, 0f, 0f, 1f);
		band[1] = y2;
		band[3] = y3 - y2;
		fill(batch, band, 0f, 0f, 0f, 1f);
		band[1] = y1;
		band[2] = x1 - x0;
		band[3] = y2 - y1;
		fill(batch, band, 0f, 0f, 0f, 1f);
		band[0] = x2;
		band[2] = x3 - x2;
		fill(batch, band, 0f, 0f, 0f, 1f);
		batch.setColor(Color.WHITE);
		// Rows from the bottom: the picture's v grows downward, so a piece takes its lower v first.
		bezelPiece(batch, x0, y0, x1, y1, u0, v3, u1, v2);
		bezelPiece(batch, x1, y0, x2, y1, u1, v3, u2, v2);
		bezelPiece(batch, x2, y0, x3, y1, u2, v3, u3, v2);
		bezelPiece(batch, x0, y1, x1, y2, u0, v2, u1, v1);
		bezelPiece(batch, x2, y1, x3, y2, u2, v2, u3, v1);
		bezelPiece(batch, x0, y2, x1, y3, u0, v1, u1, v0);
		bezelPiece(batch, x1, y2, x2, y3, u1, v1, u2, v0);
		bezelPiece(batch, x2, y2, x3, y3, u2, v1, u3, v0);
	}

	/** The race whose frame a unit's portrait and bars wear: its own, else its player's, else Human. */
	private int frameRace(final CUnit unit) {
		int playerRace = -1;
		final com.etheller.warsmash.viewer5.handlers.w3x.simulation.players.CPlayer player = this.ui.war3MapViewer.simulation
				.getPlayer(unit.getPlayerIndex());
		if ((player != null) && (player.getRace() != null)) {
			playerRace = player.getRace().ordinal();
		}
		return ArenaFrameRace.of(unit.getUnitType().getRace(), playerRace);
	}

	/**
	 * Draws the race's frame round a box, outside it by {@link ArenaHudLayout#frameRing}: the Reforged data's frame
	 * picture cut in nine by the border round its opening, the Classic data's options menu border as the game's
	 * backdrops draw an edge file. Edges are tiled by whole pieces, so no corner or edge is stretched out of proportion.
	 *
	 * @return false when the data has neither picture
	 */
	private boolean raceFrame(final SpriteBatch batch, final int race, final float[] box) {
		batch.setColor(Color.WHITE);
		final float ring = this.layout.frameRing;
		final Texture nine = this.raceNine[race];
		if (nine != null) {
			final int[] b = ArenaFrameRace.borders(race);
			final float side = ring / Math.max(Math.max(b[0], b[1]), Math.max(b[2], b[3]));
			final float size = ArenaFrameRace.PICTURE;
			final float l = b[0] * side;
			final float r = b[1] * side;
			final float t = b[2] * side;
			final float bo = b[3] * side;
			final float[] x = { box[0] - l, box[0], box[0] + box[2], box[0] + box[2] + r };
			final float[] y = { box[1] - bo, box[1], box[1] + box[3], box[1] + box[3] + t };
			final float[] u = { 0, b[0] / size, 1 - (b[1] / size), 1 };
			final float[] v = { 0, b[2] / size, 1 - (b[3] / size), 1 };
			// Corners, then the edges in whole tiles of the picture's own middle stretch.
			frameCell(batch, nine, x[0], y[2], x[1], y[3], u[0], v[1], u[1], v[0]);
			frameCell(batch, nine, x[2], y[2], x[3], y[3], u[2], v[1], u[3], v[0]);
			frameCell(batch, nine, x[0], y[0], x[1], y[1], u[0], v[3], u[1], v[2]);
			frameCell(batch, nine, x[2], y[0], x[3], y[1], u[2], v[3], u[3], v[2]);
			final float acrossTile = (u[2] - u[1]) * size * side;
			final int across = Math.max(1, Math.round(box[2] / acrossTile));
			for (int i = 0; i < across; i++) {
				final float x0 = x[1] + (box[2] * i / across);
				final float x1 = x[1] + (box[2] * (i + 1) / across);
				frameCell(batch, nine, x0, y[2], x1, y[3], u[1], v[1], u[2], v[0]);
				frameCell(batch, nine, x0, y[0], x1, y[1], u[1], v[3], u[2], v[2]);
			}
			final float upTile = (v[2] - v[1]) * size * side;
			final int up = Math.max(1, Math.round(box[3] / upTile));
			for (int i = 0; i < up; i++) {
				final float y0 = y[1] + (box[3] * i / up);
				final float y1 = y[1] + (box[3] * (i + 1) / up);
				frameCell(batch, nine, x[0], y0, x[1], y1, u[0], v[2], u[1], v[1]);
				frameCell(batch, nine, x[2], y0, x[3], y1, u[2], v[2], u[3], v[1]);
			}
			return true;
		}
		final Texture edge = this.raceEdge[race];
		if (edge == null) {
			return false;
		}
		// An edge file is eight square pieces: left, right, top, bottom, then the corners upper left, upper right,
		// lower left and lower right. A corner is twice the ring: the picture's line lies in its outer half.
		final float c = 2 * ring;
		final float tile = 1f / 8f;
		final float ox = box[0] - ring;
		final float oy = box[1] - ring;
		final float ow = box[2] + (2 * ring);
		final float oh = box[3] + (2 * ring);
		frameCell(batch, edge, ox, oy + oh - c, ox + c, oy + oh, tile * 4, 1, tile * 5, 0);
		frameCell(batch, edge, ox + ow - c, oy + oh - c, ox + ow, oy + oh, tile * 5, 1, tile * 6, 0);
		frameCell(batch, edge, ox, oy, ox + c, oy + c, tile * 6, 1, tile * 7, 0);
		frameCell(batch, edge, ox + ow - c, oy, ox + ow, oy + c, tile * 7, 1, tile * 8, 0);
		final float lengthH = ow - (2 * c);
		final int across = Math.max(1, Math.round(lengthH / c));
		for (int i = 0; i < across; i++) {
			final float x0 = ox + c + (lengthH * i / across);
			final float x1 = ox + c + (lengthH * (i + 1) / across);
			turnedEdge(batch, edge, x0, oy + oh - c, x1, oy + oh, 2);
			turnedEdge(batch, edge, x0, oy, x1, oy + c, 3);
		}
		final float lengthV = oh - (2 * c);
		final int up = Math.max(1, Math.round(lengthV / c));
		for (int i = 0; i < up; i++) {
			final float y0 = oy + c + (lengthV * i / up);
			final float y1 = oy + c + (lengthV * (i + 1) / up);
			frameCell(batch, edge, ox, y0, ox + c, y1, 0, 1, tile, 0);
			frameCell(batch, edge, ox + ow - c, y0, ox + ow, y1, tile, 1, tile * 2, 0);
		}
		return true;
	}

	/** One piece of a frame picture on the box, v from the piece's bottom to its top. */
	private void frameCell(final SpriteBatch batch, final Texture texture, final float x0, final float y0,
			final float x1, final float y1, final float u0, final float vBottom, final float u1, final float vTop) {
		batch.draw(texture, worldX(x0), worldY(y0), worldW(x1 - x0), worldH(y1 - y0), u0, vBottom, u1, vTop);
	}

	/** A horizontal piece of an edge file, whose top and bottom tiles lie turned a quarter in the picture. */
	private void turnedEdge(final SpriteBatch batch, final Texture edge, final float x0, final float y0,
			final float x1, final float y1, final int tileIndex) {
		final float length = x1 - x0;
		final float thick = y1 - y0;
		final float w = worldW(thick);
		final float h = worldW(length);
		final float cx = worldX((x0 + x1) / 2);
		final float cy = worldY((y0 + y1) / 2);
		final int tileWidth = edge.getWidth() / 8;
		batch.draw(edge, cx - (w / 2), cy - (h / 2), w / 2, h / 2, w, h, 1f, 1f, 270f, tileIndex * tileWidth, 0,
				tileWidth, edge.getHeight(), false, false);
	}

	/** What a dead hero's window shows in place of its portrait model: its icon, dimmed. */
	private void renderDeadPortrait(final SpriteBatch batch, final CUnit unit, final float[] p) {
		if (!unit.getTypeId().equals(this.deadIconType)) {
			this.deadIconType = unit.getTypeId();
			this.deadIcon = null;
			final War3ID id = unit.getTypeId();
			final GameObject type = this.ui.war3MapViewer.getAllObjectData().getUnits().get(id);
			if (type != null) {
				final String art = type.getFieldAsString("Art", 0);
				if ((art != null) && !art.isEmpty()) {
					this.deadIcon = texture(art);
				}
			}
		}
		if (this.deadIcon != null) {
			final float inset = p[2] * 0.08f;
			batch.setColor(0.45f, 0.45f, 0.5f, 1f);
			batch.draw(this.deadIcon, worldX(p[0] + inset), worldY(p[1] + inset), worldW(p[2] - (2 * inset)),
					worldH(p[3] - (2 * inset)));
			batch.setColor(Color.WHITE);
		}
	}

	private void bezelPiece(final SpriteBatch batch, final float x0, final float y0, final float x1, final float y1,
			final float u0, final float vBottom, final float u1, final float vTop) {
		batch.draw(this.minimapTile, worldX(x0), worldY(y0), worldW(x1 - x0), worldH(y1 - y0), u0, vBottom, u1, vTop);
	}

	void render(final SpriteBatch batch, final CUnit unit, final long now) {
		build(unit, now);
		if (this.window.isModal()) {
			// On a phone the open shop takes the screen; the console waits under it.
			this.window.render(batch, now);
			batch.setColor(Color.WHITE);
			return;
		}
		renderAttackRadius(batch, unit, now);
		if (unit != null) {
			renderBars(batch, unit);
			renderInventory(batch, unit, now);
			renderBuffs(batch);
		}
		if (this.gridMode) {
			renderGrid(batch, now);
		}
		else if (this.attackSlot.shown || this.hasHero || anySlot()) {
			renderBlock(batch, now);
		}
		buildMinions();
		if (!this.gridMode) {
			renderMinions(batch, now);
		}
		if ((unit != null) && (this.ui.selectedUnits.size() > 1)) {
			renderRow(batch);
		}
		if (this.attributeSlot.shown) {
			renderRound(batch, this.attributeSlot, this.layout.attribute, now, false);
		}
		if (this.attackButton.aiming() || this.minionAim) {
			renderAim(batch);
		}
		this.window.render(batch, now);
		if (this.tipShown) {
			renderTip(batch);
		}
		batch.setColor(Color.WHITE);
	}

	/**
	 * The mark under the aiming finger: a ring with four ticks, red over an enemy, green over an ally it would deny and
	 * gold over the ground it would attack-move to.
	 */
	private void renderAim(final SpriteBatch batch) {
		final Color color = this.aim == ArenaAttackButton.Aim.ENEMY ? this.color.set(1f, 0.2f, 0.15f, 1f)
				: this.aim == ArenaAttackButton.Aim.DENY ? this.color.set(0.3f, 1f, 0.3f, 1f)
						: this.aim == null ? this.color.set(0.6f, 0.6f, 0.6f, 0.8f) : this.color.set(GOLD);
		final float radius = dp(this.layout.tablet ? 30 : 24);
		final float thick = dp(2.5f);
		final float cx = this.aimX;
		final float cy = this.aimY + aimLift();
		final boolean ring = (this.cursor == null) || (this.aim == ArenaAttackButton.Aim.ENEMY)
				|| (this.aim == ArenaAttackButton.Aim.DENY);
		if (ring) {
			ellipseLine(worldX(cx), worldY(cy), worldW(radius), 0, 0, worldH(radius), worldH(thick), color.toFloatBits());
			batch.draw(this.white, this.radiusQuads, 0, this.radiusQuads.length);
		}
		if (this.cursor != null) {
			batch.setColor(Color.WHITE);
			batch.draw(this.cursor, worldX(cx - radius), worldY(cy - radius), worldW(2 * radius), worldH(2 * radius),
					CURSOR_COLUMN / (float) CURSOR_COLUMNS, (CURSOR_ROW + 1) / (float) CURSOR_ROWS,
					(CURSOR_COLUMN + 1) / (float) CURSOR_COLUMNS, CURSOR_ROW / (float) CURSOR_ROWS);
			return;
		}
		final float[] tick = this.badge;
		final float length = radius * 0.55f;
		for (int i = 0; i < 4; i++) {
			final boolean vertical = (i % 2) == 0;
			final float sign = i < 2 ? 1 : -1;
			tick[0] = vertical ? cx - (thick / 2) : (sign > 0 ? cx + radius - (length / 2) : cx - radius - (length / 2));
			tick[1] = vertical ? (sign > 0 ? cy + radius - (length / 2) : cy - radius - (length / 2)) : cy - (thick / 2);
			tick[2] = vertical ? thick : length;
			tick[3] = vertical ? length : thick;
			fill(batch, tick, color.r, color.g, color.b, color.a);
		}
		tick[0] = cx - thick;
		tick[1] = cy - thick;
		tick[2] = thick * 2;
		tick[3] = thick * 2;
		fill(batch, tick, color.r, color.g, color.b, color.a);
	}

	private boolean anySlot() {
		for (final Slot slot : this.slots) {
			if (slot.shown) {
				return true;
			}
		}
		return false;
	}

	private void renderBars(final SpriteBatch batch, final CUnit unit) {
		final int life = (int) Math.ceil(Math.max(0, unit.getLife()));
		final int maxLife = unit.getMaximumLife();
		final int mana = (int) Math.floor(Math.max(0, unit.getMana()));
		final int maxMana = unit.getMaximumMana();
		if ((life != this.lastLife) || (maxLife != this.lastMaxLife)) {
			this.lastLife = life;
			this.lastMaxLife = maxLife;
			this.lifeText = life + " / " + maxLife;
		}
		if ((mana != this.lastMana) || (maxMana != this.lastMaxMana)) {
			this.lastMana = mana;
			this.lastMaxMana = maxMana;
			this.manaText = mana + " / " + maxMana;
		}
		final CAbilityHero hero = unit.getHeroData();
		final float[] first = hero != null ? this.layout.xp : this.layout.hp;
		final float[] last = maxMana > 0 ? this.layout.mana : this.layout.hp;
		this.barsBox[0] = first[0];
		this.barsBox[1] = last[1];
		this.barsBox[2] = first[2];
		this.barsBox[3] = (first[1] + first[3]) - last[1];
		if (this.layout.raceBars) {
			fill(batch, this.barsBox, 0f, 0f, 0f, 1f);
			// The frame's opening is a hair smaller than the block, so its art covers the black edge and meets the bars.
			final float[] opening = this.plateBox;
			final float cover = dp(1.5f);
			opening[0] = this.barsBox[0] + cover;
			opening[1] = this.barsBox[1] + cover;
			opening[2] = this.barsBox[2] - (2 * cover);
			opening[3] = this.barsBox[3] - (2 * cover);
			if (!raceFrame(batch, frameRace(unit), opening)) {
				plate(batch, this.barsBox, this.layout.barPad);
			}
		}
		else {
			plate(batch, this.barsBox, this.layout.barPad);
		}
		bar(batch, this.layout.hp, this.hpFill, HP_COLOR, maxLife <= 0 ? 0 : life / (float) maxLife, this.lifeText);
		if (maxMana > 0) {
			// The mana bar is the health bar's picture in the mana colour, with a gold line between the two.
			bar(batch, this.layout.mana, this.hpFill, MANA_COLOR, mana / (float) maxMana, this.manaText);
			final float[] line = this.plateBox;
			line[0] = this.layout.hp[0];
			line[2] = this.layout.hp[2];
			line[1] = this.layout.mana[1] + this.layout.mana[3];
			line[3] = this.layout.hp[1] - line[1];
			fill(batch, line, GOLD.r, GOLD.g, GOLD.b, 1f);
		}
		if (hero != null) {
			final CGameplayConstants constants = this.ui.war3MapViewer.simulation.getGameplayConstants();
			final int level = hero.getHeroLevel();
			final int need = constants.getNeedHeroXP(level);
			final float ratio = need <= 0 ? 1
					: Math.max(0, Math.min(1, (hero.getXp() - constants.getNeedHeroXPSum(level - 1)) / (float) need));
			fill(batch, this.layout.xp, 0.2f, 0.07f, 0.34f, 1f);
			bar(batch, this.layout.xp, null, XP_COLOR, ratio, null);
		}
	}

	/**
	 * The gold frame of a hero's bars over its head: the plate's picture, spread over the box and a pad round it, with
	 * the box black on it, which the bars then stand in.
	 */
	private void plate(final SpriteBatch batch, final float[] box, final float pad) {
		final float[] outer = this.plateBox;
		outer[0] = box[0] - pad;
		outer[1] = box[1] - pad;
		outer[2] = box[2] + (2 * pad);
		outer[3] = box[3] + (2 * pad);
		if (this.heroFrame != null) {
			batch.setColor(Color.WHITE);
			batch.draw(this.heroFrame, worldX(outer[0]), worldY(outer[1]), worldW(outer[2]), worldH(outer[3]));
		}
		else {
			fill(batch, outer, GOLD.r, GOLD.g, GOLD.b, 1f);
		}
		fill(batch, box, 0f, 0f, 0f, 1f);
	}

	/** One bar's fill, inside the black of the plate; the label stands over it. */
	private void bar(final SpriteBatch batch, final float[] rect, final Texture texture, final Color tint,
			final float ratio, final String label) {
		final float inset = 0;
		final float width = (rect[2] - (2 * inset)) * Math.max(0, Math.min(1, ratio));
		if (width > 0) {
			batch.setColor(tint);
			// The fill pictures are grey and take the bar's colour, as the classic bars tint them.
			batch.draw(texture != null ? texture : this.white, worldX(rect[0] + inset), worldY(rect[1] + inset),
					worldW(width), worldH(rect[3] - (2 * inset)));
		}
		if (label != null) {
			text(batch, rect[3] >= dp(this.layout.tablet ? 18 : 14) ? this.barFont : this.smallFont, label, rect,
					Color.WHITE);
		}
	}

	private static boolean hasInventory(final CUnit unit) {
		final CAbilityInventory inventory = unit == null ? null : unit.getInventoryData();
		return (inventory != null) && (inventory.getItemCapacity() > 0);
	}

	/** The square of a command in the grid of a building: the slot's frame, the icon, its cooldown and its count. */
	private void renderGrid(final SpriteBatch batch, final long now) {
		for (int i = 0; i < this.layout.grid.length; i++) {
			final CommandCardIcon icon = gridIcon(i);
			if ((icon == null) || !icon.isVisible() || (icon.getTexture() == null)) {
				continue;
			}
			final float[] rect = this.layout.grid[i];
			final float rim = this.slotBorder != null ? dp(4) : 0;
			if (this.slotBorder != null) {
				batch.setColor(Color.WHITE);
				batch.draw(this.slotBorder, worldX(rect[0]), worldY(rect[1]), worldW(rect[2]), worldH(rect[3]));
			}
			final float[] inner = this.slotInner;
			inner[0] = rect[0] + rim;
			inner[1] = rect[1] + rim;
			inner[2] = rect[2] - (2 * rim);
			inner[3] = rect[3] - (2 * rim);
			final boolean pressedNow = (this.pointerId != -1) && (this.pressed == Part.GRID)
					&& (this.pressedIndex == i);
			final float shade = pressedNow ? 0.7f : 1f;
			batch.setColor(icon.isNotEnoughMana() ? this.color.set(0.3f * shade, 0.5f * shade, shade, 1f)
					: this.color.set(shade, shade, shade, 1f));
			batch.draw(icon.getTexture(), worldX(inner[0]), worldY(inner[1]), worldW(inner[2]), worldH(inner[3]));
			final float cooldown = icon.cooldownLeft(now);
			if (cooldown > 0) {
				fillSquareSweep(worldX(inner[0]), worldY(inner[1]), worldW(inner[2]), worldH(inner[3]), cooldown,
						this.color.set(0, 0, 0, 0.65f).toFloatBits());
				batch.draw(this.white, this.fan, 0, this.fan.length);
			}
			if (icon.isActive() || icon.isAutoCastActive()) {
				outline(batch, inner, GOLD, dp(2));
			}
			final int number = icon.getNumberOverlay();
			if (number >= 0) {
				numberBadge(batch, number, inner[0] + inner[2], inner[1], rect[3] * 0.42f);
			}
		}
		batch.setColor(Color.WHITE);
	}

	/** The card's button the grid's square of this place shows, null where the card has none. */
	private CommandCardIcon gridIcon(final int index) {
		final int row = index / ArenaHudLayout.GRID_COLUMNS;
		final int column = index % ArenaHudLayout.GRID_COLUMNS;
		if ((row >= MeleeUI.COMMAND_CARD_HEIGHT) || (column >= MeleeUI.COMMAND_CARD_WIDTH)) {
			return null;
		}
		return this.ui.commandCard[row][column];
	}

	/** The units of a selection of several that the row shows from {@link #rowOffset}; the last square is "+N". */
	private int rowUnits(final int count) {
		return count <= ArenaHudLayout.ROW_SLOTS ? count : ArenaHudLayout.ROW_SLOTS - 1;
	}

	private void renderRow(final SpriteBatch batch) {
		final List<RenderUnit> selected = this.ui.selectedUnits;
		final int count = selected.size();
		final int shown = rowUnits(count);
		if (this.rowOffset >= count) {
			this.rowOffset = 0;
		}
		for (int i = 0; i < ArenaHudLayout.ROW_SLOTS; i++) {
			if ((i > shown) || ((i == shown) && (count <= shown))) {
				break;
			}
			final float[] rect = this.layout.row[i];
			final float rim = this.slotBorder != null ? dp(3) : 0;
			if (this.slotBorder != null) {
				batch.setColor(Color.WHITE);
				batch.draw(this.slotBorder, worldX(rect[0]), worldY(rect[1]), worldW(rect[2]), worldH(rect[3]));
			}
			final float[] inner = this.slotInner;
			inner[0] = rect[0] + rim;
			inner[1] = rect[1] + rim;
			inner[2] = rect[2] - (2 * rim);
			inner[3] = rect[3] - (2 * rim);
			if (i == shown) {
				if (count > shown) {
					fill(batch, inner, 0.03f, 0.03f, 0.03f, 0.9f);
					text(batch, this.barFont, "+" + (count - shown), inner, Color.WHITE);
				}
				continue;
			}
			final CUnit unit = selected.get((this.rowOffset + i) % count).getSimulationUnit();
			final UnitIconUI iconUI = this.ui.war3MapViewer.getAbilityDataUI().getUnitUI(unit.getTypeId());
			final Texture icon = iconUI == null ? null : iconUI.getIcon();
			if (icon != null) {
				batch.setColor(Color.WHITE);
				batch.draw(icon, worldX(inner[0]), worldY(inner[1]), worldW(inner[2]), worldH(inner[3]));
			}
			else {
				fill(batch, inner, 0.03f, 0.03f, 0.03f, 0.9f);
			}
			final float share = Math.max(0, Math.min(1, unit.getLife() / Math.max(1, unit.getMaxLife())));
			final float[] bar = this.badge;
			bar[0] = inner[0];
			bar[1] = inner[1];
			bar[2] = inner[2] * share;
			bar[3] = dp(3);
			fill(batch, bar, share > 0.5f ? 0.1f : 1f, share > 0.5f ? 0.85f : 0.3f, 0.1f, 1f);
			if (unit == this.builtUnit) {
				outline(batch, inner, GOLD, dp(2));
			}
		}
		batch.setColor(Color.WHITE);
	}

	private void renderInventory(final SpriteBatch batch, final CUnit unit, final long now) {
		final CAbilityInventory inventory = unit.getInventoryData();
		if (!hasInventory(unit)) {
			return;
		}
		final int width = this.ui.inventoryWidth;
		for (int i = 0; i < ArenaHudLayout.INVENTORY_SLOTS; i++) {
			final float[] rect = this.layout.inventory[i];
			final boolean exists = (inventory != null) && (i < inventory.getItemCapacity());
			final boolean down = (this.pointerId != -1) && (this.pressed == Part.ITEM) && (this.pressedIndex == i);
			final float[] inner = this.slotInner;
			if (this.slotCell != null) {
				// The console's own cell: its backdrop with the empty-slot art, and the rim the item's icon stands in.
				final float size = 512f;
				batch.setColor(down ? this.color.set(0.7f, 0.7f, 0.7f, 1f) : Color.WHITE);
				batch.draw(this.slotCell, worldX(rect[0]), worldY(rect[1]), worldW(rect[2]), worldH(rect[3]),
						CELL_LEFT / size, (CELL_TOP + CELL_SIDE) / size, (CELL_LEFT + CELL_SIDE) / size, CELL_TOP / size);
				final float rim = rect[2] * CELL_RIM / CELL_SIDE;
				inner[0] = rect[0] + rim;
				inner[1] = rect[1] + rim;
				inner[2] = rect[2] - (2 * rim);
				inner[3] = rect[3] - (2 * rim);
				if (!exists) {
					// A slot the unit has not: the console's cover for it.
					if (this.slotFiller != null) {
						batch.setColor(Color.WHITE);
						batch.draw(this.slotFiller, worldX(inner[0]), worldY(inner[1]), worldW(inner[2]), worldH(inner[3]));
					}
					else {
						fill(batch, inner, 0f, 0f, 0f, 0.7f);
					}
				}
			}
			else {
				// The slot's frame is drawn first and the slot inside its rim: the frame's art is dark in the middle.
				final float rim = this.slotBorder != null ? dp(4) : 0;
				if (this.slotBorder != null) {
					batch.setColor(Color.WHITE);
					batch.draw(this.slotBorder, worldX(rect[0]), worldY(rect[1]), worldW(rect[2]), worldH(rect[3]));
				}
				inner[0] = rect[0] + rim;
				inner[1] = rect[1] + rim;
				inner[2] = rect[2] - (2 * rim);
				inner[3] = rect[3] - (2 * rim);
				if (this.slotFiller != null) {
					batch.setColor(exists ? Color.WHITE : this.color.set(0.45f, 0.45f, 0.45f, 0.8f));
					batch.draw(this.slotFiller, worldX(inner[0]), worldY(inner[1]), worldW(inner[2]), worldH(inner[3]));
				}
				else {
					final float shade = exists ? 0.03f : 0.25f;
					fill(batch, inner, shade, shade, shade, 0.9f);
				}
			}
			final CommandCardIcon icon = inventoryIcon(i, width);
			if (exists && (icon != null) && icon.isVisible() && (icon.getTexture() != null)
					&& !(this.carrying && (this.pressed == Part.ITEM) && (this.pressedIndex == i))) {
				batch.setColor(icon.isNotEnoughMana() ? this.color.set(0.3f, 0.5f, 1f, 1f) : Color.WHITE);
				batch.draw(icon.getTexture(), worldX(inner[0]), worldY(inner[1]), worldW(inner[2]), worldH(inner[3]));
				final float cooldown = icon.cooldownLeft(now);
				if (cooldown > 0) {
					fillSquareSweep(worldX(inner[0]), worldY(inner[1]), worldW(inner[2]), worldH(inner[3]), cooldown,
							this.color.set(0, 0, 0, 0.65f).toFloatBits());
					batch.draw(this.white, this.fan, 0, this.fan.length);
				}
				final int number = icon.getNumberOverlay();
				if (number >= 0) {
					numberBadge(batch, number, inner[0] + inner[2], inner[1], rect[3] * 0.42f);
				}
			}
			if ((this.slotCell == null) && (this.slotBorder == null)) {
				outline(batch, rect, this.color.set(0, 0, 0, 0.9f), dp(1));
			}
		}
	}

	/**
	 * The cooldown of a square button: the share of the square still to wait, clockwise from the top, as the clock of
	 * the console's buttons sweeps it. The pie's rays end on the square's edge.
	 */
	private void fillSquareSweep(final float x, final float y, final float width, final float height,
			final float share, final float colorBits) {
		final float cx = x + (width / 2);
		final float cy = y + (height / 2);
		final int segments = this.fan.length / 20;
		final double sweep = 2 * Math.PI * share;
		for (int i = 0; i < segments; i++) {
			final double a0 = (Math.PI / 2) - ((sweep * i) / segments);
			final double a1 = (Math.PI / 2) - ((sweep * (i + 1)) / segments);
			int at = i * 20;
			at = vertex(at, cx, cy, colorBits);
			at = squareVertex(at, cx, cy, width / 2, height / 2, a0, colorBits);
			at = squareVertex(at, cx, cy, width / 2, height / 2, a1, colorBits);
			squareVertex(at, cx, cy, width / 2, height / 2, a1, colorBits);
		}
	}

	private int squareVertex(final int at, final float cx, final float cy, final float halfWidth,
			final float halfHeight, final double angle, final float colorBits) {
		final float c = (float) Math.cos(angle);
		final float sn = (float) Math.sin(angle);
		final float reach = 1f / Math.max(Math.abs(c), Math.abs(sn));
		return vertex(at, cx + (c * reach * halfWidth), cy + (sn * reach * halfHeight), colorBits);
	}

	private CommandCardIcon inventoryIcon(final int slot, final int width) {
		if (width <= 0) {
			return null;
		}
		final int row = slot / width;
		final int column = slot % width;
		if (row >= this.ui.inventoryIcons.length) {
			return null;
		}
		return this.ui.inventoryIcons[row][column];
	}

	private final String[] numbers = new String[100];

	private String number(final int value) {
		if ((value < 0) || (value >= this.numbers.length)) {
			return Integer.toString(value);
		}
		String text = this.numbers[value];
		if (text == null) {
			text = Integer.toString(value);
			this.numbers[value] = text;
		}
		return text;
	}

	/** A number in the bottom right corner of a button, on the game's small plate. */
	private void numberBadge(final SpriteBatch batch, final int value, final float right, final float bottom,
			final float size) {
		final float[] box = this.badge;
		box[0] = right - size;
		box[1] = bottom;
		box[2] = size;
		box[3] = size;
		if (this.numberOverlay != null) {
			batch.setColor(Color.WHITE);
			batch.draw(this.numberOverlay, worldX(box[0]), worldY(box[1]), worldW(box[2]), worldH(box[3]));
		}
		else {
			fill(batch, box, 0, 0, 0, 0.7f);
		}
		text(batch, this.smallFont, number(value), box, Color.WHITE);
	}

	private final float[] badge = new float[4];
	private final float[] buffRect = new float[4];

	private int buffCount() {
		int count = 0;
		for (final BuffBarIcon icon : this.ui.buffBarIcons) {
			if ((icon != null) && icon.isVisible() && (icon.getTexture() != null)) {
				count++;
			}
		}
		return count;
	}

	/** Where the buff of this place in the row is, in the shared rectangle; false past the row's end. */
	private boolean buffAt(final int index, final int count) {
		final float size = this.layout.buffSize;
		final float gap = this.layout.buffGap;
		final float rowWidth = (count * size) + ((count - 1) * gap);
		this.buffRect[0] = (this.layout.buffMiddle - (rowWidth / 2)) + (index * (size + gap));
		this.buffRect[1] = this.layout.buffBottom;
		this.buffRect[2] = size;
		this.buffRect[3] = size;
		return index < count;
	}

	private void renderBuffs(final SpriteBatch batch) {
		final int count = buffCount();
		int index = 0;
		for (final BuffBarIcon icon : this.ui.buffBarIcons) {
			if ((icon == null) || !icon.isVisible() || (icon.getTexture() == null)) {
				continue;
			}
			buffAt(index++, count);
			batch.setColor(Color.WHITE);
			batch.draw(icon.getTexture(), worldX(this.buffRect[0]), worldY(this.buffRect[1]), worldW(this.buffRect[2]),
					worldH(this.buffRect[3]));
			outline(batch, this.buffRect, icon.isPositive() ? this.color.set(0.2f, 0.8f, 0.2f, 1f)
					: this.color.set(0.9f, 0.15f, 0.1f, 1f), dp(1));
		}
	}

	private void renderBlock(final SpriteBatch batch, final long now) {
		final boolean targeting = this.ui.activeCommand != null;
		if (targeting || this.attackSlot.shown) {
			renderRound(batch, this.attackSlot, this.layout.attack, now, targeting);
		}
		int last = -1;
		for (int i = 0; i < this.slots.length; i++) {
			if (this.slots[i].shown) {
				last = i;
			}
		}
		for (int i = 0; i <= last; i++) {
			// The outer arc shows only for a unit with more buttons than the inner one holds.
			if ((i >= ArenaHudLayout.INNER_SLOTS) && (last < ArenaHudLayout.INNER_SLOTS)) {
				break;
			}
			if (this.slots[i].shown) {
				renderRound(batch, this.slots[i], this.layout.abilities[i], now, false);
				final ArenaMinions.Group group = this.hasHero ? this.ui.arenaMinions().groupOf(this.slots[i].skill)
						: null;
				if (group != null) {
					// How many of the skill's minions live, at the top left: a long press and a drag orders them.
					final float[] circle = this.layout.abilities[i];
					final float size = circle[2] * 0.62f;
					numberBadge(batch, group.units.size(), (circle[0] - (circle[2] * 0.45f)) + size,
							circle[1] + (circle[2] * 0.4f), size);
				}
			}
		}
	}

	/** Whether the outer arc of spells is shown, which the minion buttons then stand clear of. */
	private boolean outerShown() {
		for (int i = ArenaHudLayout.INNER_SLOTS; i < this.slots.length; i++) {
			if (this.slots[i].shown) {
				return true;
			}
		}
		return false;
	}

	private float[] minionCircle(final int index) {
		return outerShown() ? this.layout.minionsFar[index] : this.layout.minions[index];
	}

	/** The buttons of the minions no skill made: one a unit type, shown while one of the type lives. */
	private void buildMinions() {
		final List<ArenaMinions.Group> groups = this.ui.arenaMinions().extraGroups();
		for (int i = 0; i < this.minionSlots.length; i++) {
			final Slot slot = this.minionSlots[i];
			final ArenaMinions.Group group = i < groups.size() ? groups.get(i) : null;
			final CUnit first = group == null ? null : group.first();
			if ((first == null) || !this.ui.arenaHudOn()) {
				slot.clear();
				this.minionTypes[i] = null;
				continue;
			}
			if (!group.type.equals(this.minionTypes[i]) || !slot.shown) {
				slot.clear();
				this.minionTypes[i] = group.type;
				final UnitIconUI iconUI = this.ui.war3MapViewer.getAbilityDataUI().getUnitUI(group.type);
				slot.texture = iconUI == null ? null : iconUI.getIcon();
				slot.tip = first.getUnitType().getName();
			}
			slot.shown = true;
			slot.usable = true;
			float life = 1;
			for (int u = 0; u < group.units.size(); u++) {
				final CUnit unit = group.units.get(u);
				life = Math.min(life, unit.getLife() / Math.max(1f, unit.getMaximumLife()));
			}
			this.minionLife[i] = life;
			this.minionCount[i] = group.units.size();
		}
	}

	private void renderMinions(final SpriteBatch batch, final long now) {
		for (int i = 0; i < this.minionSlots.length; i++) {
			final Slot slot = this.minionSlots[i];
			if (!slot.shown) {
				continue;
			}
			final float[] circle = minionCircle(i);
			renderRound(batch, slot, circle, now, false);
			// The weakest unit's life, as a strip at the bottom inside the ring.
			final float[] box = this.badge;
			final float w = circle[2] * 1.0f;
			box[0] = circle[0] - (w / 2);
			box[1] = circle[1] - (circle[2] * RING_INNER);
			box[2] = w;
			box[3] = circle[2] * 0.16f;
			fill(batch, box, 0, 0, 0, 0.7f);
			box[2] = w * this.minionLife[i];
			fill(batch, box, HP_COLOR.r, HP_COLOR.g, HP_COLOR.b, 1f);
			if (this.minionCount[i] > 1) {
				final float size = circle[2] * 0.62f;
				numberBadge(batch, this.minionCount[i], circle[0] + (circle[2] * 0.9f), circle[1] + (circle[2] * 0.4f),
						size);
			}
		}
	}

	/** A round button: the ring, the icon inside it, its cooldown, its level at the bottom and the learn glow. */
	private void renderRound(final SpriteBatch batch, final Slot slot, final float[] circle, final long now,
			final boolean cancel) {
		final float cx = worldX(circle[0]);
		final float cy = worldY(circle[1]);
		final float rx = worldW(circle[2]);
		final float ry = worldH(circle[2]);
		final boolean aimed = !cancel && slot.usable && (this.ui.activeCommand != null)
				&& (this.ui.activeCommand.getHandleId() == slot.abilityHandleId)
				&& (this.ui.activeCommandOrderId == slot.orderId);
		final boolean pressedNow = (this.pointerId != -1) && (this.pressed != Part.NONE)
				&& (((this.pressed == Part.ATTACK) && (slot == this.attackSlot))
						|| ((this.pressed == Part.ATTRIBUTE) && (slot == this.attributeSlot))
						|| ((this.pressed == Part.ABILITY) && (this.pressedIndex >= 0)
								&& (this.slots[this.pressedIndex] == slot))
						|| ((this.pressed == Part.MINION) && (this.pressedIndex >= 0)
								&& (this.minionSlots[this.pressedIndex] == slot)));
		if (slot.learnable) {
			final float pulse = 0.65f + (0.35f * (float) Math.sin(now / 220.0));
			additive(batch, true);
			batch.setColor(this.color.set(GOLD).mul(1, 1, 1, pulse));
			final Texture halo = this.glow != null ? this.glow : this.disc;
			batch.draw(halo, cx - (rx * 1.6f), cy - (ry * 1.6f), rx * 3.2f, ry * 3.2f);
			batch.draw(halo, cx - (rx * 1.3f), cy - (ry * 1.3f), rx * 2.6f, ry * 2.6f);
			additive(batch, false);
		}
		if (this.ring != null) {
			batch.setColor(aimed || slot.autoCast || slot.learnable ? GOLD : Color.WHITE);
			batch.draw(this.ring, cx - rx, cy - ry, 2 * rx, 2 * ry);
		}
		else {
			batch.setColor(0.05f, 0.05f, 0.05f, 0.85f);
			batch.draw(this.disc, cx - rx, cy - ry, 2 * rx, 2 * ry);
		}
		final Texture texture = cancel ? this.cancelIcon
				: (slot == this.attackSlot) && (slot.texture == null) ? this.attackIcon : slot.texture;
		if (texture != null) {
			final float inner = ry * RING_INNER;
			final boolean dim = !cancel && (slot.skill != null) && (slot.level == 0) && !slot.learnable;
			final float shade = pressedNow ? 0.7f : 1f;
			final Color tint = dim ? this.color.set(0.35f * shade, 0.35f * shade, 0.35f * shade, 1f)
					: slot.notEnoughMana ? this.color.set(0.3f * shade, 0.5f * shade, 1f * shade, 1f)
							: this.color.set(shade, shade, shade, 1f);
			ThumbRingView.fillFan(this.fan, cx, cy, inner, tint.toFloatBits(), ICON_USED);
			stretchFan(cx, cy, rx / ry);
			batch.draw(texture, this.fan, 0, this.fan.length);
			if (!cancel) {
				final float cooldown = slot.cooldownLeft(now);
				if (cooldown > 0) {
					fillPie(cx, cy, inner, rx / ry, cooldown, this.color.set(0, 0, 0, 0.65f).toFloatBits());
					batch.draw(this.white, this.fan, 0, this.fan.length);
				}
			}
		}
		if (!cancel && (slot.levelText != null)) {
			// The level stands at the bottom inside the ring, on a dark strip.
			final float h = circle[2] * 0.36f;
			final float w = circle[2] * 1.0f;
			final float[] box = this.badge;
			box[0] = circle[0] - (w / 2);
			box[1] = circle[1] - (circle[2] * RING_INNER);
			box[2] = w;
			box[3] = h;
			fill(batch, box, 0, 0, 0, 0.6f);
			text(batch, this.smallFont, slot.levelText, box, slot.level >= slot.maxLevel ? GOLD : Color.WHITE);
		}
		if (slot.learnable) {
			final float size = circle[2] * 0.5f;
			final float px = circle[0] + (circle[2] * 0.74f) - (size / 2);
			final float py = circle[1] + (circle[2] * 0.74f) - (size / 2);
			batch.setColor(Color.WHITE);
			batch.draw(this.plus, worldX(px), worldY(py), worldW(size), worldH(size));
		}
		batch.setColor(Color.WHITE);
	}

	/** Makes a fan drawn round (cx, cy) wider by the factor, so circles stay round on a stretched interface. */
	private void stretchFan(final float cx, final float cy, final float factor) {
		if (Math.abs(factor - 1) < 1e-3f) {
			return;
		}
		for (int i = 0; i < this.fan.length; i += 5) {
			this.fan[i] = cx + ((this.fan[i] - cx) * factor);
		}
	}

	/** A pie of the share of a circle, clockwise from the top, as the fan of quads the batch draws. */
	private void fillPie(final float cx, final float cy, final float radius, final float stretch, final float share,
			final float colorBits) {
		final int segments = this.fan.length / 20;
		final double sweep = 2 * Math.PI * share;
		for (int i = 0; i < segments; i++) {
			final double a0 = (Math.PI / 2) - ((sweep * i) / segments);
			final double a1 = (Math.PI / 2) - ((sweep * (i + 1)) / segments);
			int at = i * 20;
			at = vertex(at, cx, cy, colorBits);
			at = vertex(at, cx + ((float) Math.cos(a0) * radius * stretch), cy + ((float) Math.sin(a0) * radius),
					colorBits);
			at = vertex(at, cx + ((float) Math.cos(a1) * radius * stretch), cy + ((float) Math.sin(a1) * radius),
					colorBits);
			vertex(at, cx + ((float) Math.cos(a1) * radius * stretch), cy + ((float) Math.sin(a1) * radius), colorBits);
		}
	}

	private int vertex(final int at, final float x, final float y, final float colorBits) {
		this.fan[at] = x;
		this.fan[at + 1] = y;
		this.fan[at + 2] = colorBits;
		this.fan[at + 3] = 0.5f;
		this.fan[at + 4] = 0.5f;
		return at + 5;
	}

	private void additive(final SpriteBatch batch, final boolean on) {
		if (on) {
			batch.setBlendFunction(GL20.GL_SRC_ALPHA, GL20.GL_ONE);
		}
		else {
			batch.setBlendFunction(GL20.GL_SRC_ALPHA, GL20.GL_ONE_MINUS_SRC_ALPHA);
		}
	}

	private static final int RADIUS_SEGMENTS = 72;

	/**
	 * The circle Attack searches in, on the ground round the unit: shown while Attack is held and for a moment after a
	 * tap as a thin line like the stick's edge, as the camera sees the ground.
	 */
	private void renderAttackRadius(final SpriteBatch batch, final CUnit unit, final long now) {
		final boolean flash = (now - this.attackFlashMillis) < ATTACK_FLASH_MILLIS;
		if ((unit == null) || !(this.attackHeld || flash) || (this.white == null)) {
			return;
		}
		final float alpha = this.attackHeld ? 0.85f : 0.85f * (1 - ((now - this.attackFlashMillis) / (float) ATTACK_FLASH_MILLIS));
		final float radius = ArenaAttackPick.radius(MeleeUI.arenaAttackRange(unit));
		final float z = this.ui.war3MapViewer.terrain.getGroundHeight(unit.getX(), unit.getY());
		final float cx = project(unit.getX(), unit.getY(), z, 0);
		final float cy = this.point.y;
		// The ring is drawn from three projected points, which holds only near the middle of the view; a hero off the
		// screen gets no ring rather than a stretched one.
		final Viewport viewport = this.ui.uiViewport;
		if ((cx < 0) || (cy < 0) || (cx > viewport.getWorldWidth()) || (cy > viewport.getWorldHeight())) {
			return;
		}
		final float ex = project(unit.getX() + radius, unit.getY(), z, 0);
		final float ey = this.point.y;
		project(unit.getX(), unit.getY() + radius, z, 0);
		final float nx = this.point.x;
		final float ny = this.point.y;
		if (this.attackRing != null) {
			// The game's own selection circle, its square laid on the ground parallelogram of the radius so the
			// round picture becomes the same ellipse the camera sees.
			final float ax = ex - cx;
			final float ay = ey - cy;
			final float bx = nx - cx;
			final float by = ny - cy;
			final float bits = this.color.set(GOLD).mul(1, 1, 1, alpha).toFloatBits();
			final float[] q = this.ringQuad;
			putRingVertex(q, 0, cx - ax - bx, cy - ay - by, bits, 0, 1);
			putRingVertex(q, 5, cx + ax - bx, cy + ay - by, bits, 1, 1);
			putRingVertex(q, 10, cx + ax + bx, cy + ay + by, bits, 1, 0);
			putRingVertex(q, 15, cx - ax + bx, cy - ay + by, bits, 0, 0);
			batch.draw(this.attackRing, q, 0, q.length);
			batch.setColor(Color.WHITE);
			return;
		}
		// A soft wide line under a sharp thin one, both of a constant width on the screen.
		final float soft = this.color.set(GOLD).mul(1, 1, 1, alpha * 0.3f).toFloatBits();
		ellipseLine(cx, cy, ex - cx, ey - cy, nx - cx, ny - cy, worldH(dp(6)), soft);
		batch.draw(this.white, this.radiusQuads, 0, this.radiusQuads.length);
		final float sharp = this.color.set(GOLD).mul(1, 1, 1, alpha).toFloatBits();
		ellipseLine(cx, cy, ex - cx, ey - cy, nx - cx, ny - cy, worldH(dp(2)), sharp);
		batch.draw(this.white, this.radiusQuads, 0, this.radiusQuads.length);
		batch.setColor(Color.WHITE);
	}

	private static void putRingVertex(final float[] out, final int at, final float x, final float y,
			final float colorBits, final float u, final float v) {
		out[at] = x;
		out[at + 1] = y;
		out[at + 2] = colorBits;
		out[at + 3] = u;
		out[at + 4] = v;
	}

	/**
	 * The quads of a line of this width along the ellipse round (cx, cy) whose half axes are the two vectors, the
	 * ground circle as the camera sees it.
	 */
	private void ellipseLine(final float cx, final float cy, final float ax, final float ay, final float bx,
			final float by, final float width, final float colorBits) {
		final float half = width / 2;
		for (int i = 0; i < RADIUS_SEGMENTS; i++) {
			final double a0 = (2 * Math.PI * i) / RADIUS_SEGMENTS;
			final double a1 = (2 * Math.PI * (i + 1)) / RADIUS_SEGMENTS;
			int at = i * 20;
			at = edgeVertex(at, cx, cy, ax, ay, bx, by, a0, -half, colorBits);
			at = edgeVertex(at, cx, cy, ax, ay, bx, by, a0, half, colorBits);
			at = edgeVertex(at, cx, cy, ax, ay, bx, by, a1, half, colorBits);
			edgeVertex(at, cx, cy, ax, ay, bx, by, a1, -half, colorBits);
		}
	}

	private int edgeVertex(final int at, final float cx, final float cy, final float ax, final float ay, final float bx,
			final float by, final double angle, final float offset, final float colorBits) {
		final float cos = (float) Math.cos(angle);
		final float sin = (float) Math.sin(angle);
		final float px = (ax * cos) + (bx * sin);
		final float py = (ay * cos) + (by * sin);
		// Out along the ellipse's normal, the tangent turned a quarter.
		final float tx = (-ax * sin) + (bx * cos);
		final float ty = (-ay * sin) + (by * cos);
		final float length = Math.max(1e-6f, (float) Math.hypot(tx, ty));
		final float[] out = this.radiusQuads;
		out[at] = cx + px + ((ty / length) * offset);
		out[at + 1] = cy + py - ((tx / length) * offset);
		out[at + 2] = colorBits;
		out[at + 3] = 0.5f;
		out[at + 4] = 0.5f;
		return at + 5;
	}

	/** The interface world point of a map point; the y stays in {@link #point}. */
	private float project(final float x, final float y, final float z, final int unused) {
		this.worldPoint.set(x, y, z);
		this.ui.war3MapViewer.worldScene.camera.worldToScreen(this.point, this.worldPoint);
		this.ui.uiViewport.unproject(this.point);
		return this.point.x;
	}

	private final float[] tipRect = new float[4];
	private String tipTitle;
	private String tipBody;

	private void renderTip(final SpriteBatch batch) {
		if ((this.tipTitle == null) && (this.tipBody == null)) {
			return;
		}
		final float width = dp(this.layout.tablet ? 360 : 300);
		final String title = this.tipTitle == null ? "" : ArenaRecipes.plain(this.tipTitle);
		final String body = this.tipBody == null ? "" : ArenaRecipes.plain(this.tipBody);
		final float pad = dp(8);
		this.glyphs.setText(this.tipFont, body, Color.WHITE, worldW(width - (2 * pad)), Align.left, true);
		final float bodyHeight = this.glyphs.height / Math.max(1e-6f, worldH(1));
		final float titleHeight = this.tipFont.getLineHeight() / Math.max(1e-6f, worldH(1));
		final float height = bodyHeight + titleHeight + (3 * pad);
		// Above the console, at the middle of the screen, so the thumb does not cover it.
		this.tipRect[0] = Math.min(this.layout.width - width - dp(8), Math.max(dp(8), (this.layout.width - width) / 2));
		this.tipRect[1] = this.layout.buffBottom + this.layout.buffSize + dp(10);
		this.tipRect[2] = width;
		this.tipRect[3] = height;
		if (this.tipBackground != null) {
			batch.setColor(0.6f, 0.6f, 0.6f, 0.95f);
			batch.draw(this.tipBackground, worldX(this.tipRect[0]), worldY(this.tipRect[1]), worldW(width),
					worldH(height));
		}
		else {
			fill(batch, this.tipRect, 0, 0, 0, 0.85f);
		}
		outline(batch, this.tipRect, GOLD, dp(1));
		this.tipFont.setColor(GOLD);
		this.tipFont.draw(batch, title, worldX(this.tipRect[0] + pad), worldY((this.tipRect[1] + height) - pad));
		this.tipFont.setColor(Color.WHITE);
		this.tipFont.draw(batch, body, worldX(this.tipRect[0] + pad),
				worldY((this.tipRect[1] + height) - pad - titleHeight - (pad / 2)), worldW(width - (2 * pad)),
				Align.left, true);
	}

	void fill(final SpriteBatch batch, final float[] rect, final float r, final float g, final float b,
			final float a) {
		batch.setColor(r, g, b, a);
		batch.draw(this.white, worldX(rect[0]), worldY(rect[1]), worldW(rect[2]), worldH(rect[3]));
		batch.setColor(Color.WHITE);
	}

	void outline(final SpriteBatch batch, final float[] rect, final Color lineColor, final float thickness) {
		batch.setColor(lineColor);
		final float x = worldX(rect[0]);
		final float y = worldY(rect[1]);
		final float w = worldW(rect[2]);
		final float h = worldH(rect[3]);
		final float tx = worldW(thickness);
		final float ty = worldH(thickness);
		batch.draw(this.white, x, y, w, ty);
		batch.draw(this.white, x, (y + h) - ty, w, ty);
		batch.draw(this.white, x, y, tx, h);
		batch.draw(this.white, (x + w) - tx, y, tx, h);
		batch.setColor(Color.WHITE);
	}

	void text(final SpriteBatch batch, final BitmapFont font, final String value, final float[] rect,
			final Color textColor) {
		if ((value == null) || (font == null)) {
			return;
		}
		this.glyphs.setText(font, value);
		font.setColor(0, 0, 0, 1);
		final float x = worldX(rect[0]) + ((worldW(rect[2]) - this.glyphs.width) / 2);
		final float y = worldY(rect[1]) + ((worldH(rect[3]) + this.glyphs.height) / 2);
		font.draw(batch, value, x + worldW(dp(1)), y - worldH(dp(1)));
		font.setColor(textColor);
		font.draw(batch, value, x, y);
		font.setColor(Color.WHITE);
	}

	BitmapFont smallFont() {
		return this.smallFont;
	}

	BitmapFont barFont() {
		return this.barFont;
	}

	BitmapFont tipFont() {
		return this.tipFont;
	}

	// ---- fingers

	/** What of the console lies under the console pixel, with the index of the slot in {@link #hitIndex}. */
	Part partAt(final float x, final float y) {
		this.hitIndex = -1;
		final float slack = dp(4);
		if (!this.gridMode && (this.attackSlot.shown || (this.ui.activeCommand != null))
				&& ArenaHudLayout.insideCircle(this.layout.attack, x, y, slack)) {
			return Part.ATTACK;
		}
		if (this.gridMode) {
			for (int i = 0; i < this.layout.grid.length; i++) {
				final CommandCardIcon icon = gridIcon(i);
				if ((icon != null) && icon.isVisible() && (icon.getTexture() != null)
						&& ArenaHudLayout.inside(this.layout.grid[i], x, y)) {
					this.hitIndex = i;
					return Part.GRID;
				}
			}
		}
		for (int i = 0; i < this.slots.length; i++) {
			if (this.slots[i].shown && ArenaHudLayout.insideCircle(this.layout.abilities[i], x, y, slack)) {
				this.hitIndex = i;
				return Part.ABILITY;
			}
		}
		if (this.attributeSlot.shown && ArenaHudLayout.insideCircle(this.layout.attribute, x, y, slack)) {
			return Part.ATTRIBUTE;
		}
		if (!this.gridMode) {
			for (int i = 0; i < this.minionSlots.length; i++) {
				if (this.minionSlots[i].shown && ArenaHudLayout.insideCircle(minionCircle(i), x, y, slack)) {
					this.hitIndex = i;
					return Part.MINION;
				}
			}
		}
		if (this.builtUnit == null) {
			return Part.NONE;
		}
		for (int i = 0; (i < ArenaHudLayout.INVENTORY_SLOTS) && hasInventory(this.builtUnit); i++) {
			if (ArenaHudLayout.inside(this.layout.inventory[i], x, y)) {
				this.hitIndex = i;
				return Part.ITEM;
			}
		}
		final int selectedCount = this.ui.selectedUnits.size();
		if (selectedCount > 1) {
			final int slots = Math.min(selectedCount, ArenaHudLayout.ROW_SLOTS);
			for (int i = 0; i < slots; i++) {
				if (ArenaHudLayout.inside(this.layout.row[i], x, y)) {
					this.hitIndex = i;
					return Part.ROW;
				}
			}
		}
		final int count = buffCount();
		for (int i = 0; i < count; i++) {
			buffAt(i, count);
			if (ArenaHudLayout.inside(this.buffRect, x, y)) {
				this.hitIndex = i;
				return Part.BUFF;
			}
		}
		if (ArenaHudLayout.inside(this.layout.portrait, x, y) || ArenaHudLayout.inside(this.layout.hp, x, y)
				|| ArenaHudLayout.inside(this.layout.mana, x, y) || ArenaHudLayout.inside(this.layout.xp, x, y)) {
			return Part.PORTRAIT;
		}
		return Part.NONE;
	}

	private int hitIndex = -1;

	/** Whether the console takes the point, in window pixels with y down; the world gets the others. */
	boolean covers(final int screenX, final int screenY) {
		final float x = localX(screenX);
		final float y = localY(screenY);
		return this.window.covers(x, y) || (partAt(x, y) != Part.NONE);
	}

	/**
	 * A finger's event in window pixels with y down.
	 *
	 * @return whether the console takes it (a press on one of its parts, and everything after of that finger)
	 */
	boolean pointer(final PointerEvent.Action action, final int pointer, final float screenX, final float screenY,
			final long time) {
		final float x = localX(screenX);
		final float y = localY(screenY);
		switch (action) {
		case DOWN: {
			if (this.pointerId != -1) {
				return false;
			}
			if (this.window.isOpen() && this.window.down(x, y)) {
				this.pointerId = pointer;
				this.pressed = Part.WINDOW;
				return true;
			}
			final Part part = partAt(x, y);
			if (part == Part.NONE) {
				return false;
			}
			this.pointerId = pointer;
			this.pressed = part;
			this.pressedIndex = this.hitIndex;
			// The long-press timer runs on the frame clock; the event time of a finger has the platform's own base.
			this.downMillis = TimeUtils.millis();
			this.downX = x;
			this.downY = y;
			this.carrying = false;
			this.tipShown = false;
			this.attackPress = (part == Part.ATTACK) && (this.ui.activeCommand == null) && !bigIsCommand();
			if (this.attackPress) {
				this.aim = null;
				if (this.attackButton.down(time) == ArenaAttackButton.Act.STOP) {
					this.ui.arenaHudStop();
				}
				else {
					this.attackHeld = true;
				}
			}
			return true;
		}
		case MOVE:
			if (pointer != this.pointerId) {
				return false;
			}
			if (this.pressed == Part.WINDOW) {
				this.window.drag(x, y);
				return true;
			}
			if (!this.minionAim && this.tipShown && !onPressed(x, y) && startMinionAim()) {
				this.tipShown = false;
			}
			if (this.minionAim) {
				this.aimX = x;
				this.aimY = y;
				this.aim = this.ui.arenaMinionAimAt(Math.round(screenX), Math.round(screenY - aimLift()));
				return true;
			}
			if (this.attackPress) {
				this.attackButton.move(onAttack(x, y));
				if (this.attackButton.aiming()) {
					this.aimX = x;
					this.aimY = y;
					this.aim = this.ui.arenaHudAimAt(Math.round(screenX), Math.round(screenY - aimLift()));
				}
				return true;
			}
			if ((this.pressed == Part.ITEM) && !this.carrying && (Math.hypot(x - this.downX, y - this.downY) > dp(SLOP_DP))) {
				final CommandCardIcon icon = inventoryIcon(this.pressedIndex, this.ui.inventoryWidth);
				if ((icon != null) && icon.isVisible() && icon.isAutoCastCapable() && (this.ui.draggingItem == null)) {
					// A drag lifts the item, as a right click on the classic slot does.
					icon.onClick(com.badlogic.gdx.Input.Buttons.RIGHT);
					this.carrying = this.ui.draggingItem != null;
				}
			}
			return true;
		case UP:
		case CANCEL: {
			if (pointer != this.pointerId) {
				return false;
			}
			final Part part = this.pressed;
			final int index = this.pressedIndex;
			final boolean wasTip = this.tipShown;
			this.pointerId = -1;
			this.pressed = Part.NONE;
			this.pressedIndex = -1;
			this.tipShown = false;
			if (this.minionAim) {
				final ArenaMinions.Group group = aimedGroup();
				this.minionAim = false;
				this.aimSkill = null;
				this.aimType = null;
				this.aim = null;
				// Let go back on the button it came from, the drag is called off.
				if ((action == PointerEvent.Action.UP) && !((partAt(x, y) == part) && (this.hitIndex == index))) {
					this.ui.arenaMinionCommand(group, Math.round(screenX), Math.round(screenY - aimLift()));
				}
				return true;
			}
			if ((part == Part.ATTACK) && this.attackPress) {
				this.attackHeld = false;
				this.attackFlashMillis = TimeUtils.millis();
			}
			if (this.attackPress) {
				this.attackPress = false;
				if (action == PointerEvent.Action.CANCEL) {
					this.attackButton.cancel();
					return true;
				}
				switch (this.attackButton.up(time, onAttack(x, y))) {
				case ATTACK:
					this.ui.arenaHudAttack();
					break;
				case AIM:
					this.ui.arenaHudAim(Math.round(screenX), Math.round(screenY - aimLift()));
					break;
				default:
					break;
				}
				this.aim = null;
				return true;
			}
			if (part == Part.WINDOW) {
				if (action == PointerEvent.Action.UP) {
					this.window.up(x, y);
				}
				return true;
			}
			if (action == PointerEvent.Action.CANCEL) {
				this.carrying = false;
				return true;
			}
			if (this.carrying) {
				this.carrying = false;
				final Part over = partAt(x, y);
				if (over == Part.ITEM) {
					final CommandCardIcon target = inventoryIcon(this.hitIndex, this.ui.inventoryWidth);
					if (target != null) {
						target.onClick(com.badlogic.gdx.Input.Buttons.RIGHT);
					}
				}
				else if (over == Part.NONE) {
					this.ui.arenaHudDropCarried(Math.round(screenX), Math.round(screenY));
				}
				return true;
			}
			if (wasTip) {
				return true;
			}
			final boolean stillOn = (partAt(x, y) == part) && (this.hitIndex == index);
			if (stillOn) {
				tap(part, index, x, y);
			}
			return true;
		}
		default:
			return false;
		}
	}

	/** The aim mark stands this far above the finger, so the finger does not hide it; it aims there, not under it. */
	private float aimLift() {
		return dp(this.layout.tablet ? 56 : 44);
	}

	private boolean onAttack(final float x, final float y) {
		return ArenaHudLayout.insideCircle(this.layout.attack, x, y, dp(4));
	}

	/** On every frame: a finger held long on a part shows its tip, and lets go of the press. */
	void update(final long now) {
		if ((this.pointerId == -1) || this.tipShown || this.carrying || this.minionAim || (this.pressed == Part.WINDOW)
				|| ((this.pressed == Part.ATTACK) && this.attackPress)) {
			return;
		}
		if ((now - this.downMillis) >= LONG_PRESS_MILLIS) {
			this.tipShown = tip(this.pressed, this.pressedIndex);
		}
	}

	private boolean tip(final Part part, final int index) {
		switch (part) {
		case ABILITY:
		case ATTRIBUTE: {
			final Slot slot = part == Part.ATTRIBUTE ? this.attributeSlot : this.slots[index];
			final boolean learn = slot.learnable || (slot.level == 0);
			this.tipTitle = learn && (slot.learnTip != null) ? slot.learnTip : slot.tip;
			this.tipBody = learn && (slot.learnUberTip != null) ? slot.learnUberTip : slot.uberTip;
			return true;
		}
		case ATTACK:
			this.tipTitle = this.attackSlot.tip;
			this.tipBody = this.attackSlot.uberTip;
			return this.tipTitle != null;
		case MINION:
			this.tipTitle = this.minionSlots[index].tip;
			this.tipBody = null;
			return this.minionSlots[index].shown;
		case GRID: {
			final CommandCardIcon icon = gridIcon(index);
			if ((icon == null) || !icon.isVisible()) {
				return false;
			}
			this.tipTitle = icon.getToolTip();
			this.tipBody = icon.getUberTip();
			return true;
		}
		case ITEM: {
			final CommandCardIcon icon = inventoryIcon(index, this.ui.inventoryWidth);
			if ((icon == null) || !icon.isVisible()) {
				return false;
			}
			this.tipTitle = icon.getToolTip();
			this.tipBody = icon.getUberTip();
			return true;
		}
		case BUFF: {
			int seen = 0;
			for (final BuffBarIcon icon : this.ui.buffBarIcons) {
				if ((icon == null) || !icon.isVisible() || (icon.getTexture() == null)) {
					continue;
				}
				if (seen++ == index) {
					this.tipTitle = icon.getToolTip();
					this.tipBody = icon.getUberTip();
					return true;
				}
			}
			return false;
		}
		default:
			return false;
		}
	}

	private void tap(final Part part, final int index, final float x, final float y) {
		switch (part) {
		case ATTACK:
			if (this.ui.activeCommand != null) {
				// Aiming a spell, the big button is Cancel.
				this.ui.commands.openMenu(this.ui.commands.getSubMenuOrderId());
			}
			else if (bigIsCommand()) {
				press(this.attackSlot, this.layout.attack, x, y);
			}
			break;
		case GRID: {
			final CommandCardIcon icon = gridIcon(index);
			if ((icon != null) && icon.isVisible()) {
				icon.onClick(com.badlogic.gdx.Input.Buttons.LEFT);
			}
			break;
		}
		case ROW: {
			final List<RenderUnit> selected = this.ui.selectedUnits;
			final int count = selected.size();
			if (index < rowUnits(count)) {
				this.ui.arenaHudSelectOnly(selected.get((this.rowOffset + index) % count).getSimulationUnit());
			}
			else if (count > rowUnits(count)) {
				// The "+N" square brings the next units into the row.
				this.rowOffset = (this.rowOffset + rowUnits(count)) % count;
			}
			break;
		}
		case ABILITY:
			press(this.slots[index], this.layout.abilities[index], x, y);
			break;
		case ATTRIBUTE:
			press(this.attributeSlot, this.layout.attribute, x, y);
			break;
		case MINION:
			this.ui.arenaHudSelectGroup(this.ui.arenaMinions().extraGroupOf(this.minionTypes[index]));
			break;
		case ITEM: {
			final CommandCardIcon icon = inventoryIcon(index, this.ui.inventoryWidth);
			if ((icon != null) && icon.isVisible()) {
				icon.onClick(com.badlogic.gdx.Input.Buttons.LEFT);
			}
			break;
		}
		case PORTRAIT:
			this.ui.arenaHudPortraitTapped();
			break;
		default:
			break;
		}
	}

	/**
	 * A tap on a round button: one that glows learns its skill (the order the learn menu's button gives), another acts
	 * as its card button does, which for a spell that needs a target starts aiming it. A skill already learned still
	 * casts while it glows; only its plus, at the top right, learns the next level.
	 */
	private void press(final Slot slot, final float[] circle, final float x, final float y) {
		if (slot.learnable && (slot.skill != null) && (!slot.usable || onPlus(circle, x, y))) {
			final CUnit unit = this.builtUnit;
			final CAbilityHero hero = unit == null ? null : unit.getHeroData();
			if (hero != null) {
				this.ui.commands.onClick(hero.getHandleId(), slot.skill.getValue(), false);
			}
			return;
		}
		if (!slot.usable || (slot.orderId == 0)) {
			return;
		}
		this.ui.commands.onClick(slot.abilityHandleId, slot.orderId, false);
	}

	static boolean onPlus(final float[] circle, final float x, final float y) {
		return (x >= (circle[0] + (circle[2] * 0.2f))) && (y >= (circle[1] + (circle[2] * 0.2f)));
	}

	/** Lets go of a finger held on the console, as when the scheme is left. */
	void cancelPointer() {
		this.pointerId = -1;
		this.pressed = Part.NONE;
		this.pressedIndex = -1;
		this.tipShown = false;
		this.attackHeld = false;
		this.carrying = false;
		this.attackPress = false;
		this.attackButton.cancel();
		this.aim = null;
		this.minionAim = false;
		this.aimSkill = null;
		this.aimType = null;
	}

	/** Whether the finger is still on the button it pressed. */
	private boolean onPressed(final float x, final float y) {
		final int index = this.pressedIndex;
		switch (this.pressed) {
		case ABILITY:
			return (index >= 0) && ArenaHudLayout.insideCircle(this.layout.abilities[index], x, y, dp(4));
		case MINION:
			return (index >= 0) && ArenaHudLayout.insideCircle(minionCircle(index), x, y, dp(4));
		default:
			return true;
		}
	}

	/**
	 * A finger held long on a skill that made living minions, or on a minion's button, then dragged off it: from now
	 * on it aims an order for those minions, which letting go gives.
	 */
	private boolean startMinionAim() {
		final int index = this.pressedIndex;
		if ((this.pressed == Part.ABILITY) && (index >= 0) && this.hasHero
				&& (this.ui.arenaMinions().groupOf(this.slots[index].skill) != null)) {
			this.aimSkill = this.slots[index].skill;
			this.aimType = null;
		}
		else if ((this.pressed == Part.MINION) && (index >= 0) && (this.minionTypes[index] != null)) {
			this.aimSkill = null;
			this.aimType = this.minionTypes[index];
		}
		else {
			return false;
		}
		this.minionAim = true;
		return true;
	}

	/** The minions the drag orders, looked up again, since the groups are rebuilt as the minions think. */
	private ArenaMinions.Group aimedGroup() {
		final ArenaMinions minions = this.ui.arenaMinions();
		return this.aimSkill != null ? minions.groupOf(this.aimSkill) : minions.extraGroupOf(this.aimType);
	}

	/** For tests and the layout editor: the slots as last built. */
	Slot slot(final int index) {
		return this.slots[index];
	}

	Slot attributeSlot() {
		return this.attributeSlot;
	}

	boolean attackHeld() {
		return this.attackHeld;
	}
}
