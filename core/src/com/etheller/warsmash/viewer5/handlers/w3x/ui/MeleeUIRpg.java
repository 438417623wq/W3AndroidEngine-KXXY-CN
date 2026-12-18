package com.etheller.warsmash.viewer5.handlers.w3x.ui;

import com.etheller.warsmash.launcher.KxRuntime;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.Input;
import com.badlogic.gdx.Preferences;
import com.etheller.warsmash.viewer5.handlers.w3x.simulation.CRpgRecall;
import com.etheller.warsmash.viewer5.handlers.w3x.simulation.CReleaseCheats;
import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.Pixmap;
import com.badlogic.gdx.graphics.Texture;
import com.badlogic.gdx.graphics.g2d.BitmapFont;
import com.badlogic.gdx.graphics.g2d.GlyphLayout;
import com.badlogic.gdx.graphics.g2d.SpriteBatch;
import com.badlogic.gdx.graphics.g2d.TextureRegion;
import com.badlogic.gdx.graphics.glutils.ShaderProgram;
import com.badlogic.gdx.math.Matrix4;
import com.badlogic.gdx.math.Vector2;
import com.etheller.warsmash.input.touch.RpgHudLayout;
import com.etheller.warsmash.input.touch.RpgControls;
import com.etheller.warsmash.input.touch.RpgHealthBarPalette;
import com.etheller.warsmash.input.touch.RtsOverlayState;
import com.etheller.warsmash.launcher.ButtonFlash;
import com.etheller.warsmash.util.War3ID;
import com.etheller.warsmash.util.WarsmashConstants;
import com.etheller.warsmash.viewer5.handlers.w3x.camera.GameCameraManager;
import com.etheller.warsmash.viewer5.handlers.w3x.rendersim.RenderUnit;
import com.etheller.warsmash.viewer5.handlers.w3x.rendersim.RenderWidget;
import com.etheller.warsmash.viewer5.handlers.w3x.rendersim.ability.AbilityDataUI;
import com.etheller.warsmash.viewer5.handlers.w3x.rendersim.ability.AbilityUI;
import com.etheller.warsmash.viewer5.handlers.w3x.rendersim.ability.BuffUI;
import com.etheller.warsmash.viewer5.handlers.w3x.rendersim.ability.IconUI;
import com.etheller.warsmash.viewer5.handlers.w3x.rendersim.ability.ItemUI;
import com.etheller.warsmash.viewer5.handlers.w3x.rendersim.ability.UnitIconUI;
import com.etheller.warsmash.viewer5.handlers.w3x.simulation.CDestructable;
import com.etheller.warsmash.viewer5.handlers.w3x.simulation.CGameplayConstants;
import com.etheller.warsmash.viewer5.handlers.w3x.simulation.CItem;
import com.etheller.warsmash.viewer5.handlers.w3x.simulation.CSimulation;
import com.etheller.warsmash.viewer5.handlers.w3x.simulation.CUnit;
import com.etheller.warsmash.viewer5.handlers.w3x.simulation.CUnitClassification;
import com.etheller.warsmash.viewer5.handlers.w3x.simulation.CWidget;
import com.etheller.warsmash.viewer5.handlers.w3x.simulation.abilities.CAbility;
import com.etheller.warsmash.viewer5.handlers.w3x.simulation.abilities.CAbilityCategory;
import com.etheller.warsmash.viewer5.handlers.w3x.simulation.abilities.CAbilityAttack;
import com.etheller.warsmash.viewer5.handlers.w3x.simulation.abilities.CAbilityMove;
import com.etheller.warsmash.viewer5.handlers.w3x.simulation.abilities.COrderButton;
import com.etheller.warsmash.viewer5.handlers.w3x.simulation.abilities.combat.CAbilityColdArrows;
import com.etheller.warsmash.viewer5.handlers.w3x.simulation.abilities.generic.CBuff;
import com.etheller.warsmash.viewer5.handlers.w3x.simulation.abilities.generic.CLevelingAbility;
import com.etheller.warsmash.viewer5.handlers.w3x.simulation.abilities.generic.GenericSingleIconActiveAbility;
import com.etheller.warsmash.viewer5.handlers.w3x.simulation.abilities.hero.CAbilityHero;
import com.etheller.warsmash.viewer5.handlers.w3x.simulation.abilities.hero.CPrimaryAttribute;
import com.etheller.warsmash.viewer5.handlers.w3x.simulation.abilities.inventory.CAbilityInventory;
import com.etheller.warsmash.viewer5.handlers.w3x.simulation.abilities.item.shop.CAbilityNeutralBuilding;
import com.etheller.warsmash.viewer5.handlers.w3x.simulation.abilities.item.shop.CAbilitySellItems;
import com.etheller.warsmash.viewer5.handlers.w3x.simulation.abilities.item.shop.CAbilitySellUnits;
import com.etheller.warsmash.viewer5.handlers.w3x.simulation.abilities.jass.CAbilityJass;
import com.etheller.warsmash.viewer5.handlers.w3x.simulation.abilities.neutral.CAbilityWayGate;
import com.etheller.warsmash.viewer5.handlers.w3x.simulation.abilities.targeting.AbilityPointTarget;
import com.etheller.warsmash.viewer5.handlers.w3x.simulation.abilities.targeting.AbilityTargetVisitor;
import com.etheller.warsmash.viewer5.handlers.w3x.simulation.abilities.types.CAbilityType;
import com.etheller.warsmash.viewer5.handlers.w3x.simulation.abilitybuilder.ability.AbilityBuilderActiveAbility;
import com.etheller.warsmash.viewer5.handlers.w3x.simulation.behaviors.CBehavior;
import com.etheller.warsmash.viewer5.handlers.w3x.simulation.behaviors.CBehaviorAttack;
import com.etheller.warsmash.viewer5.handlers.w3x.simulation.behaviors.CBehaviorAttackMove;
import com.etheller.warsmash.viewer5.handlers.w3x.simulation.behaviors.CBehaviorMove;
import com.etheller.warsmash.viewer5.handlers.w3x.simulation.behaviors.CBehaviorRpgApproach;
import com.etheller.warsmash.viewer5.handlers.w3x.simulation.behaviors.CBehaviorRpgIdle;
import com.etheller.warsmash.viewer5.handlers.w3x.simulation.behaviors.CBehaviorCategory;
import com.etheller.warsmash.viewer5.handlers.w3x.simulation.combat.CDefenseType;
import com.etheller.warsmash.viewer5.handlers.w3x.simulation.combat.attacks.CUnitAttack;
import com.etheller.warsmash.viewer5.handlers.w3x.simulation.orders.OrderIds;
import com.etheller.warsmash.viewer5.handlers.w3x.simulation.players.CAllianceType;
import com.etheller.warsmash.viewer5.handlers.w3x.simulation.util.BooleanAbilityTargetCheckReceiver;
import com.etheller.warsmash.viewer5.handlers.w3x.simulation.util.BooleanAbilityActivationReceiver;
import com.etheller.warsmash.viewer5.handlers.w3x.simulation.util.CWidgetAbilityTargetCheckReceiver;

/**
 * RPG control scheme ({@link com.etheller.warsmash.input.touch.ControlScheme#RPG}) — V3 mobile RPG HUD & controller:
 * <ul>
 * <li>Separate translucent top pills (Quests/Allies/Chat/Zoom, Gold/Lumber/Food, Board/Menu) leaving center vision
 * completely unobstructed;</li>
 * <li>Collapsible right-side 2×3 quick-cast inventory + Hero/Warehouse bag switch + fixed {@code CAbilityInventory}
 * smart-order item pickup & loot list;</li>
 * <li>circular icon shader ({@code roundShader} with clockwise cooldown sweep, zero inner squares), generous
 * radial skill spacing around the primary Attack orb, live ground {@link MobileAimShape} drag-aiming with {@code X}
 * cancel, and attack drag-target lock;</li>
 * <li>Classic War3 bottom stats layout (left portrait with HP/MP directly below; right hero name, XP bar, attack &amp;
 * armor icons, Str/Agi/Int primary attribute, and overhead buffs);</li>
 * <li>Full runtime integration with {@link RpgHudLayout} so every module and custom text command button moves, scales,
 * fades and toggles live from the Android visual layout editor.</li>
 * </ul>
 */
final class MeleeUIRpg {
	private static final int RPG_SKILL_SLOTS = RpgHudLayout.TOTAL_ACTIVE_SLOTS;
	private static final int SKILL_SLOTS = RpgHudLayout.CUSTOM_ACTIVE_SLOTS;
	private static final int ATTACK_ALL = 0;
	private static final int ATTACK_MINION = 1;
	private static final int ATTACK_GATE = 2;
	private static final int ITEM_SLOTS = 6;
	private static final int MAX_SHOWN_BUFFS = 10;
	private static final int MAX_NEARBY_LOOT = RpgHudLayout.LOOT_ROW_COUNT;
	private static final int LOOT_PICKUP = -1;
	private static final float ICON_CROP = 0.08f;

	private static final float REORDER_ANGLE_COS = (float) Math.cos(Math.toRadians(12));
	private static final long REORDER_MIN_NANOS = 110_000_000L;
	private static final long REORDER_MAX_NANOS = 320_000_000L;
	private static final float WALK_WORLD_REACH = 520f;
	private static final long BUSY_OVERRIDE_NANOS = 1_500_000_000L;
	private static final long ORDER_LAG_NANOS = 300_000_000L;
	private static final long PENDING_MAX_NANOS = 3_000_000_000L;
	private static final long CARRY_HOLD_NANOS = 350_000_000L;
	private static final long AUTOCAST_HOLD_NANOS = 450_000_000L;
	private static final long SKILL_INFO_HOLD_NANOS = 450_000_000L;
	private static final float SWIPE_SLOP = 0.025f;
	private static final float PICKUP_RANGE = 950f;
	private static final float ATTACK_SEARCH_RANGE = 880f;
	// Scheme C: the passive attack walks to anything within about one screen instead of ignoring it, and gives up once
	// the hero has walked the leash away from where this chase started or the deadline passes.
	private static final float AUTO_CHASE_RADIUS = 900f;
	private static final float AUTO_CHASE_LEASH = CBehaviorRpgApproach.PURSUIT_TRAVEL;
	private static final double AUTO_CHASE_SECONDS = 6.0;
	private static final double AUTO_CHASE_RETRY_SECONDS = 0.8;
	private static final float AIM_MAX_WORLD_RANGE = 1550f;
	private static final float CARRY_GIVE_RANGE = 150f;
	private static final War3ID ATTRIBUTE_BONUS = War3ID.fromString("Aamk");

	// Three semantic tints carry the whole HUD: gold marks a primary action or an information panel, teal marks a
	// switchable state, slate marks a neutral container. Red is kept for the cancel target alone, so a border colour
	// always says what the thing behind it is for.
	private static final float[] LOOT_BRONZE = { 0.68f, 0.53f, 0.31f };
	private static final float[] LOOT_JADE = { 0.34f, 0.60f, 0.49f };
	private static final float[] TINT_GOLD = { 0.93f, 0.75f, 0.34f };
	private static final float[] TINT_TEAL = { 0.29f, 0.83f, 0.86f };
	private static final float[] TINT_SLATE = { 0.54f, 0.62f, 0.68f };
	private static final float[] TINT_DANGER = { 0.95f, 0.38f, 0.42f };
	/** The disc tile is 128 wide with a 2px clear margin, so a corner drawn at this ratio lands exactly on the radius. */
	private static final float CORNER_BLEED = 64f / 62f;

	private static final String ROUND_VERTEX = "attribute vec4 " + ShaderProgram.POSITION_ATTRIBUTE + ";\n" //
			+ "attribute vec4 " + ShaderProgram.COLOR_ATTRIBUTE + ";\n" //
			+ "attribute vec2 " + ShaderProgram.TEXCOORD_ATTRIBUTE + "0;\n" //
			+ "uniform mat4 u_projTrans;\n" //
			+ "varying vec4 v_color;\n" //
			+ "varying vec2 v_uv;\n" //
			+ "void main() {\n" //
			+ "  v_color = " + ShaderProgram.COLOR_ATTRIBUTE + ";\n" //
			+ "  v_color.a = v_color.a * (255.0/254.0);\n" //
			+ "  v_uv = " + ShaderProgram.TEXCOORD_ATTRIBUTE + "0;\n" //
			+ "  gl_Position = u_projTrans * " + ShaderProgram.POSITION_ATTRIBUTE + ";\n" //
			+ "}\n";

	private static final String ROUND_FRAGMENT = "#ifdef GL_ES\n" //
			+ "precision mediump float;\n" //
			+ "#endif\n" //
			+ "varying vec4 v_color;\n" //
			+ "varying vec2 v_uv;\n" //
			+ "uniform sampler2D u_texture;\n" //
			+ "uniform vec4 u_circle;\n" //
			+ "uniform float u_cooldown;\n" //
			+ "void main() {\n" //
			+ "  vec4 c = texture2D(u_texture, v_uv) * v_color;\n" //
			+ "  vec2 d = v_uv - u_circle.xy;\n" //
			+ "  float inside = clamp((u_circle.z - length(d)) / u_circle.w, 0.0, 1.0);\n" //
			+ "  if (u_cooldown > 0.0) {\n" //
			+ "    float turn = atan(d.x, -d.y) / 6.2831853;\n" //
			+ "    if (turn < 0.0) turn += 1.0;\n" //
			+ "    if (turn >= 1.0 - u_cooldown) c.rgb *= 0.3;\n" //
			+ "  }\n" //
			+ "  gl_FragColor = vec4(c.rgb, c.a * inside);\n" //
			+ "}\n";

	private enum DragKind {
		NONE, JOYSTICK, MINIMAP, WORLD_PAN, ATTACK, SKILL, ITEM, ITEM_SKILL, LOOT, KEY
	}

	static final class Rect {
		float x;
		float y;
		float w;
		float h;
		float hit = 1f;
		void bind(RpgControls.Box box, RpgHudLayout.ModuleConfig cfg) {
			set(box.x, box.y, box.w, box.h);
			hit = cfg.visible ? cfg.hitScale : 0;
		}

		void set(final float x, final float y, final float w, final float h) {
			this.x = x;
			this.y = y;
			this.w = w;
			this.h = h;
		}

		boolean contains(final float px, final float py) {
			return hit > 0 && Math.abs(px - cx()) <= w * hit / 2 && Math.abs(py - cy()) <= h * hit / 2;
		}

		float cx() {
			return this.x + (this.w * 0.5f);
		}

		float cy() {
			return this.y + (this.h * 0.5f);
		}
	}

	private static final class Circle {
		float cx;
		float cy;
		float r;
		float hit = 1f;
		void bind(RpgControls.Box box, RpgHudLayout.ModuleConfig cfg) {
			set(box.cx(), box.cy(), box.w / 2);
			hit = cfg.visible ? cfg.hitScale : 0;
		}

		void set(final float cx, final float cy, final float r) {
			this.cx = cx;
			this.cy = cy;
			this.r = r;
		}

		boolean contains(final float px, final float py, final float scale) {
			final float dx = px - this.cx;
			final float dy = py - this.cy;
			final float rr = this.r * scale * hit;
			return hit > 0 && ((dx * dx) + (dy * dy)) <= (rr * rr);
		}
	}

	private final MeleeUI ui;
	private final MeleeUIRpgShop shop;
	private final float[] shopButtonGeometry = new float[4];
	private final Matrix4 screenMatrix = new Matrix4();
	private final Matrix4 savedMatrix = new Matrix4();
	private final GlyphLayout glyphs = new GlyphLayout();
	private final GlyphLayout skillInfoTitle = new GlyphLayout();
	private final GlyphLayout skillInfoBody = new GlyphLayout();
	private final Color skillInfoTitleColor = new Color(1f, 0.88f, 0.52f, 1f);
	private final Color skillCardTitleColor = new Color(0.55f, 0.94f, 0.98f, 1f);
	private final float[] worldHeap = new float[3];
	private final float[] screenHeap = new float[2];
	private final float[] skillGeometry = new float[3];
	private final float[] ringHeapA = new float[2];
	private final float[] ringHeapB = new float[2];
	private final Vector2 minimapHeap = new Vector2();
	private final MobileAimShape aimShape = new MobileAimShape();
	private final RpgRangeIndicator rangeIndicator = new RpgRangeIndicator();
	private CUnit skillAimUnit;

	// Owned rendering resources (created lazily, released on dispose()).
	private Texture atlasTexture;
	private Texture emblems;
	private final RpgControls controls = new RpgControls();
	private Texture combatIcons;
	private CUnit cooldownUnit;
	private int cooldownTicks;
	private final RpgRecallMenu recallMenu = new RpgRecallMenu();
	TextureRegion pixel;
	TextureRegion disc;
	private TextureRegion ring;
	private TextureRegion discTL;
	private TextureRegion discTR;
	private TextureRegion discBL;
	private TextureRegion discBR;
	private ShaderProgram roundShader;
	private boolean roundShaderFailed;
	private BitmapFont font;
	private float fontCapHeight;
	private float lastFontUnit;
	private int layoutWidth;
	private int layoutHeight;
	private float unit;
	private boolean minimapPlaced;
	private float lastMinimapX;
	private float lastMinimapY;
	private float lastMinimapW;
	private float lastMinimapH;

	// Layout geometry (screen pixels, y up).
	private final Rect minimapRect = new Rect();
	private final Rect pingBtn = new Rect();
	private final Rect heroPortraitRect = new Rect();
	private final Rect warehousePortraitRect = new Rect();
	private final Rect transferBtn = new Rect();
	private final Rect cameraLockBtn = new Rect();

	// Separate top floating pills (no full-width strip).
	private final Rect questBtn = new Rect();
	private final Rect alliesBtn = new Rect();
	private final Rect chatBtn = new Rect();
	private final Rect zoomBtn = new Rect();
	private final Rect goldPill = new Rect();
	private final Rect lumberPill = new Rect();
	private final Rect foodPill = new Rect();
	private final Rect multiboardBtn = new Rect();
	private final Rect skillToggleBtn = new Rect();
	private final Rect menuBtn = new Rect();

	// Collapsible right inventory (HoK-style integrated Hero/Warehouse tabs + compact footer).
	private final Rect inventoryPanelRect = new Rect();
	private final Rect inventoryHeaderRect = new Rect();
	private final Rect inventoryHeroTabRect = new Rect();
	private final Rect inventoryWhTabRect = new Rect();
	private final Rect inventoryCollapseBtn = new Rect();
	private final Rect inventoryFooterTransferBtn = new Rect();
	private final Rect inventoryFooterQuickBtn = new Rect();
	private final Rect[] itemSlotRects = new Rect[ITEM_SLOTS];
	private final Rect bagSwitchBtn = new Rect();

	// Top-center Target Lock HUD & Camera Recenter pill.
	private final Rect targetLockRect = new Rect();
	private final Rect targetUnlockBtn = new Rect();
	private final float[] targetLockGeometry = new float[4];
	private final Rect recenterCamBtn = new Rect();
	private final Rect skillShowPill = new Rect();

	// Pickup & nearby loot list & NPC button.
	private final Circle pickupBtn = new Circle();
	private final Rect lootListBtn = new Rect();
	private final Rect lootDrawerRect = new Rect();
	private final Rect lootPetBtn = new Rect();
	private final Rect[] lootRowRects = new Rect[MAX_NEARBY_LOOT];
	private final float[] lootGeometry = new float[4];
	private final float[] lootQuality = new float[3];
	private final Rect npcInteractBtn = new Rect();

	// Joystick & Classic War3 Bottom Info Panel.
	private final Circle joystickCircle = new Circle();
	private final RpgPrimaryStat primaryStat = new RpgPrimaryStat();
	private final Rect statsBarRect = new Rect();
	private final Rect recallRect = new Rect();
	private final float[] recallBounds = new float[4];
	private int recallPointer = Integer.MIN_VALUE;
	private final Set<Integer> recallCapturedPointers = new HashSet<>();
	private long recallDownAt;
	private float recallDownX, recallDownY;
	private boolean recallDragged;
	private CUnit recallGestureHero;
	private CUnit recallPendingHero;
	private float recallSourceX, recallSourceY, recallPendingTime, recallFlash;
	private long recallLastAt;
	private final List<Rect> customCmdRects = new ArrayList<>();

	// combat cluster.
	private final Circle attackCircle = new Circle();
	private final Circle minionCircle = new Circle();
	private final Circle gateCircle = new Circle();
	private final Circle stopCircle = new Circle();
	private final Circle holdCircle = new Circle();
	private final Circle skillPageCircle = new Circle();
	private final Circle[] skillCircles = new Circle[SKILL_SLOTS];
	private final Circle[] learnCircles = new Circle[SKILL_SLOTS];
	private final Circle[] autoCastCircles = new Circle[SKILL_SLOTS];
	private final Circle[] itemSkillCircles = new Circle[ITEM_SLOTS];
	private final int[] activeItemSlots = new int[ITEM_SLOTS];
	private int activeItemCount;
	private final Circle cancelCircle = new Circle();
	private final Rect learnButtonRect = new Rect();
	private final List<Rect> learnCellRects = new ArrayList<>();
	private final List<Rect> passiveCellRects = new ArrayList<>();
	private final float[] passiveGeometry = new float[4];
	private int passivePointer = Integer.MIN_VALUE;
	private CUnit passiveInfoUnit;
	private War3ID passiveInfoSkill;
	private final float[] learningGeometry = new float[4];
	private final Map<CAbilityHero, LearningState> learningStates = new IdentityHashMap<>();
	private CAbilityHero learningOwner;
	private int learningPointer = Integer.MIN_VALUE;
	private CUnit learningGestureUnit;
	private War3ID learningGestureSkill;
	private long learningDownAt;
	private float learningDownX, learningDownY;
	private boolean learningDragged;

	static final class LearningState {
		int points;
		boolean open;
		boolean pending;
		float openAnim;
		War3ID flashSkill;
		float flashTimer;
		final Set<War3ID> eligibleSkills = new HashSet<>();

		void tick(final float dt) {
			final float target = this.open ? 1f : 0f;
			if (this.openAnim < target) {
				this.openAnim = Math.min(1f, this.openAnim + (dt * 4.4f));
			}
			else if (this.openAnim > target) {
				this.openAnim = Math.max(0f, this.openAnim - (dt * 6.2f));
			}
			if (this.flashTimer > 0f) {
				this.flashTimer = Math.max(0f, this.flashTimer - dt);
				if (this.flashTimer <= 0f) {
					this.flashSkill = null;
				}
			}
		}

		void update(final int nextPoints, final Set<War3ID> nextEligibleSkills, final boolean busy,
				final boolean autoOpen) {
			if (autoOpen && !nextEligibleSkills.isEmpty()
					&& (nextPoints > this.points || !this.eligibleSkills.containsAll(nextEligibleSkills))) {
				this.pending = true;
			}
			if (!autoOpen || nextEligibleSkills.isEmpty()) this.pending = false;
			if (nextPoints <= 0 && this.points > 0) {
				this.open = false;
				this.pending = false;
			}
			this.points = nextPoints;
			this.eligibleSkills.clear();
			this.eligibleSkills.addAll(nextEligibleSkills);
			if (this.pending && !busy) {
				this.open = true;
				this.pending = false;
			}
		}
	}

	// Runtime state.
	private boolean cameraLocked = true;
	private float hudAnimTime;
	private float lootDrawerAnim;
	private long lastAttackHitNanos;
	private float followHoldRemainingSec;
	private float peekHoldRemainingSec;
	private float lookOffsetX;
	private float lookOffsetY;
	private final float lookReturnLerp = 7.5f;
	private RenderUnit followedRender;
	private CUnit manualLockedEnemy;
	private CUnit targetTrailUnit;
	private float targetHpTrailFrac = 1f;
	private float targetTrailHoldSec;
	private boolean viewingWarehouseBag;
	private int skillPage;
	private boolean lootDrawerOpen;
	private final Set<Integer> lootCapturedPointers = new HashSet<>();
	private int lootPointer = Integer.MIN_VALUE;
	private int lootGestureIndex = -1;
	private float lootDownX;
	private float lootDownY;
	private long lootDownAt;
	private boolean lootDragged;
	private boolean lootCancelled;
	private boolean lootInfoHapticSent;
	private CItem lootGestureItem;
	private CUnit lootGestureUnit;
	private RenderUnit lootGestureSelection;
	private RpgHudLayout lootGestureLayout;
	private int lootGestureWidth, lootGestureHeight;
	private int zoomIndex = 2;
	private final float[] zoomPresets = { 0.55f, 0.80f, 1.0f, 1.55f, 2.5f, 3.8f };
	private float toastTimer;
	private String toastMessage;

	// Joystick state.
	private int joystickPointer = Integer.MIN_VALUE;
	private boolean joystickYieldedToItemOrder;
	private float joyNormX;
	private float joyNormY;
	private float lastOrderDirX;
	private float lastOrderDirY;
	private long lastWalkOrderAt;
	private long busyHoldStartAt;
	private boolean attackPending;
	private boolean automaticSwing;
	private int autoAttackKind = ATTACK_ALL;
	private int nextAutoScanTick;
	private CWidget autoAttackTarget;
	private CAbilityAttack pendingAttackAbility;
	private long pendingAttackRevision;
	private boolean autoStopped;
	private CUnit combatUnit;
	private CUnit approachOwner;
	// The passive attack's own approach: one anchor, one deadline and one retry delay per chase.
	private CWidget autoChaseTarget;
	private float autoChaseAnchorX;
	private float autoChaseAnchorY;
	private boolean autoChaseAnchorSet;
	private boolean autoChaseWalking;
	private int autoChaseUntilTick;
	private int autoChaseRetryTick;
	private boolean approachPending;
	private long approachOrderedAt;
	private int autoChaseIssuedTick;
	private boolean heldAttackIssued;
	private CUnit attackGestureUnit;
	private CUnit lastAttackUnit;
	private CWidget lastAttackTarget;
	private boolean attackSwung;
	private long attackOrderedAt;
	private boolean spellPending;
	private long spellOrderedAt;

	// Secondary pointer & live drag-aim state.
	private int actionPointer = Integer.MIN_VALUE;
	private DragKind actionKind = DragKind.NONE;
	private int actionIndex = -1;
	private int activeKeyCode = -1;
	private float actionDownX;
	private float actionDownY;
	private float actionCurX;
	private float actionCurY;
	private long actionDownAt;
	private boolean actionDragged;
	private boolean actionCarryingItem;
	private boolean pointerTakenOver;
	private float aimWorldX;
	private float aimWorldY;
	private boolean aimWorldValid;
	private CUnit aimLockedEnemy;
	private int worldPanCandidate = Integer.MIN_VALUE;
	private float worldPanStartX;
	private float worldPanStartY;
	private float worldPanLastX;
	private float worldPanLastY;

	// Cached per-frame scans.
	private final List<CItem> nearbyLoot = new ArrayList<>();
	private CUnit nearbyShopOrGate;
	private final List<CommandCardIcon> visibleUnitButtons = new ArrayList<>();
	private final Map<CAbilityHero, List<War3ID>> orderedSkillCache = new IdentityHashMap<>();
	private final Map<CAbilityHero, Integer> orderedSkillSourceSize = new IdentityHashMap<>();
	private final Map<CAbilityHero, List<War3ID>> combatSkillOrder = new IdentityHashMap<>();

	private final boolean lolMode;
	private CUnit lolHero;
	private final LolJadeBars jade = new LolJadeBars(this);
	private RenderUnit jadeWorldHero;
	private CUnit lolGestureUnit;
	private int lolGestureAbility;
	private int lolGestureOrder;
	private int lolGestureMenu;

	MeleeUIRpg(final MeleeUI ui) {
		this(ui, com.etheller.warsmash.input.touch.TouchInputRouter.installedRouter() == null
				? com.etheller.warsmash.input.touch.ControlScheme.RPG
				: com.etheller.warsmash.input.touch.TouchInputRouter.installedRouter().scheme());
	}

	MeleeUIRpg(final MeleeUI ui, final com.etheller.warsmash.input.touch.ControlScheme scheme) {
		this.ui = ui;
		this.lolMode = scheme == com.etheller.warsmash.input.touch.ControlScheme.CUSTOM;
		this.shop = new MeleeUIRpgShop(ui, this);
		this.cameraLocked = this.lolMode || RtsOverlayState.get().rpgDefaultCameraLocked();
		for (int i = 0; i < ITEM_SLOTS; i++) {
			this.itemSlotRects[i] = new Rect();
			this.itemSkillCircles[i] = new Circle();
		}
		for (int i = 0; i < SKILL_SLOTS; i++) {
			this.skillCircles[i] = new Circle();
			this.learnCircles[i] = new Circle();
			this.autoCastCircles[i] = new Circle();
		}
		for (int i = 0; i < MAX_NEARBY_LOOT; i++) {
			this.lootRowRects[i] = new Rect();
		}
	}

	boolean isActive() {
		return RpgControlAdapter.isEnabled() && RpgControlAdapter.inputAllowed(this.ui);
	}

	CUnit targetLockDisplayUnit() {
		final CUnit caster = controlledUnit();
		if ((this.manualLockedEnemy != null) && isManualLockedEnemyValid(caster, ATTACK_SEARCH_RANGE * 1.8f)) {
			return this.manualLockedEnemy;
		}
		return resolveActiveAttackTarget(caster);
	}

	// Sample after script selection has been flushed. Both layers draw the same local hero for this frame.
	void beginLolBars(final float dt) {
		this.jadeWorldHero = null;
		if (!this.lolMode || !isActive() || this.ui.localPlayer == null) {
			this.jade.vitals.clear();
			return;
		}
		final CUnit hero = controlledUnit();
		if (!LolHeroVitals.eligible(hero, this.ui.localPlayer.getId())) {
			this.jade.vitals.clear();
			return;
		}
		this.jade.vitals.sample(hero, dt);
		this.jade.prepare(hero.getHeroData().getHeroLevel(), this.hudAnimTime);
	}

	// Called by the normal bar pass, which already checks visibility, selection, and camera bounds.
	boolean takeLolWorldBar(final RenderUnit unit) {
		if (!this.lolMode || this.jade.vitals.hero == null || unit.getSimulationUnit() != this.jade.vitals.hero
				|| !RtsOverlayState.get().healthBars(com.etheller.warsmash.input.touch.ControlScheme.CUSTOM)) return false;
		this.jadeWorldHero = unit;
		return true;
	}

	private void renderLolWorldBar(final SpriteBatch batch) {
		final RenderUnit hero = this.jadeWorldHero;
		if (hero == null || hero.getInstance() == null || hero.getSimulationUnit().isHidden()
				|| hero.getSimulationUnit().isDead()) return;
		this.worldHeap[0] = hero.getX();
		this.worldHeap[1] = hero.getY();
		this.worldHeap[2] = hero.getZ();
		this.ui.worldToScreen(this.worldHeap, this.screenHeap);
		this.jade.world(batch, this.screenHeap[0], this.layoutHeight - this.ui.tooltips.screenTop(hero),
				this.layoutWidth, this.layoutHeight, RtsOverlayState.get().damageFloatText(
						com.etheller.warsmash.input.touch.ControlScheme.CUSTOM));
	}

	boolean isRpgTargetLockUnit(final CUnit unit) {
		return isActive() && (unit != null) && (targetLockDisplayUnit() == unit);
	}

	Integer rpgHealthBarColor(final CUnit unit, final float healthFraction) {
		final com.etheller.warsmash.input.touch.TouchInputRouter router =
				com.etheller.warsmash.input.touch.TouchInputRouter.installedRouter();
		final com.etheller.warsmash.input.touch.ControlScheme scheme = (router == null) ? null : router.scheme();
		final RtsOverlayState state = RtsOverlayState.get();
		if (!RtsOverlayState.supportsEnhancedOverlay(scheme) || (unit == null) || (this.ui.localPlayer == null)) {
			return null;
		}
		if ((scheme != null && scheme.isRpgLike())
				&& (!isActive() || !state.healthBars(scheme))) {
			return null;
		}
		final CSimulation game = this.ui.war3MapViewer.simulation;
		final int owner = unit.getPlayerIndex();
		final int localIndex = this.ui.localPlayer.getId();
		final boolean owned = (scheme != null && scheme.isRpgLike())
				? (unit == controlledUnit())
				: (owner == localIndex);
		final int group = RpgHealthBarPalette.groupForOwner(owner, localIndex, owned,
				game.isNeutralPlayer(owner), game.isNeutralAggressive(owner),
				game.getPlayer(localIndex).hasAlliance(owner, CAllianceType.PASSIVE));
		return RpgHealthBarPalette.colorAt(state.healthBarColor(scheme, group, RpgHealthBarPalette.LOW),
				state.healthBarColor(scheme, group, RpgHealthBarPalette.MID),
				state.healthBarColor(scheme, group, RpgHealthBarPalette.HIGH), healthFraction);
	}

	boolean showsMinimap() {
		return isActive() && hidesConsole() && (isCustomScheme() ? activeLayout().module(RpgHudLayout.MOD_MINIMAP).visible : shown("minimapRect"));
	}

	boolean hidesConsole() {
		if (isCustomScheme()) return true;
		if (!RpgControlAdapter.isEnabled()) {
			return false;
		}
		final RenderUnit selected = this.ui.selectedUnit;
		if (selected == null) {
			return true;
		}
		if (this.ui.localPlayer == null) {
			return false;
		}
		final CUnit u = selected.getSimulationUnit();
		return ((u.getPlayerIndex() == this.ui.localPlayer.getId())
				&& (u.isHero() || isWarehouse(u, this.ui.localPlayer.getId())))
				|| MeleeUIRpgShop.supported(u, this.ui.war3MapViewer.simulation);
	}

	float multiboardRightOffset() {
		if ((this.layoutWidth <= 0) || (this.inventoryPanelRect.w <= 0f)) {
			return 0f;
		}
		if (!activeLayout().module(RpgHudLayout.MOD_INVENTORY).visible) {
			return 0f;
		}
		final float uiWidth = this.ui.uiViewport.getWorldWidth();
		final float desiredRightPx = this.inventoryPanelRect.x - (this.unit * 0.018f);
		final float shiftPx = Math.max(0f, this.layoutWidth - desiredRightPx);
		return -((shiftPx / this.layoutWidth) * uiWidth);
	}

	void deactivate() {
		this.recallPendingHero = null;
		this.recallFlash = 0f;
		this.shop.close();
		releaseCameraFollow();
		cancelAllPointers();
		restoreMinimapIfPlaced();
		if (this.ui.multiboard != null) {
			this.ui.multiboard.setRpgHidden(false);
		}
		this.orderedSkillCache.clear();
		this.orderedSkillSourceSize.clear();
		this.learningStates.clear();
		this.learningOwner = null;
		this.combatSkillOrder.clear();
		this.nearbyLoot.clear();
		this.visibleUnitButtons.clear();
	}

	void dispose() {
		if (this.font != null) {
			this.font.dispose();
			this.font = null;
			this.lastFontUnit = 0f;
		}
		if (this.roundShader != null) {
			this.roundShader.dispose();
			this.roundShader = null;
			this.roundShaderFailed = false;
		}
		if (this.combatIcons != null) {
			this.combatIcons.dispose();
			this.combatIcons = null;
		}
		if (this.emblems != null) {
			this.emblems.dispose();
			this.emblems = null;
		}
		if (this.atlasTexture != null) {
			this.atlasTexture.dispose();
			this.atlasTexture = null;
			this.pixel = null;
			this.disc = null;
			this.ring = null;
			this.discTL = null;
			this.discTR = null;
			this.discBL = null;
			this.discBR = null;
		}
	}

	private void cancelAllPointers() {
		this.recallMenu.reset();
		this.recallPointer = Integer.MIN_VALUE;
		this.recallCapturedPointers.clear();
		this.recallGestureHero = null;
		this.learningPointer = Integer.MIN_VALUE;
		this.learningGestureUnit = null;
		this.learningGestureSkill = null;
		this.passivePointer = Integer.MIN_VALUE;
		this.passiveInfoUnit = null;
		this.passiveInfoSkill = null;
		cancelApproach();
		resetAutoChase();
		this.automaticSwing = false;
		this.manualLockedEnemy = null;
		this.targetTrailUnit = null;
		this.targetHpTrailFrac = 1f;
		this.targetTrailHoldSec = 0f;
		this.nextAutoScanTick = 0;
		this.autoAttackTarget = null;
		this.pendingAttackAbility = null;
		this.shop.cancelPointers();
		releaseHeldCustomKey();
		this.joystickYieldedToItemOrder = false;
		this.joystickPointer = Integer.MIN_VALUE;
		this.joyNormX = 0f;
		this.joyNormY = 0f;
		this.actionPointer = Integer.MIN_VALUE;
		this.actionKind = DragKind.NONE;
		this.actionIndex = -1;
		this.actionDragged = false;
		this.actionCarryingItem = false;
		clearLootGesture();
		this.lootCapturedPointers.clear();
		this.aimWorldValid = false;
		this.aimLockedEnemy = null;
		this.worldPanCandidate = Integer.MIN_VALUE;
		this.pointerTakenOver = false;
		this.attackPending = false;
		this.heldAttackIssued = false;
		this.attackGestureUnit = null;
		this.lastAttackUnit = null;
		this.lastAttackTarget = null;
		this.spellPending = false;
		this.busyHoldStartAt = 0L;
	}

	private void restoreMinimapIfPlaced() {
		if (this.minimapPlaced) {
			this.ui.restoreMinimapArea();
			this.minimapPlaced = false;
		}
	}

	private void releaseCameraFollow() {
		if (this.followedRender != null) {
			final GameCameraManager camera = this.ui.getCameraManager();
			if ((camera != null) && (camera.getTargetControllerUnit() == this.followedRender)) {
				camera.setTargetController(null, 0, 0, false);
			}
			this.followedRender = null;
		}
		this.lookOffsetX = 0f;
		this.lookOffsetY = 0f;
		this.peekHoldRemainingSec = 0f;
	}

	// ----------------------------------------------------------------------------------------------- V3 layout

	private void ensureLayout() {
		final int w = Gdx.graphics.getWidth();
		final int h = Gdx.graphics.getHeight();
		if ((w <= 0) || (h <= 0)) {
			return;
		}
		final float s = Math.min(w, h);
		this.layoutWidth = w;
		this.layoutHeight = h;
		this.unit = s;
		if ((this.font == null) || (Math.abs(this.lastFontUnit - s) > 2f)) {
			makeFont();
		}

		final RtsOverlayState state = RtsOverlayState.get();
		final RpgHudLayout layout = activeLayout();

		// ① Top-left minimap.
		layout.recallGeometry(w, h, this.recallBounds);
		this.recallRect.set(this.recallBounds[0], this.recallBounds[1], this.recallBounds[2], this.recallBounds[3]);
		final boolean custom = isCustomScheme();
		final boolean collapsed = !custom && state.rpgInventoryCollapsed();
		final RpgControls controls = this.controls;
		controls.layout(layout, w, h, custom, collapsed);
		this.attackCircle.bind(controls.attackCircle, layout.module("attackCircle"));
		this.minionCircle.bind(controls.minionCircle, layout.module("minionCircle"));
		this.gateCircle.bind(controls.gateCircle, layout.module("gateCircle"));
		this.skillPageCircle.bind(controls.skillPageCircle, layout.module("skillPageCircle"));
		this.skillShowPill.bind(controls.skillShowPill, layout.module("skillShowPill"));
		this.cancelCircle.bind(controls.cancelCircle, layout.module("cancelCircle"));
		this.pingBtn.bind(controls.pingBtn, layout.module("pingBtn"));
		this.minimapRect.bind(controls.minimapRect, layout.module("minimapRect"));
		this.heroPortraitRect.bind(controls.heroPortraitRect, layout.module("heroPortraitRect"));
		this.warehousePortraitRect.bind(controls.warehousePortraitRect, layout.module("warehousePortraitRect"));
		this.transferBtn.bind(controls.transferBtn, layout.module("transferBtn"));
		this.cameraLockBtn.bind(controls.cameraLockBtn, layout.module("cameraLockBtn"));
		this.questBtn.bind(controls.questBtn, layout.module("questBtn"));
		this.alliesBtn.bind(controls.alliesBtn, layout.module("alliesBtn"));
		this.chatBtn.bind(controls.chatBtn, layout.module("chatBtn"));
		this.zoomBtn.bind(controls.zoomBtn, layout.module("zoomBtn"));
		this.menuBtn.bind(controls.menuBtn, layout.module("menuBtn"));
		this.skillToggleBtn.bind(controls.skillToggleBtn, layout.module("skillToggleBtn"));
		this.multiboardBtn.bind(controls.multiboardBtn, layout.module("multiboardBtn"));
		this.goldPill.bind(controls.goldPill, layout.module("goldPill"));
		this.lumberPill.bind(controls.lumberPill, layout.module("lumberPill"));
		this.foodPill.bind(controls.foodPill, layout.module("foodPill"));
		this.inventoryHeroTabRect.bind(controls.inventoryHeroTabRect, layout.module("inventoryHeroTabRect"));
		this.inventoryCollapseBtn.bind(controls.inventoryCollapseBtn, layout.module("inventoryCollapseBtn"));
		this.inventoryFooterTransferBtn.bind(controls.inventoryFooterTransferBtn, layout.module("inventoryFooterTransferBtn"));
		this.inventoryFooterQuickBtn.bind(controls.inventoryFooterQuickBtn, layout.module("inventoryFooterQuickBtn"));
		this.pickupBtn.bind(controls.pickupBtn, layout.module("pickupBtn"));
		this.lootListBtn.bind(controls.lootListBtn, layout.module("lootListBtn"));
		final float mmX = minimapRect.x, mmY = minimapRect.y, mmW = minimapRect.w, mmH = minimapRect.h;
		final RpgControls.Box panel = controls.inventoryPanelRect, header = controls.inventoryHeaderRect;
		inventoryPanelRect.set(panel.x, panel.y, panel.w, panel.h);
		inventoryHeaderRect.set(header.x, header.y, header.w, header.h);
		for (int i = 0; i < ITEM_SLOTS; i++) {
			itemSlotRects[i].bind(controls.itemSlotRects[i], layout.module(RpgControls.BAG[i]));
			itemSkillCircles[i].bind(controls.itemSkillCircles[i], layout.module(RpgControls.ORB[i]));
		}

		// Editable Target Lock HUD (MOD_TARGET_LOCK) & Camera Recenter pill.
		final RpgHudLayout.ModuleConfig mLock = layout.module(RpgHudLayout.MOD_TARGET_LOCK);
		final float lockSc = mLock.scale;
		layout.targetLockGeometry(w, h, this.targetLockGeometry);
		final float lockW = this.targetLockGeometry[2];
		final float lockH = this.targetLockGeometry[3];
		this.targetLockRect.set(this.targetLockGeometry[0], this.targetLockGeometry[1], lockW, lockH);
		final float lockPad = Math.max(3f, lockH * 0.085f);
		final float lockPortSz = Math.max(1f, lockH - (lockPad * 2f));
		final float lockMainW = Math.max(1f, lockW - lockPortSz - (lockPad * 3.2f));
		final float lockRowH = Math.max(10f, (lockH - (lockPad * 2f)) * 0.24f);
		final float unlockW = Math.min(lockMainW * 0.32f, Math.max(lockRowH * 2.5f, s * 0.068f * lockSc));
		final float unlockH = Math.max(lockRowH * 0.92f, s * 0.022f * lockSc);
		this.targetUnlockBtn.set((this.targetLockRect.x + lockPad + lockMainW) - unlockW,
				(this.targetLockRect.y + lockH) - lockPad - unlockH, unlockW, unlockH);
		final float recW = s * 0.21f;
		final float recH = s * 0.052f;
		this.recenterCamBtn.set((w * 0.5f) - (recW * 0.5f), h - (s * 0.230f), recW, recH);

		// ⑦ Combat Cluster (Attack orb C-position + 136px-equivalent golden fan + satellite S/H + 1/2页).
		final RpgHudLayout.ModuleConfig mCombat = layout.module(RpgHudLayout.MOD_COMBAT);
		final float cSc = mCombat.scale;
		final float atkCx = (w - (s * 0.195f * cSc)) + (mCombat.dx * w);
		final float atkCy = (s * 0.182f * cSc) + (mCombat.dy * h);
		layout.learningGeometry(RpgHudLayout.MOD_LEARN_BUTTON, w, h, this.learningGeometry);
		this.learnButtonRect.set(this.learningGeometry[0], this.learningGeometry[1],
				this.learningGeometry[2], this.learningGeometry[3]);

		for (int i = 0; i < activeSkillSlotCount(); i++) {
			if (isCustomScheme()) {
				layout.lolSkillGeometry(i, w, h, this.skillGeometry);
			}
			else if (i < RpgHudLayout.SKILL_SLOT_COUNT) {
				layout.skillGeometry(i, w, h, this.skillGeometry);
			}
			else if (i < RPG_SKILL_SLOTS) {
				final RpgControls.Box box = controls.extra[i - RpgHudLayout.SKILL_SLOT_COUNT];
				this.skillGeometry[0] = box.cx();
				this.skillGeometry[1] = box.cy();
				this.skillGeometry[2] = box.w / 2;
			}
			else {
				layout.customSkillGeometry(w, h, this.skillGeometry);
			}
			final float cx = this.skillGeometry[0];
			final float cy = this.skillGeometry[1];
			final float r = this.skillGeometry[2];
			this.skillCircles[i].set(cx, cy, r);
			this.skillCircles[i].hit = custom ? 1f : layout.module(RpgControls.skill(i)).hitScale;
			this.learnCircles[i].set(cx + (r * 0.72f), cy + (r * 0.72f),
					r * 0.40f * layout.module(RpgHudLayout.MOD_LEARN_BADGE).scale);
			this.autoCastCircles[i].set(cx + (r * 0.72f), cy - (r * 0.72f), r * 0.40f);
		}


		// The second ring. Stop, Hold, Pickup and the loot list used to hang half way up the screen, a thumb's reach
		// from nothing; they now sit on an outer arc around the Attack orb at the same angles as the skills, so the
		// whole cluster is one fan the right thumb can sweep without leaving the corner.
		final float outerR = s * 0.44f * cSc;
		final RpgHudLayout.ModuleConfig mStop = layout.module(RpgHudLayout.MOD_STOP);
		this.stopCircle.set(atkCx + ((float) Math.cos(Math.toRadians(154f)) * outerR) + (mStop.dx * w),
				atkCy + ((float) Math.sin(Math.toRadians(154f)) * outerR) + (mStop.dy * h), s * 0.042f * mStop.scale);
		final RpgHudLayout.ModuleConfig mHold = layout.module(RpgHudLayout.MOD_HOLD);
		this.holdCircle.set(atkCx + ((float) Math.cos(Math.toRadians(122f)) * outerR) + (mHold.dx * w),
				atkCy + ((float) Math.sin(Math.toRadians(122f)) * outerR) + (mHold.dy * h), s * 0.042f * mHold.scale);
		this.stopCircle.hit = mStop.hitScale;
		this.holdCircle.hit = mHold.hitScale;
		updateLootGeometry(layout);

		// Respect the same saved coordinates the editor displays, without silently shifting around other buttons.
		layout.npcGeometry(w, h, this.shopButtonGeometry);
		this.npcInteractBtn.set(this.shopButtonGeometry[0], this.shopButtonGeometry[1],
				this.shopButtonGeometry[2], this.shopButtonGeometry[3]);

		// ④ Bottom-left movement joystick (base 2.63 default, scales with both rpgJoystickScale & layout scale).
		final RpgHudLayout.ModuleConfig mJoy = layout.module(RpgHudLayout.MOD_JOYSTICK);
		final float joyRadius = s * (0.050f * state.rpgJoystickScale()) * mJoy.scale;
		final float joyCx = Math.max(joyRadius + (s * 0.038f), (w * 0.112f) + (mJoy.dx * w));
		final float joyCy = Math.max(joyRadius + (s * 0.045f), (h * 0.225f) + (mJoy.dy * h));
		this.joystickCircle.set(joyCx, joyCy, joyRadius);

		// ⑤ Classic War3 bottom-center info panel (Portrait + below HP/MP | Hero Name + XP + Attack/Armor + Str/Agi/Int).
		final RpgHudLayout.ModuleConfig mStats = layout.module(RpgHudLayout.MOD_CLASSIC_STATS);
		final float sSc = mStats.scale;
		final float statsW = Math.min(w * 0.30f, s * 0.66f) * sSc;
		final float statsX = w * 0.375f - statsW * 0.5f + mStats.dx * w;
		final float statsY = (s * 0.018f) + (mStats.dy * h);
		final float statsH = (s * 0.185f) * sSc;
		this.statsBarRect.set(statsX, statsY, statsW, statsH);

		// ⑥ Custom text command buttons (individually placed & scaled from RpgHudLayout!).
		final List<RpgHudLayout.CommandButton> cmds = layout.commands();
		while (this.customCmdRects.size() < cmds.size()) {
			this.customCmdRects.add(new Rect());
		}
		for (int i = 0; i < cmds.size(); i++) {
			final RpgHudLayout.CommandButton cb = cmds.get(i);
			final float bw = s * 0.095f * cb.scale;
			final float bh = s * 0.068f * cb.scale;
			final float cx = cb.xFrac * w;
			final float cy = cb.yFrac * h;
			this.customCmdRects.get(i).set(cx - (bw * 0.5f), cy - (bh * 0.5f), bw, bh);
		}

		this.shop.layout(w, h, layout);
		this.recallMenu.layout(w, h);
		// Sync real War3 minimap onto ① rectangle when active and visible.
		if (showsMinimap()) {
			final boolean moved = !this.minimapPlaced
					|| (Math.abs(mmX - this.lastMinimapX) > 1f)
					|| (Math.abs(mmY - this.lastMinimapY) > 1f)
					|| (Math.abs(mmW - this.lastMinimapW) > 1f)
					|| (Math.abs(mmH - this.lastMinimapH) > 1f);
			if (moved) {
				this.ui.placeMinimapOnScreen(mmX, mmY, mmW, mmH);
				this.minimapPlaced = true;
				this.lastMinimapX = mmX;
				this.lastMinimapY = mmY;
				this.lastMinimapW = mmW;
				this.lastMinimapH = mmH;
			}
		}
		else {
			restoreMinimapIfPlaced();
		}
	}

	void makeFont() {
		if (this.font != null) {
			this.font.dispose();
			this.font = null;
		}
		final float s = this.unit > 0f ? this.unit : Math.min(Gdx.graphics.getWidth(), Gdx.graphics.getHeight());
		final float h = this.layoutHeight > 0 ? this.layoutHeight : Math.max(1, Gdx.graphics.getHeight());
		final float fdfSize = Math.max(0.012f, ((s * 0.034f) / h) * 0.6f);
		this.font = RpgControlAdapter.createFont(this.ui, fdfSize);
		this.fontCapHeight = Math.max(1f, this.font.getCapHeight());
		this.lastFontUnit = s;
	}

	private ShaderProgram roundShader() {
		if ((this.roundShader == null) && !this.roundShaderFailed) {
			final ShaderProgram shader = new ShaderProgram(ROUND_VERTEX, ROUND_FRAGMENT);
			if (shader.isCompiled()) {
				this.roundShader = shader;
			}
			else {
				Gdx.app.error("MeleeUIRpg", "round icon shader: " + shader.getLog());
				shader.dispose();
				this.roundShaderFailed = true;
			}
		}
		return this.roundShader;
	}

	private void ensureAtlas() {
		if (this.atlasTexture != null) {
			return;
		}
		final int size = 128;
		final Pixmap pm = new Pixmap(size * 2, size, Pixmap.Format.RGBA8888);
		pm.setColor(0, 0, 0, 0);
		pm.fill();
		final float cx = size * 0.5f;
		final float cy = size * 0.5f;
		final float outer = (size * 0.5f) - 2f;
		for (int y = 0; y < size; y++) {
			for (int x = 0; x < size; x++) {
				final float d = (float) Math.hypot((x + 0.5f) - cx, (y + 0.5f) - cy);
				final float a = clamp(outer - d, 0f, 1f);
				if (a > 0f) {
					pm.setColor(1f, 1f, 1f, a);
					pm.drawPixel(x, y);
				}
			}
		}
		final float inner = outer - 6.0f;
		for (int y = 0; y < size; y++) {
			for (int x = 0; x < size; x++) {
				final float d = (float) Math.hypot((x + 0.5f) - cx, (y + 0.5f) - cy);
				final float a = Math.min(clamp(outer - d, 0f, 1f), clamp(d - inner, 0f, 1f));
				if (a > 0f) {
					pm.setColor(1f, 1f, 1f, a);
					pm.drawPixel(size + x, y);
				}
			}
		}
		pm.setColor(1f, 1f, 1f, 1f);
		pm.fillRectangle((size * 2) - 4, 0, 4, 4);

		this.atlasTexture = new Texture(pm);
		this.atlasTexture.setFilter(Texture.TextureFilter.Linear, Texture.TextureFilter.Linear);
		pm.dispose();
		this.disc = new TextureRegion(this.atlasTexture, 0, 0, size, size);
		this.ring = new TextureRegion(this.atlasTexture, size, 0, size, size);
		this.pixel = new TextureRegion(this.atlasTexture, (size * 2) - 3, 1, 2, 2);
		// The four quarters of the disc, so a rounded panel is a centre, two edges and four corners rather than a
		// rectangle with the corners cut off.
		final int half = size / 2;
		this.discTL = new TextureRegion(this.atlasTexture, 0, 0, half, half);
		this.discTR = new TextureRegion(this.atlasTexture, half, 0, half, half);
		this.discBL = new TextureRegion(this.atlasTexture, 0, half, half, half);
		this.discBR = new TextureRegion(this.atlasTexture, half, half, half, half);
	}

	// ----------------------------------------------------------------------------------------------- update loop

	void update(final float deltaTime) {
		if (!RpgControlAdapter.isEnabled()) {
			return;
		}
		ensureLayout();

		this.hudAnimTime += Math.min(0.1f, Math.max(0f, deltaTime));
		final float lootTarget = this.lootDrawerOpen ? 1f : 0f;
		if (this.lootDrawerAnim < lootTarget) {
			this.lootDrawerAnim = Math.min(1f, this.lootDrawerAnim + (deltaTime * 5.6f));
		}
		else if (this.lootDrawerAnim > lootTarget) {
			this.lootDrawerAnim = Math.max(0f, this.lootDrawerAnim - (deltaTime * 6.8f));
		}

		if (this.toastTimer > 0f) {
			this.toastTimer = Math.max(0f, this.toastTimer - deltaTime);
			if (this.toastTimer <= 0f) {
				this.toastMessage = null;
			}
		}

		if (this.ui.multiboard != null) {
			this.ui.multiboard.setRpgHidden(RtsOverlayState.get().rpgMultiboardHidden());
		}

		if (!RpgControlAdapter.inputAllowed(this.ui)) {
			this.shop.close();
			releaseCameraFollow();
			cancelAllPointers();
			return;
		}

		final CUnit unit = controlledUnit();
		if (KxRuntime.SHOP.enabled()) this.shop.update(unit, deltaTime);
		updateLearningState(unit);
		if (this.learningOwner != null) {
			final LearningState ls = this.learningStates.get(this.learningOwner);
			if (ls != null) {
				ls.tick(Math.min(0.1f, Math.max(0f, deltaTime)));
			}
		}
		if ((unit != null) && (this.ui.selectedUnit != null)) {
			final CUnit selected = this.ui.selectedUnit.getSimulationUnit();
			if ((selected != unit) && MeleeUIRpgShop.supported(selected, this.ui.war3MapViewer.simulation)
					&& this.shop.open(selected, unit)) {
				final RenderUnit driven = this.ui.war3MapViewer.getRenderPeer(unit);
				if (driven != null) selectUnit(driven);
			}
		}
		if (this.combatUnit != unit) {
			cancelApproach();
			resetAutoChase();
			this.combatUnit = unit;
			this.autoAttackKind = ATTACK_ALL;
			this.autoStopped = false;
			this.automaticSwing = false;
			this.attackPending = false;
			this.spellPending = false;
			this.manualLockedEnemy = null;
		this.targetTrailUnit = null;
		this.targetHpTrailFrac = 1f;
		this.targetTrailHoldSec = 0f;
			this.lastAttackTarget = null;
			this.autoAttackTarget = null;
			this.pendingAttackAbility = null;
			this.nextAutoScanTick = 0;
		}
		validateManualLockedEnemy(unit);
		updateRecall(deltaTime);
		updateTargetHpTrail(Math.min(0.1f, Math.max(0f, deltaTime)));
		final long now = System.nanoTime();
		trackPendingOrders(unit, now);
		if (!this.shop.isOpen()) {
			if (KxRuntime.HOLD.enabled()) updateHeldAttack(unit, now);
		}
		updateJoystickMovement(unit, now);
		updateAutoAttack(unit);
		updateCameraFollow(deltaTime);
		scanNearbyLoot(unit);
		updateLootHold(now);
		if (Gdx.graphics.getWidth() > 0 && Gdx.graphics.getHeight() > 0) updateLootGeometry(activeLayout());
		this.nearbyShopOrGate = findNearbyInteractable(unit);
		if (this.shop.nearest() != null) this.nearbyShopOrGate = this.shop.nearest();

		updateItemCarryMode(now, this.actionCurX, this.actionCurY);
		if (this.actionDragged && ((this.actionKind == DragKind.SKILL) || (this.actionKind == DragKind.ITEM_SKILL)
				|| (this.actionKind == DragKind.ATTACK)
				|| ((this.actionKind == DragKind.ITEM) && !this.actionCarryingItem))) {
			updateLiveAim(unit);
		}
	}

	static boolean shouldCarryItem(final long heldNanos, final boolean draggedOutsideSlot) {
		return draggedOutsideSlot || (heldNanos >= CARRY_HOLD_NANOS);
	}

	private void updateItemCarryMode(final long now, final float x, final float y) {
		if ((this.actionKind != DragKind.ITEM) || this.actionCarryingItem || (this.actionIndex < 0)
				|| (this.actionIndex >= ITEM_SLOTS)) {
			return;
		}
		final float distance = (float) Math.hypot(x - this.actionDownX, y - this.actionDownY);
		final boolean outsideSlot = (distance > this.unit * 0.015f)
				&& !this.itemSlotRects[this.actionIndex].contains(x, y);
		if (shouldCarryItem(now - this.actionDownAt, outsideSlot)) {
			this.actionCarryingItem = true;
			this.aimWorldValid = false;
			this.aimLockedEnemy = null;
		}
	}

	private void updateLiveAim(final CUnit caster) {
		if (caster == null) {
			this.aimWorldValid = false;
			this.aimLockedEnemy = null;
			return;
		}
		final float dx = this.actionCurX - this.actionDownX;
		final float dy = this.actionCurY - this.actionDownY;
		final float len = (float) Math.hypot(dx, dy);
		if (len < 1f) {
			this.aimWorldValid = false;
			this.aimLockedEnemy = null;
			return;
		}
		final float maxDrag = this.unit * 0.22f;
		final float ratio = clamp(len / maxDrag, 0.12f, 1f);
		final float reach;
		if (this.actionKind == DragKind.ATTACK) {
			reach = Math.max(ATTACK_SEARCH_RANGE, attackRangeOf(caster) + 320f);
		}
		else if (((this.actionKind == DragKind.SKILL) || (this.actionKind == DragKind.ITEM_SKILL))
				&& (this.aimShape.range > 0f)) {
			reach = RpgRangeIndicator.positive(this.aimShape.range);
		}
		else {
			reach = 950f;
		}
		this.aimWorldX = caster.getX() + ((dx / len) * reach * ratio);
		this.aimWorldY = caster.getY() + ((dy / len) * reach * ratio);
		this.aimWorldValid = true;
		this.aimLockedEnemy = findNearestEnemyNearPoint(caster, this.aimWorldX, this.aimWorldY, 260f);
	}

	private void updateJoystickMovement(final CUnit unit, final long now) {
		if (this.joystickYieldedToItemOrder) {
			return;
		}
		if ((this.joystickPointer == Integer.MIN_VALUE) || (unit == null) || unit.isDead()) {
			this.busyHoldStartAt = 0L;
			return;
		}
		final RenderUnit selected = this.ui.selectedUnit;
		if ((selected == null) || (selected.getSimulationUnit() != unit)) {
			final RenderUnit renderUnit = this.ui.war3MapViewer.getRenderPeer(unit);
			if (renderUnit != null) {
				selectUnit(renderUnit);
			}
		}

		final float mag = (float) Math.hypot(this.joyNormX, this.joyNormY);
		final float deadzone = RtsOverlayState.get().rpgJoystickDeadzone();
		if (mag <= deadzone) {
			this.busyHoldStartAt = 0L;
			return;
		}
		this.autoStopped = false;
		this.autoAttackKind = ATTACK_ALL;
		cancelApproach();
		this.autoChaseAnchorSet = false;
		this.autoChaseWalking = false;
		this.followHoldRemainingSec = RtsOverlayState.get().rpgFollowHoldSec();

		final CBehavior current = unit.getCurrentBehavior();
		final boolean cancelAutoSwing = this.automaticSwing && !this.spellPending
				&& (current == null || current.getBehaviorCategory() != CBehaviorCategory.SPELL);
		if (!cancelAutoSwing && isBusyCastingOrSwinging(unit)) {
			if ((unit.getCurrentBehavior() instanceof CBehaviorAttack)
					&& ((CBehaviorAttack) unit.getCurrentBehavior()).isRpgSingleSwing()) {
				return;
			}
			if (this.busyHoldStartAt == 0L) {
				this.busyHoldStartAt = now;
			}
			if ((now - this.busyHoldStartAt) < BUSY_OVERRIDE_NANOS) {
				return;
			}
		}
		else {
			this.busyHoldStartAt = 0L;
		}

		final float dirX = this.joyNormX / mag;
		final float dirY = this.joyNormY / mag;
		final float dot = (dirX * this.lastOrderDirX) + (dirY * this.lastOrderDirY);
		final long elapsed = now - this.lastWalkOrderAt;
		if ((elapsed < REORDER_MIN_NANOS) || ((elapsed < REORDER_MAX_NANOS) && (dot >= REORDER_ANGLE_COS))) {
			return;
		}
		final CAbilityMove move = unit.getFirstAbilityOfType(CAbilityMove.class);
		if (move == null) {
			return;
		}
		this.ui.unitOrderListener.issuePointOrder(unit.getHandleId(), move.getHandleId(), OrderIds.move,
				unit.getX() + (dirX * WALK_WORLD_REACH), unit.getY() + (dirY * WALK_WORLD_REACH), false);
		this.lastOrderDirX = dirX;
		this.lastOrderDirY = dirY;
		this.lastWalkOrderAt = now;
		if (cancelAutoSwing) {
			this.attackPending = false;
			this.automaticSwing = false;
		}
	}

	private void updateCameraFollow(final float deltaTime) {
		final GameCameraManager camera = this.ui.getCameraManager();
		if (camera == null) {
			return;
		}
		final RenderUnit target = controlledRender();
		final boolean scouting = (this.actionKind == DragKind.MINIMAP) || (this.actionKind == DragKind.WORLD_PAN);
		if (!scouting) {
			if (this.joystickPointer == Integer.MIN_VALUE) {
				this.followHoldRemainingSec = Math.max(0f, this.followHoldRemainingSec - deltaTime);
			}
			if (this.peekHoldRemainingSec > 0f) {
				this.peekHoldRemainingSec = Math.max(0f, this.peekHoldRemainingSec - deltaTime);
			}
			else if (this.cameraLocked) {
				if ((Math.abs(this.lookOffsetX) > 0.5f) || (Math.abs(this.lookOffsetY) > 0.5f)) {
					final float alpha = Math.min(1f, deltaTime * this.lookReturnLerp);
					this.lookOffsetX += (0f - this.lookOffsetX) * alpha;
					this.lookOffsetY += (0f - this.lookOffsetY) * alpha;
				}
				else {
					this.lookOffsetX = 0f;
					this.lookOffsetY = 0f;
				}
			}
		}

		final boolean shouldFollow = (target != null)
				&& (this.cameraLocked || (this.joystickPointer != Integer.MIN_VALUE)
						|| (this.followHoldRemainingSec > 0f) || scouting);
		if (shouldFollow) {
			if (camera.getTargetControllerUnit() != target) {
				camera.setTargetController(target, this.lookOffsetX, this.lookOffsetY, false);
			}
			else {
				camera.setTargetControllerOffset(this.lookOffsetX, this.lookOffsetY);
			}
			this.followedRender = target;
		}
		else if (this.followedRender != null) {
			if (camera.getTargetControllerUnit() == this.followedRender) {
				camera.setTargetController(null, 0, 0, false);
			}
			this.followedRender = null;
		}
	}

	// ----------------------------------------------------------------------------------------------- touch handling

	boolean consumeTakeover() {
		final boolean taken = this.pointerTakenOver;
		this.pointerTakenOver = false;
		return taken;
	}

	boolean pointerDown(final int pointerId, final float screenX, final float screenYDown) {
		if (!isActive()) {
			return false;
		}
		ensureLayout();
		final float x = screenX;
		final float y = this.layoutHeight - screenYDown;
		final RtsOverlayState state = RtsOverlayState.get();
		final RpgHudLayout layout = activeLayout();

		// Any additional DOWN cancels the pending pickup, while its original UP stays captured.
		if (this.lootPointer != Integer.MIN_VALUE) {
			this.lootCancelled = true;
		}
		if (this.recallMenu.visible()) {
			this.recallMenu.down(pointerId, x, y);
			return true;
		}
		if (this.shop.pointerDown(pointerId, x, y)) return true;
		if (hidesConsole() && layout.module(RpgHudLayout.MOD_RECALL).visible && this.recallRect.contains(x, y)) {
			this.recallCapturedPointers.add(pointerId);
			if (this.recallPointer == Integer.MIN_VALUE) {
				this.recallPointer = pointerId;
				this.recallDownAt = System.nanoTime();
				this.recallDownX = x;
				this.recallDownY = y;
				this.recallDragged = false;
				this.recallGestureHero = controlledUnit();
			}
			return true;
		}
		// ④ Joystick: strictly non-penetrating capture.
		if (layout.module(RpgHudLayout.MOD_JOYSTICK).visible
				&& (this.joystickPointer == Integer.MIN_VALUE)
				&& this.joystickCircle.contains(x, y, 1.15f)) {
			this.joystickPointer = pointerId;
			this.joystickYieldedToItemOrder = false;
			this.peekHoldRemainingSec = 0f;
			updateJoystickVector(x, y);
			this.followHoldRemainingSec = state.rpgFollowHoldSec();
			this.lootDrawerOpen = false;
			hapticTap();
			return true;
		}

		// When a shop/building console is open, still allow tapping ② Hero / ③ Warehouse to jump back.
		if (!hidesConsole()) {
			if (layout.module(RpgHudLayout.MOD_UNITS).visible) {
				if (this.heroPortraitRect.contains(x, y)) {
					selectHeroAndCenter();
					return true;
				}
				if (this.warehousePortraitRect.contains(x, y)) {
					selectWarehouseAndCenter();
					return true;
				}
			}
			return false;
		}

		if (KxRuntime.LOOT.enabled() && layout.module(RpgHudLayout.MOD_PICKUP).visible && layout.module(RpgHudLayout.MOD_LOOT_DRAWER).visible
				&& this.lootListBtn.contains(x, y)) {
			this.lootDrawerOpen = !this.lootDrawerOpen;
			hapticTap();
			return true;
		}
		if (this.lootDrawerOpen) {
			if (beginLootDrawerGesture(pointerId, x, y)) {
				return true;
			}
			if (!this.pickupBtn.contains(x, y, 1.12f)) this.lootDrawerOpen = false;
		}
		if (!state.rpgSkillsHidden() && handleLearningDown(pointerId, x, y, layout)) return true;

		// ① Minimap.
		if (layout.module(RpgHudLayout.MOD_MINIMAP).visible) {
			if (this.pingBtn.contains(x, y)) {
				triggerMinimapPing();
				hapticTap();
				return true;
			}
			if (this.minimapRect.contains(x, y)) {
				if (this.actionPointer == Integer.MIN_VALUE) {
					this.actionPointer = pointerId;
					this.actionKind = DragKind.MINIMAP;
					lookAtMinimap(screenX, screenYDown);
				}
				return true;
			}
		}

		// ②③ Hero / Warehouse / Transfer / Follow.
		if (layout.module(RpgHudLayout.MOD_UNITS).visible) {
			if (this.heroPortraitRect.contains(x, y)) {
				selectHeroAndCenter();
				hapticTap();
				return true;
			}
			if (this.warehousePortraitRect.contains(x, y)) {
				selectWarehouseAndCenter();
				hapticTap();
				return true;
			}
			if (this.transferBtn.contains(x, y)) {
				transferItemsBetweenHeroAndWarehouse();
				hapticTap();
				return true;
			}
			if (this.cameraLockBtn.contains(x, y)) {
				this.cameraLocked = !this.cameraLocked;
				this.peekHoldRemainingSec = 0f;
				if (this.cameraLocked) {
					this.lookOffsetX = 0f;
					this.lookOffsetY = 0f;
				}
				showToast(this.cameraLocked ? "镜头锁定：智能跟随" : "镜头：自由视角");
				hapticTap();
				return true;
			}
		}

		// Editable Target Lock HUD & Camera Recenter pill.
		if (layout.module(RpgHudLayout.MOD_TARGET_LOCK).visible && (this.manualLockedEnemy != null)
				&& this.targetLockRect.contains(x, y)) {
			if (this.targetUnlockBtn.contains(x, y)) {
				this.manualLockedEnemy = null;
		this.targetTrailUnit = null;
		this.targetHpTrailFrac = 1f;
		this.targetTrailHoldSec = 0f;
				cancelApproach();
				showToast("已取消目标锁定");
				hapticTap();
			}
			return true;
		}
		if ((this.ui.activeCommand != null) && (this.ui.draggingItem == null)
				&& this.recenterCamBtn.contains(x, y)) {
			cancelActiveCommandSafely();
			showToast("已取消选目标");
			hapticTap();
			return true;
		}
		if (isCameraPeeking() && this.recenterCamBtn.contains(x, y)) {
			this.lookOffsetX = 0f;
			this.lookOffsetY = 0f;
			this.peekHoldRemainingSec = 0f;
			hapticTap();
			return true;
		}

		// ⑩ Separate Top Pills — A: Quests / Allies / Chat / Zoom.
		if (layout.module(RpgHudLayout.MOD_TOP_ACTIONS).visible) {
			if (this.questBtn.contains(x, y)) {
				this.ui.menus.toggleQuestDialog();
				hapticTap();
				return true;
			}
			if (this.alliesBtn.contains(x, y)) {
				this.ui.menus.toggleAllianceDialog();
				hapticTap();
				return true;
			}
			if (this.chatBtn.contains(x, y)) {
				this.ui.menus.toggleChatEntry();
				hapticTap();
				return true;
			}
			if (this.zoomBtn.contains(x, y)) {
				cycleCameraZoom();
				hapticTap();
				return true;
			}
		}

		// ⑧ Separate Top Pills — C: Multiboard & Menu.
		if (layout.module(RpgHudLayout.MOD_TOP_MENU).visible) {
			if (this.menuBtn.contains(x, y)) {
				if (this.ui.openMenuAction != null) {
					this.ui.openMenuAction.run();
				}
				hapticTap();
				return true;
			}
			if (this.multiboardBtn.contains(x, y)) {
				state.setRpgMultiboardHidden(!state.rpgMultiboardHidden());
				showToast(state.rpgMultiboardHidden() ? "多面板：已隐藏" : "多面板：已显示");
				hapticTap();
				return true;
			}
			if (this.skillToggleBtn.contains(x, y)) {
				if (!isCustomScheme()) state.setRpgSkillsHidden(!state.rpgSkillsHidden());
				showToast(isCustomScheme() ? "LOL 八键常驻：G C F D / Q W E R" : state.rpgSkillsHidden() ? "技能栏：已关闭" : "技能栏：已显示");
				hapticTap();
				return true;
			}
		}

		// ⑤ Classic War3 bottom info panel (tap recenters camera).
		if (layout.module(RpgHudLayout.MOD_CLASSIC_STATS).visible && this.statsBarRect.contains(x, y)) {
			this.lookOffsetX = 0f;
			this.lookOffsetY = 0f;
			return true;
		}

		// ⑥ Custom text command & keyboard buttons from RpgHudLayout.
		final List<RpgHudLayout.CommandButton> cmds = layout.commands();
		for (int i = 0; i < cmds.size(); i++) {
			final RpgHudLayout.CommandButton cb = cmds.get(i);
			if (cb.visible && this.customCmdRects.get(i).contains(x, y)) {
				if (RpgHudLayout.isKeyCommand(cb.command)) {
					final int keyCode = RpgHudLayout.parseKeyCode(cb.command);
					if (keyCode >= 0) {
						releaseHeldCustomKey();
						beginAction(pointerId, DragKind.KEY, i, x, y);
						this.activeKeyCode = keyCode;
						this.ui.keyDown(keyCode);
					}
				}
				else {
					executeCustomCommand(cb);
				}
				hapticTap();
				return true;
			}
		}

		// ⑨ Redesigned HoK-style right inventory: integrated Hero/Warehouse tabs + collapse + compact footer.
		if (layout.module(RpgHudLayout.MOD_INVENTORY).visible) {
			if (this.inventoryCollapseBtn.contains(x, y)) {
				if (!isCustomScheme()) state.setRpgInventoryCollapsed(!state.rpgInventoryCollapsed());
				ensureLayout();
				showToast(state.rpgInventoryCollapsed() ? "背包已折叠" : "背包已展开");
				hapticTap();
				return true;
			}
			if (this.inventoryHeroTabRect.contains(x, y)) {
				toggleBagView();
				hapticTap();
				return true;
			}
			if (isCustomScheme() || !state.rpgInventoryCollapsed()) {
				if (this.inventoryFooterTransferBtn.contains(x, y)) {
					transferItemsBetweenHeroAndWarehouse();
					hapticTap();
					return true;
				}
				if (this.inventoryFooterQuickBtn.contains(x, y)) {
					if (!isCustomScheme()) state.setRpgQuickCast(!state.rpgQuickCast());
					showToast(state.rpgQuickCast() ? "快捷施法：开" : "快捷施法：关");
					hapticTap();
					return true;
				}
				for (int i = 0; i < ITEM_SLOTS; i++) {
					if (this.itemSlotRects[i].contains(x, y)) {
						beginAction(pointerId, DragKind.ITEM, i, x, y);
						hapticTap();
						return true;
					}
				}
			}
			if (isCustomScheme() && this.inventoryPanelRect.contains(x, y)) {
				return true;
			}
		}

		// 【新增·修复】Item Pickup & Loot List.
		if (KxRuntime.LOOT.enabled() && layout.module(RpgHudLayout.MOD_PICKUP).visible) {
			if (this.pickupBtn.contains(x, y, 1.12f)) {
				beginLootGesture(pointerId, x, y, LOOT_PICKUP);
				return true;
			}
		}

		// Contextual NPC / Shop / Waygate interact button.
		if (KxRuntime.SHOP.enabled() && layout.module(RpgHudLayout.MOD_NPC).visible && !this.shop.isOpen() && (this.nearbyShopOrGate != null)
				&& this.npcInteractBtn.contains(x, y)) {
			interactWithNearbyShopOrGate();
			hapticTap();
			return true;
		}

		final boolean skillsHidden = !isCustomScheme() && state.rpgSkillsHidden();
		if (skillsHidden && this.skillShowPill.contains(x, y)) {
			state.setRpgSkillsHidden(false);
			showToast("技能栏：已显示");
			hapticTap();
			return true;
		}
		if (!isCustomScheme() && !skillsHidden && layout.module(RpgHudLayout.MOD_STOP).visible && this.stopCircle.contains(x, y, 1.15f)) {
			issueImmediateUnitOrder(OrderIds.stop);
			showToast("停止 (S)");
			hapticTap();
			return true;
		}
		if (!isCustomScheme() && !skillsHidden && layout.module(RpgHudLayout.MOD_HOLD).visible && this.holdCircle.contains(x, y, 1.15f)) {
			issueImmediateUnitOrder(OrderIds.holdposition);
			showToast("保持原位 (H)");
			hapticTap();
			return true;
		}

		final CUnit driven = controlledUnit();
		if (!skillsHidden && layout.module(RpgHudLayout.MOD_PASSIVE_BAR).visible
				&& handlePassiveDown(pointerId, x, y, layout, driven)) {
			return true;
		}
		if (!isCustomScheme() && !skillsHidden && layout.module(RpgHudLayout.MOD_ITEM_SKILLS).visible) {
			refreshActiveItemSlots(driven);
			for (int k = 0; k < this.activeItemCount; k++) {
				if (this.itemSkillCircles[k].contains(x, y, 1.08f)) {
					final int slot = this.activeItemSlots[k];
					beginAction(pointerId, DragKind.ITEM_SKILL, slot, x, y);
					describeItemSkillAim(driven, slot);
					hapticTap();
					return true;
				}
			}
		}
		if (!skillsHidden) {
			for (int i = 0; i < activeSkillSlotCount(); i++) {
				final String modId = isCustomScheme() ? RpgHudLayout.lolSkillModuleId(i) : RpgControls.skill(i);
				if (!isCustomScheme() && !layout.module(modId).visible) {
					continue;
				}
				final int learnIndex = learningIndexForSlot(driven, i);
				if (layout.module(RpgHudLayout.MOD_LEARN_BADGE).visible && canLearnSkill(driven, learnIndex)
						&& this.learnCircles[i].contains(x, y, 1.4f)) {
					learnHeroSkill(learnIndex);
					hapticTap();
					return true;
				}
				if (!isCustomScheme() && this.autoCastCircles[i].contains(x, y, 1.4f) && toggleSkillAutocast(driven, i)) {
					hapticTap();
					return true;
				}
				if (this.skillCircles[i].contains(x, y, 1.06f)) {
					if (!isCustomScheme() && resolveSkillButton(driven, i) == null && resolveHeroSkillAbility(driven, i) == null) continue;
					beginAction(pointerId, DragKind.SKILL, i, x, y);
					describeSkillAim(driven, i);
					hapticTap();
					return true;
				}
			}
		}

		// Combat cluster: attack targets and skill pages.
		if (layout.module(RpgHudLayout.MOD_COMBAT).visible) {
			if (this.minionCircle.contains(x, y, 1.15f)) {
				beginAction(pointerId, DragKind.ATTACK, ATTACK_MINION, x, y);
				hapticTap();
				return true;
			}
			if (this.gateCircle.contains(x, y, 1.15f)) {
				beginAction(pointerId, DragKind.ATTACK, ATTACK_GATE, x, y);
				hapticTap();
				return true;
			}
			if (!isCustomScheme() && !skillsHidden && this.skillPageCircle.contains(x, y, 1.15f)) {
				if (skillSubMenuOpen() && ((this.skillPage + 1) >= skillPageCount(controlledUnit()))) {
					this.ui.commands.openMenu(0);
					this.skillPage = 0;
					showToast("返回主技能栏");
				}
				else {
					this.skillPage = (this.skillPage + 1) % skillPageCount(controlledUnit());
					showToast("技能栏：第 " + (this.skillPage + 1) + " 页");
				}
				hapticTap();
				return true;
			}
			if (this.attackCircle.contains(x, y, 1.05f)) {
				beginAction(pointerId, DragKind.ATTACK, 0, x, y);
				hapticTap();
				return true;
			}
		}

		// Tap floating pickup indicator over ground item.
		if (tapWorldPickupMarker(x, y)) {
			hapticTap();
			return true;
		}

		// Free world camera swipe candidate even while camera follow is locked.
		if ((this.actionPointer == Integer.MIN_VALUE) && (this.worldPanCandidate == Integer.MIN_VALUE)) {
			this.worldPanCandidate = pointerId;
			this.worldPanStartX = x;
			this.worldPanStartY = y;
			this.worldPanLastX = x;
			this.worldPanLastY = y;
		}
		return false;
	}

	boolean pointerMoved(final int pointerId, final float screenX, final float screenYDown) {
		if (this.recallMenu.moved(pointerId, screenX, this.layoutHeight - screenYDown)) return true;
		if (this.recallCapturedPointers.contains(pointerId)) {
			if (pointerId == this.recallPointer) this.recallDragged |= Math.hypot(screenX - this.recallDownX,
					this.layoutHeight - screenYDown - this.recallDownY) > this.unit * 0.024f;
			return true;
		}
		if (this.lootCapturedPointers.contains(pointerId)) {
			if (pointerId == this.lootPointer) {
				this.lootDragged |= Math.hypot(screenX - this.lootDownX,
						this.layoutHeight - screenYDown - this.lootDownY) > this.unit * 0.024f;
			}
			return true;
		}
		if (pointerId == this.learningPointer) {
			this.learningDragged |= Math.hypot(screenX - this.learningDownX,
					this.layoutHeight - screenYDown - this.learningDownY) > this.unit * 0.024f;
			return true;
		}
		if (this.shop.pointerMoved(pointerId, screenX, this.layoutHeight - screenYDown)) return true;
		if (!isActive()) {
			return false;
		}
		final float x = screenX;
		final float y = this.layoutHeight - screenYDown;

		if (pointerId == this.joystickPointer) {
			updateJoystickVector(x, y);
			return true;
		}
		if (pointerId == this.actionPointer) {
			this.actionCurX = x;
			this.actionCurY = y;
			updateItemCarryMode(System.nanoTime(), x, y);
			if (this.actionKind == DragKind.MINIMAP) {
				lookAtMinimap(screenX, screenYDown);
			}
			else if (this.actionKind == DragKind.WORLD_PAN) {
				applyWorldSwipe(x, y);
			}
			else {
				final float dist = (float) Math.hypot(x - this.actionDownX, y - this.actionDownY);
				if (dist > (this.unit * 0.024f)) {
					this.actionDragged = true;
				}
			}
			return true;
		}
		if ((pointerId == this.worldPanCandidate) && hidesConsole()) {
			final float dist = (float) Math.hypot(x - this.worldPanStartX, y - this.worldPanStartY);
			if (dist >= (this.unit * SWIPE_SLOP)) {
				this.worldPanCandidate = Integer.MIN_VALUE;
				this.actionPointer = pointerId;
				this.actionKind = DragKind.WORLD_PAN;
				this.pointerTakenOver = true;
				applyWorldSwipe(x, y);
				return true;
			}
		}
		return false;
	}

	boolean pointerUp(final int pointerId, final float screenX, final float screenYDown, final boolean cancel) {
		if (this.recallMenu.owns(pointerId)) {
			final int choice = this.recallMenu.up(pointerId, screenX, this.layoutHeight - screenYDown, cancel);
			if (choice == RpgRecallMenu.CANCEL || !validRecallMenu()) this.recallMenu.dismiss();
			else if (choice >= 0) {
				showToast(this.recallMenu.save(recallPreferences(), choice));
				hapticTap();
			}
			return true;
		}
		if (pointerId != this.recallPointer && this.recallCapturedPointers.remove(pointerId)) return true;
		if (pointerId == this.recallPointer) {
			this.recallCapturedPointers.remove(pointerId);
			this.recallPointer = Integer.MIN_VALUE;
			if (!cancel && !this.recallDragged && isActive() && controlledUnit() == this.recallGestureHero
					&& RpgControlAdapter.inputAllowed(this.ui) && activeLayout().module(RpgHudLayout.MOD_RECALL).visible
					&& this.recallRect.contains(screenX, this.layoutHeight - screenYDown)) {
				if (System.nanoTime() - this.recallDownAt >= 800_000_000L) showRecallSettings();
				else recallHero();
			}
			this.recallGestureHero = null;
			return true;
		}
		if (pointerId == this.passivePointer) {
			this.passivePointer = Integer.MIN_VALUE;
			this.passiveInfoSkill = null;
			this.passiveInfoUnit = null;
			return true;
		}
		if (this.lootCapturedPointers.remove(pointerId)) {
			if (pointerId == this.lootPointer) {
				finishLootGesture(cancel, screenX, this.layoutHeight - screenYDown);
			}
			return true;
		}
		if (pointerId == this.learningPointer) {
			this.learningPointer = Integer.MIN_VALUE;
			final long held = System.nanoTime() - this.learningDownAt;
			final boolean moved = this.learningDragged || Math.hypot(screenX - this.learningDownX,
					this.layoutHeight - screenYDown - this.learningDownY) > this.unit * 0.024f;
			if (!cancel && !moved && !isSkillInfoHold(held, false) && isActive()
					&& controlledUnit() == this.learningGestureUnit && this.learningGestureSkill != null) {
				final War3ID learnedId = this.learningGestureSkill;
				learnHeroSkill(this.learningGestureUnit, learnedId);
				if (this.learningOwner != null) {
					final LearningState ls = this.learningStates.get(this.learningOwner);
					if (ls != null) {
						ls.flashSkill = learnedId;
						ls.flashTimer = 0.36f;
					}
				}
			}
			this.learningGestureSkill = null;
			this.learningGestureUnit = null;
			return true;
		}
		if (this.shop.pointerUp(pointerId, screenX, this.layoutHeight - screenYDown, cancel)) return true;
		final float x = screenX;
		final float y = this.layoutHeight - screenYDown;

		if (pointerId == this.joystickPointer) {
			this.joystickPointer = Integer.MIN_VALUE;
			this.joyNormX = 0f;
			this.joyNormY = 0f;
			this.busyHoldStartAt = 0L;
			this.followHoldRemainingSec = RtsOverlayState.get().rpgFollowHoldSec();
			if (!cancel) {
				stopWalkingIfNotBusy();
			}
			return true;
		}
		if (pointerId == this.worldPanCandidate) {
			this.worldPanCandidate = Integer.MIN_VALUE;
			return false;
		}
		if (pointerId == this.actionPointer) {
			if (((this.actionKind == DragKind.SKILL) || (this.actionKind == DragKind.ITEM_SKILL)
					|| (this.actionKind == DragKind.ATTACK)) && !cancel) {
				this.actionCurX = x;
				this.actionCurY = y;
				this.actionDragged |= Math.hypot(x - this.actionDownX, y - this.actionDownY) > (this.unit * 0.024f);
				if (this.actionDragged) {
					updateLiveAim(controlledUnit());
				}
			}
			updateItemCarryMode(System.nanoTime(), x, y);
			final DragKind kind = this.actionKind;
			final int idx = this.actionIndex;
			final boolean dragged = this.actionDragged;
			final boolean carrying = this.actionCarryingItem;
			final float downX = this.actionDownX;
			final float downY = this.actionDownY;
			final long heldNanos = System.nanoTime() - this.actionDownAt;
			final boolean validAim = this.aimWorldValid;
			final float wx = this.aimWorldX;
			final float wy = this.aimWorldY;
			final CUnit lockedEnemy = this.aimLockedEnemy;

			this.actionPointer = Integer.MIN_VALUE;
			this.actionKind = DragKind.NONE;
			this.actionIndex = -1;
			this.actionDragged = false;
			this.actionCarryingItem = false;
			this.aimWorldValid = false;
			this.aimLockedEnemy = null;

			if (kind == DragKind.KEY) {
				releaseHeldCustomKey();
				return true;
			}

			if (!cancel && isActive()) {
				switch (kind) {
				case ATTACK:
					if ((controlledUnit() != this.attackGestureUnit) || (this.heldAttackIssued && !dragged)) {
						break;
					}
					if (idx == ATTACK_ALL) {
						finishAttackAction(x, y, dragged, validAim, wx, wy, lockedEnemy);
					}
					else if (!dragged || !this.cancelCircle.contains(x, y, 1.30f)) {
						attackSpecial(idx == ATTACK_MINION);
					}
					break;
				case SKILL:
					finishSkillAction(idx, x, y, dragged, heldNanos, validAim, wx, wy, lockedEnemy);
					break;
				case ITEM_SKILL:
					finishItemSkillAction(idx, x, y, dragged, heldNanos, validAim, wx, wy, lockedEnemy);
					break;
				case ITEM:
					finishItemAction(idx, downX, downY, x, y, dragged, carrying, validAim, wx, wy, lockedEnemy);
					break;
				case MINIMAP:
				case WORLD_PAN:
					break;
				default:
					break;
				}
			}
			return true;
		}
		return false;
	}

	private void beginAction(final int pointerId, final DragKind kind, final int index, final float x, final float y) {
		this.heldAttackIssued = false;
		this.attackGestureUnit = kind == DragKind.ATTACK ? controlledUnit() : null;
		if (isCustomScheme() && kind == DragKind.SKILL) {
			this.lolGestureUnit = controlledUnit();
			prepareLolCommands();
			final CommandCardIcon button = resolveSkillButton(this.lolGestureUnit, index);
			this.lolGestureAbility = button == null ? 0 : button.getAbilityHandleId();
			this.lolGestureOrder = button == null ? 0 : button.getOrderId();
			this.lolGestureMenu = this.ui.commands == null ? 0 : this.ui.commands.getSubMenuOrderId();
		}
		this.actionPointer = pointerId;
		this.actionKind = kind;
		this.actionIndex = index;
		this.actionDownX = x;
		this.actionDownY = y;
		this.actionCurX = x;
		this.actionCurY = y;
		this.actionDownAt = System.nanoTime();
		this.actionDragged = false;
		this.actionCarryingItem = false;
		this.aimWorldValid = false;
		this.aimLockedEnemy = null;
	}

	private void describeSkillAim(final CUnit unit, final int slotIndex) {
		this.skillAimUnit = unit;
		this.aimShape.shape = MobileAimShape.Shape.NONE;
		this.aimShape.range = 0f;
		this.aimShape.area = 0f;
		if ((unit == null) || (this.ui.localPlayer == null)) {
			return;
		}
		final CommandCardIcon btn = resolveSkillButton(unit, slotIndex);
		if (btn == null) {
			return;
		}
		CAbility found = null;
		for (final CAbility ab : unit.getAbilities()) {
			if (ab.getHandleId() == btn.getAbilityHandleId()) {
				found = ab;
				break;
			}
		}
		this.aimShape.describe(this.ui.war3MapViewer.simulation, unit, this.ui.localPlayer.getId(), found,
				btn.getOrderId());
	}

	private void describeItemSkillAim(final CUnit unit, final int slotIndex) {
		this.skillAimUnit = unit;
		this.aimShape.shape = MobileAimShape.Shape.NONE;
		this.aimShape.range = 0f;
		this.aimShape.area = 0f;
		if ((unit == null) || (this.ui.localPlayer == null)) {
			return;
		}
		final CAbilityInventory inv = unit.getInventoryData();
		if (inv == null) {
			return;
		}
		final boolean nineSlots = (this.ui.war3MapViewer != null) && (this.ui.war3MapViewer.getGameData() != null)
				&& this.ui.war3MapViewer.getGameData().isUseNineItemInventory();
		final int orderId = OrderIds.itemUseFirst(nineSlots) + slotIndex;
		final CAbility primary = inv.getPrimaryItemAbilityInSlot(slotIndex);
		if (primary != null) {
			this.aimShape.describe(this.ui.war3MapViewer.simulation, unit, this.ui.localPlayer.getId(), primary,
					orderId);
		}
		if (this.aimShape.shape == MobileAimShape.Shape.NONE) {
			this.aimShape.describe(this.ui.war3MapViewer.simulation, unit, this.ui.localPlayer.getId(), inv, orderId);
		}
	}

	private void refreshActiveItemSlots(final CUnit unit) {
		this.activeItemCount = 0;
		if ((unit == null) || unit.isDead()) {
			return;
		}
		final CAbilityInventory inv = unit.getInventoryData();
		if (inv == null) {
			return;
		}
		for (int i = 0; i < ITEM_SLOTS; i++) {
			final CItem item = inv.getItemInSlot(i);
			if ((item != null) && item.isActivelyUsed()) {
				this.activeItemSlots[this.activeItemCount++] = i;
			}
		}
	}

	private void updateJoystickVector(final float x, final float y) {
		final float dx = x - this.joystickCircle.cx;
		final float dy = y - this.joystickCircle.cy;
		final float r = Math.max(1f, this.joystickCircle.r);
		final float dist = (float) Math.hypot(dx, dy);
		if (dist > r) {
			this.joyNormX = dx / dist;
			this.joyNormY = dy / dist;
		}
		else {
			this.joyNormX = dx / r;
			this.joyNormY = dy / r;
		}
	}

	private void applyWorldSwipe(final float x, final float y) {
		final float dx = x - this.worldPanLastX;
		final float dy = y - this.worldPanLastY;
		this.worldPanLastX = x;
		this.worldPanLastY = y;
		final float invert = GameOptions.get().isInvertScreenDrag() ? 1f : -1f;
		final float scale = (2.1f * RpgControlAdapter.panSpeed()) * invert;
		this.lookOffsetX = clamp(this.lookOffsetX + (dx * scale), -2400f, 2400f);
		this.lookOffsetY = clamp(this.lookOffsetY + (dy * scale), -2400f, 2400f);
		if (this.cameraLocked) {
			this.peekHoldRemainingSec = Math.max(1.8f, RtsOverlayState.get().rpgFollowHoldSec());
		}
	}

	private void lookAtMinimap(final float screenX, final float screenYDown) {
		final CUnit unit = controlledUnit();
		if (unit == null) {
			return;
		}
		this.minimapHeap.set(screenX, screenYDown);
		this.ui.uiViewport.unproject(this.minimapHeap);
		final Vector2 worldPoint = this.ui.meleeUIMinimap.getWorldPointFromScreen(this.minimapHeap.x,
				this.minimapHeap.y);
		if (worldPoint == null) {
			return;
		}
		this.ui.getCameraManager().clampToBounds(worldPoint);
		this.lookOffsetX = worldPoint.x - unit.getX();
		this.lookOffsetY = worldPoint.y - unit.getY();
	}

	// ----------------------------------------------------------------------------------------------- actions

	private void updateAutoAttack(final CUnit unit) {
		if (!isActive() || !RtsOverlayState.get().rpgAutoAttack() || unit == null || !unit.isHero()
				|| this.ui.war3MapViewer.isReplayPlayback() || this.ui.war3MapViewer.isGamePaused()
				|| this.shop.isOpen() || this.lootDrawerOpen || !hidesConsole() || this.ui.activeCommand != null
				|| (this.ui.chat != null && this.ui.chat.isEntryOpen())
				|| this.learningPointer != Integer.MIN_VALUE
				|| this.ui.draggingItem != null || this.actionKind != DragKind.NONE || this.autoStopped) {
			cancelApproach();
			return;
		}
		final int tick = this.ui.war3MapViewer.simulation.getGameTurnTick();
		final boolean lostTarget = this.autoAttackTarget != null
				&& !canRpgEngage(unit, this.autoAttackTarget, this.autoAttackKind);
		if (lostTarget || tick >= this.nextAutoScanTick) {
			this.autoAttackTarget = pickAutoTarget(unit, this.autoAttackKind);
			this.nextAutoScanTick = tick + Math.max(1, (int) Math.ceil(0.1 / WarsmashConstants.SIMULATION_STEP_TIME));
		}
		if (this.joystickPointer != Integer.MIN_VALUE || !CBehaviorRpgIdle.mayAcquire(unit)) {
			return;
		}
		if (CBehaviorRpgIdle.mayStand(unit)) {
			if (!this.attackPending) issueGuardedStand(unit);
			return;
		}
		final CWidget target = this.autoAttackTarget;
		if (target == null) {
			resetAutoChase();
			return;
		}
		if (canRpgAttack(unit, target, this.autoAttackKind)) {
			if (isBusyCastingOrSwinging(unit) || tick < unit.getCooldownEndTime()) {
				return;
			}
			issueRpgSwing(unit, this.autoAttackKind, null, false, 0f, 0f, true);
			return;
		}
		updateAutoChase(unit, target, tick);
	}

	/**
	 * The passive attack's second half: an enemy outside the weapon's reach is walked into while the leash allows,
	 * instead of being ignored until it happens to step inside the range circle.
	 */
	private void updateAutoChase(final CUnit unit, final CWidget target, final int tick) {
		if (!RtsOverlayState.get().rpgAutoChase() || !canRpgChase(unit, target, this.autoAttackKind)) {
			return;
		}
		if (isRpgApproaching(unit)) {
			this.autoChaseWalking = true;
			return;
		}
		if (this.autoChaseWalking) {
			// The walk ended: arrived, gave up or was cancelled. Wait out a retry delay so it cannot oscillate.
			this.autoChaseWalking = false;
			this.autoChaseRetryTick = CBehaviorRpgApproach.ticksUntil(this.ui.war3MapViewer.simulation,
					AUTO_CHASE_RETRY_SECONDS);
			return;
		}
		if (this.approachPending || (tick < this.autoChaseRetryTick)) {
			return;
		}
		// One walk order per third of a second at most, so a rejected or instantly finished walk cannot be spammed.
		final int minGap = Math.max(1,
				(int) Math.ceil(0.35 / WarsmashConstants.SIMULATION_STEP_TIME));
		if ((this.autoChaseIssuedTick != 0) && ((tick - this.autoChaseIssuedTick) < minGap)) {
			return;
		}
		if ((this.autoChaseTarget != target) || !this.autoChaseAnchorSet) {
			this.autoChaseTarget = target;
			this.autoChaseAnchorX = unit.getX();
			this.autoChaseAnchorY = unit.getY();
			this.autoChaseAnchorSet = true;
			this.autoChaseUntilTick = CBehaviorRpgApproach.ticksUntil(this.ui.war3MapViewer.simulation,
					AUTO_CHASE_SECONDS);
		}
		final float walked = (float) Math.hypot(unit.getX() - this.autoChaseAnchorX,
				unit.getY() - this.autoChaseAnchorY);
		if ((walked >= AUTO_CHASE_LEASH) || (tick >= this.autoChaseUntilTick)) {
			// The leash is spent for this target: keep the anchor so later frames cannot start the walk again.
			this.autoChaseRetryTick = CBehaviorRpgApproach.ticksUntil(this.ui.war3MapViewer.simulation,
					AUTO_CHASE_RETRY_SECONDS);
			return;
		}
		final CAbilityAttack ability = unit.getFirstAbilityOfType(CAbilityAttack.class);
		if ((ability == null) || ability.isDisabled() || unit.isMovementDisabled()) {
			return;
		}
		this.ui.unitOrderListener.issueTargetOrder(unit.getHandleId(), ability.getHandleId(), OrderIds.rpgchase,
				target.getHandleId(), false);
		this.approachPending = true;
		this.approachOrderedAt = System.nanoTime();
		this.autoChaseIssuedTick = tick;
		this.approachOwner = unit;
		this.lastAttackUnit = unit;
		this.lastAttackTarget = target;
		this.lastAttackHitNanos = System.nanoTime();
	}

	private static boolean isRpgApproaching(final CUnit unit) {
		final CBehavior behavior = unit.getCurrentBehavior();
		return (behavior instanceof CBehaviorMove)
				&& (((CBehaviorMove) behavior).getRangedBehavior() instanceof CBehaviorRpgApproach);
	}

	private void resetAutoChase() {
		this.autoChaseTarget = null;
		this.autoChaseAnchorSet = false;
		this.autoChaseWalking = false;
		this.approachPending = false;
	}

	private void issueGuardedStand(final CUnit unit) {
		final CAbilityAttack attack = unit.getFirstAbilityOfType(CAbilityAttack.class);
		if (attack != null && !attack.isDisabled() && !unit.getCurrentAttacks().isEmpty()) {
			this.ui.unitOrderListener.issueImmediateOrder(unit.getHandleId(), attack.getHandleId(), OrderIds.rpgstand, false);
		}
	}

	private void cancelApproach() {
		this.approachPending = false;
		if (this.approachOwner != null) {
			issueGuardedStand(this.approachOwner);
			this.approachOwner = null;
		}
	}

	private void updateHeldAttack(final CUnit unit, final long now) {
		if ((this.actionKind != DragKind.ATTACK) || this.actionDragged || (unit != this.attackGestureUnit)
				|| ((now - this.actionDownAt) < 180_000_000L)) {
			return;
		}
		this.heldAttackIssued |= issueRpgSwing(this.actionIndex, null, false, 0, 0);
	}

	private void finishAttackAction(final float x, final float y, final boolean dragged, final boolean validAim,
			final float aimWx, final float aimWy, final CUnit lockedEnemy) {
		if (dragged && this.cancelCircle.contains(x, y, 1.30f)) {
			return;
		}
		if (dragged && (lockedEnemy != null) && RtsOverlayState.get().rpgPreciseAttack()) {
			this.manualLockedEnemy = lockedEnemy;
			final CUnit unit = controlledUnit();
			if (RtsOverlayState.get().rpgAutoAttack() && unit != null && !canRpgAttack(unit, lockedEnemy, ATTACK_ALL)) {
				this.autoStopped = false;
				this.autoAttackKind = ATTACK_ALL;
				if (this.joystickPointer == Integer.MIN_VALUE && !isBusyCastingOrSwinging(unit)
						&& CBehaviorRpgApproach.weaponFor(this.ui.war3MapViewer.simulation, unit, lockedEnemy) != null) {
					final CAbilityAttack ability = unit.getFirstAbilityOfType(CAbilityAttack.class);
					this.ui.unitOrderListener.issueTargetOrder(unit.getHandleId(), ability.getHandleId(),
							OrderIds.rpgapproach, lockedEnemy.getHandleId(), false);
					this.approachOwner = unit;
					this.lastAttackUnit = unit;
					this.lastAttackTarget = lockedEnemy;
				}
				return;
			}
		}
		issueRpgSwing(ATTACK_ALL, dragged ? lockedEnemy : null, dragged && validAim, aimWx, aimWy);
	}

	private void attackSpecial(final boolean minionsOnly) {
		// A short tap on the existing gate button still supports nearby portal interaction.
		final CUnit unit = controlledUnit();
		if (!minionsOnly && (unit != null) && !unit.isDead()) {
			final CWidget gate = pickStructureOrGate(unit, Math.max(1000f, attackRangeOf(unit) + 250f));
			if ((gate != null) && isPortalUnit(unit, gate) && issueSmartOrder(unit, gate)) {
				return;
			}
		}
		issueRpgSwing(minionsOnly ? ATTACK_MINION : ATTACK_GATE, null, false, 0, 0);
	}

	/** Each command is one synchronized swing; holding schedules the next after the shared cooldown. */
	private boolean issueRpgSwing(final int kind, final CUnit explicitTarget, final boolean directional,
			final float aimX, final float aimY) {
		this.autoStopped = false;
		this.autoAttackKind = kind;
		return issueRpgSwing(controlledUnit(), kind, explicitTarget, directional, aimX, aimY, false);
	}

	private boolean issueRpgSwing(final CUnit unit, final int kind, final CUnit explicitTarget, final boolean directional,
			final float aimX, final float aimY, final boolean automatic) {
		if ((unit == null) || unit.isDead() || unit.isPaused() || unit.isStunnedBySpell() || unit.isDisableAttacks()) {
			return false;
		}
		final CAbilityAttack ability = unit.getFirstAbilityOfType(CAbilityAttack.class);
		if ((ability == null) || ability.isDisabled() || unit.getCurrentAttacks().isEmpty()) {
			return false;
		}
		final long now = System.nanoTime();
		if ((this.attackPending && ((now - this.attackOrderedAt) < ORDER_LAG_NANOS))
				|| isBusyCastingOrSwinging(unit)
				|| (this.ui.war3MapViewer.simulation.getGameTurnTick() < unit.getCooldownEndTime())) {
			return false;
		}
		CWidget target = null;
		if (directional) {
			if (canRpgAttack(unit, explicitTarget, kind)) {
				target = explicitTarget;
			}
		}
		else {
			target = automatic ? this.autoAttackTarget : pickRpgTarget(unit, kind);
			if (!canRpgAttack(unit, target, kind)) target = pickRpgTarget(unit, kind);
		}
		if (automatic && target == null) return false;
		markAttackOrdered();
		this.pendingAttackAbility = ability;
		this.pendingAttackRevision = ability.getRpgOrderRevision();
		if (target != null) {
			this.ui.unitOrderListener.issueTargetOrder(unit.getHandleId(), ability.getHandleId(),
					automatic ? OrderIds.rpgautoattack : OrderIds.rpgattack, target.getHandleId(), false);
		}
		else {
			final double radians = StrictMath.toRadians(unit.getFacing());
			final float x = directional ? aimX : unit.getX() + (float) StrictMath.cos(radians) * 64f;
			final float y = directional ? aimY : unit.getY() + (float) StrictMath.sin(radians) * 64f;
			this.ui.unitOrderListener.issuePointOrder(unit.getHandleId(), ability.getHandleId(), OrderIds.rpgattack,
					x, y, false);
		}
		this.automaticSwing = automatic;
		this.approachOwner = null;
		this.autoChaseAnchorSet = false;
		this.autoChaseWalking = false;
		this.lastAttackUnit = unit;
		this.lastAttackTarget = target;
		this.lastAttackHitNanos = System.nanoTime();
		return true;
	}

	private CWidget pickRpgTarget(final CUnit unit, final int kind) {
		if (canRpgAttack(unit, this.manualLockedEnemy, kind)) return this.manualLockedEnemy;
		if (canRpgAttack(unit, this.autoAttackTarget, kind)) return this.autoAttackTarget;
		if (this.lastAttackUnit == unit && canRpgAttack(unit, this.lastAttackTarget, kind)) return this.lastAttackTarget;
		if (unit.getCurrentBehavior() instanceof CBehaviorAttack) {
			final com.etheller.warsmash.viewer5.handlers.w3x.simulation.abilities.targeting.AbilityTarget current =
					((CBehaviorAttack) unit.getCurrentBehavior()).getTarget();
			if (current instanceof CWidget && canRpgAttack(unit, (CWidget) current, kind)) return (CWidget) current;
		}
		return nearestRpgTarget(unit, kind);
	}

	private boolean canRpgAttack(final CUnit caster, final CWidget target, final int kind) {
		if (!rpgKindAllows(target, kind)) {
			return false;
		}
		return CAbilityAttack.canRpgHit(this.ui.war3MapViewer.simulation, caster, target);
	}

	/** In reach now, or reachable by walking the chase leash: what keeps an engaged target from being dropped. */
	private boolean canRpgEngage(final CUnit caster, final CWidget target, final int kind) {
		return canRpgAttack(caster, target, kind) || canRpgChase(caster, target, kind);
	}

	private boolean canRpgChase(final CUnit caster, final CWidget target, final int kind) {
		if (!RtsOverlayState.get().rpgAutoChase() || !rpgKindAllows(target, kind)) {
			return false;
		}
		return CAbilityAttack.canRpgPursue(this.ui.war3MapViewer.simulation, caster, target, AUTO_CHASE_LEASH);
	}

	private static boolean rpgKindAllows(final CWidget target, final int kind) {
		if (target instanceof CUnit) {
			final CUnit enemy = (CUnit) target;
			if ((kind == ATTACK_MINION && (enemy.isHero() || enemy.isBuilding()))
					|| (kind == ATTACK_GATE && !enemy.isBuilding())) {
				return false;
			}
		}
		else if (kind != ATTACK_GATE) {
			return false;
		}
		return true;
	}

	private CWidget nearestRpgTarget(final CUnit caster, final int kind) {
		CWidget nearest = null;
		float distance = Float.MAX_VALUE;
		for (final CUnit candidate : this.ui.war3MapViewer.simulation.getUnits()) {
			final float d = distanceSquared(caster, candidate);
			if ((d < distance) && canRpgAttack(caster, candidate, kind)) {
				nearest = candidate;
				distance = d;
			}
		}
		if (kind == ATTACK_GATE) {
			for (final CDestructable candidate : this.ui.war3MapViewer.simulation.getDestructables()) {
				final float d = distanceSquared(caster, candidate);
				if ((d < distance) && canRpgAttack(caster, candidate, kind)) {
					nearest = candidate;
					distance = d;
				}
			}
		}
		return nearest;
	}

	/**
	 * The passive attack's own scan: the target in reach wins, and when none is, the nearest enemy inside the chase
	 * radius is walked into. Locked, current and last targets are kept as long as they stay reachable.
	 */
	private CWidget pickAutoTarget(final CUnit caster, final int kind) {
		if (canRpgEngage(caster, this.manualLockedEnemy, kind)) {
			return this.manualLockedEnemy;
		}
		if (canRpgEngage(caster, this.autoAttackTarget, kind)) {
			return this.autoAttackTarget;
		}
		if ((this.lastAttackUnit == caster) && canRpgEngage(caster, this.lastAttackTarget, kind)) {
			return this.lastAttackTarget;
		}
		if (caster.getCurrentBehavior() instanceof CBehaviorAttack) {
			final com.etheller.warsmash.viewer5.handlers.w3x.simulation.abilities.targeting.AbilityTarget current =
					((CBehaviorAttack) caster.getCurrentBehavior()).getTarget();
			if ((current instanceof CWidget) && canRpgEngage(caster, (CWidget) current, kind)) {
				return (CWidget) current;
			}
		}
		final float chaseSquared = AUTO_CHASE_RADIUS * AUTO_CHASE_RADIUS;
		CWidget nearestStrike = null;
		float strikeDistance = Float.MAX_VALUE;
		CWidget nearestChase = null;
		float chaseDistance = Float.MAX_VALUE;
		for (final CUnit candidate : this.ui.war3MapViewer.simulation.getUnits()) {
			final float d = distanceSquared(caster, candidate);
			if (canRpgAttack(caster, candidate, kind)) {
				if (d < strikeDistance) {
					nearestStrike = candidate;
					strikeDistance = d;
				}
			}
			else if ((d <= chaseSquared) && (d < chaseDistance) && canRpgChase(caster, candidate, kind)) {
				nearestChase = candidate;
				chaseDistance = d;
			}
		}
		if (kind == ATTACK_GATE) {
			for (final CDestructable candidate : this.ui.war3MapViewer.simulation.getDestructables()) {
				final float d = distanceSquared(caster, candidate);
				if (canRpgAttack(caster, candidate, kind)) {
					if (d < strikeDistance) {
						nearestStrike = candidate;
						strikeDistance = d;
					}
				}
				else if ((d <= chaseSquared) && (d < chaseDistance) && canRpgChase(caster, candidate, kind)) {
					nearestChase = candidate;
					chaseDistance = d;
				}
			}
		}
		return nearestStrike != null ? nearestStrike : nearestChase;
	}

	private CAbility attackAbilityFor(final CUnit unit, final CWidget target) {
		for (final CAbility ability : unit.getAbilities()) {
			ability.checkCanTarget(this.ui.war3MapViewer.simulation, unit, this.ui.localPlayer.getId(), OrderIds.attack,
					false, target, CWidgetAbilityTargetCheckReceiver.INSTANCE.reset());
			if (CWidgetAbilityTargetCheckReceiver.INSTANCE.getTarget() != null) {
				return ability;
			}
		}
		return null;
	}

	private CUnit pickAttackUnit(final CUnit caster, final float reach, final boolean minionsOnly) {
		final CSimulation game = this.ui.war3MapViewer.simulation;
		final int playerIndex = this.ui.localPlayer.getId();
		final int priority = minionsOnly ? GameOptions.get().getCreepPriority() : GameOptions.get().getTargetPriority();
		CUnit best = null;
		float bestScore = Float.MAX_VALUE;
		float bestDistance = Float.MAX_VALUE;
		for (final CUnit candidate : game.getUnits()) {
			if ((candidate == caster) || candidate.isDead() || candidate.isHidden() || candidate.isInvulnerable()
					|| !candidate.isVisible(game, playerIndex) || (candidate.getPlayerIndex() == playerIndex)
					|| this.ui.localPlayer.hasAlliance(candidate.getPlayerIndex(), CAllianceType.PASSIVE)
					|| (minionsOnly ? (candidate.isHero() || candidate.isBuilding()) : !candidate.isBuilding())) {
				continue;
			}
			final float distance = distanceSquared(caster, candidate);
			if ((distance > (reach * reach)) || (attackAbilityFor(caster, candidate) == null)) {
				continue;
			}
			final float life = Math.max(0f, candidate.getLife());
			final float score = priority == GameOptions.TARGET_LOWEST_HEALTH_PERCENT
					? life / Math.max(1f, candidate.getMaximumLife())
					: (priority == GameOptions.TARGET_LOWEST_HEALTH ? life : distance);
			if ((score < bestScore) || ((score == bestScore) && (distance < bestDistance))) {
				best = candidate;
				bestScore = score;
				bestDistance = distance;
			}
		}
		return best;
	}

	private CWidget pickStructureOrGate(final CUnit caster, final float reach) {
		final CSimulation game = this.ui.war3MapViewer.simulation;
		CWidget best = pickAttackUnit(caster, reach, false);
		float bestDistance = best == null ? reach * reach : distanceSquared(caster, best);
		for (final CDestructable candidate : game.getDestructables()) {
			if (candidate.isDead() || candidate.isInvulnerable()) {
				continue;
			}
			final float distance = distanceSquared(caster, candidate);
			if ((distance < bestDistance) && (attackAbilityFor(caster, candidate) != null)) {
				best = candidate;
				bestDistance = distance;
			}
		}
		final float portalReach = Math.max(reach, 1400f);
		for (final CUnit candidate : game.getUnits()) {
			if (!candidate.isVisible(game, this.ui.localPlayer.getId()) || !isPortalUnit(caster, candidate)) {
				continue;
			}
			final float distance = distanceSquared(caster, candidate);
			if ((distance <= (portalReach * portalReach)) && ((best == null) || (distance <= bestDistance))) {
				best = candidate;
				bestDistance = distance;
			}
		}
		return best;
	}

	private boolean isPortalUnit(final CUnit caster, final CWidget target) {
		if (!(target instanceof CUnit)) {
			return false;
		}
		final CUnit unit = (CUnit) target;
		if ((unit == caster) || unit.isDead() || unit.isHidden()) {
			return false;
		}
		final CSimulation game = this.ui.war3MapViewer.simulation;
		if (CAbilityWayGate.getWayGateAbility(game, caster, unit, true, false) != null) {
			return true;
		}
		final boolean friendlyOrNeutral = (unit.getPlayerIndex() == caster.getPlayerIndex())
				|| this.ui.localPlayer.hasAlliance(unit.getPlayerIndex(), CAllianceType.PASSIVE)
				|| game.isNeutralPlayer(unit.getPlayerIndex());
		if (!friendlyOrNeutral || unit.isHero() || (unit.getFirstAbilityOfType(CAbilitySellItems.class) != null)
				|| (unit.getFirstAbilityOfType(CAbilitySellUnits.class) != null) || (unit.getUnitType() == null)) {
			return false;
		}
		final String name = unit.getUnitType().getName();
		if (name == null) {
			return false;
		}
		final String lower = name.toLowerCase(Locale.ROOT);
		return lower.contains("portal") || lower.contains("waygate") || lower.contains("twin gate");
	}

	private static float distanceSquared(final CWidget from, final CWidget to) {
		final float dx = from.getX() - to.getX();
		final float dy = from.getY() - to.getY();
		return (dx * dx) + (dy * dy);
	}

	boolean toggleSkillAutocast(final CUnit unit, final int slot) {
		ensureCommandCardSyncedForUnit(unit);
		final CommandCardIcon button = resolveSkillButton(unit, slot);
		if ((button == null) || !button.isAutoCastCapable()) {
			return false;
		}
		button.onClick(Input.Buttons.RIGHT);
		showToast("切换自动施法");
		return true;
	}

	static final class SkillInfo {
		final String title;
		final String body;
		/** Optional thumbnail, used by the shop rows; carried items look theirs up instead. */
		final Texture icon;
		/** Gold card instead of the teal one, so goods read the same everywhere. */
		final boolean itemTint;
		/** Where the card should sit, in y-up screen px. NaN means "use the panel the finger is on". */
		final float anchorX, anchorY;

		SkillInfo(final String title, final String body) {
			this(title, body, null, false, Float.NaN, Float.NaN);
		}

		SkillInfo(final String title, final String body, final Texture icon, final boolean itemTint,
				final float anchorX, final float anchorY) {
			this.title = title;
			this.body = body;
			this.icon = icon;
			this.itemTint = itemTint;
			this.anchorX = anchorX;
			this.anchorY = anchorY;
		}
	}

	static boolean isSkillInfoHold(final long heldNanos, final boolean dragged) {
		return !dragged && (heldNanos >= SKILL_INFO_HOLD_NANOS);
	}

	SkillInfo skillInfo(final CUnit unit, final int slot) {
		if ((unit == null) || (slot < 0) || (slot >= activeSkillSlotCount())) {
			return null;
		}
		final CommandCardIcon button = resolveSkillButton(unit, slot);
		if (button != null) {
			final SkillInfo info = skillInfoText(button.getToolTip(), button.getUberTip());
			if (info != null) {
				return info;
			}
		}
		final CAbilityHero heroData = unit.getHeroData();
		if (isCustomScheme() || (heroData == null) || skillSubMenuOpen()) {
			return null;
		}
		final List<War3ID> skills = orderedCombatSkills(unit);
		final int index = (this.skillPage * activeSkillSlotCount()) + slot;
		if (index >= skills.size()) {
			return null;
		}
		final War3ID skillId = skills.get(index);
		final AbilityUI abilityUI = this.ui.war3MapViewer.getAbilityDataUI().getUI(skillId);
		if (abilityUI == null) {
			return null;
		}
		int level = 0;
		for (final CAbility ability : unit.getAbilities()) {
			if (!(ability instanceof CAbilityHero) && skillId.equals(ability.getAlias())) {
				level = ability instanceof CLevelingAbility ? Math.max(1, ((CLevelingAbility) ability).getLevel()) : 1;
				break;
			}
		}
		IconUI icon = level > 0 ? abilityUI.getOnIconUI(level - 1) : abilityUI.getLearnIconUI();
		if (icon == null) {
			icon = abilityUI.getLearnIconUI();
		}
		if (icon == null) {
			icon = abilityUI.getOnIconUI(0);
		}
		return icon == null ? null : skillInfoText(icon.getToolTip(), icon.getUberTip());
	}

	SkillInfo itemInfo(final CUnit unit, final int slot) {
		if ((unit == null) || (slot < 0) || (slot >= ITEM_SLOTS)) {
			return null;
		}
		final CAbilityInventory inv = unit.getInventoryData();
		if (inv == null) {
			return null;
		}
		return itemInfoText(inv.getItemInSlot(slot), false);
	}

	SkillInfo itemInfo(final CItem item) {
		return itemInfoText(item, true);
	}

	private SkillInfo itemInfoText(final CItem item, final boolean groundItem) {
		if (item == null) {
			return null;
		}
		final AbilityDataUI abilityDataUI = (this.ui.war3MapViewer == null) ? null
				: this.ui.war3MapViewer.getAbilityDataUI();
		final ItemUI itemUI = abilityDataUI == null ? null : abilityDataUI.getItemUI(item.getTypeId());
		final IconUI iconUI = itemUI == null ? null : itemUI.getIconUI();
		final String title = firstNonBlank(item.getNameOverride(), itemUI == null ? null : itemUI.getName(),
				iconUI == null ? null : iconUI.getToolTip());
		final String body = firstNonBlank(groundItem ? item.getDescriptionOverride() : null,
				iconUI == null ? null : iconUI.getUberTip(), item.getDescriptionOverride(),
				itemUI == null ? null : itemUI.getDescription(), groundItem ? "暂无物品描述" : null);
		final SkillInfo base = infoText(title, body, "物品");
		return !groundItem || base == null ? base : new SkillInfo(base.title, base.body,
				iconUI == null ? null : iconUI.getIcon(), true, Float.NaN, Float.NaN);
	}

	SkillInfo activeInfo(final long now) {
		if (this.lootPointer != Integer.MIN_VALUE) {
			return validLootGesture() && !this.lootDragged && isSkillInfoHold(now - this.lootDownAt, false)
					? itemInfo(this.lootGestureItem) : null;
		}
		if (this.passivePointer != Integer.MIN_VALUE && this.passiveInfoSkill != null) {
			return learningInfo(this.passiveInfoUnit, this.passiveInfoSkill);
		}
		if (this.learningPointer != Integer.MIN_VALUE && this.learningGestureSkill != null
				&& isSkillInfoHold(now - this.learningDownAt, this.learningDragged)) {
			return learningInfo(this.learningGestureUnit, this.learningGestureSkill);
		}
		// The shop keeps its own finger state; a resting finger there asks for the row's details.
		if (this.shop.holding()) {
			final SkillInfo shopInfo = this.shop.holdInfo();
			if (shopInfo != null) {
				return shopInfo;
			}
		}
		if ((this.actionPointer == Integer.MIN_VALUE)
				|| !isSkillInfoHold(now - this.actionDownAt, this.actionDragged)) {
			return null;
		}
		if (this.actionKind == DragKind.SKILL) {
			return skillInfo(controlledUnit(), this.actionIndex);
		}
		if (this.actionKind == DragKind.ITEM_SKILL) {
			return itemInfo(controlledUnit(), this.actionIndex);
		}
		if (this.actionKind == DragKind.ITEM) {
			return itemInfo(inventoryOwnerUnit(), this.actionIndex);
		}
		return null;
	}

	private static String firstNonBlank(final String... candidates) {
		for (final String candidate : candidates) {
			if ((candidate != null) && !MeleeUIRpgShop.plain(candidate).isEmpty()) {
				return candidate;
			}
		}
		return null;
	}

	private static SkillInfo skillInfoText(final String title, final String body) {
		return infoText(title, body, "技能");
	}

	private static SkillInfo infoText(final String title, final String body, final String fallbackTitle) {
		final String name = MeleeUIRpgShop.plain(title);
		final String description = MeleeUIRpgShop.plain(body);
		return name.isEmpty() && description.isEmpty() ? null
				: new SkillInfo(name.isEmpty() ? fallbackTitle : name, description);
	}

	private void finishSkillAction(final int slotIndex, final float x, final float y, final boolean dragged,
			final long heldNanos, final boolean validAim, final float aimWx, final float aimWy,
			final CUnit lockedEnemy) {
		final CUnit unit = controlledUnit();
		if ((unit == null) || unit.isDead()) {
			return;
		}
		if (dragged && this.cancelCircle.contains(x, y, 1.30f)) {
			cancelActiveCommandSafely();
			return;
		}

		// Inspecting a skill consumes the hold even if no frame was drawn before release.
		if (isSkillInfoHold(heldNanos, dragged) && (skillInfo(unit, slotIndex) != null)) {
			return;
		}
		if (isCustomScheme()) {
			finishLolSkillAction(unit, slotIndex, dragged, validAim, aimWx, aimWy, lockedEnemy);
			return;
		}

		// Clear any lingering targeting command first so the unit's command card is restored before resolving buttons.
		if ((this.ui.activeCommand != null) && (this.ui.draggingItem == null)) {
			cancelActiveCommandSafely();
		}
		ensureCommandCardSyncedForUnit(unit);

		final CommandCardIcon button = resolveSkillButton(unit, slotIndex);
		if (button != null) {
			if (!dragged && button.isAutoCastCapable() && (heldNanos >= AUTOCAST_HOLD_NANOS)) {
				button.onClick(Input.Buttons.RIGHT);
				showToast("切换自动施法");
				return;
			}
			final boolean menuButton = button.isMenuButton();
			button.onClick(Input.Buttons.LEFT);
			if (menuButton) {
				this.skillPage = 0;
				return;
			}
			markSpellOrdered();
			finishActiveCommandTargeting(unit, dragged, validAim, aimWx, aimWy, lockedEnemy, "附近无合法目标，已取消施法");
			return;
		}

		// Direct-cast fallback when a learned active hero skill was displaced from the 4x3 command card (e.g. 12 slots full).
		if (unit.isHero() && !skillSubMenuOpen()) {
			final CAbility learned = resolveHeroSkillAbility(unit, slotIndex);
			if (learned == null) {
				return;
			}
			final int directOrderId = extractDirectCastOrderId(learned);
			if (directOrderId != 0) {
				this.ui.onClick(learned.getHandleId(), directOrderId, false);
				markSpellOrdered();
				finishActiveCommandTargeting(unit, dragged, validAim, aimWx, aimWy, lockedEnemy, "附近无合法目标，已取消施法");
			}
			else if (!learned.isDisabled() && !learned.isClickDisabled()) {
				showToast("被动技能");
			}
		}
	}

	private void finishActiveCommandTargeting(final CUnit caster, final boolean dragged, final boolean validAim,
			final float aimWx, final float aimWy, final CUnit lockedEnemy, final String noTargetToast) {
		if (this.ui.activeCommand == null) {
			return;
		}
		if (dragged && validAim) {
			if (lockedEnemy != null) {
				this.manualLockedEnemy = lockedEnemy;
				if (castActiveCommandOnUnit(lockedEnemy)) {
					return;
				}
			}
			if (castActiveCommandOnPoint(aimWx, aimWy)) {
				return;
			}
			if (!quickCastActiveCommand(caster) && (this.ui.activeCommand != null)) {
				cancelActiveCommandSafely();
				showToast(noTargetToast);
			}
		}
		else if ((isCustomScheme() || RtsOverlayState.get().rpgQuickCast())) {
			if (!quickCastActiveCommand(caster) && (this.ui.activeCommand != null)) {
				cancelActiveCommandSafely();
				showToast(noTargetToast);
			}
		}
	}

	private void cancelActiveCommandSafely() {
		if (this.ui.activeCommand == null) {
			return;
		}
		if ((this.ui.commands != null) && (this.ui.selectedUnit != null)) {
			this.ui.commands.cancelActiveCommand();
		}
		else {
			this.ui.activeCommand = null;
			this.ui.activeCommandUnit = null;
			this.ui.activeCommandOrderId = -1;
		}
	}

	private void finishItemAction(final int slotIndex, final float downX, final float downY, final float x,
			final float y, final boolean dragged, final boolean carrying, final boolean validAim, final float aimWx,
			final float aimWy, final CUnit lockedEnemy) {
		final CUnit owner = inventoryOwnerUnit();
		if ((owner == null) || owner.isDead()) {
			return;
		}
		final CAbilityInventory inv = owner.getInventoryData();
		if (inv == null) {
			return;
		}
		final CItem item = inv.getItemInSlot(slotIndex);
		if (item == null) {
			return;
		}
		if ((carrying || dragged) && this.cancelCircle.contains(x, y, 1.30f)) {
			cancelActiveCommandSafely();
			return;
		}
		if (carrying) {
			if (!dragged && (Math.hypot(x - downX, y - downY) <= (this.unit * 0.015f))) {
				return;
			}
			dropOrMoveCarriedItem(owner, inv, item, slotIndex, x, y);
			return;
		}
		if ((this.ui.activeCommand != null) && (this.ui.draggingItem == null)) {
			cancelActiveCommandSafely();
		}

		final RenderUnit prevSelected = this.ui.selectedUnit;
		final RenderUnit ownerRender = this.ui.war3MapViewer.getRenderPeer(owner);
		final boolean switchedTemp = (ownerRender != null) && (prevSelected != ownerRender);
		if (switchedTemp) {
			selectUnit(ownerRender);
		}
		final CommandCardIcon icon = inventoryIconForSlot(slotIndex);
		if (icon != null) {
			icon.onClick(Input.Buttons.LEFT);
			markSpellOrdered();
			finishActiveCommandTargeting(owner, dragged, validAim, aimWx, aimWy, lockedEnemy, "附近无合法目标，已取消使用");
		}
		if (switchedTemp && (prevSelected != null) && !prevSelected.getSimulationUnit().isDead()
				&& (this.ui.activeCommand == null)) {
			selectUnit(prevSelected);
		}
	}

	private void finishItemSkillAction(final int slotIndex, final float x, final float y, final boolean dragged,
			final long heldNanos, final boolean validAim, final float aimWx, final float aimWy,
			final CUnit lockedEnemy) {
		final CUnit unit = controlledUnit();
		if ((unit == null) || unit.isDead()) {
			return;
		}
		if (dragged && this.cancelCircle.contains(x, y, 1.30f)) {
			cancelActiveCommandSafely();
			return;
		}
		if (isSkillInfoHold(heldNanos, dragged) && (itemInfo(unit, slotIndex) != null)) {
			return;
		}
		final CAbilityInventory inv = unit.getInventoryData();
		if ((inv == null) || (inv.getItemInSlot(slotIndex) == null)) {
			return;
		}
		if ((this.ui.activeCommand != null) && (this.ui.draggingItem == null)) {
			cancelActiveCommandSafely();
		}
		final RenderUnit prevSelected = this.ui.selectedUnit;
		final RenderUnit ownerRender = this.ui.war3MapViewer.getRenderPeer(unit);
		final boolean switchedTemp = (ownerRender != null) && (prevSelected != ownerRender);
		if (switchedTemp) {
			selectUnit(ownerRender);
		}
		final CommandCardIcon icon = inventoryIconForSlot(slotIndex);
		if (icon != null) {
			icon.onClick(Input.Buttons.LEFT);
			markSpellOrdered();
			finishActiveCommandTargeting(unit, dragged, validAim, aimWx, aimWy, lockedEnemy, "附近无合法目标，已取消使用");
		}
		if (switchedTemp && (prevSelected != null) && !prevSelected.getSimulationUnit().isDead()
				&& (this.ui.activeCommand == null)) {
			selectUnit(prevSelected);
		}
	}

	private void dropOrMoveCarriedItem(final CUnit carrier, final CAbilityInventory inv, final CItem item,
			final int fromSlot, final float x, final float y) {
		for (int i = 0; i < ITEM_SLOTS; i++) {
			if (this.itemSlotRects[i].contains(x, y)) {
				if (i != fromSlot) {
					this.ui.unitOrderListener.issueTargetOrder(carrier.getHandleId(), inv.getHandleId(),
							OrderIds.itemDragFirst(this.ui.war3MapViewer.getGameData().isUseNineItemInventory()) + i,
							item.getHandleId(), false);
				}
				return;
			}
		}
		if (this.heroPortraitRect.contains(x, y)) {
			final CUnit hero = localHero();
			if ((hero != null) && (hero != carrier)) {
				yieldJoystickToItemOrder(carrier);
				this.ui.unitOrderListener.issueDropItemAtTargetOrder(carrier.getHandleId(), inv.getHandleId(),
						OrderIds.dropitem, item.getHandleId(), hero.getHandleId(), false);
				showToast("物品已转移给主英雄");
			}
			return;
		}
		if (this.warehousePortraitRect.contains(x, y)) {
			final CUnit wh = findWarehouse();
			if ((wh != null) && (wh != carrier)) {
				yieldJoystickToItemOrder(carrier);
				this.ui.unitOrderListener.issueDropItemAtTargetOrder(carrier.getHandleId(), inv.getHandleId(),
						OrderIds.dropitem, item.getHandleId(), wh.getHandleId(), false);
				showToast("物品已转移给仓库助手");
			}
			return;
		}
		if (isCustomScheme() && this.inventoryPanelRect.contains(x, y)) {
			return;
		}
		yieldJoystickToItemOrder(carrier);
		this.ui.screenToWorld(Math.round(x), Math.round(this.layoutHeight - y), this.worldHeap);
		final CUnit receiver = findCarryReceiverNear(carrier, this.worldHeap[0], this.worldHeap[1]);
		if (receiver != null) {
			this.ui.unitOrderListener.issueDropItemAtTargetOrder(carrier.getHandleId(), inv.getHandleId(),
					OrderIds.dropitem, item.getHandleId(), receiver.getHandleId(), false);
		}
		else {
			this.ui.unitOrderListener.issueDropItemAtPointOrder(carrier.getHandleId(), inv.getHandleId(),
					OrderIds.dropitem, item.getHandleId(), this.worldHeap[0], this.worldHeap[1], false);
		}
	}

	private boolean quickCastActiveCommand(final CUnit caster) {
		if (this.ui.activeCommand == null) {
			return false;
		}
		final CUnit enemy = isManualLockedEnemyValid(caster, ATTACK_SEARCH_RANGE) ? this.manualLockedEnemy
				: findNearestEnemy(caster, ATTACK_SEARCH_RANGE);
		if ((enemy != null) && castActiveCommandOnUnit(enemy)) {
			return true;
		}
		if (castActiveCommandOnUnit(caster)) {
			return true;
		}
		final float tx;
		final float ty;
		if (enemy != null) {
			tx = enemy.getX();
			ty = enemy.getY();
		}
		else {
			final float rad = (float) Math.toRadians(caster.getFacing());
			tx = caster.getX() + ((float) Math.cos(rad) * 420f);
			ty = caster.getY() + ((float) Math.sin(rad) * 420f);
		}
		return castActiveCommandOnPoint(tx, ty);
	}

	private boolean castActiveCommandOnUnit(final CUnit target) {
		if ((this.ui.activeCommand == null) || (this.ui.activeCommandUnit == null) || (target == null)) {
			return false;
		}
		final CWidgetAbilityTargetCheckReceiver receiver = CWidgetAbilityTargetCheckReceiver.INSTANCE.reset();
		this.ui.activeCommand.checkCanTarget(this.ui.war3MapViewer.simulation,
				this.ui.activeCommandUnit.getSimulationUnit(), this.ui.localPlayer.getId(),
				this.ui.activeCommandOrderId, false, target, receiver);
		if (receiver.getTarget() == null) {
			return false;
		}
		final RenderWidget renderTarget = this.ui.war3MapViewer.getRenderPeer(receiver.getTarget());
		if (renderTarget != null) {
			this.ui.commands.useActiveCommandOnUnit(false, renderTarget);
			return true;
		}
		return false;
	}

	private boolean castActiveCommandOnPoint(final float worldX, final float worldY) {
		if ((this.ui.activeCommand == null) || (this.ui.activeCommandUnit == null)) {
			return false;
		}
		final AbilityPointTarget point = new AbilityPointTarget(worldX, worldY);
		final BooleanAbilityTargetCheckReceiver<AbilityPointTarget> receiver = BooleanAbilityTargetCheckReceiver
				.<AbilityPointTarget>getInstance().reset();
		this.ui.activeCommand.checkCanTarget(this.ui.war3MapViewer.simulation,
				this.ui.activeCommandUnit.getSimulationUnit(), this.ui.localPlayer.getId(),
				this.ui.activeCommandOrderId, false, point, receiver);
		if (!receiver.isTargetable()) {
			return false;
		}
		this.ui.unitOrderListener.issuePointOrder(this.ui.activeCommandUnit.getSimulationUnit().getHandleId(),
				this.ui.activeCommand.getHandleId(), this.ui.activeCommandOrderId, worldX, worldY, false);
		this.ui.commands.cancelActiveCommand();
		return true;
	}

	private void selectHeroAndCenter() {
		final CUnit hero = localHero();
		if (hero == null) {
			return;
		}
		final RenderUnit render = this.ui.war3MapViewer.getRenderPeer(hero);
		if (render != null) {
			selectUnit(render);
			this.viewingWarehouseBag = false;
			this.lookOffsetX = 0f;
			this.lookOffsetY = 0f;
			this.followHoldRemainingSec = RtsOverlayState.get().rpgFollowHoldSec();
		}
	}

	private void selectWarehouseAndCenter() {
		final CUnit wh = findWarehouse();
		if (wh == null) {
			showToast("当前地图未检测到仓库单位");
			return;
		}
		final RenderUnit render = this.ui.war3MapViewer.getRenderPeer(wh);
		if (render != null) {
			selectUnit(render);
			this.viewingWarehouseBag = true;
			this.lookOffsetX = 0f;
			this.lookOffsetY = 0f;
			this.followHoldRemainingSec = RtsOverlayState.get().rpgFollowHoldSec();
		}
	}

	private void toggleBagView() {
		final CUnit wh = findWarehouse();
		if (wh == null) {
			this.viewingWarehouseBag = false;
			showToast("未找到仓库单位");
			return;
		}
		this.viewingWarehouseBag = !this.viewingWarehouseBag;
		showToast(this.viewingWarehouseBag ? "物品栏：仓库包" : "物品栏：英雄包");
	}

	private void transferItemsBetweenHeroAndWarehouse() {
		final CUnit hero = localHero();
		final CUnit wh = findWarehouse();
		if ((hero == null) || (wh == null)) {
			showToast("需要同时拥有英雄和仓库");
			return;
		}
		final CUnit from = this.viewingWarehouseBag ? wh : hero;
		final CUnit to = this.viewingWarehouseBag ? hero : wh;
		final CAbilityInventory inv = from.getInventoryData();
		if (inv == null) {
			return;
		}
		for (int i = 0; i < ITEM_SLOTS; i++) {
			final CItem item = inv.getItemInSlot(i);
			if (item != null) {
				this.ui.unitOrderListener.issueDropItemAtTargetOrder(from.getHandleId(), inv.getHandleId(),
						OrderIds.dropitem, item.getHandleId(), to.getHandleId(), false);
				showToast(this.viewingWarehouseBag ? "仓库 -> 英雄 传物" : "英雄 -> 仓库 传物");
				return;
			}
		}
		showToast("当前背包没有可转移物品");
	}

	private void pickupNearestItem(final CUnit picker) {
		if ((picker == null) || picker.isDead()) {
			return;
		}
		scanNearbyLoot(picker);
		if (this.nearbyLoot.isEmpty()) {
			showToast("周围没有可拾取的地面物品");
			return;
		}
		final CItem item = this.nearbyLoot.get(0);
		if (issueSmartOrder(picker, item)) {
			showToast("拾取：" + itemName(item));
		}
		else {
			showToast("背包已满或无法拾取");
		}
	}

	private void beginLootGesture(final int pointerId, final float x, final float y, final int index) {
		this.lootCapturedPointers.add(pointerId);
		if (this.lootPointer != Integer.MIN_VALUE) {
			return;
		}
		this.lootPointer = pointerId;
		this.lootGestureIndex = index;
		this.lootDownX = x;
		this.lootDownY = y;
		this.lootDownAt = System.nanoTime();
		this.lootDragged = false;
		this.lootCancelled = false;
		this.lootInfoHapticSent = false;
		this.lootGestureUnit = controlledUnit();
		this.lootGestureSelection = this.ui.selectedUnit;
		this.lootGestureLayout = activeLayout();
		this.lootGestureWidth = this.layoutWidth;
		this.lootGestureHeight = this.layoutHeight;
		if (index == LOOT_PICKUP) {
			scanNearbyLoot(this.lootGestureUnit);
			this.lootGestureItem = this.nearbyLoot.isEmpty() ? null : this.nearbyLoot.get(0);
		}
		else if ((index >= 0) && (index < this.nearbyLoot.size())) {
			this.lootGestureItem = this.nearbyLoot.get(index);
		}
		else {
			this.lootGestureItem = null;
		}
	}

	private boolean beginLootDrawerGesture(final int pointerId, final float x, final float y) {
		if (!this.lootDrawerRect.contains(x, y)) {
			return false;
		}
		this.lootCapturedPointers.add(pointerId);
		if (this.lootPetBtn.contains(x, y)) {
			if (this.lootPointer == Integer.MIN_VALUE) {
				pickupNearestItemWithWarehouse();
				hapticTap();
			}
			return true;
		}
		final int count = Math.min(MAX_NEARBY_LOOT, this.nearbyLoot.size());
		for (int i = 0; i < count; i++) {
			if (this.lootRowRects[i].contains(x, y)) {
				beginLootGesture(pointerId, x, y, i);
				return true;
			}
		}
		return true;
	}

	private void updateLootGeometry(final RpgHudLayout layout) {
		if (!layout.module(RpgHudLayout.MOD_LOOT_DRAWER).visible || !layout.module(RpgHudLayout.MOD_PICKUP).visible) {
			this.lootDrawerOpen = false;
			this.lootDrawerAnim = 0f;
		}
		final int count = Math.min(MAX_NEARBY_LOOT, this.nearbyLoot.size());
		layout.lootDrawerGeometry(count, this.layoutWidth, this.layoutHeight, this.lootGeometry);
		this.lootDrawerRect.set(this.lootGeometry[0], this.lootGeometry[1], this.lootGeometry[2], this.lootGeometry[3]);
		final float s = this.unit * layout.module(RpgHudLayout.MOD_LOOT_DRAWER).scale;
		this.lootPetBtn.set(this.lootDrawerRect.x + this.lootDrawerRect.w - s * 0.128f,
				this.lootDrawerRect.y + this.lootDrawerRect.h - s * 0.054f, s * 0.116f, s * 0.042f);
		for (int i = 0; i < MAX_NEARBY_LOOT; i++) {
			layout.lootRowGeometry(i, count, this.layoutWidth, this.layoutHeight, this.lootGeometry);
			this.lootRowRects[i].set(this.lootGeometry[0], this.lootGeometry[1], this.lootGeometry[2], this.lootGeometry[3]);
		}
	}

	private void updateLootHold(final long now) {
		if (validLootGesture() && this.lootGestureItem != null && !this.lootDragged && !this.lootInfoHapticSent
				&& isSkillInfoHold(now - this.lootDownAt, false)) {
			this.lootInfoHapticSent = true;
			hapticTap();
		}
	}

	/** Invalidated gestures keep their pointer until UP/CANCEL so that release cannot reach the world. */
	private boolean validLootGesture() {
		if (this.lootPointer == Integer.MIN_VALUE || this.lootCancelled) return false;
		final CUnit unit = this.lootGestureUnit;
		final RpgHudLayout layout = activeLayout();
		if (!isActive() || !hidesConsole() || this.shop.isOpen() || unit == null || unit.isDead()
				|| unit.isRemovedFromGame() || controlledUnit() != unit || this.ui.selectedUnit != this.lootGestureSelection
				|| layout != this.lootGestureLayout || !layout.module(RpgHudLayout.MOD_PICKUP).visible
				|| this.layoutWidth != this.lootGestureWidth || this.layoutHeight != this.lootGestureHeight
				|| (this.lootGestureIndex >= 0 && (!this.lootDrawerOpen || !layout.module(RpgHudLayout.MOD_LOOT_DRAWER).visible))
				|| (this.lootGestureIndex >= 0 && (this.lootGestureIndex >= this.nearbyLoot.size()
						|| this.nearbyLoot.get(this.lootGestureIndex) != this.lootGestureItem))
				|| (this.lootGestureItem != null && !validGroundLoot(this.lootGestureItem, unit))) {
			this.lootCancelled = true;
		}
		return !this.lootCancelled;
	}

	private boolean validGroundLoot(final CItem item, final CUnit unit) {
		return item != null && unit != null && !item.isRemoved() && !item.isDead() && !item.isHidden()
				&& item.getContainedInventory() == null && distSq(item, unit) <= PICKUP_RANGE * PICKUP_RANGE
				&& this.ui.war3MapViewer != null && this.ui.war3MapViewer.simulation != null
				&& this.ui.war3MapViewer.simulation.getItems().contains(item);
	}

	private void clearLootGesture() {
		this.lootPointer = Integer.MIN_VALUE;
		this.lootGestureIndex = LOOT_PICKUP;
		this.lootDragged = false;
		this.lootCancelled = false;
		this.lootInfoHapticSent = false;
		this.lootGestureItem = null;
		this.lootGestureUnit = null;
		this.lootGestureSelection = null;
		this.lootGestureLayout = null;
	}

	private void finishLootGesture(final boolean cancel, final float x, final float y) {
		final long heldNanos = System.nanoTime() - this.lootDownAt;
		// Check UP coordinates too: some devices send no intermediate MOVE before release.
		final boolean dragged = this.lootDragged
				|| Math.hypot(x - this.lootDownX, y - this.lootDownY) > this.unit * 0.024f;
		final boolean valid = validLootGesture();
		final int index = this.lootGestureIndex;
		final CItem item = this.lootGestureItem;
		final CUnit picker = this.lootGestureUnit;
		final boolean inside = index == LOOT_PICKUP ? this.pickupBtn.contains(x, y, 1.12f)
				: index >= 0 && index < MAX_NEARBY_LOOT && this.lootRowRects[index].contains(x, y);
		clearLootGesture();
		if (cancel || !valid || dragged || !inside || isSkillInfoHold(heldNanos, false)) {
			return;
		}
		if (item == null) {
			showToast("周围没有可拾取的地面物品");
			return;
		}
		if (issueSmartOrder(picker, item)) {
			yieldJoystickToItemOrder(picker);
			showToast("拾取：" + itemName(item));
		}
		else {
			showToast("背包已满或无法拾取");
		}
		hapticTap();
	}

	private void pickupNearestItemWithWarehouse() {
		final CUnit wh = findWarehouse();
		if (wh == null) {
			showToast("未找到仓库助手");
		}
		else if (!this.nearbyLoot.isEmpty() && issueSmartOrder(wh, this.nearbyLoot.get(0))) {
			showToast("已派仓库拾取：" + itemName(this.nearbyLoot.get(0)));
		}
	}

	private void releaseHeldCustomKey() {
		if (this.activeKeyCode >= 0) {
			final int code = this.activeKeyCode;
			this.activeKeyCode = -1;
			this.ui.keyUp(code);
		}
	}

	private String recallKey() {
		return this.ui.war3MapViewer.getMapFileName() + ":" + this.ui.war3MapViewer.getLocalPlayerIndex();
	}

	private Preferences recallPreferences() {
		return Gdx.app.getPreferences("warsmash-recall-points");
	}

	private boolean validRecallMenu() {
		return this.recallMenu.visible() && isActive() && RpgControlAdapter.inputAllowed(this.ui)
				&& !this.ui.war3MapViewer.isReplayPlayback() && this.recallMenu.hero == controlledUnit()
				&& CRpgRecall.eligible(this.recallMenu.hero, this.ui.war3MapViewer.getLocalPlayerIndex())
				&& this.recallMenu.matches(recallKey());
	}

	private void showRecallSettings() {
		final CUnit hero = controlledUnit();
		final int player = this.ui.war3MapViewer.getLocalPlayerIndex();
		if (this.ui.war3MapViewer.isReplayPlayback()) return;
		if (!CRpgRecall.eligible(hero, player)) {
			showToast("请选择存活且可操作的己方英雄"); return;
		}
		final boolean restricted = this.ui.war3MapViewer.isNetworkGame();
		this.shop.cancelPointers();
		this.recallMenu.open(recallPreferences(), recallKey(), hero, hero.getX(), hero.getY(), restricted);
		hapticTap();
	}

	private void recallHero() {
		final long now = System.nanoTime();
		if (now - this.recallLastAt < 400_000_000L || this.recallPendingHero != null) return;
		final CUnit hero = controlledUnit();
		final int player = this.ui.war3MapViewer.getLocalPlayerIndex();
		if (this.ui.war3MapViewer.isReplayPlayback()) return;
		if (!CRpgRecall.eligible(hero, player)) {
			showToast("请选择存活且可操作的己方英雄"); return;
		}
		final Preferences prefs = recallPreferences();
		final String key = recallKey();
		if (this.ui.war3MapViewer.isNetworkGame() || prefs.getBoolean(key + ":chat", false)) {
			if (this.ui.chat == null) { showToast("当前无法发送 hg 指令"); return; }
			this.ui.chat.sendQuickText("hg");
			showToast("已发送 hg，回城效果遵循地图规则");
			this.recallLastAt = now; return;
		}
		final CSimulation game = this.ui.war3MapViewer.simulation;
		if (!CReleaseCheats.isSinglePlayer(game, player)) {
			showToast("当前游戏请使用地图 hg 回城指令"); return;
		}
		final float[] point = prefs.getBoolean(key + ":manual", false)
				? new float[] { prefs.getFloat(key + ":x"), prefs.getFloat(key + ":y") }
				: CRpgRecall.automaticPoint(game, player);
		if (point == null || !Float.isFinite(point[0]) || !Float.isFinite(point[1])
				|| !game.getPathingGrid().contains(point[0], point[1])) {
			showToast("未找到有效基地，长按回城设置当前位置"); return;
		}
		if (Math.hypot(hero.getX() - point[0], hero.getY() - point[1]) < 192f) {
			showToast("已在回城点附近"); return;
		}
		cancelAllPointers();
		this.autoStopped = true;
		this.recallPendingHero = hero;
		this.recallPendingTime = 2f;
		this.recallSourceX = hero.getX(); this.recallSourceY = hero.getY();
		this.recallLastAt = now;
		this.ui.unitOrderListener.cheat(CRpgRecall.command(hero, point));
		hapticTap();
	}

	private void updateRecall(final float deltaTime) {
		this.recallFlash = Math.max(0f, this.recallFlash - deltaTime);
		if (this.recallPendingHero == null) return;
		final CUnit hero = this.recallPendingHero;
		this.recallPendingTime -= deltaTime;
		if (Math.hypot(hero.getX() - this.recallSourceX, hero.getY() - this.recallSourceY) > 32f) {
			this.autoStopped = true;
			this.cameraLocked = true;
			this.lookOffsetX = 0f; this.lookOffsetY = 0f; this.peekHoldRemainingSec = 0f;
			if (this.ui.getCameraManager() != null) this.ui.getCameraManager().panTo(hero.getX(), hero.getY());
			this.recallFlash = 0.4f;
			this.recallPendingHero = null;
			showToast("已回城");
		}
		else if (this.recallPendingTime <= 0f) {
			this.recallPendingHero = null;
			showToast("回城点不可通行或英雄暂时无法传送，请长按重新设置");
		}
	}

	void emblem(final SpriteBatch batch, final int index, final float cx, final float cy, final float size, final float alpha) {
		if (this.emblems == null) {
			this.emblems = new Texture(Gdx.files.internal("rpgHud/jade.png"), true);
			this.emblems.setFilter(Texture.TextureFilter.MipMapLinearLinear, Texture.TextureFilter.Linear);
		}
		batch.setColor(1, 1, 1, alpha);
		batch.draw(this.emblems, cx - size / 2, cy - size / 2, size, size, index * 192, 0, 192, 192, false, false);
		batch.setColor(Color.WHITE);
	}

	private void renderRecall(final SpriteBatch batch, final RpgHudLayout layout) {
		if (!layout.module(RpgHudLayout.MOD_RECALL).visible) return;
		final Rect r = this.recallRect;
		final boolean enabled = CRpgRecall.eligible(
				controlledUnit(), this.ui.war3MapViewer.getLocalPlayerIndex()) && !this.ui.war3MapViewer.isReplayPlayback();
		final float a = layout.module(RpgHudLayout.MOD_RECALL).alpha * (enabled ? 1f : 0.4f);
		final float radius = Math.min(r.w * .47f, r.h * .415f);
		final float cx = r.cx(), cy = r.y + r.h - 1.06f * radius;
		final boolean held = this.recallPointer != Integer.MIN_VALUE && !this.recallDragged;
		final float progress = held ? Math.min(1f, (System.nanoTime() - this.recallDownAt) / 800_000_000f) : 0;
		drawCircle(batch, this.disc, cx, cy, radius * 1.05f, 0, .07f, .11f, .77f * a);
		emblem(batch, 0, cx, cy, radius * (held ? 1.85f : 2f), a);
		for (int i = 0; i < progress * 48; i++) {
			final double angle = i * Math.PI / 24;
			drawCircle(batch, this.disc, cx + radius * (float)Math.sin(angle), cy + radius * (float)Math.cos(angle),
					radius * .075f, .49f, 1f, .93f, a);
		}
		final float labelY = cy - radius * 1.06f;
		fillRoundRect(batch, cx - radius * .77f, labelY - radius * .28f, radius * 1.54f, radius * .56f,
				radius * .13f, .04f, .13f, .19f, a);
		strokeRoundRect(batch, cx - radius * .77f, labelY - radius * .28f, radius * 1.54f, radius * .56f,
				radius * .13f, Math.max(1, radius * .036f), .9f, .74f, .45f, a);
		drawCenteredText(batch, progress >= 1 ? "设置" : "回城", cx, labelY, radius * .36f, radius * 1.4f, 1, .94f, .79f, a);
		if (this.recallFlash > 0f) {
			final CUnit hero = controlledUnit();
			if (hero != null) drawGroundRing(batch, hero.getX(), hero.getY(), 90f + (0.4f - this.recallFlash) * 240f,
					2f, 0.3f, 0.8f, 1f, this.recallFlash * 2.5f);
		}
	}

	private void executeCustomCommand(final RpgHudLayout.CommandButton cb) {
		if (RpgHudLayout.isKeyCommand(cb.command)) {
			final int keyCode = RpgHudLayout.parseKeyCode(cb.command);
			if (keyCode >= 0) {
				this.ui.keyDown(keyCode);
				this.ui.keyUp(keyCode);
				showToast("按键：" + RpgHudLayout.keyDisplayName(cb.command));
			}
			return;
		}
		if ((cb.command != null) && !cb.command.isEmpty() && (this.ui.chat != null)) {
			this.ui.chat.sendQuickText(cb.command);
			showToast("指令：" + cb.command);
		}
	}

	private void triggerMinimapPing() {
		final CUnit unit = controlledUnit();
		if (unit == null) {
			return;
		}
		this.ui.minimapPanel.sendMinimapSignal(unit.getX(), unit.getY());
		showToast("已发送小地图信号");
	}

	private void cycleCameraZoom() {
		final RtsOverlayState state = RtsOverlayState.get();
		final float[] presets = state.rpgZoomPresets();
		if (presets.length == 0) {
			return;
		}
		final float current = state.viewZoom();
		float next = presets[0];
		for (final float p : presets) {
			if (p > (current + 0.03f)) {
				next = p;
				break;
			}
		}
		state.setViewZoom(next);
		showToast(String.format(Locale.ROOT, "视距 %.2fx", next));
	}

	private void interactWithNearbyShopOrGate() {
		final CUnit target = this.nearbyShopOrGate;
		if (target == null) {
			return;
		}
		if (target.getFirstAbilityOfType(CAbilityWayGate.class) != null) {
			final CUnit driven = controlledUnit();
			if (driven != null) {
				if (!issueSmartOrder(driven, target)) {
					final CAbilityMove move = driven.getFirstAbilityOfType(CAbilityMove.class);
					if (move != null) {
						this.ui.unitOrderListener.issuePointOrder(driven.getHandleId(), move.getHandleId(),
								OrderIds.smart, target.getX(), target.getY(), false);
					}
				}
				showToast("前往传送门");
			}
			return;
		}
		this.lootDrawerOpen = false;
		this.shop.open(target, controlledUnit());
	}

	private boolean tapWorldPickupMarker(final float x, final float y) {
		if (this.nearbyLoot.isEmpty()) {
			return false;
		}
		final CItem item = this.nearbyLoot.get(0);
		this.worldHeap[0] = item.getX();
		this.worldHeap[1] = item.getY();
		this.worldHeap[2] = this.ui.war3MapViewer.terrain.getGroundHeight(item.getX(), item.getY()) + 125f;
		this.ui.worldToScreen(this.worldHeap, this.screenHeap);
		final float sx = this.screenHeap[0];
		final float sy = this.layoutHeight - this.screenHeap[1];
		final float r = this.unit * 0.055f;
		if ((((x - sx) * (x - sx)) + ((y - sy) * (y - sy))) <= (r * r)) {
			pickupNearestItem(controlledUnit());
			return true;
		}
		return false;
	}

	// ----------------------------------------------------------------------------------------------- rendering

	void renderWorldBars(final SpriteBatch batch) {
		if (!isActive() || (this.ui.localPlayer == null)) {
			return;
		}
		ensureLayout();
		ensureAtlas();
		beginScreenOverlay(batch);
		try {
			// Floating world pickup badge above nearest ground item (rendered circular!).
			if (!this.nearbyLoot.isEmpty()) {
				final CItem nearest = this.nearbyLoot.get(0);
				this.worldHeap[0] = nearest.getX();
				this.worldHeap[1] = nearest.getY();
				this.worldHeap[2] = this.ui.war3MapViewer.terrain.getGroundHeight(nearest.getX(), nearest.getY()) + 125f;
				this.ui.worldToScreen(this.worldHeap, this.screenHeap);
				final float sx = this.screenHeap[0];
				final float sy = this.layoutHeight - this.screenHeap[1];
				if ((sx > 0) && (sx < this.layoutWidth) && (sy > 0) && (sy < this.layoutHeight)) {
					final float pr = this.unit * 0.028f;
					drawCircle(batch, this.disc, sx, sy, pr * 1.15f, 0.05f, 0.08f, 0.10f, 0.68f);
					drawRoundIcon(batch, itemIconTexture(nearest), sx, sy, pr, 0f, 1f, 1f, 1f, 0.96f);
					drawCircle(batch, this.ring, sx, sy, pr * 1.15f, 0.96f, 0.82f, 0.35f, 0.92f);
				}
			}

			// Live 3D ground aiming ring / direction beam when dragging a skill, item, or Attack orb!
			renderWorldAimOverlay(batch);
			if (this.lolMode) renderLolWorldBar(batch);
		}
		finally {
			endScreenOverlay(batch);
		}
	}

	private void validateManualLockedEnemy(final CUnit unit) {
		if (!RtsOverlayState.get().rpgPreciseAttack()
				|| !isManualLockedEnemyValid(unit, ATTACK_SEARCH_RANGE * 1.8f)) {
			this.manualLockedEnemy = null;
		}
	}

	private void updateTargetHpTrail(final float dt) {
		final CUnit locked = targetLockDisplayUnit();
		if (locked == null) {
			this.targetTrailUnit = null;
			this.targetHpTrailFrac = 1f;
			this.targetTrailHoldSec = 0f;
			return;
		}
		final float hpFrac = clamp(locked.getLife() / Math.max(1f, locked.getMaximumLife()), 0f, 1f);
		if (locked != this.targetTrailUnit) {
			this.targetTrailUnit = locked;
			this.targetHpTrailFrac = hpFrac;
			this.targetTrailHoldSec = 0.22f;
			return;
		}
		if (hpFrac > this.targetHpTrailFrac) {
			this.targetHpTrailFrac = hpFrac;
			this.targetTrailHoldSec = 0.22f;
		}
		else if (hpFrac < this.targetHpTrailFrac) {
			if (this.targetTrailHoldSec > 0f) {
				this.targetTrailHoldSec = Math.max(0f, this.targetTrailHoldSec - dt);
			}
			else {
				this.targetHpTrailFrac = Math.max(hpFrac, this.targetHpTrailFrac - (dt * 0.65f));
			}
		}
		else {
			this.targetTrailHoldSec = 0.22f;
		}
	}

	private CUnit resolveActiveAttackTarget(final CUnit caster) {
		if ((caster == null) || caster.isDead() || caster.isHidden()) {
			return null;
		}
		final CBehavior behavior = caster.getCurrentBehavior();
		if (behavior instanceof CBehaviorAttack) {
			final Object t = ((CBehaviorAttack) behavior).getTarget();
			if ((t instanceof CUnit) && isManualLockedEnemyValidUnit(caster, (CUnit) t, ATTACK_SEARCH_RANGE * 2.0f)) {
				return (CUnit) t;
			}
		}
		if (isManualLockedEnemyValid(caster, ATTACK_SEARCH_RANGE * 1.8f)) {
			return this.manualLockedEnemy;
		}
		if ((this.lastAttackUnit == caster) && (this.lastAttackTarget instanceof CUnit)
				&& ((System.nanoTime() - this.lastAttackHitNanos) < 1_200_000_000L)) {
			final CUnit recent = (CUnit) this.lastAttackTarget;
			if (isManualLockedEnemyValidUnit(caster, recent, ATTACK_SEARCH_RANGE * 1.8f)) {
				return recent;
			}
		}
		return null;
	}

	private boolean isManualLockedEnemyValidUnit(final CUnit unit, final CUnit candidate, final float maxRange) {
		if ((unit == null) || (candidate == null) || candidate.isDead() || candidate.isHidden() || candidate.isInvulnerable()) {
			return false;
		}
		if (!candidate.isVisible(this.ui.war3MapViewer.simulation, this.ui.war3MapViewer.getLocalPlayerIndex())) {
			return false;
		}
		return unit.distance(candidate) <= maxRange;
	}

	private void renderActiveTargetYellowRing(final SpriteBatch batch, final CUnit caster) {
		final CUnit target = resolveActiveAttackTarget(caster);
		if (target == null) {
			return;
		}
		final float coll = target.getUnitType() != null ? target.getUnitType().getCollisionSize() : 32f;
		final float baseRadius = clamp(coll * 2.1f, 54f, 155f);
		final float pulse = 1f + (0.055f * (float) Math.sin(this.hudAnimTime * 4.2f));
		final float radius = baseRadius * pulse;
		final float thick = Math.max(2.4f, this.unit * 0.0044f);
		final float thin = Math.max(1.3f, this.unit * 0.0024f);
		final float tx = target.getX();
		final float ty = target.getY();
		// Outer soft golden halo + crisp bright yellow inner ring.
		drawGroundRing(batch, tx, ty, radius * 1.07f, thick * 1.4f, 1f, 0.80f, 0.18f, 0.36f);
		drawGroundRing(batch, tx, ty, radius, thick * 1.15f, 1f, 0.87f, 0.26f, 0.96f);
		drawGroundRing(batch, tx, ty, radius * 0.86f, thin, 1f, 0.96f, 0.62f, 0.58f);
		// Four slowly rotating cardinal lock ticks around the target's feet.
		final float spin = this.hudAnimTime * 1.35f;
		for (int k = 0; k < 4; k++) {
			final double ang = spin + (k * (Math.PI * 0.5));
			final float cos = (float) Math.cos(ang);
			final float sin = (float) Math.sin(ang);
			drawGroundSegment(batch, tx + (cos * radius * 0.95f), ty + (sin * radius * 0.95f),
					tx + (cos * radius * 1.22f), ty + (sin * radius * 1.22f),
					thick * 1.1f, 1f, 0.92f, 0.36f, 0.95f);
		}
		// Subtle golden tether when manually precision-locked.
		if (target == this.manualLockedEnemy) {
			drawGroundSegment(batch, caster.getX(), caster.getY(), tx, ty, thin, 1f, 0.86f, 0.28f, 0.48f);
		}
	}

	private boolean isManualLockedEnemyValid(final CUnit unit, final float maxRange) {
		final CUnit locked = this.manualLockedEnemy;
		if ((locked == null) || (unit == null) || locked.isDead() || locked.isHidden() || locked.isInvulnerable()) {
			return false;
		}
		if ((this.ui.war3MapViewer == null) || (this.ui.war3MapViewer.simulation == null)
				|| (this.ui.localPlayer == null)) {
			return false;
		}
		if (!locked.isVisible(this.ui.war3MapViewer.simulation, this.ui.localPlayer.getId())) {
			return false;
		}
		return distanceSquared(unit, locked) <= (maxRange * maxRange);
	}

	private boolean isCameraPeeking() {
		return (this.actionKind != DragKind.WORLD_PAN)
				&& (Math.hypot(this.lookOffsetX, this.lookOffsetY) > 120f);
	}

	private void renderWorldAimOverlay(final SpriteBatch batch) {
		final CUnit caster = controlledUnit();
		if (caster == null || caster.isDead() || caster.isHidden() || this.shop.isOpen() || !hidesConsole()) {
			return;
		}
		// Always render the golden-yellow ground ring under the current attack target, even if range circles are off.
		renderActiveTargetYellowRing(batch, caster);
		if (!RtsOverlayState.get().rpgRangeIndicators()) {
			return;
		}
		final float thin = Math.max(1.2f, this.unit * 0.0025f);
		final float thick = Math.max(2f, this.unit * 0.004f);
		final boolean skill = this.actionKind == DragKind.SKILL && this.actionPointer != Integer.MIN_VALUE
				&& this.skillAimUnit == caster;
		if (!skill && caster.isHero()) {
			final float range = RpgRangeIndicator.attackRange(caster);
			if (range > 0f) {
				drawGroundRing(batch, caster.getX(), caster.getY(), range, thin, 0.95f, 0.76f, 0.34f,
						this.actionKind == DragKind.ATTACK ? 0.95f : 0.52f);
				final float minimum = RpgRangeIndicator.positive(caster.getUnitType().getMinimumAttackRange());
				if (minimum > 0f) drawGroundRing(batch, caster.getX(), caster.getY(), minimum, thin,
						0.95f, 0.50f, 0.25f, 0.50f);
			}
		}
		if (skill) {
			renderSkillRange(batch, caster, thin, thick);
			return;
		}
		final boolean aiming = this.actionPointer != Integer.MIN_VALUE && !this.actionCarryingItem
				&& this.actionKind == DragKind.ATTACK
				&& (this.actionDragged || System.nanoTime() - this.actionDownAt >= 180_000_000L);
		if (aiming) renderAttackAim(batch, caster, thin, thick);
		if ((this.actionPointer == Integer.MIN_VALUE) || !this.actionDragged || this.actionCarryingItem
				|| !this.aimWorldValid) {
			return;
		}
		if ((this.actionKind != DragKind.SKILL) && (this.actionKind != DragKind.ITEM_SKILL)
				&& (this.actionKind != DragKind.ITEM)) {
			return;
		}
		final boolean overCancel = this.cancelCircle.contains(this.actionCurX, this.actionCurY, 1.30f);
		final float r = overCancel ? 0.96f : (this.actionKind == DragKind.ATTACK ? 1.0f : 0.25f);
		final float g = overCancel ? 0.25f : (this.actionKind == DragKind.ATTACK ? 0.62f : 0.92f);
		final float b = overCancel ? 0.30f : (this.actionKind == DragKind.ATTACK ? 0.22f : 0.86f);

		// Attack's outer search reach is not a weapon range and must not be drawn as one.
		if ((this.actionKind == DragKind.ITEM) || (this.actionKind == DragKind.ITEM_SKILL)) {
			final float itemRange = (this.actionKind == DragKind.ITEM_SKILL) && (this.aimShape.range > 0f)
					? RpgRangeIndicator.positive(this.aimShape.range) : 950f;
			drawGroundRing(batch, caster.getX(), caster.getY(), itemRange, thin, r, g, b, 0.35f);
		}
		drawGroundSegment(batch, caster.getX(), caster.getY(), this.aimWorldX, this.aimWorldY, thick, r, g, b, 0.85f);
		final float aoe = (((this.actionKind == DragKind.SKILL) || (this.actionKind == DragKind.ITEM_SKILL))
				&& (this.aimShape.area > 30f))
						? this.aimShape.area : 110f;
		drawGroundRing(batch, this.aimWorldX, this.aimWorldY, aoe, thick, r, g, b, 0.90f);
		if (this.aimLockedEnemy != null) {
			drawGroundRing(batch, this.aimLockedEnemy.getX(), this.aimLockedEnemy.getY(), 75f, thick * 1.2f,
					1f, 0.32f, 0.28f, 0.95f);
		}
	}

	private void renderAttackAim(final SpriteBatch batch, final CUnit caster, final float thin, final float thick) {
		final float search = Math.max(ATTACK_SEARCH_RANGE, attackRangeOf(caster) + 320f);
		final boolean cancel = this.cancelCircle.contains(this.actionCurX, this.actionCurY, 1.30f);
		final float r = cancel ? 0.96f : 0.18f;
		final float g = cancel ? 0.25f : 0.86f;
		final float b = cancel ? 0.30f : 0.95f;
		drawGroundRing(batch, caster.getX(), caster.getY(), search, thin, r, g, b, cancel ? 0.85f : 0.42f);
		if (this.aimWorldValid) {
			drawGroundSegment(batch, caster.getX(), caster.getY(), this.aimWorldX, this.aimWorldY, thick, r, g, b, 0.90f);
			drawGroundRing(batch, this.aimWorldX, this.aimWorldY, 34f, thick, r, g, b, 0.95f);
			if (this.aimLockedEnemy != null) {
				drawGroundRing(batch, this.aimLockedEnemy.getX(), this.aimLockedEnemy.getY(), 75f, thick * 1.2f,
						1f, 0.32f, 0.28f, 0.95f);
			}
		}
	}

	private void renderSkillRange(final SpriteBatch batch, final CUnit caster, final float thin, final float thick) {
		describeSkillAim(caster, this.actionIndex);
		if (this.actionDragged) updateLiveAim(caster);
		final boolean aimed = this.actionDragged && this.aimWorldValid;
		this.rangeIndicator.skill(caster, this.aimShape, aimed, this.aimWorldX, this.aimWorldY);
		final RpgRangeIndicator indicator = this.rangeIndicator;
		if (indicator.shape == MobileAimShape.Shape.NONE) return;
		final boolean cancel = this.cancelCircle.contains(this.actionCurX, this.actionCurY, 1.30f);
		final float r = cancel ? 0.96f : 0.25f, g = cancel ? 0.25f : 0.88f, b = cancel ? 0.30f : 1f;
		if (indicator.range > 0f && indicator.shape != MobileAimShape.Shape.AROUND
				&& indicator.shape != MobileAimShape.Shape.FRONT) {
			drawGroundRing(batch, caster.getX(), caster.getY(), indicator.range, thin, r, g, b, 0.45f);
		}
		if (indicator.shape == MobileAimShape.Shape.AROUND || indicator.shape == MobileAimShape.Shape.FRONT) {
			if (indicator.area > 0f) drawGroundRing(batch, indicator.x, indicator.y, indicator.area, thick, r, g, b, 0.80f);
			return;
		}
		if (indicator.shape == MobileAimShape.Shape.LINE) {
			final float dx = indicator.x - caster.getX(), dy = indicator.y - caster.getY();
			final float len = Math.max(1f, (float) Math.hypot(dx, dy));
			final float side = indicator.area;
			drawGroundSegment(batch, caster.getX() - dy / len * side, caster.getY() + dx / len * side,
					indicator.x - dy / len * side, indicator.y + dx / len * side, thin, r, g, b, 0.65f);
			drawGroundSegment(batch, caster.getX() + dy / len * side, caster.getY() - dx / len * side,
					indicator.x + dy / len * side, indicator.y - dx / len * side, thin, r, g, b, 0.65f);
		}
		drawGroundSegment(batch, caster.getX(), caster.getY(), indicator.x, indicator.y, thin, r, g, b, 0.65f);
		if (indicator.area > 0f) drawGroundRing(batch, indicator.x, indicator.y, indicator.area, thick, r, g, b, 0.85f);
		// A small reticle identifies an aim point; it is not an invented area of effect.
		drawGroundRing(batch, indicator.x, indicator.y, 24f, thick, r, g, b, 0.95f);
		if (aimed && this.aimLockedEnemy != null) {
			drawGroundRing(batch, this.aimLockedEnemy.getX(), this.aimLockedEnemy.getY(), 42f, thick, r, g, b, 0.95f);
		}
	}

	void render(final SpriteBatch batch) {
		if (!isActive()) {
			return;
		}
		ensureLayout();
		ensureAtlas();
		if (isCustomScheme() && !this.shop.isOpen()) prepareLolCommands();
		beginScreenOverlay(batch);
		try {
			final RpgHudLayout layout = activeLayout();
			final boolean fullHud = hidesConsole();
			if (!fullHud || !layout.module(RpgHudLayout.MOD_CLASSIC_STATS).visible) {
				this.primaryStat.show(null, 0L);
			}
			final boolean skillsHidden = !isCustomScheme() && RtsOverlayState.get().rpgSkillsHidden();
			if (fullHud) {
				if (layout.module(RpgHudLayout.MOD_MINIMAP).visible) {
					renderMinimapFrame(batch, layout.module(RpgHudLayout.MOD_MINIMAP).alpha);
				}
				if (layout.module(RpgHudLayout.MOD_TOP_ACTIONS).visible) {
					renderTopActionPills(batch, layout.module(RpgHudLayout.MOD_TOP_ACTIONS).alpha);
				}
				if (layout.module(RpgHudLayout.MOD_TOP_RESOURCES).visible) {
					renderTopResourcePills(batch, layout.module(RpgHudLayout.MOD_TOP_RESOURCES).alpha);
				}
				if (layout.module(RpgHudLayout.MOD_TOP_MENU).visible) {
					renderTopMenuPills(batch, layout.module(RpgHudLayout.MOD_TOP_MENU).alpha);
				}
				if (layout.module(RpgHudLayout.MOD_INVENTORY).visible) {
					renderInventoryAndBagSwitch(batch, layout.module(RpgHudLayout.MOD_INVENTORY).alpha);
				}
				if (KxRuntime.LOOT.enabled() && layout.module(RpgHudLayout.MOD_PICKUP).visible) {
					renderPickupControls(batch, layout.module(RpgHudLayout.MOD_PICKUP).alpha);
				}
				if (!isCustomScheme() && !skillsHidden && layout.module(RpgHudLayout.MOD_STOP).visible) {
					renderOrderButton(batch, this.stopCircle, "停S", layout.module(RpgHudLayout.MOD_STOP).alpha);
				}
				if (!isCustomScheme() && !skillsHidden && layout.module(RpgHudLayout.MOD_HOLD).visible) {
					renderOrderButton(batch, this.holdCircle, "守H", layout.module(RpgHudLayout.MOD_HOLD).alpha);
				}
				if (KxRuntime.SHOP.enabled() && layout.module(RpgHudLayout.MOD_NPC).visible) {
					renderNearbyNpcButton(batch, layout.module(RpgHudLayout.MOD_NPC).alpha);
				}
				if (layout.module(RpgHudLayout.MOD_CLASSIC_STATS).visible) {
					final float alpha = layout.module(RpgHudLayout.MOD_CLASSIC_STATS).alpha;
					if (this.lolMode && this.jade.vitals.hero != null) renderLolStatsBar(batch, alpha);
					else renderClassicStatsBar(batch, alpha);
				}
				renderCustomCommandButtons(batch, layout);
				renderRecall(batch, layout);
				if (layout.module(RpgHudLayout.MOD_COMBAT).visible) {
					renderAttackControls(batch, layout.module(RpgHudLayout.MOD_COMBAT).alpha, !skillsHidden);
				}
				if (!skillsHidden) {
					renderSkills(batch, layout);
					if (!isCustomScheme()) renderItemSkillOrbs(batch, layout);
					if (!isCustomScheme()) renderPassiveBar(batch, layout);
					renderLearningBar(batch, layout);
				}
				else if (shown("skillShowPill")) {
					drawPill(batch, this.skillShowPill, 0.11f, 0.13f, 0.17f, 0.90f * controlAlpha("skillShowPill", 1f), TINT_GOLD[0], TINT_GOLD[1],
							TINT_GOLD[2], 0.92f * controlAlpha("skillShowPill", 1f));
					drawRectText(batch, this.skillShowPill, "+ 显技", this.unit * 0.0165f, this.unit * 0.007f, 1f, 0.92f,
							0.62f, controlAlpha("skillShowPill", 1f));
				}
				if (layout.module(RpgHudLayout.MOD_TARGET_LOCK).visible) {
					renderTargetLockHud(batch, layout.module(RpgHudLayout.MOD_TARGET_LOCK).alpha);
				}
				renderRecenterButton(batch);
			}
			if (layout.module(RpgHudLayout.MOD_UNITS).visible) {
				renderUnitSwitchers(batch, layout.module(RpgHudLayout.MOD_UNITS).alpha);
			}
			if (layout.module(RpgHudLayout.MOD_JOYSTICK).visible) {
				renderJoystick(batch, layout.module(RpgHudLayout.MOD_JOYSTICK).alpha);
			}
			if (fullHud) {
				if (this.lootDrawerOpen || (this.lootDrawerAnim > 0.01f)) {
					renderLootDrawer(batch);
				}
				renderDragFeedback(batch);
			}
			this.shop.render(batch);
			if (this.recallMenu.visible()) {
				if (validRecallMenu()) this.recallMenu.render(this, batch, this.layoutWidth, this.layoutHeight);
				else this.recallMenu.dismiss();
			}
			if ((this.toastMessage != null) && (this.toastTimer > 0f)) {
				renderToast(batch);
			}
			if (fullHud && !this.recallMenu.visible()) {
				renderSkillInfo(batch);
			}
		}
		finally {
			endScreenOverlay(batch);
		}
	}

	private boolean shown(String id) {
		return isCustomScheme() || activeLayout().module(id).visible;
	}

	private float controlAlpha(String id, float fallback) {
		return isCustomScheme() ? fallback : activeLayout().module(id).alpha;
	}

	private void renderMinimapFrame(final SpriteBatch batch, final float a) {
		if (shown("minimapRect")) {
			final float opacity = controlAlpha("minimapRect", a);
			drawPanelBorderOnly(batch, this.minimapRect, TINT_GOLD[0], TINT_GOLD[1], TINT_GOLD[2], 0.85f * opacity);
			// Ornate metallic radar corner brackets.
			final float m = this.unit * 0.004f;
			final float arm = Math.min(this.minimapRect.w, this.minimapRect.h) * 0.13f;
			final float thick = Math.max(2f, this.unit * 0.0038f);
			final float x0 = this.minimapRect.x + m;
			final float y0 = this.minimapRect.y + m;
			final float x1 = (this.minimapRect.x + this.minimapRect.w) - m;
			final float y1 = (this.minimapRect.y + this.minimapRect.h) - m;
			final float br = 0.98f, bg = 0.84f, bb = 0.48f, ba = 0.94f * opacity;
			drawRect(batch, x0, y1 - thick, arm, thick, br, bg, bb, ba);
			drawRect(batch, x0, y1 - arm, thick, arm, br, bg, bb, ba);
			drawRect(batch, x1 - arm, y1 - thick, arm, thick, br, bg, bb, ba);
			drawRect(batch, x1 - thick, y1 - arm, thick, arm, br, bg, bb, ba);
			drawRect(batch, x0, y0, arm, thick, br, bg, bb, ba);
			drawRect(batch, x0, y0, thick, arm, br, bg, bb, ba);
			drawRect(batch, x1 - arm, y0, arm, thick, br, bg, bb, ba);
			drawRect(batch, x1 - thick, y0, thick, arm, br, bg, bb, ba);
		}

		if (shown("pingBtn")) {
			final float opacity = controlAlpha("pingBtn", a);
			drawPill(batch, this.pingBtn, 0.14f, 0.12f, 0.09f, 0.90f * opacity, TINT_GOLD[0], TINT_GOLD[1], TINT_GOLD[2],
					0.82f * opacity);
			drawRectText(batch, this.pingBtn, "信号", this.unit * 0.0155f, this.unit * 0.004f, 1f, 0.92f, 0.65f, opacity);
		}
	}

	private void renderUnitSwitchers(final SpriteBatch batch, final float a) {
		final CUnit hero = localHero();
		final CUnit wh = findWarehouse();
		final CUnit driven = controlledUnit();
		final boolean heroActive = (hero != null) && (driven == hero);
		final boolean whActive = (wh != null) && (driven == wh);
		final float[] heroTint = heroActive ? TINT_TEAL : TINT_SLATE;
		final float[] whTint = whActive ? TINT_TEAL : TINT_SLATE;

		if (shown("heroPortraitRect")) {
			final float opacity = controlAlpha("heroPortraitRect", a);
			drawPanel(batch, this.heroPortraitRect, 0.08f, 0.11f, 0.15f, 0.88f * opacity, heroTint[0], heroTint[1], heroTint[2],
					(heroActive ? 0.95f : 0.72f) * opacity);
			if (hero != null) {
				final Texture icon = unitIconTexture(hero);
				final float pad = this.unit * 0.007f;
				final float barArea = this.unit * 0.018f;
				if (icon != null) {
					final float shade = hero.isDead() ? 0.4f : 1f;
					batch.setColor(shade, shade, shade, opacity);
					batch.draw(icon, this.heroPortraitRect.x + pad, this.heroPortraitRect.y + barArea + pad,
							this.heroPortraitRect.w - (pad * 2f), this.heroPortraitRect.h - barArea - (pad * 2f));
				}
				final float hpFrac = clamp(hero.getLife() / Math.max(1f, hero.getMaximumLife()), 0f, 1f);
				drawRect(batch, this.heroPortraitRect.x + pad, this.heroPortraitRect.y + pad,
						(this.heroPortraitRect.w - (pad * 2f)) * hpFrac, this.unit * 0.008f, 0.22f, 0.88f, 0.42f, 0.95f * opacity);
				final CAbilityHero hd = hero.getHeroData();
				final String lv = hd == null ? "英雄" : ("Lv" + hd.getHeroLevel());
				drawPlatedText(batch, lv, this.heroPortraitRect.cx(),
						(this.heroPortraitRect.y + this.heroPortraitRect.h) - (this.unit * 0.016f),
						this.unit * 0.016f, 1f, 0.93f, 0.65f, opacity);
			}
			else {
				drawCenteredText(batch, "英雄", this.heroPortraitRect.cx(), this.heroPortraitRect.cy(), this.unit * 0.018f,
						this.heroPortraitRect.w - (this.unit * 0.010f), 0.8f, 0.8f, 0.8f, 0.9f * opacity);
			}
		}

		if (shown("warehousePortraitRect")) {
			final float opacity = controlAlpha("warehousePortraitRect", a);
			drawPanel(batch, this.warehousePortraitRect, 0.07f, 0.12f, 0.16f, 0.88f * opacity, whTint[0], whTint[1], whTint[2],
					(whActive ? 0.95f : 0.72f) * opacity);
			if (wh != null) {
				final Texture icon = unitIconTexture(wh);
				final float pad = this.unit * 0.007f;
				if (icon != null) {
					batch.setColor(1f, 1f, 1f, opacity);
					batch.draw(icon, this.warehousePortraitRect.x + pad, this.warehousePortraitRect.y + pad,
							this.warehousePortraitRect.w - (pad * 2f), this.warehousePortraitRect.h - (pad * 2f));
				}
				drawPlatedText(batch, "仓库 " + countItems(wh) + "/6", this.warehousePortraitRect.cx(),
						this.warehousePortraitRect.y + (this.unit * 0.015f), this.unit * 0.014f, 0.70f, 0.96f, 1f, opacity);
			}
			else {
				drawCenteredText(batch, "仓库", this.warehousePortraitRect.cx(), this.warehousePortraitRect.cy(),
						this.unit * 0.017f, this.warehousePortraitRect.w - (this.unit * 0.010f), 0.6f, 0.72f, 0.78f, 0.85f * opacity);
			}
		}

		if (shown("transferBtn")) {
			final float opacity = controlAlpha("transferBtn", a);
			drawPanel(batch, this.transferBtn, 0.08f, 0.14f, 0.16f, 0.86f * opacity, TINT_TEAL[0], TINT_TEAL[1], TINT_TEAL[2],
					0.8f * opacity);
			drawRectText(batch, this.transferBtn, "传物", this.unit * 0.016f, this.unit * 0.006f, 0.78f, 1f, 0.92f, opacity);
		}
		if (shown("cameraLockBtn")) {
			final float opacity = controlAlpha("cameraLockBtn", a);
			final float[] lockTint = this.cameraLocked ? TINT_GOLD : TINT_SLATE;
			drawPanel(batch, this.cameraLockBtn, 0.09f, 0.12f, 0.16f, 0.86f * opacity, lockTint[0], lockTint[1], lockTint[2],
					0.85f * opacity);
			drawRectText(batch, this.cameraLockBtn, this.cameraLocked ? "锁定:智能" : "自由", this.unit * 0.0155f,
					this.unit * 0.005f, 0.98f, 0.92f, 0.72f, opacity);
		}
	}

	private void renderTopActionPills(final SpriteBatch batch, final float a) {
		final boolean questFlash = (this.ui.questButtonFlashTime >= 0) && ButtonFlash.isLit(this.ui.questButtonFlashTime);
		final float inset = this.unit * 0.007f;
		if (shown("questBtn")) {
			final float opacity = controlAlpha("questBtn", a);
			drawPill(batch, this.questBtn, questFlash ? 0.45f : 0.11f, questFlash ? 0.32f : 0.11f, 0.09f, 0.86f * opacity,
					TINT_GOLD[0], TINT_GOLD[1], TINT_GOLD[2], (questFlash ? 1f : 0.85f) * opacity);
			drawRectText(batch, this.questBtn, "任务", this.unit * 0.017f, inset, 1f, 0.93f, 0.72f, opacity);
		}

		if (shown("alliesBtn")) {
			final float opacity = controlAlpha("alliesBtn", a);
			drawPill(batch, this.alliesBtn, 0.08f, 0.11f, 0.15f, 0.84f * opacity, TINT_SLATE[0], TINT_SLATE[1], TINT_SLATE[2],
					0.72f * opacity);
			drawRectText(batch, this.alliesBtn, "盟友", this.unit * 0.017f, inset, 0.92f, 0.94f, 0.98f, opacity);
		}

		if (shown("chatBtn")) {
			final float opacity = controlAlpha("chatBtn", a);
			drawPill(batch, this.chatBtn, 0.08f, 0.11f, 0.15f, 0.84f * opacity, TINT_SLATE[0], TINT_SLATE[1], TINT_SLATE[2],
					0.72f * opacity);
			drawRectText(batch, this.chatBtn, "聊天", this.unit * 0.017f, inset, 0.92f, 0.94f, 0.98f, opacity);
		}

		if (shown("zoomBtn")) {
			final float opacity = controlAlpha("zoomBtn", a);
			drawPill(batch, this.zoomBtn, 0.07f, 0.15f, 0.22f, 0.86f * opacity, TINT_TEAL[0], TINT_TEAL[1], TINT_TEAL[2],
					0.78f * opacity);
			drawRectText(batch, this.zoomBtn, String.format(Locale.ROOT, "视距%.2f", RtsOverlayState.get().viewZoom()),
					this.unit * 0.0155f, inset, 0.82f, 0.95f, 1f, opacity);
		}
	}

	private void renderTopResourcePills(final SpriteBatch batch, final float a) {
		if (this.ui.localPlayer == null) {
			return;
		}
		final int gold = this.ui.localPlayer.getGold();
		final int lumber = this.ui.localPlayer.getLumber();
		final int foodUsed = this.ui.localPlayer.getFoodUsed();
		final int foodCap = this.ui.localPlayer.getFoodCapShown();
		final float inset = this.unit * 0.006f;
		final float dotR = this.unit * 0.0085f;

		// Gold gem dot + value
		if (shown("goldPill")) {
			final float opacity = controlAlpha("goldPill", a);
			drawPill(batch, this.goldPill, 0.06f, 0.09f, 0.14f, 0.9f * opacity, 0.33f, 0.48f, 0.58f, 0.75f * opacity);
			drawCircle(batch, this.disc, this.goldPill.x + (dotR * 1.9f), this.goldPill.cy(), dotR, 1f, 0.82f, 0.28f, opacity);
			drawCenteredText(batch, Integer.toString(gold), this.goldPill.cx() + (dotR * 0.9f), this.goldPill.cy(),
					this.unit * 0.0165f, this.goldPill.w - (dotR * 3.2f) - inset, 1f, 0.88f, 0.42f, opacity);
		}

		// Lumber gem dot + value
		if (shown("lumberPill")) {
			final float opacity = controlAlpha("lumberPill", a);
			drawPill(batch, this.lumberPill, 0.06f, 0.09f, 0.14f, 0.9f * opacity, 0.33f, 0.48f, 0.58f, 0.75f * opacity);
			drawCircle(batch, this.disc, this.lumberPill.x + (dotR * 1.6f), this.lumberPill.cy(), dotR, 0.30f, 0.92f, 0.58f,
					opacity);
			drawCenteredText(batch, Integer.toString(lumber), this.lumberPill.cx() + (dotR * 0.8f), this.lumberPill.cy(),
					this.unit * 0.0165f, this.lumberPill.w - (dotR * 3.0f) - inset, 0.48f, 0.96f, 0.66f, opacity);
		}

		// Food gem dot + value
		if (shown("foodPill")) {
			final float opacity = controlAlpha("foodPill", a);
			drawPill(batch, this.foodPill, 0.06f, 0.09f, 0.14f, 0.9f * opacity, 0.33f, 0.48f, 0.58f, 0.75f * opacity);
			drawCircle(batch, this.disc, this.foodPill.x + (dotR * 1.6f), this.foodPill.cy(), dotR, 0.45f, 0.82f, 1f, opacity);
			final String foodStr = foodUsed + (foodCap > 0 ? ("/" + foodCap) : "");
			drawCenteredText(batch, foodStr, this.foodPill.cx() + (dotR * 0.8f), this.foodPill.cy(), this.unit * 0.0165f,
					this.foodPill.w - (dotR * 3.0f) - inset, 0.82f, 0.93f, 1f, opacity);
		}
	}

	private void renderTopMenuPills(final SpriteBatch batch, final float a) {
		final RtsOverlayState state = RtsOverlayState.get();
		final boolean mbHidden = state.rpgMultiboardHidden();
		if (shown("multiboardBtn")) {
			final float opacity = controlAlpha("multiboardBtn", a);
			drawPill(batch, this.multiboardBtn, mbHidden ? 0.10f : 0.14f, 0.10f, mbHidden ? 0.16f : 0.24f, 0.86f * opacity,
					TINT_TEAL[0], TINT_TEAL[1], TINT_TEAL[2], 0.82f * opacity);
			drawRectText(batch, this.multiboardBtn, mbHidden ? "显面板" : "藏面板", this.unit * 0.0155f, this.unit * 0.006f,
					0.92f, 0.84f, 1f, opacity);
		}

		final boolean skHidden = !isCustomScheme() && state.rpgSkillsHidden();
		if (shown("skillToggleBtn")) {
			final float opacity = controlAlpha("skillToggleBtn", a);
			drawPill(batch, this.skillToggleBtn, skHidden ? 0.16f : 0.08f, skHidden ? 0.11f : 0.16f,
					skHidden ? 0.12f : 0.20f, 0.86f * opacity, skHidden ? TINT_SLATE[0] : TINT_TEAL[0],
					skHidden ? TINT_SLATE[1] : TINT_TEAL[1], skHidden ? TINT_SLATE[2] : TINT_TEAL[2], 0.84f * opacity);
			drawRectText(batch, this.skillToggleBtn, isCustomScheme() ? "LOL" : skHidden ? "技能:关" : "技能:开", this.unit * 0.0155f, this.unit * 0.006f,
					skHidden ? 0.82f : 0.82f, skHidden ? 0.84f : 0.98f, skHidden ? 0.88f : 1f, opacity);
		}

		if (shown("menuBtn")) {
			final float opacity = controlAlpha("menuBtn", a);
			drawPill(batch, this.menuBtn, 0.11f, 0.13f, 0.17f, 0.88f * opacity, TINT_GOLD[0], TINT_GOLD[1], TINT_GOLD[2],
					0.90f * opacity);
			// Draw clean geometric 3-line menu icon on left of text (zero missing glyph box!).
			final float ix = this.menuBtn.x + (this.menuBtn.w * 0.14f);
			final float iw = this.menuBtn.w * 0.16f;
			final float ih = Math.max(1.5f, this.unit * 0.0032f);
			final float iy = this.menuBtn.cy();
			final float gap = this.menuBtn.h * 0.17f;
			drawRect(batch, ix, iy + gap - (ih * 0.5f), iw, ih, 1f, 0.92f, 0.68f, opacity);
			drawRect(batch, ix, iy - (ih * 0.5f), iw, ih, 1f, 0.92f, 0.68f, opacity);
			drawRect(batch, ix, iy - gap - (ih * 0.5f), iw, ih, 1f, 0.92f, 0.68f, opacity);
			// The icon owns the left third, so the label is fitted into what is left of the pill.
			drawCenteredText(batch, "菜单", this.menuBtn.cx() + (this.menuBtn.w * 0.10f), this.menuBtn.cy(),
					this.unit * 0.0175f, this.menuBtn.w * 0.62f, 1f, 0.92f, 0.68f, opacity);
		}
	}

	private void renderInventoryAndBagSwitch(final SpriteBatch batch, final float a) {
		final RtsOverlayState state = RtsOverlayState.get();
		final boolean collapsed = !isCustomScheme() && state.rpgInventoryCollapsed();
		if (isCustomScheme()) drawPanel(batch, this.inventoryPanelRect, 0.06f, 0.09f, 0.14f, 0.90f * a, TINT_GOLD[0], TINT_GOLD[1],
				TINT_GOLD[2], 0.85f * a);

		// Spacious single-toggle bag header ("英雄包 ⇄" / "仓库包 ⇄") + collapse chevron on the right.
		final boolean heroActive = !this.viewingWarehouseBag;
		if (shown("inventoryHeroTabRect")) {
			final float opacity = controlAlpha("inventoryHeroTabRect", a);
			drawPanel(batch, this.inventoryHeroTabRect, heroActive ? 0.24f : 0.08f, heroActive ? 0.17f : 0.21f,
					heroActive ? 0.07f : 0.26f, 0.90f * opacity,
					heroActive ? TINT_GOLD[0] : TINT_TEAL[0], heroActive ? TINT_GOLD[1] : TINT_TEAL[1],
					heroActive ? TINT_GOLD[2] : TINT_TEAL[2], 0.88f * opacity);
			drawRectText(batch, this.inventoryHeroTabRect, heroActive ? "英雄包 ⇄" : "仓库包 ⇄", this.unit * 0.0155f,
					this.unit * 0.005f, heroActive ? 1f : 0.78f, heroActive ? 0.91f : 0.98f, heroActive ? 0.58f : 1f, opacity);
		}

		if (shown("inventoryCollapseBtn")) {
			final float opacity = controlAlpha("inventoryCollapseBtn", a);
			drawPanel(batch, this.inventoryCollapseBtn, 0.08f, 0.11f, 0.16f, 0.82f * opacity, TINT_SLATE[0], TINT_SLATE[1],
					TINT_SLATE[2], 0.55f * opacity);
			drawChevron(batch, this.inventoryCollapseBtn.cx(), this.inventoryCollapseBtn.cy(), this.unit * 0.0075f,
					collapsed, 0.98f, 0.88f, 0.56f, opacity);
		}

		if (!collapsed) {
			final CUnit owner = inventoryOwnerUnit();
			final CAbilityInventory inv = owner == null ? null : owner.getInventoryData();
			for (int i = 0; i < ITEM_SLOTS; i++) {
				if (!shown(RpgControls.BAG[i])) continue;
				final float opacity = controlAlpha(RpgControls.BAG[i], a);
				final Rect r = this.itemSlotRects[i];
				final CItem item = inv == null ? null : inv.getItemInSlot(i);
				final float[] slotTint = (item != null) ? TINT_GOLD : TINT_SLATE;
				drawPanel(batch, r, 0.04f, 0.06f, 0.09f, 0.92f * opacity, slotTint[0], slotTint[1], slotTint[2],
						(item != null ? 0.72f : 0.48f) * opacity);
				if (item != null) {
					final Texture icon = itemIconTexture(item);
					if (icon != null) {
						batch.setColor(1f, 1f, 1f, opacity);
						batch.draw(icon, r.x + 2f, r.y + 2f, r.w - 4f, r.h - 4f);
					}
					final CommandCardIcon btn = (!this.viewingWarehouseBag && (this.ui.selectedUnit != null)
							&& (this.ui.selectedUnit.getSimulationUnit() == owner)) ? inventoryIconForSlot(i) : null;
					if ((btn != null) && (btn.getCooldownFraction() > 0f)) {
						drawRect(batch, r.x + 2f, r.y + 2f, r.w - 4f, (r.h - 4f) * btn.getCooldownFraction(), 0f, 0f, 0f,
								0.68f * opacity);
						final float rem = btn.getCooldownRemainingSeconds();
						if (rem > 0.1f) {
							drawCenteredText(batch, Integer.toString((int) Math.ceil(rem)), r.cx(), r.cy(),
									this.unit * 0.020f, r.w * 0.72f, 1f, 0.96f, 0.55f, opacity);
						}
					}
					if (item.getCharges() > 0) {
						drawPlatedText(batch, Integer.toString(item.getCharges()), r.x + r.w - (this.unit * 0.018f),
								r.y + (this.unit * 0.015f), this.unit * 0.015f, 1f, 0.95f, 0.65f, opacity);
					}
				}
				else {
					drawCenteredText(batch, Integer.toString(i + 1), r.cx(), r.cy(), this.unit * 0.0155f, 0.45f, 0.50f,
							0.58f, 0.60f * opacity);
				}
			}

			// Compact inline footer inside the inventory panel: [传物] | [快施:开/关].
			if (shown("inventoryFooterTransferBtn")) {
				final float opacity = controlAlpha("inventoryFooterTransferBtn", a);
				drawPanel(batch, this.inventoryFooterTransferBtn, 0.07f, 0.14f, 0.18f, 0.82f * opacity, TINT_TEAL[0], TINT_TEAL[1],
						TINT_TEAL[2], 0.65f * opacity);
				drawRectText(batch, this.inventoryFooterTransferBtn, "传物", this.unit * 0.0135f, this.unit * 0.004f, 0.76f,
						0.98f, 0.92f, opacity);
			}

			final boolean qc = isCustomScheme() || state.rpgQuickCast();
			if (shown("inventoryFooterQuickBtn")) {
				final float opacity = controlAlpha("inventoryFooterQuickBtn", a);
				drawPanel(batch, this.inventoryFooterQuickBtn, qc ? 0.20f : 0.08f, qc ? 0.15f : 0.10f, qc ? 0.07f : 0.14f,
						0.82f * opacity, qc ? TINT_GOLD[0] : TINT_SLATE[0], qc ? TINT_GOLD[1] : TINT_SLATE[1],
						qc ? TINT_GOLD[2] : TINT_SLATE[2], 0.65f * opacity);
				drawRectText(batch, this.inventoryFooterQuickBtn, qc ? "快施:开" : "快施:关", this.unit * 0.0135f,
						this.unit * 0.004f, qc ? 1f : 0.78f, qc ? 0.90f : 0.82f, qc ? 0.58f : 0.88f, opacity);
			}
		}
	}

	/**
	 * Plan B · 3x2 active item skill orb cluster (dynamic compact mode): scans the controlled hero's 6 inventory slots
	 * and renders only actively castable items as circular skill-like orbs that support tap-cast and drag-aiming.
	 */
	private void renderItemSkillOrbs(final SpriteBatch batch, final RpgHudLayout layout) {
		final RpgHudLayout.ModuleConfig cfg = layout.module(RpgHudLayout.MOD_ITEM_SKILLS);
		if (!cfg.visible) {
			return;
		}
		final CUnit unit = controlledUnit();
		refreshActiveItemSlots(unit);
		if (this.activeItemCount <= 0) {
			return;
		}
		final CAbilityInventory inv = unit.getInventoryData();
		if (inv == null) {
			return;
		}
		final boolean unitSelected = (this.ui.selectedUnit != null) && (this.ui.selectedUnit.getSimulationUnit() == unit);
		for (int k = 0; k < this.activeItemCount; k++) {
			if (!shown(RpgControls.ORB[k])) continue;
			final float a = controlAlpha(RpgControls.ORB[k], cfg.alpha);
			final int slot = this.activeItemSlots[k];
			final CItem item = inv.getItemInSlot(slot);
			if (item == null) {
				continue;
			}
			final Circle c = this.itemSkillCircles[k];
			final boolean held = (this.actionPointer != Integer.MIN_VALUE) && (this.actionKind == DragKind.ITEM_SKILL)
					&& (this.actionIndex == slot);
			final float r = held ? (c.r * 0.95f) : c.r;
			final CommandCardIcon btn = unitSelected ? inventoryIconForSlot(slot) : null;
			final float cdFrac = (btn != null) ? clamp(btn.getCooldownFraction(), 0f, 1f) : 0f;
			final boolean onCd = cdFrac > 0.001f;

			// Shadow & dark metallic orb housing.
			drawCircle(batch, this.disc, c.cx, c.cy - (this.unit * 0.003f), r * 1.07f, 0f, 0f, 0f, 0.45f * a);
			if (held) {
				drawCircle(batch, this.disc, c.cx, c.cy, r * 1.15f, TINT_GOLD[0], TINT_GOLD[1], TINT_GOLD[2], 0.30f * a);
			}
			drawCircle(batch, this.disc, c.cx, c.cy, r, 0.07f, 0.11f, 0.16f, 0.94f * a);

			final Texture icon = itemIconTexture(item);
			if (icon != null) {
				drawRoundIcon(batch, icon, c.cx, c.cy, r * 0.88f, cdFrac, onCd ? 0.72f : 1f, onCd ? 0.72f : 1f,
						onCd ? 0.76f : 1f, 0.98f * a);
			}
			final float[] rim = held ? TINT_GOLD : (onCd ? TINT_SLATE : TINT_TEAL);
			drawCircle(batch, this.ring, c.cx, c.cy, r, rim[0], rim[1], rim[2], (held ? 1f : 0.92f) * a);

			if (onCd && (btn != null)) {
				final float rem = btn.getCooldownRemainingSeconds();
				if (rem > 0.1f) {
					drawCenteredText(batch, Integer.toString((int) Math.ceil(rem)), c.cx, c.cy,
							Math.min(this.unit * 0.020f, r * 0.72f), r * 1.4f, 1f, 0.95f, 0.56f, a);
				}
			}

			final int charges = item.getCharges();
			if (charges > 0) {
				final float br = Math.max(6f, r * 0.34f);
				final float bx = c.cx + (r * 0.66f);
				final float by = c.cy - (r * 0.66f);
				drawCircle(batch, this.disc, bx, by, br * 1.14f, TINT_GOLD[0], TINT_GOLD[1], TINT_GOLD[2], 0.95f * a);
				drawCircle(batch, this.disc, bx, by, br, 0.10f, 0.08f, 0.04f, 0.96f * a);
				drawCenteredText(batch, Integer.toString(charges), bx, by, br * 1.15f, br * 1.7f,
						1f, 0.92f, 0.58f, a);
			}
		}
	}

	private void renderTargetLockHud(final SpriteBatch batch, final float a) {
		final CUnit locked = targetLockDisplayUnit();
		if (locked == null) {
			return;
		}
		final Rect r = this.targetLockRect;
		final boolean isManual = (locked == this.manualLockedEnemy);
		final float radius = Math.min(r.h * 0.24f, Math.max(6f, this.unit * 0.015f));

		// Scheme A · Black-Gold & Crimson War Card: dark obsidian-plum surface with gold or crimson-locked border.
		if (isManual) {
			final float glow = Math.max(2f, this.unit * 0.0035f);
			fillRoundRect(batch, r.x - glow, r.y - glow, r.w + (glow * 2f), r.h + (glow * 2f), radius + glow,
					TINT_DANGER[0], TINT_DANGER[1], TINT_DANGER[2], 0.24f * a);
		}
		drawTintedPanel(batch, r, radius, 0.095f, 0.085f, 0.115f, 0.95f * a,
				isManual ? TINT_DANGER[0] : TINT_GOLD[0],
				isManual ? TINT_DANGER[1] : TINT_GOLD[1],
				isManual ? TINT_DANGER[2] : TINT_GOLD[2],
				(isManual ? 0.94f : 0.78f) * a);

		final float pad = Math.max(3f, r.h * 0.085f);
		final float innerH = Math.max(8f, r.h - (pad * 2f));
		final float portraitSz = Math.max(1f, innerH);
		final float portR = portraitSz * 0.5f;
		final float portCx = (r.x + r.w) - pad - portR;
		final float portCy = r.y + (r.h * 0.5f);

		// Right circular metallic portrait with double ring & bottom level badge.
		drawCircle(batch, this.disc, portCx, portCy - (this.unit * 0.002f), portR * 1.05f, 0f, 0f, 0f, 0.42f * a);
		drawCircle(batch, this.disc, portCx, portCy, portR,
				isManual ? TINT_DANGER[0] : TINT_GOLD[0],
				isManual ? TINT_DANGER[1] : TINT_GOLD[1],
				isManual ? TINT_DANGER[2] : TINT_GOLD[2], 0.95f * a);
		drawCircle(batch, this.disc, portCx, portCy, portR * 0.90f, 0.08f, 0.06f, 0.05f, 0.98f * a);
		final Texture icon = unitIconTexture(locked);
		if (icon != null) {
			drawRoundIcon(batch, icon, portCx, portCy, portR * 0.85f, 0f, 1f, 1f, 1f, a);
		}
		drawCircle(batch, this.ring, portCx, portCy, portR * 0.92f,
				isManual ? 1f : TINT_GOLD[0], isManual ? 0.72f : TINT_GOLD[1], isManual ? 0.56f : TINT_GOLD[2],
				0.92f * a);

		final int unitLevel = targetUnitLevel(locked);
		if (unitLevel > 0) {
			final String lvText = "Lv." + unitLevel;
			final float lvH = Math.max(8f, portraitSz * 0.24f);
			final float lvW = Math.min(portraitSz * 1.04f, Math.max(lvH * 2.1f, textWidth(lvText, lvH * 0.72f) + (lvH * 0.7f)));
			final float lvX = portCx - (lvW * 0.5f);
			final float lvY = (portCy - portR) - (lvH * 0.12f);
			fillRoundRect(batch, lvX - 1f, lvY - 1f, lvW + 2f, lvH + 2f, (lvH + 2f) * 0.5f,
					TINT_GOLD[0], TINT_GOLD[1], TINT_GOLD[2], 0.94f * a);
			fillRoundRect(batch, lvX, lvY, lvW, lvH, lvH * 0.5f, 0.12f, 0.09f, 0.06f, 0.96f * a);
			drawCenteredText(batch, lvText, portCx, lvY + (lvH * 0.5f), lvH * 0.72f, lvW - 4f,
					1f, 0.86f, 0.46f, a);
		}

		// Left main area: 3 crisp rows (Title + Lock Pill | HP + Optional MP | 4 Stat Chips).
		final float mainX = r.x + pad;
		final float mainW = Math.max(1f, r.w - portraitSz - (pad * 3.2f));
		final float rowGap = Math.max(2f, innerH * 0.045f);
		final float topH = innerH * 0.24f;
		final float topY = (r.y + r.h) - pad - topH;
		final float chipH = innerH * 0.26f;
		final float chipY = r.y + pad;
		final float midBottom = chipY + chipH + rowGap;
		final float midTop = topY - rowGap;
		final float midH = Math.max(8f, midTop - midBottom);

		// 1) Top Row: Classification tag + Target Name + Independent Lock / Auto pill.
		final boolean isHero = locked.isHero() && (locked.getHeroData() != null);
		final boolean isBoss = !isHero && ((unitLevel >= 10)
				|| ((locked.getClassifications() != null)
						&& (locked.getClassifications().contains(CUnitClassification.GIANT)
								|| locked.getClassifications().contains(CUnitClassification.ANCIENT))));
		final String tagLabel = isHero ? "英雄" : (isBoss ? "首领" : (locked.isBuilding() ? "建筑" : "敌方"));
		final float tagW = Math.min(mainW * 0.18f, Math.max(topH * 1.7f, this.unit * 0.042f));
		final float tagR = topH * 0.26f;
		if (isHero) {
			fillRoundRect(batch, mainX, topY, tagW, topH, tagR, 0.86f, 0.66f, 0.22f, 0.96f * a);
			drawCenteredText(batch, tagLabel, mainX + (tagW * 0.5f), topY + (topH * 0.5f), topH * 0.66f, tagW - 3f,
					0.13f, 0.08f, 0.02f, a);
		}
		else if (isBoss) {
			fillRoundRect(batch, mainX, topY, tagW, topH, tagR, 0.78f, 0.18f, 0.22f, 0.96f * a);
			drawCenteredText(batch, tagLabel, mainX + (tagW * 0.5f), topY + (topH * 0.5f), topH * 0.66f, tagW - 3f,
					1f, 0.95f, 0.95f, a);
		}
		else {
			fillRoundRect(batch, mainX, topY, tagW, topH, tagR, 0.22f, 0.26f, 0.32f, 0.90f * a);
			drawCenteredText(batch, tagLabel, mainX + (tagW * 0.5f), topY + (topH * 0.5f), topH * 0.66f, tagW - 3f,
					0.84f, 0.89f, 0.94f, a);
		}

		final float pillW = this.targetUnlockBtn.w;
		final float pillH = topH;
		final float pillX = (mainX + mainW) - pillW;
		if (isManual) {
			fillRoundRect(batch, pillX - 1f, topY - 1f, pillW + 2f, pillH + 2f, (pillH + 2f) * 0.5f,
					TINT_DANGER[0], TINT_DANGER[1], TINT_DANGER[2], 0.88f * a);
			fillRoundRect(batch, pillX, topY, pillW, pillH, pillH * 0.5f, 0.44f, 0.11f, 0.14f, 0.95f * a);
			drawCenteredText(batch, "锁定 ×", pillX + (pillW * 0.5f), topY + (pillH * 0.5f), pillH * 0.64f, pillW - 4f,
					1f, 0.86f, 0.88f, a);
		}
		else {
			fillRoundRect(batch, pillX, topY, pillW, pillH, pillH * 0.5f, 0.16f, 0.18f, 0.22f, 0.72f * a);
			drawCenteredText(batch, "当前目标", pillX + (pillW * 0.5f), topY + (pillH * 0.5f), pillH * 0.58f, pillW - 4f,
					0.74f, 0.80f, 0.86f, 0.92f * a);
		}

		final float namePad = Math.max(4f, pad * 0.7f);
		final float nameX = mainX + tagW + namePad;
		final float nameMaxW = Math.max(12f, (pillX - namePad) - nameX);
		final String rawName = isHero && (locked.getHeroData().getProperName() != null)
				&& !locked.getHeroData().getProperName().isEmpty()
						? locked.getHeroData().getProperName() : locked.getName();
		final String displayName = (rawName == null || rawName.isEmpty()) ? "敌方目标" : rawName;
		drawCenteredText(batch, displayName, nameX + (nameMaxW * 0.5f), topY + (topH * 0.5f), topH * 0.78f, nameMaxW,
				1f, 0.95f, 0.86f, a);

		// 2) Middle Row: Custom-Colored HP Bar (with smooth damage trail & sheen) + optional thin MP bar.
		final boolean hasMp = locked.getMaximumMana() > 0;
		final float mpH = hasMp ? Math.max(3.5f, midH * 0.24f) : 0f;
		final float mpGap = hasMp ? Math.max(1.5f, innerH * 0.028f) : 0f;
		final float hpY = hasMp ? (midBottom + mpH + mpGap) : midBottom;
		final float hpH = Math.max(6f, midTop - hpY);
		final float hpRad = Math.min(hpH * 0.32f, 6f);
		final float hpFrac = clamp(locked.getLife() / Math.max(1f, locked.getMaximumLife()), 0f, 1f);
		final float trailFrac = clamp(Math.max(hpFrac, this.targetHpTrailFrac), 0f, 1f);

		// Recessed HP track.
		fillRoundRect(batch, mainX - 1f, hpY - 1f, mainW + 2f, hpH + 2f, hpRad + 1f,
				0.28f, 0.22f, 0.24f, 0.55f * a);
		fillRoundRect(batch, mainX, hpY, mainW, hpH, hpRad, 0.09f, 0.04f, 0.05f, 0.98f * a);

		// Smooth gold-amber trailing damage ghost bar.
		final float innerBarW = Math.max(0f, mainW - 2f);
		if (trailFrac > hpFrac + 0.004f) {
			fillRoundRect(batch, mainX + 1f, hpY + 1f, innerBarW * trailFrac, Math.max(1f, hpH - 2f),
					Math.max(0f, hpRad - 1f), 0.96f, 0.76f, 0.34f, 0.92f * a);
		}

		// Custom HP bar color from RpgHealthBarPalette.TARGET_PANEL (golden override when invulnerable).
		final boolean invul = locked.isInvulnerable();
		final RtsOverlayState state = RtsOverlayState.get();
		final int hpRgb = invul ? 0xFFE8BA3C
				: RpgHealthBarPalette.colorAt(
						state.rpgHealthBarColor(RpgHealthBarPalette.TARGET_PANEL, RpgHealthBarPalette.LOW),
						state.rpgHealthBarColor(RpgHealthBarPalette.TARGET_PANEL, RpgHealthBarPalette.MID),
						state.rpgHealthBarColor(RpgHealthBarPalette.TARGET_PANEL, RpgHealthBarPalette.HIGH),
						hpFrac);
		float hpR = ((hpRgb >>> 16) & 0xFF) / 255f;
		float hpG = ((hpRgb >>> 8) & 0xFF) / 255f;
		float hpB = (hpRgb & 0xFF) / 255f;
		if (!invul && (hpFrac <= 0.28f)) {
			final float pulse = 0.5f + (0.5f * (float) Math.sin(this.hudAnimTime * 5.8f));
			hpR = Math.min(1f, hpR + (0.14f * pulse));
			hpG = Math.min(1f, hpG + (0.08f * pulse));
			hpB = Math.min(1f, hpB + (0.05f * pulse));
		}
		final float fillW = innerBarW * hpFrac;
		if (fillW > 0.5f) {
			fillRoundRect(batch, mainX + 1f, hpY + 1f, fillW, Math.max(1f, hpH - 2f),
					Math.max(0f, hpRad - 1f), hpR, hpG, hpB, a);
			// Subtle top specular highlight strip.
			drawRect(batch, mainX + 2f, (hpY + hpH) - Math.max(2f, hpH * 0.34f), Math.max(0f, fillW - 2f),
					Math.max(1f, hpH * 0.24f), 1f, 1f, 1f, 0.18f * a);
		}
		// Subtle quarter divider ticks.
		for (int q = 1; q <= 3; q++) {
			drawRect(batch, mainX + (mainW * (q * 0.25f)), hpY + 1f, 1f, Math.max(1f, hpH - 2f), 0f, 0f, 0f, 0.20f * a);
		}

		final String hpLabel = formatCompactHp(Math.round(locked.getLife())) + " / "
				+ formatCompactHp(locked.getMaximumLife()) + (invul ? "  无敌" : ("  " + Math.round(hpFrac * 100f) + "%"));
		drawCenteredText(batch, hpLabel, mainX + (mainW * 0.5f), hpY + (hpH * 0.5f),
				Math.min(this.unit * 0.0145f, hpH * 0.68f), mainW * 0.94f, 1f, 0.98f, 0.95f, a);

		// Thin MP bar directly under HP bar when target has mana.
		if (hasMp) {
			final float mpFrac = clamp(locked.getMana() / Math.max(1f, locked.getMaximumMana()), 0f, 1f);
			final float mpRad = mpH * 0.5f;
			fillRoundRect(batch, mainX, midBottom, mainW, mpH, mpRad, 0.05f, 0.09f, 0.16f, 0.95f * a);
			if (mpFrac > 0.005f) {
				fillRoundRect(batch, mainX + 1f, midBottom + 1f, Math.max(mpH - 2f, (mainW - 2f) * mpFrac),
						Math.max(1f, mpH - 2f), Math.max(0f, mpRad - 1f), 0.24f, 0.58f, 0.96f, 0.96f * a);
			}
		}

		// 3) Bottom Row: 4 compact dark micro-chips (攻 / 甲 / 速 / 型).
		final float chipGap = Math.max(3f, mainW * 0.015f);
		final float chipW = (mainW - (chipGap * 3f)) * 0.25f;
		final float chipRad = Math.min(chipH * 0.30f, 5f);
		final List<CUnitAttack> attacks = locked.getCurrentAttacks();
		final StringBuilder atkSb = new StringBuilder();
		int atkBonus = 0;
		if (!attacks.isEmpty()) {
			final CUnitAttack primary = attacks.get(0);
			atkSb.append(primary.getMinDamageDisplay()).append('-').append(primary.getMaxDamageDisplay());
			atkBonus = primary.getTotalTemporaryDamageBonus();
			if (atkBonus != 0) {
				atkSb.append(atkBonus > 0 ? "+" : "").append(atkBonus);
			}
		}
		else {
			atkSb.append("--");
		}
		final StringBuilder defSb = new StringBuilder();
		final float defBonus = locked.getTotalTemporaryDefenseBonus();
		if (invul) {
			defSb.append("无敌");
		}
		else {
			defSb.append(locked.getCurrentDefenseDisplay());
			if (Math.abs(defBonus) >= 0.5f) {
				defSb.append(defBonus > 0 ? "+" : "").append(Math.round(defBonus));
			}
		}
		final int moveSpeed = Math.max(0, locked.getSpeed() + locked.getSpeedBonus());
		final String[] chipKeys = { "攻", "甲", "速", "型" };
		final String[] chipVals = {
				atkSb.toString(),
				defSb.toString(),
				Integer.toString(moveSpeed),
				defenseTypeShortLabel(locked.getDefenseType())
		};
		final float[][] keyColors = {
				{ 1f, 0.82f, 0.48f },
				{ 0.56f, 0.82f, 1f },
				{ 0.52f, 0.94f, 0.74f },
				{ 0.84f, 0.70f, 1f }
		};
		for (int i = 0; i < 4; i++) {
			final float cx0 = mainX + (i * (chipW + chipGap));
			fillRoundRect(batch, cx0, chipY, chipW, chipH, chipRad, 0.05f, 0.06f, 0.09f, 0.86f * a);
			final float keyW = Math.min(chipW * 0.28f, chipH * 0.95f);
			drawCenteredText(batch, chipKeys[i], cx0 + (keyW * 0.55f), chipY + (chipH * 0.5f), chipH * 0.62f,
					keyW, keyColors[i][0], keyColors[i][1], keyColors[i][2], a);
			float vr = 0.93f, vg = 0.95f, vb = 0.97f;
			if (i == 0 && atkBonus != 0) {
				vr = atkBonus > 0 ? 0.55f : 1f;
				vg = atkBonus > 0 ? 0.95f : 0.52f;
				vb = atkBonus > 0 ? 0.65f : 0.55f;
			}
			else if (i == 1) {
				if (invul) {
					vr = 1f;
					vg = 0.85f;
					vb = 0.36f;
				}
				else if (Math.abs(defBonus) >= 0.5f) {
					vr = defBonus > 0 ? 0.55f : 1f;
					vg = defBonus > 0 ? 0.95f : 0.52f;
					vb = defBonus > 0 ? 0.65f : 0.55f;
				}
			}
			final float valX = cx0 + keyW;
			final float valW = Math.max(8f, chipW - keyW - 3f);
			drawCenteredText(batch, chipVals[i], valX + (valW * 0.5f), chipY + (chipH * 0.5f), chipH * 0.62f,
					valW, vr, vg, vb, a);
		}

		// 4) Hanging Enemy Buff / Debuff icon strip cleanly below the card.
		renderTargetBuffs(batch, locked, r, mainX, a);
	}

	private int targetUnitLevel(final CUnit unit) {
		if (unit == null) {
			return 0;
		}
		if (unit.isHero() && (unit.getHeroData() != null)) {
			return Math.max(1, unit.getHeroData().getHeroLevel());
		}
		return (unit.getUnitType() != null) ? Math.max(0, unit.getUnitType().getLevel()) : 0;
	}

	private static String formatCompactHp(final long value) {
		if (value >= 100_000L) {
			return String.format(Locale.ROOT, "%.1f万", value / 10000f);
		}
		return Long.toString(value);
	}

	private static String defenseTypeShortLabel(final CDefenseType type) {
		if (type == null) {
			return "无甲";
		}
		switch (type) {
		case SMALL:
			return "轻甲";
		case MEDIUM:
			return "中甲";
		case LARGE:
			return "重甲";
		case FORT:
			return "城甲";
		case NORMAL:
			return "普通";
		case HERO:
			return "英雄";
		case DIVINE:
			return "神圣";
		case NONE:
		default:
			return "无甲";
		}
	}

	private void renderTargetBuffs(final SpriteBatch batch, final CUnit unit, final Rect r, final float startX,
			final float a) {
		final float iconSize = Math.max(14f, Math.min(this.unit * 0.030f, r.h * 0.28f));
		final float gap = Math.max(3f, iconSize * 0.20f);
		float bx = startX;
		final float by = r.y - iconSize - Math.max(3f, this.unit * 0.005f);
		if (by < 2f) {
			return;
		}
		int shownCount = 0;
		for (final CAbility ability : unit.getAbilities()) {
			if (!(ability instanceof CBuff)) {
				continue;
			}
			final CBuff buff = (CBuff) ability;
			if (!buff.isTimedLifeBar()) {
				final BuffUI buffUI = this.ui.war3MapViewer.getAbilityDataUI().getBuffUI(buff.getAlias());
				final IconUI iconUI = (buffUI == null) ? null : buffUI.getOnIconUI();
				final Texture tex = (iconUI == null) ? null : iconUI.getIcon();
				if (tex != null) {
					drawRect(batch, bx - 1.5f, by - 1.5f, iconSize + 3f, iconSize + 3f,
							TINT_GOLD[0], TINT_GOLD[1], TINT_GOLD[2], 0.85f * a);
					drawRect(batch, bx - 0.5f, by - 0.5f, iconSize + 1f, iconSize + 1f, 0.06f, 0.05f, 0.07f, 0.95f * a);
					batch.setColor(1f, 1f, 1f, a);
					batch.draw(tex, bx, by, iconSize, iconSize);
					bx += iconSize + gap;
					if (++shownCount >= 6) {
						break;
					}
				}
			}
		}
	}

	private void renderRecenterButton(final SpriteBatch batch) {
		if ((this.ui.activeCommand != null) && (this.ui.draggingItem == null)) {
			drawPill(batch, this.recenterCamBtn, 0.20f, 0.07f, 0.09f, 0.92f, TINT_DANGER[0], TINT_DANGER[1],
					TINT_DANGER[2], 0.95f);
			drawRectText(batch, this.recenterCamBtn, "✕ 取消选目标", this.unit * 0.0155f, this.unit * 0.008f, 1f, 0.88f,
					0.88f, 1f);
			return;
		}
		if (!isCameraPeeking()) {
			return;
		}
		drawPill(batch, this.recenterCamBtn, 0.10f, 0.12f, 0.16f, 0.90f, TINT_GOLD[0], TINT_GOLD[1], TINT_GOLD[2],
				0.92f);
		final String label = (this.cameraLocked && (this.peekHoldRemainingSec > 0.05f))
				? String.format(Locale.ROOT, "回到英雄 %.1fs", this.peekHoldRemainingSec) : "回到英雄";
		drawRectText(batch, this.recenterCamBtn, label, this.unit * 0.0155f, this.unit * 0.008f, 1f, 0.92f, 0.62f, 1f);
	}

	private void renderPickupControls(final SpriteBatch batch, final float alpha) {
		final boolean hasLoot = !this.nearbyLoot.isEmpty();
		final boolean held = this.lootPointer != Integer.MIN_VALUE && this.lootGestureIndex == LOOT_PICKUP
				&& !this.lootDragged && !this.lootCancelled;
		float a = controlAlpha("pickupBtn", alpha) * (hasLoot ? 1f : 0.65f);
		final float cx = this.pickupBtn.cx, cy = this.pickupBtn.cy, r = this.pickupBtn.r;
		final float[] tint = isCustomScheme() ? LOOT_JADE : LOOT_BRONZE;
		if (shown("pickupBtn")) {
			drawCircle(batch, this.disc, cx, cy - r * 0.06f, r * 1.04f, 0f, 0f, 0f, 0.32f * a);
			drawCircle(batch, this.disc, cx, cy, r, 0.045f, isCustomScheme() ? 0.12f : 0.085f, 0.10f, 0.96f * a);
			drawCircle(batch, this.ring, cx, cy, r, tint[0], tint[1], tint[2], (held ? 1f : 0.7f) * a);
			if (held) drawCircle(batch, this.disc, cx, cy, r * 0.92f, tint[0], tint[1], tint[2], 0.16f * a);
			// A stable bag emblem keeps this control recognizable while nearby items change.
			final float t = Math.max(1.2f, r * 0.055f), ey = cy + r * 0.23f;
			strokeRoundRect(batch, cx - r * 0.34f, ey - r * 0.30f, r * 0.68f, r * 0.50f,
					r * 0.08f, t, 0.86f, 0.77f, 0.54f, a);
			drawSegment(batch, cx - r * 0.17f, ey + r * 0.20f, cx - r * 0.17f, ey + r * 0.36f, t, 0.86f, 0.77f, 0.54f, a);
			drawSegment(batch, cx - r * 0.17f, ey + r * 0.36f, cx + r * 0.17f, ey + r * 0.36f, t, 0.86f, 0.77f, 0.54f, a);
			drawSegment(batch, cx + r * 0.17f, ey + r * 0.36f, cx + r * 0.17f, ey + r * 0.20f, t, 0.86f, 0.77f, 0.54f, a);
			drawCenteredText(batch, "拾取", cx, cy - r * 0.44f, r * 0.31f, r * 1.5f, 0.94f, 0.88f, 0.73f, a);
			if (hasLoot) {
				final float bx = cx + r * 0.70f, by = cy + r * 0.70f, br = r * 0.28f;
				drawCircle(batch, this.disc, bx, by, br * 1.18f, 0.04f, 0.06f, 0.06f, a);
				drawCircle(batch, this.disc, bx, by, br, 0.82f, 0.71f, 0.46f, a);
				drawCenteredText(batch, this.nearbyLoot.size() > 99 ? "99+" : Integer.toString(this.nearbyLoot.size()),
						bx, by, br * 0.90f, br * 1.75f, 0.08f, 0.10f, 0.10f, a);
			}
		}
		if (!shown("lootListBtn")) return;
		a = controlAlpha("lootListBtn", alpha);
		if (!activeLayout().module(RpgHudLayout.MOD_LOOT_DRAWER).visible) return;
		final Rect toggle = this.lootListBtn;
		fillRoundRect(batch, toggle.x, toggle.y, toggle.w, toggle.h, toggle.h * 0.22f,
				0.06f, isCustomScheme() ? 0.13f : 0.09f, 0.105f, 0.95f * a);
		strokeRoundRect(batch, toggle.x, toggle.y, toggle.w, toggle.h, toggle.h * 0.22f,
				Math.max(1f, this.unit * 0.001f), tint[0], tint[1], tint[2], 0.55f * a);
		drawCenteredText(batch, "附近掉落", toggle.cx() - toggle.h * 0.17f, toggle.cy(), toggle.h * 0.30f,
				toggle.w - toggle.h * 0.80f, 0.90f, 0.86f, 0.72f, a);
		drawChevron(batch, toggle.x + toggle.w - toggle.h * 0.28f, toggle.cy(), toggle.h * 0.12f,
				!this.lootDrawerOpen, tint[0], tint[1], tint[2], a);
	}

	private void renderNearbyNpcButton(final SpriteBatch batch, final float a) {
		final CUnit target = this.nearbyShopOrGate;
		if (target == null || this.shop.isOpen()) return;
		final Rect r = this.npcInteractBtn;
		final float h = r.h;
		final int count = this.shop.nearbyCount();
		final String kind = MeleeUIRpgShop.kind(target);
		final boolean gate = "传送门".equals(kind), many = !gate && count > 1;
		drawPanel(batch, r, .045f, .22f, .24f, .97f * a, .88f, .73f, .44f, a);
		emblem(batch, gate ? 3 : "NPC".equals(kind) ? 2 : 1, r.x + h * .5f, r.cy(), h * .74f, a);
		final float left = r.x + h * .92f, right = r.x + r.w - h * (many ? 1.06f : .5f);
		drawCenteredText(batch, many ? "附近交互" : gate ? "前往传送门" : "NPC".equals(kind) ? "NPC 交互" : "打开" + kind,
				(left + right) / 2, r.cy(), h * .29f, right - left, .99f, .95f, .81f, a);
		if (many) {
			final float bx = r.x + r.w - h * .72f;
			drawCircle(batch, this.disc, bx, r.cy(), h * .22f, .97f, .81f, .51f, a);
			drawCenteredText(batch, count > 99 ? "99+" : Integer.toString(count), bx, r.cy(), h * .24f, h * .36f, .09f, .14f, .15f, a);
		}
		drawChevron(batch, r.x + r.w - h * .26f, r.cy(), h * .16f, true, .48f, .98f, .86f, a);
	}

	private void renderJoystick(final SpriteBatch batch, final float a) {
		final float cx = this.joystickCircle.cx;
		final float cy = this.joystickCircle.cy;
		final float r = this.joystickCircle.r;
		final boolean active = (this.joystickPointer != Integer.MIN_VALUE);
		drawCircle(batch, this.disc, cx, cy, r, 0.05f, 0.08f, 0.12f, (active ? 0.50f : 0.36f) * a);
		drawCircle(batch, this.ring, cx, cy, r, TINT_GOLD[0], TINT_GOLD[1], TINT_GOLD[2],
				(active ? 0.92f : 0.56f) * a);
		// Subtle N/E/S/W compass ticks.
		final float tick = Math.max(2f, r * 0.07f);
		final float tickW = Math.max(1.5f, this.unit * 0.003f);
		drawRect(batch, cx - (tickW * 0.5f), (cy + r) - tick - 2f, tickW, tick, TINT_GOLD[0], TINT_GOLD[1],
				TINT_GOLD[2], 0.62f * a);
		drawRect(batch, cx - (tickW * 0.5f), (cy - r) + 2f, tickW, tick, TINT_GOLD[0], TINT_GOLD[1], TINT_GOLD[2],
				0.62f * a);
		drawRect(batch, (cx - r) + 2f, cy - (tickW * 0.5f), tick, tickW, TINT_GOLD[0], TINT_GOLD[1], TINT_GOLD[2],
				0.62f * a);
		drawRect(batch, (cx + r) - tick - 2f, cy - (tickW * 0.5f), tick, tickW, TINT_GOLD[0], TINT_GOLD[1],
				TINT_GOLD[2], 0.62f * a);

		final float dzR = Math.max(4f, r * RtsOverlayState.get().rpgJoystickDeadzone());
		drawCircle(batch, this.ring, cx, cy, dzR, TINT_TEAL[0], TINT_TEAL[1], TINT_TEAL[2], 0.52f * a);
		final float knobR = r * 0.36f;
		final float kx = cx + (this.joyNormX * (r - knobR));
		final float ky = cy + (this.joyNormY * (r - knobR));
		// Directional light beam while pushing.
		if (active && (((this.joyNormX * this.joyNormX) + (this.joyNormY * this.joyNormY)) > 0.04f)) {
			drawSegment(batch, cx, cy, kx, ky, knobR * 0.42f, TINT_GOLD[0], TINT_GOLD[1], TINT_GOLD[2], 0.28f * a);
		}
		// Layered metallic gold thumb knob.
		drawCircle(batch, this.disc, kx, ky - (this.unit * 0.004f), knobR * 1.12f, 0f, 0f, 0f, 0.38f * a);
		drawCircle(batch, this.disc, kx, ky, knobR, TINT_GOLD[0] * 0.88f, TINT_GOLD[1] * 0.82f, TINT_GOLD[2] * 0.65f,
				(active ? 0.96f : 0.80f) * a);
		drawCircle(batch, this.disc, kx - (knobR * 0.16f), ky + (knobR * 0.16f), knobR * 0.56f, 1f, 0.94f, 0.72f,
				(active ? 0.45f : 0.28f) * a);
		drawCircle(batch, this.ring, kx, ky, knobR, 1f, 0.95f, 0.78f, 0.95f * a);
		if (!active && (this.followHoldRemainingSec > 0.05f)) {
			drawCenteredText(batch, String.format(Locale.ROOT, "跟随 %.1fs", this.followHoldRemainingSec), cx,
					cy - r - (this.unit * 0.018f), this.unit * 0.0145f, 0.85f, 0.92f, 0.70f, 0.85f * a);
		}
	}

	/**
	 * War3 Classic bottom-center info panel layout:
	 * Left: portrait box with green HP and blue MP stacked directly underneath.
	 * Right: unit/hero name + level + purple XP bar; below split into Attack/Armor on left and Str/Agi/Int on right.
	 */
	private void renderClassicStatsBar(final SpriteBatch batch, final float a) {
		final CUnit shown = (this.ui.selectedUnit != null) ? this.ui.selectedUnit.getSimulationUnit() : controlledUnit();
		this.primaryStat.show(shown, System.nanoTime());
		drawPanel(batch, this.statsBarRect, 0.08f, 0.07f, 0.06f, 0.92f * a, TINT_GOLD[0], TINT_GOLD[1], TINT_GOLD[2],
				0.95f * a);
		if (shown == null) {
			return;
		}
		final float pad = this.statsBarRect.h * 0.075f;
		final float portraitH = this.statsBarRect.h - (pad * 2f);
		final float leftColW = portraitH * 0.94f;
		final float lx = this.statsBarRect.x + pad;
		final float portraitY = this.statsBarRect.y + pad;

		// Left column: Full-height framed portrait + corner level badge (no duplicate HP/MP text underneath).
		fillRoundRect(batch, lx - 1.5f, portraitY - 1.5f, leftColW + 3f, portraitH + 3f, panelRadius(this.statsBarRect),
				TINT_GOLD[0], TINT_GOLD[1], TINT_GOLD[2], 0.92f * a);
		final Texture icon = unitIconTexture(shown);
		if (icon != null) {
			batch.setColor(1f, 1f, 1f, a);
			batch.draw(icon, lx, portraitY, leftColW, portraitH);
		}
		final CAbilityHero hd = shown.getHeroData();
		if (hd != null) {
			final float lvW = this.unit * 0.036f;
			final float lvH = this.unit * 0.024f;
			drawRect(batch, (lx + leftColW) - lvW, portraitY, lvW, lvH, 0.08f, 0.06f, 0.03f, 0.88f * a);
			drawCenteredText(batch, "Lv" + hd.getHeroLevel(), (lx + leftColW) - (lvW * 0.5f),
					portraitY + (lvH * 0.5f), this.unit * 0.013f, lvW - 2f, 1f, 0.90f, 0.48f, a);
		}

		// Right area: Name + compact HP/MP bars + thin purple XP bar + spacious single-row Atk/Armor & Str/Agi/Int.
		final float rx = lx + leftColW + (pad * 1.3f);
		final float rw = (this.statsBarRect.x + this.statsBarRect.w) - rx - pad;
		final float topY = (this.statsBarRect.y + this.statsBarRect.h) - pad;

		final String title = (hd != null) ? (hd.getProperName() + " Lv" + hd.getHeroLevel()) : shown.getName();
		drawCenteredText(batch, title, rx + (rw * 0.5f), topY - (this.statsBarRect.h * 0.075f), this.unit * 0.015f,
				rw, 1f, 0.91f, 0.62f, a);

		// Compact HP Bar with embedded text.
		final float hpBarH = this.statsBarRect.h * 0.145f;
		final float hpBarY = topY - (this.statsBarRect.h * 0.28f);
		final float hpFrac = clamp(shown.getLife() / Math.max(1f, shown.getMaximumLife()), 0f, 1f);
		fillRoundRect(batch, rx, hpBarY, rw, hpBarH, hpBarH * 0.5f, 0.04f, 0.07f, 0.06f, 0.95f * a);
		if (hpFrac > 0.01f) {
			fillRoundRect(batch, rx + 1f, hpBarY + 1f, Math.max(hpBarH - 2f, (rw - 2f) * hpFrac), hpBarH - 2f,
					(hpBarH - 2f) * 0.5f, 0.14f, 0.76f, 0.42f, 0.96f * a);
		}
		drawCenteredText(batch, "HP " + Math.round(shown.getLife()) + "/" + Math.round(shown.getMaximumLife()),
				rx + (rw * 0.5f), hpBarY + (hpBarH * 0.5f), this.unit * 0.012f, rw - 6f, 0.98f, 1f, 0.96f, a);

		// Compact MP Bar + slim XP bar.
		final float xpBarH = this.statsBarRect.h * 0.06f;
		final float xpBarY;
		if (shown.getMaximumMana() > 0) {
			final float mpBarH = this.statsBarRect.h * 0.13f;
			final float mpBarY = hpBarY - mpBarH - (pad * 0.22f);
			final float mpFrac = clamp(shown.getMana() / Math.max(1f, shown.getMaximumMana()), 0f, 1f);
			fillRoundRect(batch, rx, mpBarY, rw, mpBarH, mpBarH * 0.5f, 0.04f, 0.06f, 0.10f, 0.95f * a);
			if (mpFrac > 0.01f) {
				fillRoundRect(batch, rx + 1f, mpBarY + 1f, Math.max(mpBarH - 2f, (rw - 2f) * mpFrac), mpBarH - 2f,
						(mpBarH - 2f) * 0.5f, 0.18f, 0.58f, 0.94f, 0.96f * a);
			}
			drawCenteredText(batch, "MP " + Math.round(shown.getMana()) + "/" + Math.round(shown.getMaximumMana()),
					rx + (rw * 0.5f), mpBarY + (mpBarH * 0.5f), this.unit * 0.0115f, rw - 6f, 0.92f, 0.97f, 1f, a);
			xpBarY = mpBarY - xpBarH - (pad * 0.20f);
		}
		else {
			xpBarY = hpBarY - xpBarH - (pad * 0.25f);
		}
		fillRoundRect(batch, rx, xpBarY, rw, xpBarH, xpBarH * 0.5f, 0.04f, 0.04f, 0.07f, 0.95f * a);
		if (hd != null) {
			final CGameplayConstants gc = this.ui.war3MapViewer.simulation.getGameplayConstants();
			final int lv = hd.getHeroLevel();
			final float need = Math.max(1f, gc.getNeedHeroXP(lv));
			final float xpFrac = clamp((hd.getXp() - gc.getNeedHeroXPSum(lv - 1)) / need, 0f, 1f);
			if (xpFrac > 0.01f) {
				fillRoundRect(batch, rx + 1f, xpBarY + 1f, Math.max(xpBarH - 2f, (rw - 2f) * xpFrac), xpBarH - 2f,
						(xpBarH - 2f) * 0.5f, 0.62f, 0.28f, 0.90f, 0.95f * a);
			}
		}

		renderStatRow(batch, shown, hd, rx, rw, pad, xpBarY, a);
	}

	private void renderLolStatsBar(final SpriteBatch batch, final float alpha) {
		final CUnit hero = this.jade.vitals.hero;
		final CAbilityHero hd = hero.getHeroData();
		if (hd == null) return;
		this.primaryStat.show(hero, System.nanoTime());
		final CGameplayConstants gc = this.ui.war3MapViewer.simulation.getGameplayConstants();
		final int level = hd.getHeroLevel();
		final float xp = level >= gc.getMaxHeroLevel() ? 1f : clamp((hd.getXp() - gc.getNeedHeroXPSum(level - 1))
				/ Math.max(1f, gc.getNeedHeroXP(level)), 0f, 1f);
		final String name = hd.getProperName();
		this.jade.panel(batch, this.statsBarRect, unitIconTexture(hero),
				name == null || name.isEmpty() ? hero.getName() : name, xp, alpha);
		final Rect rect = this.statsBarRect;
		final float x = rect.x + LolJadeBars.portraitWidth(rect.w, rect.h) + rect.h * 0.045f;
		renderStatRow(batch, hero, hd, x, rect.x + rect.w - x - rect.h * 0.12f, rect.h * 0.055f,
				rect.y + rect.h * 0.245f, alpha);
	}

	private void renderStatRow(final SpriteBatch batch, final CUnit shown, final CAbilityHero hd, final float rx,
			final float rw, final float pad, final float xpBarY, final float a) {
		// Generous bottom stats row: Left [攻 | 护], Right [力 | 敏 | 智] horizontally — zero clipping or overlap!
		final float lowerBottom = this.statsBarRect.y + (pad * 0.85f);
		final float lowerTop = xpBarY - (pad * 0.35f);
		final float lowerH = Math.max(8f, lowerTop - lowerBottom);
		final float rowMidY = lowerBottom + (lowerH * 0.5f);
		final float leftHalfW = (hd != null) ? (rw * 0.46f) : rw;
		final float rightX = rx + leftHalfW + (pad * 0.5f);
		final float rightW = rw - leftHalfW - (pad * 0.5f);

		if (hd != null) {
			drawRect(batch, rx + leftHalfW, lowerBottom + 1f, 1.5f, Math.max(4f, lowerH - 2f), 0.55f, 0.44f, 0.24f,
					0.55f * a);
		}

		final StringBuilder atkSb = new StringBuilder("攻");
		if (!shown.getCurrentAttacks().isEmpty()) {
			final CUnitAttack atk = shown.getCurrentAttacks().get(0);
			atkSb.append(atk.getMinDamageDisplay()).append('-').append(atk.getMaxDamageDisplay());
			final int bns = atk.getTotalTemporaryDamageBonus();
			if (bns != 0) {
				atkSb.append(bns > 0 ? "+" : "").append(bns);
			}
		}
		else {
			atkSb.append("--");
		}
		final StringBuilder defSb = new StringBuilder("护");
		defSb.append(shown.getCurrentDefenseDisplay());
		final float defBonus = shown.getTotalTemporaryDefenseBonus();
		if (Math.abs(defBonus) >= 0.5f) {
			defSb.append(defBonus > 0 ? "+" : "").append(Math.round(defBonus));
		}
		final float atkColW = leftHalfW * 0.62f;
		final float defColW = leftHalfW - atkColW;
		drawCenteredText(batch, atkSb.toString(), rx + (atkColW * 0.5f), rowMidY, this.unit * 0.0135f,
				Math.max(8f, atkColW - 4f), 0.98f, 0.92f, 0.74f, a);
		drawCenteredText(batch, defSb.toString(), rx + atkColW + (defColW * 0.5f), rowMidY, this.unit * 0.0135f,
				Math.max(8f, defColW - 4f), 0.80f, 0.92f, 1f, a);

		// Horizontal Str / Agi / Int on the right half (primary attribute highlighted in warm gold).
		if (hd != null) {
			final float colW = rightW / 3f;
			final float notice = this.primaryStat.noticeRemaining(System.nanoTime());
			drawHeroStat(batch, CPrimaryAttribute.STRENGTH, "力", "主属性·力量", hd.getStrength().getCurrent(),
					rightX + colW * 0.5f, rowMidY, colW, notice, a);
			drawHeroStat(batch, CPrimaryAttribute.AGILITY, "敏", "主属性·敏捷", hd.getAgility().getCurrent(),
					rightX + colW * 1.5f, rowMidY, colW, notice, a);
			drawHeroStat(batch, CPrimaryAttribute.INTELLIGENCE, "智", "主属性·智力", hd.getIntelligence().getCurrent(),
					rightX + colW * 2.5f, rowMidY, colW, notice, a);
		}

		renderBuffsAboveStats(batch, shown, a);
	}

	private void drawHeroStat(final SpriteBatch batch, final CPrimaryAttribute attribute, final String label,
			final String noticeText, final int value, final float cx, final float cy, final float width,
			final float notice, final float alpha) {
		final boolean main = this.primaryStat.marks(attribute);
		drawCenteredText(batch, (main ? "主·" : "") + label + value, cx, cy, this.unit * 0.0135f,
				Math.max(8f, width - 2f), main ? 1f : 0.88f, main ? 0.85f : 0.90f, main ? 0.30f : 0.92f, alpha);
		if (main && notice > 0f) {
			final float w = Math.min(this.statsBarRect.w, this.unit * 0.12f);
			final float x = clamp(cx, w * 0.5f, this.layoutWidth - w * 0.5f);
			final float y = this.statsBarRect.y + this.statsBarRect.h + this.unit * (0.060f + 0.018f * (1f - notice));
			final float fade = alpha * Math.min(1f, notice * 3f);
			fillRoundRect(batch, x - w * 0.5f, y - this.unit * 0.011f, w, this.unit * 0.022f,
					this.unit * 0.008f, 0.12f, 0.09f, 0.04f, 0.90f * fade);
			drawCenteredText(batch, noticeText, x, y, this.unit * 0.014f, w - 4f, 1f, 0.85f, 0.30f, fade);
		}
	}

	private void renderBuffsAboveStats(final SpriteBatch batch, final CUnit unit, final float a) {
		final float iconSize = this.unit * 0.036f;
		final float gap = this.unit * 0.006f;
		float bx = this.statsBarRect.x + (this.unit * 0.006f);
		final float by = this.statsBarRect.y + this.statsBarRect.h + (this.unit * 0.008f);
		int shownCount = 0;
		for (final CAbility ability : unit.getAbilities()) {
			if (!(ability instanceof CBuff)) {
				continue;
			}
			final CBuff buff = (CBuff) ability;
			if (!buff.isTimedLifeBar()) {
				final BuffUI buffUI = this.ui.war3MapViewer.getAbilityDataUI().getBuffUI(buff.getAlias());
				final IconUI iconUI = (buffUI == null) ? null : buffUI.getOnIconUI();
				final Texture tex = (iconUI == null) ? null : iconUI.getIcon();
				if (tex != null) {
					drawRect(batch, bx - 1f, by - 1f, iconSize + 2f, iconSize + 2f, 0.82f, 0.70f, 0.36f, 0.8f * a);
					batch.setColor(1f, 1f, 1f, a);
					batch.draw(tex, bx, by, iconSize, iconSize);
					bx += iconSize + gap;
					if (++shownCount >= MAX_SHOWN_BUFFS) {
						break;
					}
				}
			}
		}
	}

	private void renderCustomCommandButtons(final SpriteBatch batch, final RpgHudLayout layout) {
		final List<RpgHudLayout.CommandButton> cmds = layout.commands();
		final float lip = Math.max(2f, this.unit * 0.0042f);
		for (int i = 0; i < cmds.size(); i++) {
			final RpgHudLayout.CommandButton cb = cmds.get(i);
			if (!cb.visible) {
				continue;
			}
			final Rect r = this.customCmdRects.get(i);
			final boolean isKey = RpgHudLayout.isKeyCommand(cb.command);
			final boolean held = isKey && (this.actionKind == DragKind.KEY) && (this.actionIndex == i);
			final float[] tint = isKey ? TINT_TEAL : TINT_GOLD;
			final float rad = panelRadius(r);
			// Tactile 3D keycap bottom lip.
			if (!held) {
				fillRoundRect(batch, r.x, r.y - lip, r.w, r.h, rad, tint[0] * 0.38f, tint[1] * 0.36f, tint[2] * 0.34f,
						0.88f * cb.alpha);
			}
			drawPanel(batch, r, held ? 0.16f : (isKey ? 0.07f : 0.11f), held ? 0.34f : (isKey ? 0.15f : 0.12f),
					held ? 0.42f : (isKey ? 0.23f : 0.15f), 0.92f * cb.alpha, tint[0], tint[1], tint[2],
					(held ? 1f : 0.90f) * cb.alpha);
			drawRectText(batch, r, cb.label, this.unit * 0.0175f * cb.scale, this.unit * 0.006f,
					isKey ? 0.84f : 1f, isKey ? 0.96f : 0.93f, isKey ? 1f : 0.68f, cb.alpha);
		}
	}

	private static void parseItemQualityColor(final String rawName, final float[] outRgb) {
		outRgb[0] = 0.92f;
		outRgb[1] = 0.78f;
		outRgb[2] = 0.44f;
		if (rawName == null) {
			return;
		}
		final int lower = rawName.indexOf("|c"), upper = rawName.indexOf("|C");
		final int idx = lower < 0 ? upper : upper < 0 ? lower : Math.min(lower, upper);
		if ((idx < 0) || ((idx + 10) > rawName.length())) {
			return;
		}
		try {
			final int r = Integer.parseInt(rawName.substring(idx + 4, idx + 6), 16);
			final int g = Integer.parseInt(rawName.substring(idx + 6, idx + 8), 16);
			final int b = Integer.parseInt(rawName.substring(idx + 8, idx + 10), 16);
			outRgb[0] = Math.max(0.25f, r / 255f);
			outRgb[1] = Math.max(0.25f, g / 255f);
			outRgb[2] = Math.max(0.25f, b / 255f);
		}
		catch (final NumberFormatException ignored) {
			// keep warm gold fallback
		}
	}

	private void renderLootDrawer(final SpriteBatch batch) {
		final float anim = clamp(this.lootDrawerAnim, 0f, 1f);
		final RpgHudLayout.ModuleConfig cfg = activeLayout().module(RpgHudLayout.MOD_LOOT_DRAWER);
		if (anim <= 0.01f || !cfg.visible || !activeLayout().module(RpgHudLayout.MOD_PICKUP).visible) return;
		final float a = (1f - (1f - anim) * (1f - anim)) * cfg.alpha;
		final float s = this.unit * cfg.scale;
		final float[] tint = isCustomScheme() ? LOOT_JADE : LOOT_BRONZE;
		final Rect drawer = this.lootDrawerRect;
		final int count = Math.min(MAX_NEARBY_LOOT, this.nearbyLoot.size());
		final float top = drawer.y + drawer.h, radius = s * 0.012f;
		// A thin material edge and a quiet opaque body replace the nested glowing pills.
		fillRoundRect(batch, drawer.x, drawer.y - s * 0.004f, drawer.w, drawer.h, radius, 0f, 0f, 0f, 0.30f * a);
		fillRoundRect(batch, drawer.x, drawer.y, drawer.w, drawer.h, radius,
				0.055f, isCustomScheme() ? 0.11f : 0.085f, 0.095f, 0.97f * a);
		strokeRoundRect(batch, drawer.x, drawer.y, drawer.w, drawer.h, radius,
				Math.max(1f, s * 0.0012f), tint[0], tint[1], tint[2], 0.62f * a);
		drawSegment(batch, drawer.x + s * 0.016f, top - s * 0.060f,
				drawer.x + drawer.w - s * 0.016f, top - s * 0.060f, Math.max(1f, s * 0.001f),
				tint[0], tint[1], tint[2], 0.25f * a);
		final String title = this.nearbyLoot.size() > MAX_NEARBY_LOOT ? "附近掉落 " + count + "/" + this.nearbyLoot.size()
				: "附近掉落 · " + count;
		drawLootText(batch, title, drawer.x + s * 0.016f, top - s * 0.033f, s * 0.0155f,
				this.lootPetBtn.x - drawer.x - s * 0.025f, 0.94f, 0.88f, 0.74f, a);
		final Rect pet = this.lootPetBtn;
		fillRoundRect(batch, pet.x, pet.y, pet.w, pet.h, s * 0.006f, tint[0], tint[1], tint[2], 0.14f * a);
		strokeRoundRect(batch, pet.x, pet.y, pet.w, pet.h, s * 0.006f, Math.max(1f, s * 0.001f),
				tint[0], tint[1], tint[2], 0.5f * a);
		drawRectText(batch, pet, "仓库拾取", s * 0.0135f, s * 0.005f, 0.91f, 0.86f, 0.73f, a);
		if (count == 0) {
			drawCenteredText(batch, "附近暂无掉落", drawer.cx(), drawer.y + s * 0.044f,
					s * 0.015f, drawer.w - s * 0.03f, 0.66f, 0.72f, 0.70f, a);
			return;
		}
		for (int i = 0; i < count; i++) {
			final Rect row = this.lootRowRects[i];
			final CItem item = this.nearbyLoot.get(i);
			final boolean held = this.lootPointer != Integer.MIN_VALUE && this.lootGestureItem == item
					&& !this.lootDragged && !this.lootCancelled;
			if (held) fillRoundRect(batch, row.x, row.y + s * 0.003f, row.w, row.h - s * 0.006f, s * 0.006f,
					tint[0], tint[1], tint[2], 0.13f * a);
			if (i > 0) drawSegment(batch, row.x + s * 0.057f, row.y + row.h,
					row.x + row.w - s * 0.006f, row.y + row.h, Math.max(1f, s * 0.0008f),
					0.42f, 0.48f, 0.44f, 0.24f * a);
			final String raw = rawItemName(item);
			parseItemQualityColor(raw, this.lootQuality);
			final float iconSize = s * 0.047f, ix = row.x + s * 0.005f, iy = row.cy() - iconSize * 0.5f;
			fillRoundRect(batch, ix, iy, iconSize, iconSize, s * 0.004f, 0.035f, 0.05f, 0.05f, a);
			final Texture icon = itemIconTexture(item);
			if (icon != null) {
				batch.setColor(1f, 1f, 1f, a);
				batch.draw(icon, ix + s * 0.002f, iy + s * 0.002f, iconSize - s * 0.004f, iconSize - s * 0.004f);
			}
			strokeRoundRect(batch, ix, iy, iconSize, iconSize, s * 0.004f, Math.max(1f, s * 0.001f),
					this.lootQuality[0], this.lootQuality[1], this.lootQuality[2], 0.65f * a);
			final float nameX = ix + iconSize + s * 0.012f, nameW = row.x + row.w - nameX - s * 0.012f;
			drawLootText(batch, itemName(item), nameX, row.cy() + s * 0.010f, s * 0.016f, nameW,
					this.lootQuality[0], this.lootQuality[1], this.lootQuality[2], a);
			drawLootText(batch, item.getCharges() > 0 ? "数量 ×" + item.getCharges() + " · 点击拾取" : "点击拾取 · 长按说明",
					nameX, row.cy() - s * 0.015f, s * 0.0115f, nameW, 0.65f, 0.72f, 0.69f, a);
		}
		batch.setColor(Color.WHITE);
	}

	/** Left aligned labels use ellipsis instead of shrinking long map item names into unreadable text. */
	private void drawLootText(final SpriteBatch batch, final String text, final float x, final float cy,
			final float height, final float width, final float r, final float g, final float b, final float a) {
		if (this.font == null || text == null || width <= 0) return;
		this.font.getData().setScale(Math.max(0.25f, height / this.fontCapHeight));
		this.font.setColor(r, g, b, a);
		final String plainText = MeleeUIRpgShop.plain(text).replace('\n', ' ');
		this.glyphs.setText(this.font, plainText, 0, plainText.length(), this.font.getColor(), width,
				com.badlogic.gdx.utils.Align.left, false, "…");
		this.font.draw(batch, this.glyphs, x, cy + this.glyphs.height * 0.5f);
		this.font.getData().setScale(1f);
		this.font.setColor(Color.WHITE);
	}

	private void renderOrderButton(final SpriteBatch batch, final Circle circle, final String label, final float a) {
		drawCircle(batch, this.disc, circle.cx, circle.cy, circle.r, 0.08f, 0.13f, 0.19f, 0.90f * a);
		drawCircle(batch, this.ring, circle.cx, circle.cy, circle.r, TINT_SLATE[0], TINT_SLATE[1], TINT_SLATE[2],
				0.88f * a);
		drawCenteredText(batch, label, circle.cx, circle.cy, circle.r * 0.38f, circle.r * 1.62f, 0.85f, 0.95f, 1f, a);
	}

	private void renderAttackAuxiliary(final SpriteBatch batch, final Circle circle, final boolean minion,
			final float a) {
		final boolean held = (this.actionKind == DragKind.ATTACK)
				&& (this.actionIndex == (minion ? ATTACK_MINION : ATTACK_GATE));
		drawCircle(batch, this.disc, circle.cx, circle.cy, circle.r, minion ? 0.14f : 0.32f,
				minion ? 0.25f : 0.20f, minion ? 0.28f : 0.12f, (held ? 0.95f : 0.8f) * a);
		drawCircle(batch, this.ring, circle.cx, circle.cy, circle.r, minion ? TINT_TEAL[0] : TINT_GOLD[0],
				minion ? TINT_TEAL[1] : TINT_GOLD[1], minion ? TINT_TEAL[2] : TINT_GOLD[2], 0.9f * a);
		final float x = circle.cx;
		final float y = circle.cy;
		final float size = circle.r * 0.55f;
		if (minion) {
			drawCircle(batch, this.disc, x, y + (size * 0.35f), size * 0.34f, 0.85f, 0.96f, 0.9f, a);
			drawRect(batch, x - (size * 0.45f), y - (size * 0.55f), size * 0.9f, size * 0.6f,
					0.85f, 0.96f, 0.9f, a);
		}
		else {
			final float baseW = size * 1.15f;
			final float baseH = size * 0.85f;
			drawRect(batch, x - (baseW * 0.5f), y - (baseH * 0.65f), baseW, baseH, 0.98f, 0.88f, 0.65f, a);
			final float merlonW = baseW * 0.26f;
			for (int i = 0; i < 3; i++) {
				drawRect(batch, x - (baseW * 0.5f) + (i * (baseW - merlonW) * 0.5f),
						y + (baseH * 0.2f), merlonW, size * 0.3f, 0.98f, 0.88f, 0.65f, a);
			}
			drawRect(batch, x - (size * 0.22f), y - (baseH * 0.65f), size * 0.44f, size * 0.52f,
					0.2f, 0.12f, 0.06f, a);
		}
	}

	private void drawCombatKey(SpriteBatch batch, Circle key, int icon, int action, String id) {
		if (!shown(id)) return;
		if (this.combatIcons == null) {
			this.combatIcons = new Texture(Gdx.files.internal("rpgHud/combat.png"), true);
			this.combatIcons.setFilter(Texture.TextureFilter.MipMapLinearLinear, Texture.TextureFilter.Linear);
		}
		final boolean down = this.actionKind == DragKind.ATTACK && this.actionIndex == action;
		final float alpha = activeLayout().module(id).alpha;
		final float r = key.r * (down ? 0.94f : 1f);
		drawCircle(batch, this.disc, key.cx, key.cy - r * 0.04f, r * 1.04f, 0f, 0f, 0f, 0.38f * alpha);
		batch.setColor(1f, 1f, 1f, alpha);
		batch.draw(this.combatIcons, key.cx - r, key.cy - r, r * 2, r * 2, icon * 256, 0, 256, 256, false, false);
		if (down) {
			drawCircle(batch, this.disc, key.cx, key.cy, r, 0.55f, 0.94f, 1f, 0.2f * alpha);
			drawCircle(batch, this.ring, key.cx, key.cy, r * 1.06f, 0.55f, 0.94f, 1f, alpha);
		}
		batch.setColor(Color.WHITE);
	}

	private void drawSwingCooldown(SpriteBatch batch, CUnit unit) {
		if (unit == null || !shown("attackCircle")) return;
		final int left = unit.getCooldownEndTime() - this.ui.war3MapViewer.simulation.getGameTurnTick();
		if (unit != cooldownUnit || left <= 0) {
			cooldownUnit = unit;
			cooldownTicks = 0;
		}
		if (left <= 0) return;
		cooldownTicks = Math.max(cooldownTicks, left);
		final float radius = attackCircle.r * 1.045f, alpha = activeLayout().module("attackCircle").alpha;
		float x = attackCircle.cx, y = attackCircle.cy + radius;
		for (int i = 1; i <= 48f * left / cooldownTicks; ++i) {
			final double angle = Math.PI * i / 24;
			final float nx = attackCircle.cx + radius * (float) Math.sin(angle);
			final float ny = attackCircle.cy + radius * (float) Math.cos(angle);
			drawSegment(batch, x, y, nx, ny, radius * 0.035f, 0.48f, 0.91f, 1f, alpha);
			x = nx;
			y = ny;
		}
	}

	private void renderAttackControls(final SpriteBatch batch, final float baseAlpha, final boolean showPageButton) {
		final CUnit unit = controlledUnit();
		final int pageCount = skillPageCount(unit);
		this.skillPage = Math.min(this.skillPage, pageCount - 1);
		final boolean classic = isCustomScheme() || !KxRuntime.RPG_ICONS.enabled();
		if (classic) {
			if (shown("minionCircle")) renderAttackAuxiliary(batch, this.minionCircle, true, controlAlpha("minionCircle", baseAlpha));
			if (shown("gateCircle")) renderAttackAuxiliary(batch, this.gateCircle, false, controlAlpha("gateCircle", baseAlpha));
		}
		else {
			drawCombatKey(batch, attackCircle, 0, 0, "attackCircle");
			drawCombatKey(batch, minionCircle, 1, ATTACK_MINION, "minionCircle");
			drawCombatKey(batch, gateCircle, 2, ATTACK_GATE, "gateCircle");
			drawSwingCooldown(batch, unit);
		}
		float a = controlAlpha("skillPageCircle", baseAlpha);
		if (showPageButton && !isCustomScheme() && shown("skillPageCircle")) {
			drawCircle(batch, this.disc, this.skillPageCircle.cx, this.skillPageCircle.cy, this.skillPageCircle.r, 0.09f,
					0.15f, 0.24f, 0.90f * a);
			drawCircle(batch, this.ring, this.skillPageCircle.cx, this.skillPageCircle.cy, this.skillPageCircle.r,
					TINT_TEAL[0], TINT_TEAL[1], TINT_TEAL[2], 0.88f * a);
			final String pageLabel = skillSubMenuOpen() && ((this.skillPage + 1) >= pageCount)
					? "返回" : ((this.skillPage + 1) + "/" + pageCount + "页");
			drawCenteredText(batch, pageLabel, this.skillPageCircle.cx, this.skillPageCircle.cy, this.unit * 0.0145f,
					this.skillPageCircle.r * 1.62f, 0.88f, 0.96f, 1f, a);
		}

		if (!classic || !shown("attackCircle")) return;
		a = controlAlpha("attackCircle", baseAlpha);
		// Primary Attack Orb (multi-layered metallic gold bezel + gloss highlight + sword mark).
		drawCircle(batch, this.disc, this.attackCircle.cx, this.attackCircle.cy - (this.unit * 0.005f),
				this.attackCircle.r * 1.09f, 0f, 0f, 0f, 0.45f * a);
		drawCircle(batch, this.disc, this.attackCircle.cx, this.attackCircle.cy, this.attackCircle.r * 1.05f, 0.09f,
				0.06f, 0.05f, 0.92f * a);
		drawCircle(batch, this.disc, this.attackCircle.cx, this.attackCircle.cy, this.attackCircle.r, 0.34f, 0.11f,
				0.10f, 0.96f * a);
		drawCircle(batch, this.disc, this.attackCircle.cx - (this.attackCircle.r * 0.15f),
				this.attackCircle.cy + (this.attackCircle.r * 0.20f), this.attackCircle.r * 0.58f, 1f, 0.86f, 0.56f,
				0.16f * a);
		drawCircle(batch, this.ring, this.attackCircle.cx, this.attackCircle.cy, this.attackCircle.r, TINT_GOLD[0],
				TINT_GOLD[1], TINT_GOLD[2], 0.98f * a);
		drawSwordEmblem(batch, this.attackCircle.cx, this.attackCircle.cy + (this.attackCircle.r * 0.18f),
				this.attackCircle.r * 0.48f, a);
		drawCenteredText(batch, "攻击", this.attackCircle.cx, this.attackCircle.cy - (this.attackCircle.r * 0.34f),
				this.unit * 0.021f, this.attackCircle.r * 1.62f, 1f, 0.92f, 0.66f, a);
	}

	boolean prepareLolCommands() {
		if (!isCustomScheme()) return false;
		final CUnit hero = controlledUnit();
		if (hero == null) return false;
		ensureCommandCardSyncedForUnit(hero);
		return !hero.isDead() && this.ui.selectedUnit != null && this.ui.selectedUnit.getSimulationUnit() == hero;
	}

	private void finishLolSkillAction(final CUnit unit, final int slot, final boolean dragged,
			final boolean validAim, final float aimX, final float aimY, final CUnit target) {
		if (unit == null || unit.isDead()) return;
		prepareLolCommands();
		final CommandCardIcon button = resolveSkillButton(unit, slot);
		if (button == null || (!button.isUsable() && !button.isMenuButton())) return;
		if (dragged && (this.lolGestureUnit != unit || this.lolGestureAbility != button.getAbilityHandleId()
				|| this.lolGestureOrder != button.getOrderId()
				|| this.lolGestureMenu != this.ui.commands.getSubMenuOrderId())) {
			showToast("技能已变化，已取消本次瞄准");
			return;
		}
		if (button.getCooldownFraction() > 0f || button.isManaShort()) return;
		if (this.ui.activeCommand != null && this.ui.draggingItem == null) cancelActiveCommandSafely();
		// Resolve once more after restoring the command card from targeting mode.
		final CommandCardIcon current = resolveSkillButton(unit, slot);
		if (current == null || (!current.isUsable() && !current.isMenuButton())) return;
		final boolean menu = current.isMenuButton();
		current.onClick(Input.Buttons.LEFT);
		if (!menu) {
			markSpellOrdered();
			finishActiveCommandTargeting(unit, dragged, validAim, aimX, aimY, target, "附近无合法目标，已取消施法");
		}
	}

	private void renderLolSkills(final SpriteBatch batch, final RpgHudLayout layout) {
		final CUnit unit = controlledUnit();
		for (int i = 0; i < SKILL_SLOTS; i++) {
			final RpgHudLayout.ModuleConfig cfg = layout.module(RpgHudLayout.lolSkillModuleId(i));
			final float a = cfg.alpha;
			final Circle c = this.skillCircles[i];
			final CommandCardIcon button = resolveSkillButton(unit, i);
			final boolean disabled = unit == null || unit.isDead() || button == null
					|| (!button.isUsable() && !button.isMenuButton());
			final float shade = disabled ? 0.4f : 1f;
			drawCircle(batch, this.disc, c.cx, c.cy, c.r * 1.06f, 0.03f, 0.08f, 0.1f, 0.96f * a);
			if (button != null && button.getIconTexture() != null) {
				drawRoundIcon(batch, button.getIconTexture(), c.cx, c.cy, c.r * 0.91f,
						button.getCooldownFraction(), button.isManaShort() ? 0.4f : shade,
						button.isManaShort() ? 0.55f : shade, shade, a);
			}
			final float[] tint = i < 4 ? TINT_GOLD : TINT_TEAL;
			drawCircle(batch, this.ring, c.cx, c.cy, c.r, tint[0], tint[1], tint[2], a);
			drawPlatedText(batch, String.valueOf(com.etheller.warsmash.input.touch.LolCommandGrid.letter(i)),
					c.cx - c.r * 0.48f, c.cy - c.r * 0.57f, c.r * 0.42f, 1f, 0.91f, 0.64f, a);
			if (button != null && button.getCooldownRemainingSeconds() > 0.1f) {
				drawPlatedText(batch, Integer.toString((int)Math.ceil(button.getCooldownRemainingSeconds())),
						c.cx, c.cy, c.r * 0.38f, 1f, 0.95f, 0.55f, a);
			}
		}
	}

	private void renderSkills(final SpriteBatch batch, final RpgHudLayout layout) {
		if (isCustomScheme()) { renderLolSkills(batch, layout); return; }
		final CUnit unit = controlledUnit();
		this.skillPage = Math.min(this.skillPage, skillPageCount(unit) - 1);
		for (int i = 0; i < activeSkillSlotCount(); i++) {
			final String modId = RpgControls.skill(i);
			final RpgHudLayout.ModuleConfig cfg = layout.module(modId);
			if (!cfg.visible) {
				continue;
			}
			final float a = cfg.alpha;
			final Circle c = this.skillCircles[i];
			if (unit == null || (!isCustomScheme() && resolveSkillButton(unit, i) == null && resolveHeroSkillAbility(unit, i) == null)) continue;
			drawCircle(batch, this.disc, c.cx, c.cy - (this.unit * 0.004f), c.r * 1.08f, 0f, 0f, 0f, 0.42f * a);
			drawCircle(batch, this.disc, c.cx, c.cy, c.r * 1.04f, 0.05f, 0.07f, 0.11f, 0.90f * a);
			drawCircle(batch, this.disc, c.cx, c.cy, c.r, 0.07f, 0.11f, 0.16f, 0.94f * a);
			final CommandCardIcon btn = (unit == null) ? null : resolveSkillButton(unit, i);
			final Texture icon = ((btn != null) && (btn.getIconTexture() != null)) ? btn.getIconTexture()
					: ((unit != null) && unit.isHero() && !skillSubMenuOpen()
							? skillIconTexture(unit, (this.skillPage * activeSkillSlotCount()) + i) : null);
			final CAbility heroAb = ((unit != null) && unit.isHero() && !skillSubMenuOpen())
					? resolveHeroSkillAbility(unit, i) : null;
			if (isCustomScheme() && (icon == null)) {
				drawCircle(batch, this.disc, c.cx, c.cy, c.r * 0.91f, 0.12f, 0.19f, 0.28f, 0.96f * a);
			}
			if (icon != null) {
				final CAbility learned = (btn == null) ? heroAb : null;
				final float cd = (btn == null) ? 0f : btn.getCooldownFraction();
				final boolean manaShort = (btn != null) ? btn.isManaShort()
						: ((learned instanceof GenericSingleIconActiveAbility) && (unit != null)
								&& (unit.getMana() < ((GenericSingleIconActiveAbility) learned).getUIManaCost()));
				final float shade = skillVisualShade(btn, learned);
				drawRoundIcon(batch, icon, c.cx, c.cy, c.r * 0.91f, cd,
						manaShort ? 0.40f : shade, manaShort ? 0.55f : shade, shade, a);
			}
			if (isCustomScheme()) {
				final int[] keys = RtsOverlayState.get().customSkillKeys();
				if (i < keys.length) drawPlatedText(batch, com.badlogic.gdx.Input.Keys.toString(keys[i]),
						c.cx - (c.r * 0.48f), c.cy - (c.r * 0.57f), c.r * 0.42f, 1f, 0.91f, 0.64f, a);
			}
			final boolean autoOn = (btn != null) && btn.isAutoCastActive();
			final float[] ringTint = autoOn ? TINT_TEAL : ((i >= RpgHudLayout.SKILL_SLOT_COUNT) ? TINT_TEAL : TINT_GOLD);
			drawCircle(batch, this.ring, c.cx, c.cy, c.r, ringTint[0], ringTint[1], ringTint[2], 0.94f * a);
			if (heroAb instanceof CLevelingAbility) {
				final int lv = ((CLevelingAbility) heroAb).getLevel();
				if (lv > 0) {
					drawPlatedText(batch, "Lv." + lv, c.cx - (c.r * 0.36f), c.cy + (c.r * 0.62f),
							c.r * 0.30f, 1f, 0.96f, 0.80f, a);
				}
			}
			if ((btn != null) && (btn.getCooldownFraction() > 0f)) {
				final float rem = btn.getCooldownRemainingSeconds();
				if (rem > 0.1f) {
					drawPlatedText(batch, Integer.toString((int) Math.ceil(rem)), c.cx, c.cy, c.r * 0.38f, 1f,
							0.95f, 0.55f, a);
				}
			}
			if ((btn != null) && btn.isAutoCastCapable()) {
				final Circle ac = this.autoCastCircles[i];
				drawCircle(batch, this.disc, ac.cx, ac.cy, ac.r, 0.08f, autoOn ? 0.60f : 0.20f, 0.30f, 0.98f * a);
				drawCircle(batch, this.ring, ac.cx, ac.cy, ac.r, TINT_TEAL[0], TINT_TEAL[1], TINT_TEAL[2], 0.95f * a);
				drawCenteredText(batch, "自", ac.cx, ac.cy, ac.r * 0.86f, ac.r * 1.6f, 0.90f, 1f, 0.96f, a);
			}
			if (layout.module(RpgHudLayout.MOD_LEARN_BADGE).visible && canLearnSkill(unit, learningIndexForSlot(unit, i))) {
				final Circle lc = this.learnCircles[i];
				drawCircle(batch, this.disc, lc.cx, lc.cy, lc.r, TINT_GOLD[0], TINT_GOLD[1], TINT_GOLD[2], a);
				drawCenteredText(batch, "+", lc.cx, lc.cy, lc.r * 0.86f, lc.r * 1.6f, 0.08f, 0.08f, 0.08f, a);
			}
		}
	}

	private List<War3ID> orderedPassiveSkills(final CUnit unit) {
		final List<War3ID> out = new ArrayList<>();
		if (unit == null) {
			return out;
		}
		final CAbilityHero data = unit.getHeroData();
		if (data != null) {
			for (final CAbility ability : data.getLearnedHeroAbilities()) {
				if (isPassiveAbility(ability) && !out.contains(ability.getAlias())) {
					out.add(ability.getAlias());
				}
			}
		}
		return out;
	}

	private boolean handlePassiveDown(final int pointerId, final float x, final float y,
			final RpgHudLayout layout, final CUnit unit) {
		final List<War3ID> passives = orderedPassiveSkills(unit);
		if (passives.isEmpty()) {
			return false;
		}
		final int count = passives.size();
		while (this.passiveCellRects.size() < count) this.passiveCellRects.add(new Rect());
		for (int i = 0; i < count; i++) {
			if (i < RpgControls.PASSIVE_SLOTS) {
				final RpgHudLayout.ModuleConfig cell = layout.module(RpgControls.PASSIVE[i]);
				if (!cell.visible) continue;
				this.passiveCellRects.get(i).hit = cell.hitScale;
			}
			layout.passiveCellGeometry(i, count, this.layoutWidth, this.layoutHeight, this.passiveGeometry);
			this.passiveCellRects.get(i).set(this.passiveGeometry[0], this.passiveGeometry[1],
					this.passiveGeometry[2], this.passiveGeometry[3]);
			if (this.passiveCellRects.get(i).contains(x, y)) {
				this.passivePointer = pointerId;
				this.passiveInfoUnit = unit;
				this.passiveInfoSkill = passives.get(i);
				hapticTap();
				return true;
			}
		}
		return false;
	}

	private void renderPassiveBar(final SpriteBatch batch, final RpgHudLayout layout) {
		final RpgHudLayout.ModuleConfig cfg = layout.module(RpgHudLayout.MOD_PASSIVE_BAR);
		if (!cfg.visible) {
			return;
		}
		final CUnit unit = controlledUnit();
		final List<War3ID> passives = orderedPassiveSkills(unit);
		RtsOverlayState.get().setRpgPassiveCount(passives.size());
		if (passives.isEmpty()) {
			return;
		}
		final int count = passives.size();

		while (this.passiveCellRects.size() < count) this.passiveCellRects.add(new Rect());
		for (int i = 0; i < count; i++) {
			final RpgHudLayout.ModuleConfig item = i < RpgControls.PASSIVE_SLOTS ? layout.module(RpgControls.PASSIVE[i]) : cfg;
			if (!item.visible) continue;
			final float a = item.alpha;
			layout.passiveCellGeometry(i, count, this.layoutWidth, this.layoutHeight, this.passiveGeometry);
			final Rect cell = this.passiveCellRects.get(i);
			cell.set(this.passiveGeometry[0], this.passiveGeometry[1],
					this.passiveGeometry[2], this.passiveGeometry[3]);
			final War3ID skill = passives.get(i);
			final boolean pressed = (this.passivePointer != Integer.MIN_VALUE) && skill.equals(this.passiveInfoSkill);
			drawPanel(batch, cell, 0.08f, 0.06f, 0.09f, 0.94f * a,
					pressed ? TINT_GOLD[0] : 0.95f, pressed ? TINT_GOLD[1] : 0.42f,
					pressed ? TINT_GOLD[2] : 0.50f, (pressed ? 1f : 0.82f) * a);

			final AbilityUI abilityUI = this.ui.war3MapViewer.getAbilityDataUI().getUI(skill);
			final int level = learnedSkillLevel(unit, skill);
			IconUI icon = abilityUI == null ? null : (level > 0 ? abilityUI.getOnIconUI(level - 1) : abilityUI.getLearnIconUI());
			if ((icon == null) && (abilityUI != null)) icon = abilityUI.getOnIconUI(0);
			final float pad = Math.max(1.5f, cell.w * 0.07f);
			if ((icon != null) && (icon.getIcon() != null)) {
				batch.setColor(1f, 1f, 1f, a);
				batch.draw(icon.getIcon(), cell.x + pad, cell.y + pad, cell.w - (pad * 2f), cell.h - (pad * 2f));
				batch.setColor(1f, 1f, 1f, 1f);
			}
			if (level > 0) {
				drawPlatedText(batch, "Lv." + level, cell.x + (cell.w * 0.34f), cell.y + (cell.h * 0.80f),
						cell.h * 0.21f, 1f, 1f, 1f, a);
			}
			drawPlatedText(batch, "被", cell.x + (cell.w * 0.80f), cell.y + (cell.h * 0.20f),
					cell.h * 0.22f, 1f, 0.40f, 0.48f, a);
		}
	}

	private void updateLearningState(final CUnit unit) {
		final CAbilityHero data = unit == null ? null : unit.getHeroData();
		if (data != this.learningOwner) {
			this.skillPage = 0;
			this.learningDragged = true;
		}
		if (data == null) {
			this.learningOwner = null;
			return;
		}
		this.learningOwner = data;
		final LearningState state = this.learningStates.computeIfAbsent(data, ignored -> new LearningState());
		final Set<War3ID> eligibleSkills = new HashSet<>();
		final List<War3ID> skills = orderedHeroSkills(data);
		for (int i = 0; i < skills.size(); i++) {
			if (canLearnSkill(unit, i)) eligibleSkills.add(skills.get(i));
		}
		state.update(data.getSkillPoints(), eligibleSkills, this.actionPointer != Integer.MIN_VALUE
				|| this.learningPointer != Integer.MIN_VALUE, activeLayout().learning().autoOpen);
	}

	private void updateLearningGeometry(final RpgHudLayout layout, final int count) {
		if (!isCustomScheme()) RtsOverlayState.get().setRpgLearningCount(count);
		while (this.learnCellRects.size() < count) this.learnCellRects.add(new Rect());
		for (int i = 0; i < count; i++) {
			if (isCustomScheme()) layout.learningSingleRowCellGeometry(i, count, this.layoutWidth, this.layoutHeight, this.learningGeometry);
			else layout.learningCellGeometry(i, count, this.layoutWidth, this.layoutHeight, this.learningGeometry);
			this.learnCellRects.get(i).set(this.learningGeometry[0], this.learningGeometry[1],
					this.learningGeometry[2], this.learningGeometry[3]);
		}
	}

	private boolean handleLearningDown(final int pointerId, final float x, final float y, final RpgHudLayout layout) {
		updateLearningState(controlledUnit());
		if (!layout.module(RpgHudLayout.MOD_LEARN_BUTTON).visible) return false;
		if (layout.module(RpgHudLayout.MOD_LEARN_BUTTON).visible && this.learnButtonRect.contains(x, y)) {
			final CAbilityHero data = learningOwner;
			if (data != null) {
				final LearningState state = this.learningStates.get(data);
				state.open = !state.open;
				state.pending = false;
			}
			hapticTap();
			return true;
		}
		final CUnit hero = controlledUnit();
		final CAbilityHero data = hero == null ? null : hero.getHeroData();
		final LearningState state = data == null ? null : this.learningStates.get(data);
		if (state == null || !state.open || !layout.module(RpgHudLayout.MOD_LEARN_BAR).visible) return false;
		final List<War3ID> skills = orderedHeroSkills(data);
		updateLearningGeometry(layout, skills.size());
		for (int slot = 0; slot < skills.size(); slot++) {
			if (!this.learnCellRects.get(slot).contains(x, y)) continue;
			final War3ID skill = skills.get(slot);
			if (this.learningPointer != Integer.MIN_VALUE) return true;
			this.learningPointer = pointerId;
			this.learningGestureUnit = hero;
			this.learningGestureSkill = skill;
			this.learningDownAt = System.nanoTime();
			this.learningDownX = x;
			this.learningDownY = y;
			this.learningDragged = false;
			hapticTap();
			return true;
		}
		return false;
	}

	private void renderLearningBar(final SpriteBatch batch, final RpgHudLayout layout) {
		if (!layout.module(RpgHudLayout.MOD_LEARN_BUTTON).visible) return;
		final CUnit hero = controlledUnit();
		final CAbilityHero data = hero == null ? null : hero.getHeroData();
		final LearningState state = data == null ? null : this.learningStates.get(data);
		final RpgHudLayout.ModuleConfig buttonCfg = layout.module(RpgHudLayout.MOD_LEARN_BUTTON);
		final boolean hasPoints = (data != null) && (data.getSkillPoints() > 0);
		final float pulse = 0.5f + (0.5f * (float) Math.sin(this.hudAnimTime * 3.8f));
		final float orbCx = this.learnButtonRect.cx();
		final float orbCy = this.learnButtonRect.cy();
		final float orbW = this.learnButtonRect.w;
		final float orbH = this.learnButtonRect.h;

		// Breathing golden aura behind the dark-gold octagonal learning orb when skill points are available.
		if (hasPoints) {
			drawCircle(batch, this.disc, orbCx, orbCy, orbW * (0.56f + (0.05f * pulse)),
					1f, 0.80f, 0.30f, (0.18f + (0.14f * pulse)) * buttonCfg.alpha);
		}
		// Outer dark metallic bevel + inner rich amber-gold badge.
		drawPanel(batch, this.learnButtonRect, 0.08f, 0.06f, 0.04f, 0.96f * buttonCfg.alpha,
				0.92f, 0.75f, 0.36f, 0.95f * buttonCfg.alpha);
		final float inset = Math.max(2f, orbW * 0.08f);
		final Rect innerOrb = new Rect();
		innerOrb.set(this.learnButtonRect.x + inset, this.learnButtonRect.y + inset,
				orbW - (inset * 2f), orbH - (inset * 2f));
		drawPanel(batch, innerOrb, 0.38f, 0.25f, 0.05f, 0.95f * buttonCfg.alpha,
				1f, 0.86f, 0.45f, 0.72f * buttonCfg.alpha);

		final float stroke = Math.max(1.8f, this.unit * 0.0032f);
		if (state != null && state.open) {
			// Bold golden curved return arrow + bright yellow "返回".
			final float ay = orbCy + (orbH * 0.10f);
			final float aw = orbW * 0.22f;
			drawSegment(batch, orbCx - aw, ay, orbCx + (aw * 0.55f), ay, stroke * 1.4f, 1f, 0.88f, 0.42f, buttonCfg.alpha);
			drawSegment(batch, orbCx - aw, ay, orbCx - (aw * 0.22f), ay + (aw * 0.55f), stroke * 1.4f, 1f, 0.88f, 0.42f, buttonCfg.alpha);
			drawSegment(batch, orbCx - aw, ay, orbCx - (aw * 0.22f), ay - (aw * 0.55f), stroke * 1.4f, 1f, 0.88f, 0.42f, buttonCfg.alpha);
			drawSegment(batch, orbCx + (aw * 0.55f), ay, orbCx + (aw * 0.85f), ay - (aw * 0.45f), stroke * 1.3f, 0.92f, 0.70f, 0.24f, buttonCfg.alpha);
			drawCenteredText(batch, "返回", orbCx, this.learnButtonRect.y + (orbH * 0.24f),
					orbW * 0.21f, orbW * 0.84f, 1f, 0.92f, 0.45f, buttonCfg.alpha);
		}
		else {
			final float cy = orbCy + (orbH * 0.11f);
			final float half = orbW * 0.22f;
			for (int side = -1; side <= 1; side += 2) {
				drawSegment(batch, orbCx, cy - half * 0.55f, orbCx + side * half, cy - half * 0.35f, stroke, 1f, 0.88f, 0.46f, buttonCfg.alpha);
				drawSegment(batch, orbCx, cy + half * 0.55f, orbCx + side * half, cy + half * 0.75f, stroke, 1f, 0.88f, 0.46f, buttonCfg.alpha);
				drawSegment(batch, orbCx + side * half, cy - half * 0.35f, orbCx + side * half, cy + half * 0.75f, stroke, 1f, 0.88f, 0.46f, buttonCfg.alpha);
			}
			drawSegment(batch, orbCx, cy - half * 0.55f, orbCx, cy + half * 0.55f, stroke, 1f, 0.88f, 0.46f, buttonCfg.alpha);
			drawCenteredText(batch, "学习", orbCx, this.learnButtonRect.y + (orbH * 0.24f),
					orbW * 0.20f, orbW * 0.84f, 1f, 0.92f, 0.45f, buttonCfg.alpha);
		}

		// Top-right bold red remaining skill points badge.
		final RpgHudLayout.ModuleConfig badge = layout.module(RpgHudLayout.MOD_LEARN_BADGE);
		if (hasPoints && badge.visible) {
			layout.learningGeometry(RpgHudLayout.MOD_LEARN_BADGE, this.layoutWidth, this.layoutHeight, this.learningGeometry);
			final float r = this.learningGeometry[2] * 0.56f;
			final float bx = this.learningGeometry[0] + (this.learningGeometry[2] * 0.5f);
			final float by = this.learningGeometry[1] + (this.learningGeometry[3] * 0.5f);
			drawCircle(batch, this.disc, bx, by, r * 1.15f, 0.12f, 0.02f, 0.02f, 0.95f * badge.alpha);
			drawCircle(batch, this.disc, bx, by, r, 0.92f, 0.16f, 0.14f, badge.alpha);
			drawCenteredText(batch, Integer.toString(data.getSkillPoints()), bx, by,
					r * 1.05f, r * 1.7f, 1f, 1f, 1f, badge.alpha);
		}

		if (state == null || state.openAnim <= 0.01f || !layout.module(RpgHudLayout.MOD_LEARN_BAR).visible) return;
		final List<War3ID> skills = orderedHeroSkills(data);
		final int count = skills.size();
		if (count == 0) return;
		updateLearningGeometry(layout, count);
		final float baseAlpha = layout.module(RpgHudLayout.MOD_LEARN_BAR).alpha;
		final Rect animRect = new Rect();
		final Rect innerIcon = new Rect();

		for (int index = 0; index < count; index++) {
			final Rect target = this.learnCellRects.get(index);
			// Rightmost slot (closest to learning orb) pops out first, cascading smoothly leftward.
			final int distFromOrb = count - 1 - index;
			final float stagger = Math.min(0.42f, distFromOrb * 0.065f);
			final float rawT = clamp((state.openAnim - stagger) / Math.max(0.25f, 1f - stagger), 0f, 1f);
			if (rawT <= 0.01f) continue;
			// Smooth overshoot spring curve (0.60 -> 1.04 -> 1.00).
			final float ease = 1f - ((1f - rawT) * (1f - rawT) * (1f - rawT));
			final float springScale = 0.62f + (0.38f * ease) + ((float) Math.sin(rawT * Math.PI) * 0.06f);
			final War3ID skill = skills.get(index);
			final float flashBoost = (skill.equals(state.flashSkill) && state.flashTimer > 0f)
					? (0.14f * (float) Math.sin((state.flashTimer / 0.36f) * Math.PI)) : 0f;
			final float drawW = target.w * (springScale + flashBoost);
			final float drawH = target.h * (springScale + flashBoost);
			final float cx = orbCx + ((target.cx() - orbCx) * ease);
			final float cy = orbCy + ((target.cy() - orbCy) * ease);
			animRect.set(cx - (drawW * 0.5f), cy - (drawH * 0.5f), drawW, drawH);
			final float alpha = baseAlpha * clamp(rawT * 1.45f, 0f, 1f);

			final AbilityUI ability = this.ui.war3MapViewer.getAbilityDataUI().getUI(skill);
			final int level = learnedSkillLevel(hero, skill);
			final CAbilityType<?> abType = this.ui.war3MapViewer.simulation.getAbilityData().getAbilityType(skill);
			final boolean maxed = (abType != null) && (level >= abType.getLevelCount());
			final boolean learnable = canLearnSkill(hero, index);

			// Three-state square frame matching reference image:
			// Learnable = glowing icy-blue chamfered frame; Maxed = dark gold; Locked = dark slate double border.
			if (learnable) {
				final float glowAlpha = (0.22f + (0.18f * pulse)) * alpha;
				final Rect glowBox = new Rect();
				final float gPad = drawW * 0.06f;
				glowBox.set(animRect.x - gPad, animRect.y - gPad, drawW + (gPad * 2f), drawH + (gPad * 2f));
				drawPanel(batch, glowBox, 0.20f, 0.62f, 1f, glowAlpha, 0.68f, 0.92f, 1f, 0.85f * alpha);
				drawPanel(batch, animRect, 0.05f, 0.14f, 0.24f, 0.96f * alpha, 0.52f, 0.86f, 1f, alpha);
			}
			else if (maxed) {
				drawPanel(batch, animRect, 0.10f, 0.09f, 0.05f, 0.95f * alpha, TINT_GOLD[0], TINT_GOLD[1], TINT_GOLD[2], 0.90f * alpha);
			}
			else {
				drawPanel(batch, animRect, 0.05f, 0.06f, 0.07f, 0.94f * alpha, 0.26f, 0.28f, 0.32f, 0.85f * alpha);
			}

			// Full-bleed square skill icon inside crisp border.
			IconUI icon = ability == null ? null : (level > 0 ? ability.getOnIconUI(level - 1) : ability.getLearnIconUI());
			if (icon == null && ability != null) icon = ability.getOnIconUI(0);
			final float pad = Math.max(2f, drawW * 0.065f);
			innerIcon.set(animRect.x + pad, animRect.y + pad, drawW - (pad * 2f), drawH - (pad * 2f));
			if (icon != null && icon.getIcon() != null) {
				final float shade = (learnable || maxed) ? 1f : 0.48f;
				batch.setColor(shade, shade, shade, alpha);
				batch.draw(icon.getIcon(), innerIcon.x, innerIcon.y, innerIcon.w, innerIcon.h);
				batch.setColor(1f, 1f, 1f, 1f);
			}

			// Subtle chamfered corner highlight ticks + floating light sparks for learnable skills.
			if (learnable) {
				final float tick = drawW * 0.16f;
				final float tStroke = Math.max(1.5f, drawW * 0.032f);
				drawSegment(batch, animRect.x, animRect.y + animRect.h - tick, animRect.x + tick, animRect.y + animRect.h, tStroke, 0.84f, 0.97f, 1f, alpha);
				drawSegment(batch, animRect.x + drawW - tick, animRect.y + animRect.h, animRect.x + drawW, animRect.y + animRect.h - tick, tStroke, 0.84f, 0.97f, 1f, alpha);
				drawSegment(batch, animRect.x, animRect.y + tick, animRect.x + tick, animRect.y, tStroke, 0.84f, 0.97f, 1f, alpha);
				drawSegment(batch, animRect.x + drawW - tick, animRect.y, animRect.x + drawW, animRect.y + tick, tStroke, 0.84f, 0.97f, 1f, alpha);
				final float sparkPhase = (this.hudAnimTime * 0.85f + (index * 0.27f)) % 1f;
				final float sparkY = animRect.y + (drawH * (0.25f + (sparkPhase * 0.85f)));
				final float sparkAlpha = (float) Math.sin(sparkPhase * Math.PI) * 0.85f * alpha;
				drawCircle(batch, this.disc, animRect.x + (drawW * 0.18f), sparkY, Math.max(1.4f, drawW * 0.032f),
						0.85f, 0.96f, 1f, sparkAlpha);
			}

			// Top-left crisp "Lv.x" or "MAX".
			final String lvText = maxed ? "MAX" : ("Lv." + level);
			drawPlatedText(batch, lvText, animRect.x + (drawW * 0.30f), animRect.y + (drawH * 0.84f),
					drawH * 0.175f, maxed ? 1f : 0.98f, maxed ? 0.88f : 0.98f, maxed ? 0.46f : 0.98f, alpha);

			// Bottom-right color-coded skill type tag: orange-gold "主" vs crimson "被".
			final String kind = learningSkillKind(hero, skill);
			final boolean isActive = "主".equals(kind);
			drawPlatedText(batch, kind, animRect.x + (drawW * 0.80f), animRect.y + (drawH * 0.18f),
					drawH * 0.195f, 1f, isActive ? 0.76f : 0.38f, isActive ? 0.34f : 0.46f, alpha);
		}
	}

	private int learnedSkillLevel(final CUnit hero, final War3ID skill) {
		for (final CAbility ability : hero.getAbilities()) {
			if (!(ability instanceof CAbilityHero) && skill.equals(ability.getAlias()))
				return ability instanceof CLevelingAbility ? ((CLevelingAbility) ability).getLevel() : 1;
		}
		return 0;
	}

	private String learningSkillKind(final CUnit hero, final War3ID skill) {
		for (final CAbility ability : hero.getAbilities()) {
			if (skill.equals(ability.getAlias())) {
				return isPassiveAbility(ability) ? "被"
						: (ability.getAbilityCategory() == CAbilityCategory.SPELL || isActiveSkill(ability)) ? "主" : "技";
			}
		}
		return "技";
	}

	static boolean isPassiveAbility(final CAbility ability) {
		return (ability != null) && (ability.getAbilityCategory() == CAbilityCategory.PASSIVE);
	}

	private SkillInfo learningInfo(final CUnit hero, final War3ID skill) {
		final AbilityUI ability = this.ui.war3MapViewer.getAbilityDataUI().getUI(skill);
		final int level = learnedSkillLevel(hero, skill);
		IconUI icon = ability == null ? null : (level > 0 ? ability.getOnIconUI(level - 1) : ability.getLearnIconUI());
		if (icon == null && ability != null) icon = ability.getOnIconUI(0);
		final SkillInfo info = icon == null ? null : skillInfoText(icon.getToolTip(), icon.getUberTip());
		if (info == null) return null;
		final CAbilityType<?> type = this.ui.war3MapViewer.simulation.getAbilityData().getAbilityType(skill);
		final String status;
		if (type == null) status = "当前引擎尚不支持学习此技能";
		else if (level >= type.getLevelCount()) status = "已满级";
		else if (hero.getHeroData().getSkillPoints() <= 0) status = "没有可用技能点";
		else {
			final int required = this.ui.war3MapViewer.simulation.getAbilityData().getHeroRequiredLevel(
					this.ui.war3MapViewer.simulation, skill, level);
			status = hero.getHeroData().getHeroLevel() < required ? "需要英雄等级 " + required : "点击图标可升级";
		}
		return new SkillInfo(info.title, info.body + "\n" + status);
	}

	/** Computes snug anchor position (bottom-left x, y in y-up screen px) for separated Skill vs Item detail cards. */
	void computeInfoCardPosition(final DragKind kind, final int index, final float boxW, final float boxH,
			final float[] outXY) {
		final float margin = this.unit * 0.018f;
		final float gap = this.unit * 0.014f;
		final float x;
		final float y;
		if ((kind == DragKind.SKILL) && (index >= 0) && (index < activeSkillSlotCount())) {
			// Snug top-left of the pressed skill button (HoK style).
			final Circle c = this.skillCircles[index];
			x = clamp(c.cx - c.r - boxW - (gap * 0.6f), margin, Math.max(margin, this.layoutWidth - boxW - margin));
			y = clamp(c.cy + c.r + (gap * 0.5f), margin, Math.max(margin, this.layoutHeight - boxH - margin));
		}
		else if ((kind == DragKind.ITEM_SKILL) && (index >= 0) && (index < ITEM_SLOTS)) {
			Circle anchor = this.itemSkillCircles[0];
			for (int k = 0; k < this.activeItemCount; k++) {
				if (this.activeItemSlots[k] == index) {
					anchor = this.itemSkillCircles[k];
					break;
				}
			}
			x = clamp(anchor.cx - anchor.r - boxW - (gap * 0.6f), margin,
					Math.max(margin, this.layoutWidth - boxW - margin));
			y = clamp(anchor.cy - (boxH * 0.5f), margin, Math.max(margin, this.layoutHeight - boxH - margin));
		}
		else if ((kind == DragKind.ITEM) && (index >= 0) && (index < ITEM_SLOTS)) {
			// Snug to the left (or right if moved left) of the inventory panel, aligned with the pressed item slot.
			final Rect slot = this.itemSlotRects[index];
			final boolean invOnRight = this.inventoryPanelRect.cx() >= (this.layoutWidth * 0.5f);
			final float rawX = invOnRight ? (this.inventoryPanelRect.x - boxW - gap)
					: (this.inventoryPanelRect.x + this.inventoryPanelRect.w + gap);
			x = clamp(rawX, margin, Math.max(margin, this.layoutWidth - boxW - margin));
			y = clamp((slot.y + slot.h) - (boxH * 0.85f), margin,
					Math.max(margin, this.layoutHeight - boxH - margin));
		}
		else if ((kind == DragKind.LOOT) && (index >= 0) && (index < MAX_NEARBY_LOOT)) {
			final Rect row = this.lootRowRects[index];
			final float right = this.lootDrawerRect.x + this.lootDrawerRect.w + gap;
			final float left = this.lootDrawerRect.x - boxW - gap;
			final boolean fitsRight = right + boxW <= this.layoutWidth - margin;
			final boolean fitsLeft = left >= margin;
			x = clamp(fitsRight ? right : fitsLeft ? left : row.cx() - boxW * 0.5f,
					margin, Math.max(margin, this.layoutWidth - boxW - margin));
			final float above = this.lootDrawerRect.y + this.lootDrawerRect.h + gap;
			y = clamp(fitsRight || fitsLeft ? row.cy() - boxH * 0.5f
					: above + boxH <= this.layoutHeight - margin ? above : this.lootDrawerRect.y - boxH - gap,
					margin, Math.max(margin, this.layoutHeight - boxH - margin));
		}
		else if (kind == DragKind.LOOT) {
			placeInfoCardNear(this.pickupBtn.cx, this.pickupBtn.cy, boxW, boxH, outXY);
			return;
		}
		else {
			final float centerX = this.layoutWidth * (this.actionDownX >= this.layoutWidth * 0.5f ? 0.32f : 0.68f);
			x = clamp(centerX - (boxW * 0.5f), margin, Math.max(margin, this.layoutWidth - boxW - margin));
			y = clamp((this.layoutHeight * 0.58f) - (boxH * 0.5f), margin,
					Math.max(margin, this.layoutHeight - boxH - margin));
		}
		outXY[0] = x;
		outXY[1] = y;
	}

	/**
	 * Places a detail card clear of a finger resting on a shop row: above that row when the screen leaves room, below it
	 * otherwise, and always inside the screen. Coordinates are bottom-left, y-up screen px, like the other variants.
	 */
	void placeInfoCardNear(final float anchorX, final float anchorY, final float boxW, final float boxH,
			final float[] outXY) {
		final float margin = this.unit * 0.018f;
		// A fingertip covers roughly this much height, so the card sits one finger clear of the pressed row.
		final float clearance = this.unit * 0.10f;
		final float maxX = Math.max(margin, this.layoutWidth - boxW - margin);
		final float maxY = Math.max(margin, this.layoutHeight - boxH - margin);
		final float x = clamp(anchorX - (boxW * 0.5f), margin, maxX);
		float y = anchorY + clearance;
		if (y > maxY) {
			y = anchorY - clearance - boxH;
		}
		outXY[0] = x;
		outXY[1] = clamp(y, margin, maxY);
	}

	private void renderSkillInfo(final SpriteBatch batch) {
		if (this.font == null) {
			return;
		}
		final SkillInfo info = activeInfo(System.nanoTime());
		if (info == null) {
			return;
		}
		final boolean anchored = !Float.isNaN(info.anchorX);
		final boolean isLoot = this.lootPointer != Integer.MIN_VALUE;
		final boolean isItem = info.itemTint || (!anchored
				&& ((this.actionKind == DragKind.ITEM) || (this.actionKind == DragKind.ITEM_SKILL)));
		final float pad = this.unit * 0.016f;
		final float boxW = Math.min(this.unit * (isItem ? 0.54f : 0.52f), this.layoutWidth * 0.44f);
		final float iconSz = isItem ? (this.unit * 0.052f) : 0f;
		final float titleLeftOffset = isItem ? (iconSz + (this.unit * 0.012f)) : 0f;
		final float titleW = Math.max(24f, boxW - (2f * pad) - titleLeftOffset);
		final float textW = boxW - (2f * pad);
		final float titleSize = this.unit * 0.023f;
		final float gap = this.unit * 0.012f;
		final float headerH = Math.max(titleSize, iconSz);
		final float hintH = (isItem || anchored) ? (this.unit * 0.024f) : 0f;
		final float maxBodyH = (this.layoutHeight * 0.55f) - (2f * pad) - headerH - gap - hintH;
		final float oldScaleX = this.font.getData().scaleX;
		final float oldScaleY = this.font.getData().scaleY;
		final float oldR = this.font.getColor().r;
		final float oldG = this.font.getColor().g;
		final float oldB = this.font.getColor().b;
		final float oldA = this.font.getColor().a;
		try {
			final String title = info.title.replace('\n', ' ');
			this.font.getData().setScale(titleSize / this.fontCapHeight);
			this.skillInfoTitle.setText(this.font, title, 0, title.length(),
					isItem ? this.skillInfoTitleColor : this.skillCardTitleColor, titleW,
					com.badlogic.gdx.utils.Align.left, false, "...");
			float bodySize = this.unit * 0.0195f;
			final float minBodySize = this.unit * 0.0145f;
			String body = info.body;
			while (true) {
				this.font.getData().setScale(bodySize / this.fontCapHeight);
				this.skillInfoBody.setText(this.font, body, Color.WHITE, textW, com.badlogic.gdx.utils.Align.left, true);
				if ((this.skillInfoBody.height <= maxBodyH) || (bodySize <= minBodySize)) {
					break;
				}
				bodySize = Math.max(minBodySize, bodySize * 0.9f);
			}
			while ((this.skillInfoBody.height > maxBodyH) && (body.length() > 3)) {
				body = body.substring(0, (int) ((body.length() - 3) * 0.85f)).trim() + "...";
				this.skillInfoBody.setText(this.font, body, Color.WHITE, textW, com.badlogic.gdx.utils.Align.left, true);
			}
			final float bodyHeight = body.isEmpty() ? 0f : (this.skillInfoBody.height + gap);
			final float boxH = (2f * pad) + headerH + bodyHeight + hintH;
			if (anchored) {
				// Shop rows: sit clear of the finger, above it when the screen leaves room.
				placeInfoCardNear(info.anchorX, info.anchorY, boxW, boxH, this.screenHeap);
			}
			else {
				final DragKind infoKind = this.lootPointer == Integer.MIN_VALUE ? this.actionKind : DragKind.LOOT;
				final int infoIndex = this.lootPointer == Integer.MIN_VALUE ? this.actionIndex : this.lootGestureIndex;
				computeInfoCardPosition(infoKind, infoIndex, boxW, boxH, this.screenHeap);
			}
			final float x = this.screenHeap[0];
			final float y = this.screenHeap[1];

			final float[] borderTint = isItem ? TINT_GOLD : TINT_TEAL;
			fillRoundRect(batch, x, y, boxW, boxH, this.unit * 0.018f, isItem ? 0.07f : 0.05f,
					isItem ? 0.09f : 0.10f, isItem ? 0.14f : 0.15f, 0.96f);
			strokeRoundRect(batch, x, y, boxW, boxH, this.unit * 0.018f, Math.max(1.5f, this.unit * 0.0032f),
					borderTint[0], borderTint[1], borderTint[2], 0.96f);

			// Optional thumbnail on top-left of the card: the shop row's own icon, or the carried item's.
			final float headerTop = y + boxH - pad;
			if (isItem) {
				Texture tex = info.icon;
				if ((tex == null) && !anchored && !isLoot) {
					final CUnit owner = inventoryOwnerUnit();
					final CAbilityInventory inv = owner == null ? null : owner.getInventoryData();
					final CItem item = (inv == null) ? null : inv.getItemInSlot(this.actionIndex);
					tex = (item == null) ? null : itemIconTexture(item);
				}
				if (tex != null) {
					batch.setColor(Color.WHITE);
					batch.draw(tex, x + pad, headerTop - iconSz, iconSz, iconSz);
				}
			}

			// Divider line below header.
			final float divY = headerTop - headerH - (gap * 0.45f);
			drawRect(batch, x + pad, divY, textW, Math.max(1f, this.unit * 0.002f), borderTint[0], borderTint[1],
					borderTint[2], 0.48f);

			batch.setColor(Color.WHITE);
			this.font.getData().setScale(titleSize / this.fontCapHeight);
			this.font.draw(batch, this.skillInfoTitle, x + pad + titleLeftOffset,
					headerTop - ((headerH - titleSize) * 0.35f));
			if (!body.isEmpty()) {
				this.font.getData().setScale(bodySize / this.fontCapHeight);
				this.font.draw(batch, this.skillInfoBody, x + pad, headerTop - headerH - gap);
			}
			if (isItem || anchored) {
				drawCenteredText(batch, anchored || isLoot ? "松手关闭" : "松手关闭 · 拖出交换/丢弃", x + (boxW * 0.5f),
						y + (pad * 0.85f) + (hintH * 0.32f), this.unit * 0.013f, textW, 0.65f, 0.72f, 0.80f, 0.92f);
			}
		}
		finally {
			this.font.getData().setScale(oldScaleX, oldScaleY);
			this.font.setColor(oldR, oldG, oldB, oldA);
		}
	}

	private void renderDragFeedback(final SpriteBatch batch) {
		if ((this.actionPointer == Integer.MIN_VALUE) || !this.actionDragged) {
			return;
		}
		if ((this.actionKind == DragKind.SKILL) || (this.actionKind == DragKind.ITEM_SKILL)
				|| (this.actionKind == DragKind.ITEM)
				|| (this.actionKind == DragKind.ATTACK)) {
			if (shown("cancelCircle")) {
				final float cancelAlpha = controlAlpha("cancelCircle", 1f);
				final boolean overCancel = this.cancelCircle.contains(this.actionCurX, this.actionCurY, 1.30f);
				drawCircle(batch, this.disc, this.cancelCircle.cx, this.cancelCircle.cy,
						this.cancelCircle.r * (overCancel ? 1.15f : 1f),
						overCancel ? 0.88f : 0.45f, 0.12f, 0.15f, 0.94f * cancelAlpha);
				drawCircle(batch, this.ring, this.cancelCircle.cx, this.cancelCircle.cy,
						this.cancelCircle.r * (overCancel ? 1.15f : 1f), TINT_DANGER[0], TINT_DANGER[1], TINT_DANGER[2],
						0.96f * cancelAlpha);
				// Geometric X bars (zero missing glyph!).
				final float xr = this.cancelCircle.r * 0.38f;
				final float xt = Math.max(2f, this.unit * 0.0045f);
				drawSegment(batch, this.cancelCircle.cx - xr, this.cancelCircle.cy - xr,
						this.cancelCircle.cx + xr, this.cancelCircle.cy + xr, xt, 1f, 0.94f, 0.94f, cancelAlpha);
				drawSegment(batch, this.cancelCircle.cx - xr, this.cancelCircle.cy + xr,
						this.cancelCircle.cx + xr, this.cancelCircle.cy - xr, xt, 1f, 0.94f, 0.94f, cancelAlpha);
			}

			// Thumb aim joystick ring.
			drawCircle(batch, this.ring, this.actionCurX, this.actionCurY, this.unit * 0.036f,
					this.actionCarryingItem ? 0.30f : 0.96f, this.actionCarryingItem ? 0.92f : 0.82f, 0.38f, 0.90f);
		}
	}

	private void renderToast(final SpriteBatch batch) {
		final float alpha = Math.min(1f, this.toastTimer * 1.5f);
		final float w = this.unit * 0.46f;
		final float h = this.unit * 0.046f;
		final float x = (this.layoutWidth * 0.5f) - (w * 0.5f);
		final float y = (this.layoutHeight - (this.unit * 0.145f)) - h;
		fillRoundRect(batch, x, y, w, h, h * 0.5f, 0.05f, 0.08f, 0.12f, 0.84f * alpha);
		strokeRoundRect(batch, x, y, w, h, h * 0.5f, borderThickness(), TINT_SLATE[0], TINT_SLATE[1], TINT_SLATE[2],
				0.7f * alpha);
		drawCenteredText(batch, this.toastMessage, x + (w * 0.5f), y + (h * 0.5f), this.unit * 0.017f,
				w - (this.unit * 0.024f), 0.98f, 0.92f, 0.62f, alpha);
	}

	// ----------------------------------------------------------------------------------------------- helpers

	void showToast(final String msg) {
		this.toastMessage = msg;
		this.toastTimer = 2.0f;
	}

	private void hapticTap() {
		if ((Gdx.input == null) || !GameOptions.get().isMobileHaptics()) {
			return;
		}
		try {
			Gdx.input.vibrate(Input.VibrationType.LIGHT);
		}
		catch (final RuntimeException ignored) {
			// Devices without vibration support still accept the tap.
		}
	}

	private void markAttackOrdered() {
		this.attackPending = true;
		this.attackSwung = false;
		this.attackOrderedAt = System.nanoTime();
	}

	private void markSpellOrdered() {
		this.spellPending = true;
		this.spellOrderedAt = System.nanoTime();
	}

	private void trackPendingOrders(final CUnit unit, final long now) {
		if (this.spellPending) {
			final long age = now - this.spellOrderedAt;
			if ((unit == null) || unit.isDead() || (age > PENDING_MAX_NANOS)) {
				this.spellPending = false;
			}
			else {
				final CBehavior b = unit.getCurrentBehavior();
				if (((b != null) && (b.getBehaviorCategory() == CBehaviorCategory.SPELL)) || (age > ORDER_LAG_NANOS)) {
					this.spellPending = false;
				}
			}
		}
		if (this.approachPending) {
			final long age = now - this.approachOrderedAt;
			if ((unit == null) || unit.isDead() || (age > PENDING_MAX_NANOS)) {
				this.approachPending = false;
			}
			else if (isRpgApproaching(unit) || (age > ORDER_LAG_NANOS)) {
				this.approachPending = false;
			}
		}
		if (this.attackPending && this.pendingAttackAbility != null
				&& this.pendingAttackAbility.getRpgOrderRevision() != this.pendingAttackRevision) {
			this.attackPending = false;
			this.pendingAttackAbility = null;
		}
		if (this.attackPending) {
			final long age = now - this.attackOrderedAt;
			if ((unit == null) || unit.isDead() || (age > PENDING_MAX_NANOS)) {
				this.attackPending = false;
			}
			else {
				final CBehavior b = unit.getCurrentBehavior();
				if (b instanceof CBehaviorAttack) {
					final CBehaviorAttack attack = (CBehaviorAttack) b;
					if (attack.isRpgSingleSwing() && !attack.isRpgWaitingForSwing() && !attack.isBeforeDamagePoint()) {
						this.attackPending = false;
					}
					else if (attack.isBeforeDamagePoint()) {
						this.attackSwung = true;
					}
					else if (this.attackSwung) {
						this.attackPending = false;
					}
				}
				else if ((age > ORDER_LAG_NANOS) && !(b instanceof CBehaviorAttackMove)) {
					this.attackPending = false;
				}
			}
		}
	}

	private boolean isBusyCastingOrSwinging(final CUnit unit) {
		if (this.attackPending || this.spellPending) {
			return true;
		}
		final CBehavior behavior = unit.getCurrentBehavior();
		if (behavior == null) {
			return false;
		}
		if (behavior.getBehaviorCategory() == CBehaviorCategory.SPELL) {
			return true;
		}
		return (behavior instanceof CBehaviorAttack) && (((CBehaviorAttack) behavior).isBeforeDamagePoint()
				|| ((CBehaviorAttack) behavior).isRpgWaitingForSwing());
	}

	void yieldJoystickToItemOrder(final CUnit carrier) {
		// A held stick and its release must not replace the walk/drop order. A new gesture can move again.
		if (carrier == controlledUnit()) {
			this.joystickYieldedToItemOrder = true;
			this.busyHoldStartAt = 0L;
		}
	}

	private void stopWalkingIfNotBusy() {
		if (this.joystickYieldedToItemOrder) {
			return;
		}
		final CUnit unit = controlledUnit();
		if ((unit == null) || unit.isDead() || isBusyCastingOrSwinging(unit)) {
			return;
		}
		final CBehavior behavior = unit.getCurrentBehavior();
		if ((behavior instanceof CBehaviorAttack) || (behavior instanceof CBehaviorAttackMove)
				|| (behavior instanceof CBehaviorRpgIdle)) {
			return;
		}
		final CAbilityAttack attack = unit.getFirstAbilityOfType(CAbilityAttack.class);
		if ((attack != null) && !attack.isDisabled()) {
			this.ui.unitOrderListener.issueImmediateOrder(unit.getHandleId(), attack.getHandleId(), OrderIds.rpgstop, false);
			return;
		}
		this.ui.unitOrderListener.issueImmediateOrder(unit.getHandleId(), 0, OrderIds.stop, false);
	}

	private void issueImmediateUnitOrder(final int orderId) {
		final CUnit unit = controlledUnit();
		if ((unit == null) || unit.isDead()) {
			return;
		}
		this.autoStopped = true;
		this.attackPending = false;
		this.automaticSwing = false;
		this.manualLockedEnemy = null;
		this.targetTrailUnit = null;
		this.targetHpTrailFrac = 1f;
		this.targetTrailHoldSec = 0f;
		cancelApproach();
		resetAutoChase();
		if (orderId == OrderIds.stop) {
			final CAbilityAttack attack = unit.getFirstAbilityOfType(CAbilityAttack.class);
			if (attack != null && !attack.isDisabled()) {
				this.ui.unitOrderListener.issueImmediateOrder(unit.getHandleId(), attack.getHandleId(), OrderIds.rpgstop, false);
				return;
			}
		}
		this.ui.unitOrderListener.issueImmediateOrder(unit.getHandleId(), 0, orderId, false);
	}

	/**
	 * Issues a true War3 smart order by asking each ability on {@code unit} (including {@link CAbilityInventory} for
	 * ground items) whether it accepts {@link OrderIds#smart} on {@code target}.
	 */
	private boolean issueSmartOrder(final CUnit unit, final CWidget target) {
		if ((unit == null) || (target == null) || (this.ui.localPlayer == null)) {
			return false;
		}
		final CSimulation game = this.ui.war3MapViewer.simulation;
		final int playerIndex = this.ui.localPlayer.getId();
		for (final CAbility ability : unit.getAbilities()) {
			ability.checkCanTarget(game, unit, playerIndex, OrderIds.smart, false, target,
					CWidgetAbilityTargetCheckReceiver.INSTANCE.reset());
			final CWidget accepted = CWidgetAbilityTargetCheckReceiver.INSTANCE.getTarget();
			if (accepted != null) {
				this.ui.unitOrderListener.issueTargetOrder(unit.getHandleId(), ability.getHandleId(), OrderIds.smart,
						accepted.getHandleId(), false);
				return true;
			}
		}
		return false;
	}

	private void selectUnit(final RenderUnit render) {
		final List<RenderWidget> selection = Arrays.asList(render);
		this.ui.input.selectWidgets(selection);
		this.ui.war3MapViewer.doSelectUnit(selection);
	}

	CUnit localHero() {
		if (this.ui.localPlayer == null) {
			return null;
		}
		CUnit first = null;
		for (final CUnit hero : this.ui.localPlayer.getHeroes()) {
			if (first == null) {
				first = hero;
			}
			if (!hero.isDead()) {
				return hero;
			}
		}
		return first;
	}

	static boolean isWarehouse(final CUnit unit, final int playerIndex) {
		return (unit != null) && (unit.getPlayerIndex() == playerIndex) && !unit.isHero() && !unit.isDead()
				&& !unit.isHidden() && (unit.getInventoryData() != null) && !unit.isBuilding();
	}

	private CUnit findWarehouse() {
		if ((this.ui.localPlayer == null) || (this.ui.war3MapViewer == null)
				|| (this.ui.war3MapViewer.simulation == null)) {
			return null;
		}
		final int playerIndex = this.ui.localPlayer.getId();
		for (final CUnit u : this.ui.war3MapViewer.simulation.getUnits()) {
			if (isWarehouse(u, playerIndex)) {
				return u;
			}
		}
		return null;
	}

	private CUnit controlledUnit() {
		final RenderUnit selected = this.ui.selectedUnit;
		if ((selected != null) && (this.ui.localPlayer != null)) {
			final CUnit u = selected.getSimulationUnit();
			if ((!isCustomScheme() && isWarehouse(u, this.ui.localPlayer.getId()))
					|| (u.isHero() && (u.getPlayerIndex() == this.ui.localPlayer.getId()))) {
				if (isCustomScheme()) this.lolHero = u;
				return u;
			}
		}
		if (isCustomScheme() && this.lolHero != null && this.ui.localPlayer != null
				&& this.ui.localPlayer.getHeroes().contains(this.lolHero)) return this.lolHero;
		final CUnit hero = localHero();
		if (isCustomScheme()) this.lolHero = hero;
		return hero;
	}

	private RenderUnit controlledRender() {
		final CUnit u = controlledUnit();
		return (u == null) ? null : this.ui.war3MapViewer.getRenderPeer(u);
	}

	CUnit inventoryOwnerUnit() {
		if (isCustomScheme() && !this.viewingWarehouseBag) return controlledUnit();
		if (this.viewingWarehouseBag) {
			final CUnit wh = findWarehouse();
			if (wh != null) {
				return wh;
			}
		}
		final CUnit hero = localHero();
		return (hero != null) ? hero : controlledUnit();
	}

	private CommandCardIcon inventoryIconForSlot(final int slot) {
		final int width = this.ui.inventoryWidth;
		if ((width <= 0) || (slot < 0) || (slot >= (MeleeUI.INVENTORY_HEIGHT * width))) {
			return null;
		}
		final CommandCardIcon icon = this.ui.inventoryIcons[slot / width][slot % width];
		return (icon == null) || (icon.getOrderId() == 0) ? null : icon;
	}

	private void scanNearbyLoot(final CUnit unit) {
		this.nearbyLoot.clear();
		if (!KxRuntime.LOOT.enabled()) return;
		if ((unit == null) || (this.ui.war3MapViewer == null) || (this.ui.war3MapViewer.simulation == null)) {
			return;
		}
		final float maxDistSq = PICKUP_RANGE * PICKUP_RANGE;
		for (final CItem item : this.ui.war3MapViewer.simulation.getItems()) {
			if (item.isDead() || item.isHidden() || (item.getContainedInventory() != null)) {
				continue;
			}
			final float dx = item.getX() - unit.getX();
			final float dy = item.getY() - unit.getY();
			if (((dx * dx) + (dy * dy)) <= maxDistSq) {
				this.nearbyLoot.add(item);
			}
		}
		if (this.nearbyLoot.size() > 1) {
			this.nearbyLoot.sort((a, b) -> Float.compare(distSq(a, unit), distSq(b, unit)));
		}
	}

	private CUnit findNearbyInteractable(final CUnit unit) {
		if ((unit == null) || unit.isDead() || (this.ui.localPlayer == null)) {
			return null;
		}
		final CSimulation game = this.ui.war3MapViewer.simulation;
		final int playerIndex = this.ui.localPlayer.getId();
		CUnit best = null;
		float bestDistSq = Float.MAX_VALUE;
		for (final CUnit other : game.getUnits()) {
			if ((other == unit) || other.isDead() || other.isHidden() || !other.isVisible(game, playerIndex)) {
				continue;
			}
			final boolean isShop = (other.getFirstAbilityOfType(CAbilitySellItems.class) != null)
					|| (other.getFirstAbilityOfType(CAbilitySellUnits.class) != null)
					|| com.etheller.warsmash.viewer5.handlers.w3x.simulation.item.CItemPawn.accepts(game, other);
			final boolean isGate = other.getFirstAbilityOfType(CAbilityWayGate.class) != null;
			if (!isShop && !isGate) {
				continue;
			}
			final float reach = isShop ? com.etheller.warsmash.viewer5.handlers.w3x.simulation.orders.COrderRpgShop.reach(other) : 650f;
			final float dx = other.getX() - unit.getX();
			final float dy = other.getY() - unit.getY();
			final float d2 = (dx * dx) + (dy * dy);
			if ((isShop ? com.etheller.warsmash.viewer5.handlers.w3x.simulation.orders.COrderRpgShop.inRange(other, unit, this.ui.localPlayer.getId()) : d2 <= (reach * reach)) && (d2 < bestDistSq)) {
				best = other;
				bestDistSq = d2;
			}
		}
		return best;
	}

	private CUnit findNearestEnemy(final CUnit from, final float range) {
		return findNearestEnemyNearPoint(from, from.getX(), from.getY(), range);
	}

	private CUnit findNearestEnemyNearPoint(final CUnit attacker, final float px, final float py, final float range) {
		if ((this.ui.localPlayer == null) || (this.ui.war3MapViewer == null)) {
			return null;
		}
		final CSimulation game = this.ui.war3MapViewer.simulation;
		final int playerIndex = this.ui.localPlayer.getId();
		final int priority = GameOptions.get().getTargetPriority();
		final float maxD2 = range * range;
		CUnit best = null;
		float bestScore = Float.MAX_VALUE;
		for (final CUnit candidate : game.getUnits()) {
			if ((candidate == attacker) || candidate.isDead() || candidate.isHidden() || candidate.isInvulnerable()
					|| !candidate.isVisible(game, playerIndex)) {
				continue;
			}
			final int owner = candidate.getPlayerIndex();
			if ((owner == playerIndex) || this.ui.localPlayer.hasAlliance(owner, CAllianceType.PASSIVE)) {
				continue;
			}
			final float dx = candidate.getX() - px;
			final float dy = candidate.getY() - py;
			final float d2 = (dx * dx) + (dy * dy);
			if (d2 > maxD2) {
				continue;
			}
			final float score;
			if (priority == GameOptions.TARGET_LOWEST_HEALTH_PERCENT) {
				score = candidate.getLife() / Math.max(1f, candidate.getMaximumLife());
			}
			else if (priority == GameOptions.TARGET_LOWEST_HEALTH) {
				score = candidate.getLife();
			}
			else {
				score = d2;
			}
			if (score < bestScore) {
				bestScore = score;
				best = candidate;
			}
		}
		return best;
	}

	private CUnit findCarryReceiverNear(final CUnit carrier, final float wx, final float wy) {
		final CSimulation game = this.ui.war3MapViewer.simulation;
		final int playerIndex = this.ui.localPlayer.getId();
		CUnit best = null;
		float bestD2 = CARRY_GIVE_RANGE * CARRY_GIVE_RANGE;
		for (final CUnit other : game.getUnits()) {
			if ((other == carrier) || other.isDead() || other.isHidden() || !other.isVisible(game, playerIndex)) {
				continue;
			}
			final boolean friend = (other.getPlayerIndex() == playerIndex)
					|| this.ui.localPlayer.hasAlliance(other.getPlayerIndex(), CAllianceType.PASSIVE);
			final boolean accepts = (friend && (other.getInventoryData() != null))
					|| com.etheller.warsmash.viewer5.handlers.w3x.simulation.item.CItemPawn.accepts(game, other);
			if (!accepts) {
				continue;
			}
			final float dx = other.getX() - wx;
			final float dy = other.getY() - wy;
			final float d2 = (dx * dx) + (dy * dy);
			if (d2 < bestD2) {
				bestD2 = d2;
				best = other;
			}
		}
		return best;
	}

	private boolean skillSubMenuOpen() {
		return (this.ui.subMenuOrderIdStack != null) && !this.ui.subMenuOrderIdStack.isEmpty();
	}

	static float skillVisualShade(final CommandCardIcon btn, final CAbility learned) {
		if (btn != null) {
			return 1f;
		}
		if (learned == null) {
			return 0.38f;
		}
		if (learned.isDisabled() || learned.isClickDisabled()) {
			return 0.45f;
		}
		return 1f;
	}

	private void ensureCommandCardSyncedForUnit(final CUnit unit) {
		if ((unit == null) || (this.ui.war3MapViewer == null)) {
			return;
		}
		if ((this.ui.input != null)
				&& ((this.ui.selectedUnit == null) || (this.ui.selectedUnit.getSimulationUnit() != unit))) {
			final RenderUnit targetRender = this.ui.war3MapViewer.getRenderPeer(unit);
			if (targetRender != null) {
				selectUnit(targetRender);
			}
		}
		if (!isCustomScheme() && (this.ui.subMenuOrderIdStack != null) && !this.ui.subMenuOrderIdStack.isEmpty()
				&& (this.ui.commands != null) && (this.ui.commands.getSubMenuOrderId() == OrderIds.skillmenu)) {
			this.ui.commands.openMenu(0);
		}
	}

	CAbility resolveHeroSkillAbility(final CUnit unit, final int slotIndex) {
		if (isCustomScheme()) return null;
		if ((unit == null) || (slotIndex < 0) || (slotIndex >= activeSkillSlotCount()) || skillSubMenuOpen()) {
			return null;
		}
		final CAbilityHero heroData = unit.getHeroData();
		if (heroData == null) {
			return null;
		}
		final int index = (this.skillPage * activeSkillSlotCount()) + slotIndex;
		final List<War3ID> ordered = orderedCombatSkills(unit);
		if ((index < 0) || (index >= ordered.size())) {
			return null;
		}
		return currentSkillAbility(unit, ordered.get(index));
	}

	static int extractDirectCastOrderId(final CAbility ability) {
		if ((ability == null) || ability.isDisabled() || ability.isClickDisabled()) {
			return 0;
		}
		if (ability instanceof AbilityBuilderActiveAbility) {
			final AbilityBuilderActiveAbility active = (AbilityBuilderActiveAbility) ability;
			final int orderId = active.isToggleOn() ? active.getOffOrderId() : active.getUICastOrderId();
			return (orderId != 0) ? orderId : active.getBaseOrderId();
		}
		if (ability instanceof GenericSingleIconActiveAbility) {
			return ((GenericSingleIconActiveAbility) ability).getBaseOrderId();
		}
		if (ability instanceof CAbilityColdArrows) {
			return OrderIds.coldarrowstarg;
		}
		if (ability instanceof CAbilityJass) {
			for (final COrderButton order : ((CAbilityJass) ability).getOrderButtons()) {
				if ((order.getContainerMenuOrderId() == 0) && !order.isHidden() && (order.getOrderId() != 0)) {
					return order.getOrderId();
				}
			}
		}
		return 0;
	}

	private boolean isActiveSkill(final CAbility ability) {
		if (ability == null) return false;
		if (ability instanceof AbilityBuilderActiveAbility || ability instanceof GenericSingleIconActiveAbility
				|| ability instanceof CAbilityColdArrows) return true;
		if (ability instanceof CAbilityJass) {
			for (final COrderButton button : ((CAbilityJass) ability).getOrderButtons()) {
				if (button.getOrderId() != 0 && !button.isHidden()) return true;
			}
		}
		return findCommandButton(ability.getHandleId()) != null;
	}

	private List<War3ID> orderedCombatSkills(final CUnit unit) {
		final CAbilityHero data = unit.getHeroData();
		final List<War3ID> order = this.combatSkillOrder.computeIfAbsent(data, ignored -> new ArrayList<>());
		// Successful learns are recorded by the simulation, including multiple orders in one tick.
		for (final CAbility ability : data.getLearnedHeroAbilities()) {
			if (isActiveSkill(ability) && !order.contains(ability.getAlias())) order.add(ability.getAlias());
		}
		for (final CAbility ability : unit.getAbilities()) {
			if (data.getSkillsAvailable().contains(ability.getAlias()) && isActiveSkill(ability)
					&& !order.contains(ability.getAlias())) order.add(ability.getAlias());
		}
		order.removeIf(id -> currentSkillAbility(unit, id) == null && data.getLearnedHeroAbilities().stream()
				.noneMatch(ability -> id.equals(ability.getAlias())));
		return order;
	}

	private CAbility currentSkillAbility(final CUnit unit, final War3ID id) {
		CAbility original = null;
		for (final CAbility ability : unit.getAbilities()) {
			if (id.equals(ability.getAlias())) {
				original = ability;
				if (!ability.isDisabled() && !ability.isClickDisabled()) return ability;
			}
		}
		final AbilityUI baseUi = this.ui.war3MapViewer.getAbilityDataUI().getUI(id);
		final IconUI base = baseUi == null ? null : baseUi.getOnIconUI(0);
		if (base == null) return original;
		CAbility replacement = null;
		for (final CAbility candidate : unit.getAbilities()) {
			if (candidate == original || candidate.isDisabled() || candidate.isClickDisabled()
					|| unit.getHeroData().getSkillsAvailable().contains(candidate.getAlias())
					|| !isActiveSkill(candidate)) continue;
			final AbilityUI candidateUi = this.ui.war3MapViewer.getAbilityDataUI().getUI(candidate.getAlias());
			final IconUI icon = candidateUi == null ? null : candidateUi.getOnIconUI(0);
			if (icon != null && base.getHotkey() != 0 && icon.getHotkey() == base.getHotkey()
					&& icon.getButtonPositionX() == base.getButtonPositionX()
					&& icon.getButtonPositionY() == base.getButtonPositionY()) {
				if (replacement != null) return original;
				replacement = candidate;
			}
		}
		return replacement == null ? original : replacement;
	}

	private int learningIndexForSlot(final CUnit unit, final int slot) {
		if (isCustomScheme() || unit == null || unit.getHeroData() == null || skillSubMenuOpen()) return -1;
		final List<War3ID> skills = orderedCombatSkills(unit);
		final int index = this.skillPage * activeSkillSlotCount() + slot;
		return index < skills.size() ? orderedHeroSkills(unit.getHeroData()).indexOf(skills.get(index)) : -1;
	}

	CommandCardIcon resolveSkillButton(final CUnit unit, final int slotIndex) {
		if ((unit == null) || (slotIndex < 0) || (slotIndex >= activeSkillSlotCount())) {
			return null;
		}
		if (isCustomScheme()) {
			if (this.ui.selectedUnit == null || this.ui.selectedUnit.getSimulationUnit() != unit) return null;
			final CommandCardIcon button = com.etheller.warsmash.input.touch.LolCommandGrid.current(this.ui.commandCard, slotIndex);
			return button != null && button.isVisible() ? button : null;
		}
		int index = (this.skillPage * activeSkillSlotCount()) + slotIndex;
		final CAbilityHero heroData = unit.getHeroData();
		if (!skillSubMenuOpen() && (heroData != null)) {
			final List<War3ID> ordered = orderedCombatSkills(unit);
			if (index < ordered.size()) {
				final CAbility ability = currentSkillAbility(unit, ordered.get(index));
				return ability == null ? null : findCommandButton(ability.getHandleId());
			}
			index -= ordered.size();
		}
		collectActiveUnitButtons(unit);
		return (index < this.visibleUnitButtons.size()) ? this.visibleUnitButtons.get(index) : null;
	}

	boolean isLolMode() { return this.lolMode; }

	private boolean isCustomScheme() { return this.lolMode; }

	private int activeSkillSlotCount() { return isCustomScheme() ? SKILL_SLOTS : RPG_SKILL_SLOTS; }

	private RpgHudLayout activeLayout() {
		final RtsOverlayState state = RtsOverlayState.get();
		return isCustomScheme() ? state.customRpgLayout() : state.rpgLayout();
	}

	private int skillPageCount(final CUnit unit) {
		if (isCustomScheme()) return 1;
		if (unit == null) {
			return 1;
		}
		collectActiveUnitButtons(unit);
		final CAbilityHero heroData = unit.getHeroData();
		final int heroSkills = !skillSubMenuOpen() && (heroData != null) ? orderedCombatSkills(unit).size() : 0;
		return Math.max(1, (heroSkills + this.visibleUnitButtons.size() + activeSkillSlotCount() - 1) / activeSkillSlotCount());
	}

	private void collectActiveUnitButtons(final CUnit unit) {
		this.visibleUnitButtons.clear();
		final CAbilityHero heroData = unit.getHeroData();
		final boolean subMenu = skillSubMenuOpen();
		for (int y = MeleeUI.COMMAND_CARD_HEIGHT - 1; y >= 0; y--) {
			for (int x = 0; x < MeleeUI.COMMAND_CARD_WIDTH; x++) {
				final CommandCardIcon btn = this.ui.commandCard[y][x];
				if ((btn == null) || (btn.getOrderId() == 0)) {
					continue;
				}
				final int oid = btn.getOrderId();
				if ((oid == OrderIds.move) || (oid == OrderIds.stop) || (oid == OrderIds.holdposition)
						|| (oid == OrderIds.attack) || (oid == OrderIds.patrol) || (oid == OrderIds.smart)
						|| (oid == OrderIds.skillmenu)) {
					continue;
				}
				if (!subMenu) {
					CAbility ability = null;
					for (final CAbility candidate : unit.getAbilities()) {
						if (candidate.getHandleId() == btn.getAbilityHandleId()) {
							ability = candidate;
							break;
						}
					}
					if ((ability == null) || (ability instanceof CAbilityMove) || (ability instanceof CAbilityAttack)
							|| (ability instanceof CAbilityInventory) || (ability instanceof CAbilityHero)
							|| ((heroData != null) && heroData.getSkillsAvailable().contains(ability.getAlias()))) {
						continue;
					}
					if (heroData != null) {
						boolean mapped = false;
						for (final War3ID id : orderedCombatSkills(unit)) {
							if (currentSkillAbility(unit, id) == ability) { mapped = true; break; }
						}
						if (mapped) continue;
					}
				}
				this.visibleUnitButtons.add(btn);
			}
		}
	}

	private CommandCardIcon findCommandButton(final int abilityHandleId) {
		for (int j = 0; j < MeleeUI.COMMAND_CARD_HEIGHT; j++) {
			for (int i = 0; i < MeleeUI.COMMAND_CARD_WIDTH; i++) {
				final CommandCardIcon btn = this.ui.commandCard[j][i];
				if ((btn != null) && ((btn.getOrderId() != 0) || btn.isMenuButton())
						&& (btn.getAbilityHandleId() == abilityHandleId)) {
					return btn;
				}
			}
		}
		return null;
	}

	private List<War3ID> orderedHeroSkills(final CAbilityHero heroData) {
		final Set<War3ID> raw = heroData.getSkillsAvailable();
		final List<War3ID> cached = this.orderedSkillCache.get(heroData);
		final Integer cachedSize = this.orderedSkillSourceSize.get(heroData);
		if ((cached != null) && (cachedSize != null) && (cachedSize.intValue() == raw.size()) && raw.containsAll(cached)) {
			return cached;
		}
		final List<War3ID> skills = new ArrayList<>(raw);
		final Map<War3ID, Integer> keys = new HashMap<>();
		for (int i = 0; i < skills.size(); i++) {
			final War3ID skill = skills.get(i);
			int key = 1000 + i;
			if (ATTRIBUTE_BONUS.equals(skill)) {
				key = 2000 + i;
			}
			else {
				final AbilityUI abilityUI = this.ui.war3MapViewer.getAbilityDataUI().getUI(skill);
				IconUI icon = abilityUI == null ? null : abilityUI.getLearnIconUI();
				if ((icon == null) && (abilityUI != null)) {
					icon = abilityUI.getOnIconUI(0);
				}
				if (icon != null) {
					final int bx = icon.getButtonPositionX();
					final int by = icon.getButtonPositionY();
					if ((bx >= 0) && (bx < MeleeUI.COMMAND_CARD_WIDTH) && (by >= 0)
							&& (by < MeleeUI.COMMAND_CARD_HEIGHT)) {
						key = (by * MeleeUI.COMMAND_CARD_WIDTH) + bx;
					}
				}
			}
			keys.put(skill, key);
		}
		skills.sort(Comparator.comparingInt(keys::get));
		this.orderedSkillCache.put(heroData, skills);
		this.orderedSkillSourceSize.put(heroData, raw.size());
		return skills;
	}

	private boolean canLearnSkill(final CUnit hero, final int index) {
		final CAbilityHero heroData = hero == null ? null : hero.getHeroData();
		if ((heroData == null) || (heroData.getSkillPoints() <= 0)) {
			return false;
		}
		final List<War3ID> skills = orderedHeroSkills(heroData);
		if ((index < 0) || (index >= skills.size())) {
			return false;
		}
		final War3ID skillId = skills.get(index);
		final CSimulation game = this.ui.war3MapViewer.simulation;
		final CAbilityType<?> type = game.getAbilityData().getAbilityType(skillId);
		if (type == null) return false;
		final BooleanAbilityActivationReceiver receiver = new BooleanAbilityActivationReceiver();
		heroData.checkCanUse(game, hero, hero.getPlayerIndex(), skillId.getValue(), false, receiver);
		return receiver.isOk();
	}

	private void learnHeroSkill(final int index) {
		final CUnit hero = controlledUnit();
		final CAbilityHero heroData = hero == null ? null : hero.getHeroData();
		if ((heroData == null) || (heroData.getSkillPoints() <= 0)) {
			return;
		}
		final List<War3ID> skills = orderedHeroSkills(heroData);
		if ((index < 0) || (index >= skills.size())) {
			return;
		}
		ensureCommandCardSyncedForUnit(hero);
		learnHeroSkill(hero, skills.get(index));
	}

	private void learnHeroSkill(final CUnit hero, final War3ID skill) {
		final CAbilityHero heroData = hero == null ? null : hero.getHeroData();
		if (heroData == null || heroData.getSkillPoints() <= 0 || skill == null) return;
		if (!canLearnSkill(hero, orderedHeroSkills(heroData).indexOf(skill))) {
			showToast("当前无法升级此技能");
			return;
		}
		ensureCommandCardSyncedForUnit(hero);
		this.ui.onClick(heroData.getHandleId(), skill.getValue(), false);
	}

	private Texture skillIconTexture(final CUnit hero, final int index) {
		final CAbilityHero heroData = hero.getHeroData();
		if (heroData == null) {
			return null;
		}
		final List<War3ID> skills = orderedCombatSkills(hero);
		if ((index < 0) || (index >= skills.size())) {
			return null;
		}
		final CAbility ability = currentSkillAbility(hero, skills.get(index));
		final AbilityUI abilityUI = this.ui.war3MapViewer.getAbilityDataUI().getUI(
				ability == null ? skills.get(index) : ability.getAlias());
		if (abilityUI == null) {
			return null;
		}
		IconUI icon = abilityUI.getOnIconUI(0);
		if (icon == null) {
			icon = abilityUI.getLearnIconUI();
		}
		return icon == null ? null : icon.getIcon();
	}

	private Texture unitIconTexture(final CUnit unit) {
		final UnitIconUI unitUI = this.ui.war3MapViewer.getAbilityDataUI().getUnitUI(unit.getTypeId());
		return unitUI == null ? null : unitUI.getIcon();
	}

	private final Set<War3ID> checkedItemIcons = new HashSet<>();
	private Texture itemIconTexture(final CItem item) {
		final ItemUI itemUI = this.ui.war3MapViewer.getAbilityDataUI().getItemUI(item.getTypeId());
		final Texture result = ((itemUI == null) || (itemUI.getIconUI() == null)) ? null : itemUI.getIconUI().getIcon();
		return result;
	}

	private String rawItemName(final CItem item) {
		final ItemUI itemUI = this.ui.war3MapViewer.getAbilityDataUI().getItemUI(item.getTypeId());
		return firstNonBlank(item.getNameOverride(), itemUI == null ? null : itemUI.getName());
	}

	private String itemName(final CItem item) {
		final String plainName = MeleeUIRpgShop.plain(rawItemName(item)).replace('\n', ' ');
		return plainName.isEmpty() ? "地面物品" : plainName;
	}

	private int countItems(final CUnit unit) {
		final CAbilityInventory inv = unit.getInventoryData();
		if (inv == null) {
			return 0;
		}
		int n = 0;
		for (int i = 0; i < ITEM_SLOTS; i++) {
			if (inv.getItemInSlot(i) != null) {
				n++;
			}
		}
		return n;
	}

	private float attackRangeOf(final CUnit unit) {
		if (unit.getCurrentAttacks().isEmpty()) {
			return 200f;
		}
		return unit.getCurrentAttacks().get(0).getRange();
	}

	private static float distSq(final CItem item, final CUnit unit) {
		final float dx = item.getX() - unit.getX();
		final float dy = item.getY() - unit.getY();
		return (dx * dx) + (dy * dy);
	}

	private static float clamp(final float v, final float min, final float max) {
		return Math.max(min, Math.min(max, v));
	}

	// ----------------------------------------------------------------------------------------------- draw primitives

	private void beginScreenOverlay(final SpriteBatch batch) {
		this.savedMatrix.set(batch.getProjectionMatrix());
		this.screenMatrix.setToOrtho2D(0, 0, this.layoutWidth, this.layoutHeight);
		batch.setProjectionMatrix(this.screenMatrix);
	}

	private void endScreenOverlay(final SpriteBatch batch) {
		batch.setColor(Color.WHITE);
		batch.setProjectionMatrix(this.savedMatrix);
	}

	void drawRoundIcon(final SpriteBatch batch, final Texture texture, final float cx, final float cy,
			final float radius, final float cooldown, final float r, final float g, final float b, final float a) {
		if (texture == null) {
			return;
		}
		final ShaderProgram shader = roundShader();
		if (shader == null) {
			final float sq = radius * 1.42f;
			batch.setColor(r, g, b, a);
			batch.draw(texture, cx - (sq * 0.5f), cy - (sq * 0.5f), sq, sq);
			return;
		}
		final float uvRadius = 0.5f - ICON_CROP;
		final float feather = Math.max(0.004f, (uvRadius * 1.5f) / Math.max(1f, radius));
		final ShaderProgram prev = batch.getShader();
		batch.setShader(shader);
		shader.setUniformf("u_circle", 0.5f, 0.5f, uvRadius, feather);
		shader.setUniformf("u_cooldown", cooldown);
		batch.setColor(r, g, b, a);
		batch.draw(texture, cx - radius, cy - radius, radius * 2f, radius * 2f, ICON_CROP, 1f - ICON_CROP,
				1f - ICON_CROP, ICON_CROP);
		batch.setShader(prev);
	}

	void drawRect(final SpriteBatch batch, final float x, final float y, final float w, final float h,
			final float r, final float g, final float b, final float a) {
		batch.setColor(r, g, b, a);
		batch.draw(this.pixel, x, y, w, h);
	}

	private float borderThickness() {
		return Math.max(1.5f, this.unit * 0.0028f);
	}

	/** A panel rounds by about a twelfth of the short side, so every container in the HUD shares one corner. */
	private float panelRadius(final Rect rect) {
		return Math.min(rect.h * 0.5f, Math.max(4f, this.unit * 0.013f));
	}

	/** A capsule: the ends are full half circles, which is what the top pills were always meant to be. */
	private float pillRadius(final Rect rect) {
		return rect.h * 0.5f;
	}

	private void fillRoundRect(final SpriteBatch batch, final float x, final float y, final float w, final float h,
			final float radius, final float r, final float g, final float b, final float a) {
		if ((w <= 0f) || (h <= 0f)) {
			return;
		}
		final float rad = Math.max(0f, Math.min(radius, Math.min(w, h) * 0.5f));
		batch.setColor(r, g, b, a);
		if ((rad < 0.75f) || (this.discTL == null)) {
			batch.draw(this.pixel, x, y, w, h);
			return;
		}
		final float corner = rad * CORNER_BLEED;
		final float bleed = corner - rad;
		batch.draw(this.pixel, x + rad, y, w - (rad * 2f), h);
		batch.draw(this.pixel, x, y + rad, rad, h - (rad * 2f));
		batch.draw(this.pixel, (x + w) - rad, y + rad, rad, h - (rad * 2f));
		batch.draw(this.discTL, x - bleed, (y + h) - rad, corner, corner);
		batch.draw(this.discTR, (x + w) - rad, (y + h) - rad, corner, corner);
		batch.draw(this.discBL, x - bleed, y - bleed, corner, corner);
		batch.draw(this.discBR, (x + w) - rad, y - bleed, corner, corner);
	}

	/** A hollow rounded frame, for the panels the game itself draws into and must stay visible through. */
	private void strokeRoundRect(final SpriteBatch batch, final float x, final float y, final float w, final float h,
			final float radius, final float t, final float r, final float g, final float b, final float a) {
		if ((w <= 0f) || (h <= 0f)) {
			return;
		}
		final float rad = Math.max(0f, Math.min(radius, Math.min(w, h) * 0.5f));
		if (rad < 0.75f) {
			drawRect(batch, x, y, w, t, r, g, b, a);
			drawRect(batch, x, (y + h) - t, w, t, r, g, b, a);
			drawRect(batch, x, y, t, h, r, g, b, a);
			drawRect(batch, (x + w) - t, y, t, h, r, g, b, a);
			return;
		}
		drawRect(batch, x + rad, y, w - (rad * 2f), t, r, g, b, a);
		drawRect(batch, x + rad, (y + h) - t, w - (rad * 2f), t, r, g, b, a);
		drawRect(batch, x, y + rad, t, h - (rad * 2f), r, g, b, a);
		drawRect(batch, (x + w) - t, y + rad, t, h - (rad * 2f), r, g, b, a);
		final float[][] corners = { { (x + w) - rad, y + rad, -90f }, { (x + w) - rad, (y + h) - rad, 0f },
				{ x + rad, (y + h) - rad, 90f }, { x + rad, y + rad, 180f } };
		final int steps = 6;
		final float cr = rad - (t * 0.5f);
		for (final float[] corner : corners) {
			for (int i = 0; i < steps; i++) {
				final float a0 = (float) Math.toRadians(corner[2] + ((90f * i) / steps));
				final float a1 = (float) Math.toRadians(corner[2] + ((90f * (i + 1)) / steps));
				drawSegment(batch, corner[0] + ((float) Math.cos(a0) * cr), corner[1] + ((float) Math.sin(a0) * cr),
						corner[0] + ((float) Math.cos(a1) * cr), corner[1] + ((float) Math.sin(a1) * cr), t, r, g, b,
						a);
			}
		}
	}

	void drawPanel(final SpriteBatch batch, final Rect rect, final float bgR, final float bgG, final float bgB,
			final float bgA, final float bdR, final float bdG, final float bdB, final float bdA) {
		drawTintedPanel(batch, rect, panelRadius(rect), bgR, bgG, bgB, bgA, bdR, bdG, bdB, bdA);
	}

	private void drawPill(final SpriteBatch batch, final Rect rect, final float bgR, final float bgG, final float bgB,
			final float bgA, final float bdR, final float bdG, final float bdB, final float bdA) {
		drawTintedPanel(batch, rect, pillRadius(rect), bgR, bgG, bgB, bgA, bdR, bdG, bdB, bdA);
	}

	/** Beveled black-gold panel with subtle drop shadow, metallic rim, and top specular sheen. */
	private void drawTintedPanel(final SpriteBatch batch, final Rect rect, final float radius, final float bgR,
			final float bgG, final float bgB, final float bgA, final float bdR, final float bdG, final float bdB,
			final float bdA) {
		final float t = borderThickness();
		final float shadow = Math.max(1.5f, this.unit * 0.0032f);
		fillRoundRect(batch, rect.x, rect.y - shadow, rect.w, rect.h, radius, 0f, 0f, 0f, 0.34f * bgA);
		fillRoundRect(batch, rect.x, rect.y, rect.w, rect.h, radius, bdR, bdG, bdB, bdA);
		fillRoundRect(batch, rect.x + t, rect.y + t, rect.w - (t * 2f), rect.h - (t * 2f), Math.max(0f, radius - t), bgR,
				bgG, bgB, bgA);
		final float insetX = Math.max(t * 2f, radius * 0.72f);
		if ((rect.w > (insetX * 2f)) && (rect.h > (t * 5f))) {
			drawRect(batch, rect.x + insetX, (rect.y + rect.h) - (t * 1.85f), rect.w - (insetX * 2f), t * 0.85f,
					Math.min(1f, bdR + 0.12f), Math.min(1f, bdG + 0.12f), Math.min(1f, bdB + 0.12f), 0.16f * bgA);
		}
	}

	private void drawPanelBorderOnly(final SpriteBatch batch, final Rect rect, final float r, final float g,
			final float b, final float a) {
		strokeRoundRect(batch, rect.x, rect.y, rect.w, rect.h, panelRadius(rect), borderThickness(), r, g, b, a);
	}

	void drawCircle(final SpriteBatch batch, final TextureRegion region, final float cx, final float cy,
			final float radius, final float r, final float g, final float b, final float a) {
		batch.setColor(r, g, b, a);
		batch.draw(region, cx - radius, cy - radius, radius * 2f, radius * 2f);
	}

	private void drawSegment(final SpriteBatch batch, final float x1, final float y1, final float x2, final float y2,
			final float thickness, final float r, final float g, final float b, final float a) {
		final float dx = x2 - x1;
		final float dy = y2 - y1;
		final float len = (float) Math.hypot(dx, dy);
		if (len < 0.5f) {
			return;
		}
		final float angle = (float) Math.toDegrees(Math.atan2(dy, dx));
		batch.setColor(r, g, b, a);
		batch.draw(this.pixel, x1, y1 - (thickness * 0.5f), 0f, thickness * 0.5f, len, thickness, 1f, 1f, angle);
	}

	private void drawChevron(final SpriteBatch batch, final float cx, final float cy, final float sz,
			final boolean pointingRight, final float r, final float g, final float b, final float a) {
		final float t = Math.max(1.5f, sz * 0.28f);
		if (pointingRight) {
			drawSegment(batch, cx - (sz * 0.45f), cy + (sz * 0.7f), cx + (sz * 0.45f), cy, t, r, g, b, a);
			drawSegment(batch, cx - (sz * 0.45f), cy - (sz * 0.7f), cx + (sz * 0.45f), cy, t, r, g, b, a);
		}
		else {
			drawSegment(batch, cx - (sz * 0.7f), cy + (sz * 0.35f), cx, cy - (sz * 0.45f), t, r, g, b, a);
			drawSegment(batch, cx + (sz * 0.7f), cy + (sz * 0.35f), cx, cy - (sz * 0.45f), t, r, g, b, a);
		}
	}

	private void drawSwordEmblem(final SpriteBatch batch, final float cx, final float cy, final float size,
			final float a) {
		final float blade = Math.max(2f, size * 0.16f);
		drawRect(batch, cx - (blade * 0.5f), cy - (size * 0.18f), blade, size * 0.85f, 0.96f, 0.94f, 0.88f, a);
		drawRect(batch, cx - (size * 0.38f), cy - (size * 0.24f), size * 0.76f, blade, 0.90f, 0.72f, 0.28f, a);
		drawRect(batch, cx - (blade * 0.5f), cy - (size * 0.62f), blade, size * 0.38f, 0.85f, 0.65f, 0.25f, a);
	}

	private void projectGround(final float wx, final float wy, final float[] out) {
		this.worldHeap[0] = wx;
		this.worldHeap[1] = wy;
		this.worldHeap[2] = this.ui.war3MapViewer.terrain.getGroundHeight(wx, wy) + 12f;
		this.ui.worldToScreen(this.worldHeap, this.screenHeap);
		out[0] = this.screenHeap[0];
		out[1] = this.layoutHeight - this.screenHeap[1];
	}

	private void drawGroundSegment(final SpriteBatch batch, final float wx1, final float wy1, final float wx2,
			final float wy2, final float thickness, final float r, final float g, final float b, final float a) {
		projectGround(wx1, wy1, this.ringHeapA);
		projectGround(wx2, wy2, this.ringHeapB);
		drawSegment(batch, this.ringHeapA[0], this.ringHeapA[1], this.ringHeapB[0], this.ringHeapB[1], thickness, r, g,
				b, a);
	}

	private void drawGroundRing(final SpriteBatch batch, final float wx, final float wy, final float radius,
			final float thickness, final float r, final float g, final float b, final float a) {
		if (!Float.isFinite(radius) || radius <= 0f || radius > 100000f) return;
		final int steps = 48;
		final float stepRad = (float) ((Math.PI * 2.0) / steps);
		projectGround(wx + radius, wy, this.ringHeapA);
		for (int i = 1; i <= steps; i++) {
			final float ang = i * stepRad;
			projectGround(wx + ((float) Math.cos(ang) * radius), wy + ((float) Math.sin(ang) * radius), this.ringHeapB);
			drawSegment(batch, this.ringHeapA[0], this.ringHeapA[1], this.ringHeapB[0], this.ringHeapB[1], thickness, r,
					g, b, a);
			this.ringHeapA[0] = this.ringHeapB[0];
			this.ringHeapA[1] = this.ringHeapB[1];
		}
	}

	float textWidth(final String text, final float targetHeight) {
		if ((this.font == null) || (text == null) || text.isEmpty()) {
			return 0f;
		}
		this.font.getData().setScale(Math.max(0.25f, targetHeight / this.fontCapHeight));
		this.glyphs.setText(this.font, text);
		final float measured = this.glyphs.width;
		this.font.getData().setScale(1f);
		return measured;
	}

	/** A dark plate behind a label that sits straight on an icon or on the map, so it stays readable. */
	private void drawLabelPlate(final SpriteBatch batch, final float cx, final float cy, final float w, final float h,
			final float a) {
		fillRoundRect(batch, cx - (w * 0.5f), cy - (h * 0.5f), w, h, h * 0.5f, 0f, 0f, 0f, 0.66f * a);
	}

	void drawPlatedText(final SpriteBatch batch, final String text, final float cx, final float cy,
			final float targetHeight, final float r, final float g, final float b, final float a) {
		if ((text == null) || text.isEmpty()) {
			return;
		}
		final float pad = this.unit * 0.007f;
		drawLabelPlate(batch, cx, cy, textWidth(text, targetHeight) + (pad * 2f), targetHeight * 1.6f, a);
		drawCenteredText(batch, text, cx, cy, targetHeight, r, g, b, a);
	}

	private void drawCenteredText(final SpriteBatch batch, final String text, final float cx, final float cy,
			final float targetHeight, final float r, final float g, final float b, final float a) {
		drawCenteredText(batch, text, cx, cy, targetHeight, Float.MAX_VALUE, r, g, b, a);
	}

	/**
	 * Draws a label exactly once, centred on (cx, cy).
	 *
	 * <p>
	 * This used to lay a second, offset black copy underneath the coloured one. On 14-20px glyphs whose strokes are only
	 * a pixel or two wide, that offset copy is not a shadow but a visibly separate second character, so every label in
	 * the HUD read as doubled. Legibility over bright ground now comes from {@link #drawPlatedText}, which puts a plate
	 * behind the label instead of a ghost inside it.
	 *
	 * <p>
	 * The font is also shrunk until the label fits {@code maxWidth}. Without that, a long hero name or a seven digit
	 * gold counter simply spills out of its panel and lands on top of the label beside it.
	 */
	void drawCenteredText(final SpriteBatch batch, final String text, final float cx, final float cy,
			final float targetHeight, final float maxWidth, final float r, final float g, final float b,
			final float a) {
		if ((this.font == null) || (text == null) || text.isEmpty()) {
			return;
		}
		float scale = Math.max(0.25f, targetHeight / this.fontCapHeight);
		this.font.getData().setScale(scale);
		// GlyphLayout captures the font colour when its runs are built, not when draw() is called.
		this.font.setColor(r, g, b, a);
		this.glyphs.setText(this.font, text);
		if ((this.glyphs.width > maxWidth) && (this.glyphs.width > 0f)) {
			scale = Math.max(0.25f, scale * (maxWidth / this.glyphs.width));
			this.font.getData().setScale(scale);
			this.glyphs.setText(this.font, text);
		}
		final float tx = cx - (this.glyphs.width * 0.5f);
		final float ty = cy + (this.glyphs.height * 0.5f);
		this.font.draw(batch, this.glyphs, tx, ty);
		this.font.getData().setScale(1f);
		this.font.setColor(Color.WHITE);
	}

	/** Centred in a rect, never wider than the rect minus {@code insetX} on each side. */
	void drawRectText(final SpriteBatch batch, final Rect rect, final String text, final float targetHeight,
			final float insetX, final float r, final float g, final float b, final float a) {
		drawCenteredText(batch, text, rect.cx(), rect.cy(), targetHeight, rect.w - (insetX * 2f), r, g, b, a);
	}

	BitmapFont shopFont() { return this.font; }
	float shopFontCapHeight() { return this.fontCapHeight; }

	boolean closeShop() {
		if (this.recallMenu.visible()) {
			this.recallMenu.dismiss();
			return true;
		}
		if (!isActive() || !this.shop.isOpen()) return false;
		this.shop.close();
		return true;
	}
}
