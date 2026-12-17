package com.etheller.warsmash.viewer5.handlers.w3x.ui;

import java.util.function.Supplier;
import com.etheller.warsmash.input.touch.ArenaSetting;
import com.etheller.warsmash.input.touch.ArenaSettings;
import com.etheller.warsmash.input.touch.PointerEvent;
import com.etheller.warsmash.input.touch.TouchHudGeometry;
import com.etheller.warsmash.parsers.fdf.frames.AbstractUIFrame;
import com.etheller.warsmash.viewer5.handlers.w3x.rendersim.RenderDestructable;
import com.etheller.warsmash.viewer5.handlers.w3x.simthread.ui.ArenaHudModel;
import com.etheller.warsmash.viewer5.handlers.w3x.simulation.CWidget;
import com.etheller.warsmash.viewer5.handlers.w3x.simulation.CWidgetFilterFunction;
import com.etheller.warsmash.viewer5.handlers.w3x.simulation.CDestructable;
import com.etheller.warsmash.viewer5.handlers.w3x.simulation.combat.CTargetType;
import com.etheller.warsmash.viewer5.handlers.w3x.simulation.combat.attacks.CUnitAttack;
import com.etheller.warsmash.viewer5.handlers.w3x.simulation.unit.CUnitTypeJass;
import com.etheller.warsmash.viewer5.handlers.w3x.simulation.abilities.CAbilityMove;
import java.io.IOException;
import java.io.InputStream;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.Comparator;
import java.util.Date;
import java.util.EnumSet;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ConcurrentLinkedQueue;
import java.util.function.Consumer;

import com.etheller.warsmash.launcher.ButtonFlash;
import com.etheller.warsmash.parsers.jass.ai.AITrace;
import com.etheller.warsmash.viewer5.Camera;
import com.etheller.warsmash.viewer5.handlers.w3x.replay.BugShot;
import com.etheller.warsmash.viewer5.handlers.w3x.replay.GameMarks;
import com.etheller.warsmash.viewer5.handlers.w3x.replay.GameReplays;
import com.etheller.warsmash.viewer5.handlers.w3x.replay.ReplayPlayback;
import com.etheller.warsmash.viewer5.handlers.w3x.replay.ReplayRecording;
import com.etheller.warsmash.viewer5.handlers.w3x.replay.ReplaySession;
import com.etheller.warsmash.viewer5.handlers.w3x.simulation.sound.CSoundMixer;
import com.etheller.warsmash.viewer5.handlers.w3x.simulation.trigger.enumtypes.CCameraField;
import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.Input;
import com.badlogic.gdx.audio.Music;
import com.badlogic.gdx.files.FileHandle;
import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.Pixmap;
import com.badlogic.gdx.graphics.Texture;
import com.badlogic.gdx.graphics.g2d.BitmapFont;
import com.badlogic.gdx.graphics.g2d.GlyphLayout;
import com.badlogic.gdx.graphics.g2d.SpriteBatch;
import com.badlogic.gdx.graphics.g2d.freetype.FreeTypeFontGenerator.FreeTypeFontParameter;
import com.badlogic.gdx.graphics.glutils.ShapeRenderer;
import com.badlogic.gdx.graphics.glutils.ShapeRenderer.ShapeType;
import com.badlogic.gdx.math.Rectangle;
import com.badlogic.gdx.math.Vector2;
import com.badlogic.gdx.math.Vector3;
import com.badlogic.gdx.utils.TimeUtils;
import com.badlogic.gdx.utils.viewport.ExtendViewport;
import com.etheller.warsmash.viewer5.handlers.w3x.ui.command.FocusableFrame;
import com.etheller.warsmash.viewer5.handlers.w3x.simulation.campaign.CSaveStorage;
import com.etheller.interpreter.ast.scope.GlobalScope;
import com.etheller.warsmash.input.touch.PointKind;
import com.etheller.warsmash.input.touch.TouchInputRouter;
import com.etheller.warsmash.input.touch.TouchLayout;
import com.etheller.warsmash.input.touch.VirtualCursor;
import com.etheller.warsmash.datasources.DataSource;
import com.etheller.warsmash.parsers.fdf.FrameTemplatePrefetch;
import com.etheller.warsmash.parsers.fdf.GameUI;
import com.etheller.warsmash.parsers.fdf.datamodel.FrameTemplateEnvironment;
import com.etheller.warsmash.parsers.fdf.datamodel.BackdropCornerFlags;
import com.etheller.warsmash.parsers.fdf.datamodel.FramePoint;
import com.etheller.warsmash.parsers.fdf.datamodel.Vector4Definition;
import com.etheller.warsmash.parsers.fdf.frames.AbstractRenderableFrame;
import com.etheller.warsmash.parsers.fdf.frames.BackdropFrame;
import com.etheller.warsmash.parsers.fdf.frames.ColorCodedText;
import com.etheller.warsmash.parsers.fdf.frames.FadingSpriteBatch;
import com.etheller.warsmash.parsers.fdf.frames.SetPoint;
import com.etheller.warsmash.parsers.fdf.frames.SimpleButtonFrame;
import com.etheller.warsmash.parsers.fdf.frames.SimpleFrame;
import com.etheller.warsmash.parsers.fdf.frames.SimpleStatusBarFrame;
import com.etheller.warsmash.parsers.fdf.frames.SpriteFrame;
import com.etheller.warsmash.parsers.fdf.frames.StringFrame;
import com.etheller.warsmash.parsers.fdf.frames.UIFrame;
import com.etheller.warsmash.parsers.jass.OsKeys;
import com.etheller.warsmash.parsers.jass.Jass2.RootFrameListener;
import com.etheller.warsmash.units.DataTable;
import com.etheller.warsmash.util.ImageUtils;
import com.etheller.warsmash.lan.LanPlay;
import com.etheller.warsmash.lan.LockstepTurnManager;
import com.etheller.warsmash.lan.ui.LanOverlay;
import net.warsmash.lan.protocol.LanProtocol;
import com.etheller.warsmash.util.Log;
import com.etheller.warsmash.util.PerfStats;
import com.etheller.warsmash.util.StringBundle;
import com.etheller.warsmash.util.War3ID;
import com.etheller.warsmash.util.WarsmashConstants;
import com.etheller.warsmash.viewer5.Scene;
import com.etheller.warsmash.viewer5.handlers.mdx.MdxComplexInstance;
import com.etheller.warsmash.viewer5.handlers.w3x.SplatModel;
import com.etheller.warsmash.viewer5.handlers.w3x.SplatModel.SplatMover;
import com.etheller.warsmash.viewer5.handlers.w3x.TextTag;
import com.etheller.warsmash.viewer5.handlers.w3x.UnitSound;
import com.etheller.warsmash.viewer5.handlers.w3x.ScriptUiState;
import com.etheller.warsmash.viewer5.handlers.w3x.War3MapViewer;
import com.etheller.warsmash.viewer5.handlers.w3x.camera.CameraPreset;
import com.etheller.warsmash.viewer5.handlers.w3x.camera.CameraRates;
import com.etheller.warsmash.viewer5.handlers.w3x.camera.GameCameraManager;
import com.etheller.warsmash.viewer5.handlers.w3x.rendersim.ability.UnitIconUI;
import com.etheller.warsmash.viewer5.handlers.w3x.rendersim.RenderItem;
import com.etheller.warsmash.viewer5.handlers.w3x.rendersim.RenderUnit;
import com.etheller.warsmash.viewer5.handlers.w3x.rendersim.RenderWidget;
import com.etheller.warsmash.viewer5.handlers.w3x.rendersim.commandbuttons.CommandButtonListener;
import com.etheller.warsmash.viewer5.handlers.w3x.save.SavedInterfaceState;
import com.etheller.warsmash.viewer5.handlers.w3x.simulation.CItem;
import com.etheller.warsmash.viewer5.handlers.w3x.simulation.CPlayerStateListener;
import com.etheller.warsmash.viewer5.handlers.w3x.simulation.CUnit;
import com.etheller.warsmash.viewer5.handlers.w3x.simulation.CSimulation;
import com.etheller.warsmash.viewer5.handlers.w3x.simulation.abilities.CAbilityAttack;
import com.etheller.warsmash.viewer5.handlers.w3x.simulation.orders.OrderIds;
import com.etheller.warsmash.viewer5.handlers.w3x.simulation.util.CWidgetAbilityTargetCheckReceiver;
import com.etheller.warsmash.viewer5.handlers.w3x.simulation.campaign.CLeaderboard;
import com.etheller.warsmash.viewer5.handlers.w3x.simulation.campaign.CMultiboard;
import com.etheller.warsmash.viewer5.handlers.w3x.simulation.CUnitEnumFunction;
import com.etheller.warsmash.viewer5.handlers.w3x.simulation.CUnitStateListener;
import com.etheller.warsmash.viewer5.handlers.w3x.simulation.abilities.CAbilityView;
import com.etheller.warsmash.viewer5.handlers.w3x.simulation.players.CAllianceType;
import com.etheller.warsmash.viewer5.handlers.w3x.simulation.players.CPlayer;
import com.etheller.warsmash.viewer5.handlers.w3x.simulation.players.CPlayerColor;
import com.etheller.warsmash.viewer5.handlers.w3x.simulation.players.CPlayerCommandHost;
import com.etheller.warsmash.viewer5.handlers.w3x.simulation.players.CPlayerUnitOrderListener;
import com.etheller.warsmash.viewer5.handlers.w3x.simulation.players.CRace;
import com.etheller.warsmash.viewer5.handlers.w3x.simulation.players.CRaceManagerEntry;
import com.etheller.warsmash.viewer5.handlers.w3x.simulation.trigger.enumtypes.CPlayerSlotState;
import com.etheller.warsmash.viewer5.handlers.w3x.simulation.timers.CTimer;
import com.etheller.warsmash.viewer5.handlers.w3x.simulation.trigger.JassGameEventsWar3;
import com.etheller.warsmash.viewer5.handlers.w3x.simulation.util.MeleeUIAbilityActivationReceiver;
import com.etheller.warsmash.viewer5.handlers.w3x.ui.command.ClickableActionFrame;
import com.etheller.warsmash.viewer5.handlers.w3x.ui.command.ClickableFrame;
import com.etheller.warsmash.viewer5.handlers.w3x.ui.command.CommandCardCommandListener;
import com.etheller.warsmash.input.touch.RtsOverlayState;
import com.etheller.warsmash.viewer5.handlers.w3x.ui.command.CommandErrorListener;
import com.etheller.warsmash.viewer5.handlers.w3x.ui.command.QueueIconListener;
import com.etheller.warsmash.viewer5.handlers.w3x.ui.dialog.CScriptDialog;
import com.etheller.warsmash.viewer5.handlers.w3x.ui.dialog.CScriptDialogButton;
import com.etheller.warsmash.viewer5.handlers.w3x.ui.replay.ReplayPanel;
import com.etheller.warsmash.viewer5.handlers.w3x.ui.dialog.CTimerDialog;
import com.etheller.warsmash.viewer5.handlers.w3x.simthread.LocalUiLink;
import com.etheller.warsmash.viewer5.handlers.w3x.simthread.OncePerStep;
import com.etheller.warsmash.viewer5.handlers.w3x.simthread.RenderEvent;
import com.etheller.warsmash.viewer5.handlers.w3x.simthread.SimThreadGuard;

public class MeleeUI implements CUnitStateListener, CommandButtonListener, CommandCardCommandListener,
		QueueIconListener, CommandErrorListener, CPlayerStateListener, WarsmashUI, WarsmashToggleableUI,
		War3MapViewer.InterfaceStateKeeper {
	private final PerfIndicator perfIndicator = new PerfIndicator();
	private static final float PANEL_TIP_REFRESH_PERIOD = 0.25f;
	private static final float CLASSIC_CONSOLE_BACKDROP_HEIGHT = 0.13f;
	/**
	 * Floating text: the font size and the line spacing for a text tag height of 1, and the width lines wrap at. The
	 * glyphs are drawn smaller than the lines are apart.
	 */
	private static final float TEXT_TAG_FONT_SIZE_PER_HEIGHT = 0.55f;
	private static final float TEXT_TAG_LINE_SPACING_PER_HEIGHT = 0.61f;
	private static final float TEXT_TAG_WRAP_WIDTH = 0.2f;
	/** The black shadow under floating text: two pixels right and one down on a screen 900 pixels high. */
	private static final float TEXT_TAG_SHADOW_OFFSET_X = 0.6f * 2 / 900;
	private static final float TEXT_TAG_SHADOW_OFFSET_Y = 0.6f / 900;
	static final float CHAT_MESSAGE_SECONDS = 10;
	static final String BUILDING_PATHING_PREVIEW_KEY = "buildingPathingPreview";
	public static final float DEFAULT_COMMAND_CARD_ICON_WIDTH = 0.039f;
	public static final float DEFAULT_INVENTORY_ICON_WIDTH = 0.03125f;
	static final int COMMAND_CARD_WIDTH = 4;
	static final int COMMAND_CARD_HEIGHT = 3;
	static final int INVENTORY_HEIGHT = 3;

	static final Vector2 screenCoordsVector = new Vector2();
	static final Vector3 clickLocationTemp = new Vector3();
	static final int BUFF_DISPLAY_MAX = 10;
	final MeleeUICommands commands = new MeleeUICommands(this);
	final MeleeUIInfoPanel infoPanel = new MeleeUIInfoPanel(this);
	final MeleeUITooltips tooltips = new MeleeUITooltips(this);
	final MeleeUIInput input = new MeleeUIInput(this);
	MeleeUIRpg rpg;
	private final RpgControlAdapter rpgAdapter = new RpgControlAdapter(this);

	@Override
	public void controlSchemeChanged(final com.etheller.warsmash.input.touch.ControlScheme scheme) {
		if (!TouchInputRouter.isHeroArenaActive()) {
			closeArenaControls();
		}
		this.rpgAdapter.changeScheme(scheme);
	}

	void resetMobileLayout() {
		this.mobileLayout = false;
		this.mobileConsoleHidden = false;
		this.cinematics.refreshInterfaceVisibility();
	}

	private boolean mobileControlsActive() {
		return (this.rpg != null) && this.rpg.isActive();
	}
	/** The mobile controls' layout (world on the whole screen) and whether they hide the console now. */
	/** The pointer id the mouse uses for the mobile controls; touches have their own, 0 and up. */
	static final int MOUSE_POINTER = -1;

	boolean isMobileLayout() {
		return this.mobileLayout;
	}
	private boolean mobileLayout;
	boolean mobileConsoleHidden;
	/** Where the console had the minimap before the mobile controls moved it; null while it is there. */
	private com.badlogic.gdx.math.Rectangle consoleMinimapArea;

	/** Puts the minimap at a screen rectangle (pixels, y up), as the mobile controls lay it out. */
	void placeMinimapOnScreen(final float x, final float yUp, final float width, final float height) {
		if (this.consoleMinimapArea == null) {
			this.consoleMinimapArea = this.meleeUIMinimap.getDisplayArea();
		}
		final int screenHeight = Gdx.graphics.getHeight();
		final com.badlogic.gdx.math.Vector2 low = this.uiViewport
				.unproject(new com.badlogic.gdx.math.Vector2(x, screenHeight - yUp));
		final com.badlogic.gdx.math.Vector2 high = this.uiViewport
				.unproject(new com.badlogic.gdx.math.Vector2(x + width, screenHeight - (yUp + height)));
		this.meleeUIMinimap.setDisplayArea(new com.badlogic.gdx.math.Rectangle(Math.min(low.x, high.x),
				Math.min(low.y, high.y), Math.abs(high.x - low.x), Math.abs(high.y - low.y)));
	}

	/** Gives the console its minimap back where it was. */
	void restoreMinimapArea() {
		if (this.consoleMinimapArea != null) {
			this.meleeUIMinimap.setDisplayArea(this.consoleMinimapArea);
			this.consoleMinimapArea = null;
		}
	}
	final MeleeUIControlGroups groups = new MeleeUIControlGroups(this);
	private HudLayoutEditor layoutEditor;
	final MeleeUIMenus menus = new MeleeUIMenus(this);
	final MeleeUIMessages messages = new MeleeUIMessages(this);
	/** The clock's housing in the 0.8 by 0.6 design: half its width and its height under the top. */
	private static final float CLOCK_HALF_WIDTH = 0.045f;
	private static final float CLOCK_HEIGHT = 0.048f;
	final MeleeUIMultiboard multiboard = new MeleeUIMultiboard(this);
	final MeleeUITeamResources teamResources = new MeleeUITeamResources(this);
	final MeleeUIMinimapPanel minimapPanel = new MeleeUIMinimapPanel(this);
	final MeleeUICinematics cinematics = new MeleeUICinematics(this);
	private PortraitLipSync lipSync;
	final MeleeUIOriginFrames originFrames = new MeleeUIOriginFrames(this);
	FrameEventSink frameEvents;
	/** The frame templates of the interface; they are read ahead while the map loads. */
	public static final String FRAME_DEF_TOC = "UI\\FrameDef\\FrameDef.toc";
	public static final String SMASH_FRAME_DEF_TOC = "UI\\FrameDef\\SmashFrameDef.toc";

	final DataSource dataSource;
	final ExtendViewport uiViewport;
	final Scene uiScene;
	final Scene portraitScene;
	final GameCameraManager cameraManager;
	final War3MapViewer war3MapViewer;
	private final RootFrameListener rootFrameListener;
	GameUI rootFrame;
	UIFrame consoleUI;
	UIFrame resourceBar;
	StringFrame resourceBarGoldText;
	StringFrame resourceBarLumberText;
	StringFrame resourceBarSupplyText;
	StringFrame resourceBarUpkeepText;
	SpriteFrame timeIndicator;
	StringFrame unitLifeText;
	StringFrame unitManaText;
	MeleeUIInfoPanel.Portrait portrait;
	final Rectangle tempRect = new Rectangle();
	private final Rectangle touchScrollRect = new Rectangle();

	// tooltip
	UIFrame tooltipFrame;

	// hovertip
	UIFrame hovertipFrame;
	StringFrame hovertipText;

	SimpleFrame simpleInfoPanelUnitDetail;
	StringFrame simpleNameValue;
	StringFrame simpleClassValue;
	StringFrame simpleBuildingActionLabel;
	SimpleStatusBarFrame simpleBuildTimeIndicator;
	SimpleStatusBarFrame simpleHeroLevelBar;
	SimpleStatusBarFrame simpleProgressIndicator;

	final BuffBarIcon[] buffBarIcons = new BuffBarIcon[BUFF_DISPLAY_MAX];
	int currentBuffBarIconIndex = 0;

	UIFrame simpleInfoPanelBuildingDetail;
	StringFrame simpleBuildingNameValue;
	StringFrame simpleBuildingBuildingActionLabel;
	SimpleStatusBarFrame simpleBuildingBuildTimeIndicator;
	final QueueIcon[] queueIconFrames = new QueueIcon[WarsmashConstants.BUILD_QUEUE_SIZE];
	QueueIcon selectWorkerInsideFrame;
	final UIFrame[] selectedUnitHighlightBackdrop = new UIFrame[WarsmashConstants.MAX_SELECTION_SIZE];
	final MultiSelectionIcon[] selectedUnitFrames = new MultiSelectionIcon[WarsmashConstants.MAX_SELECTION_SIZE];
	HeroBarIcon idleWorkerIcon;
	SimpleFrame heroBar;
	boolean userUIEnabled = true;
	final CineFilter cineFilter = new CineFilter();
	final List<CUnit> idleWorkers = new ArrayList<>();

	UIFrame attack1Icon;
	StringFrame attack1InfoPanelIconLevel;
	UIFrame attack2Icon;
	StringFrame attack2InfoPanelIconLevel;
	UIFrame armorIcon;
	StringFrame armorInfoPanelIconLevel;
	UIFrame rankIcon;
	UIFrame foodIcon;

	UIFrame heroInfoPanel;

	SimpleFrame inventoryBarFrame;
	StringFrame inventoryTitleFrame;
	final int inventoryWidth;
	final CommandCardIcon[][] inventoryIcons;
	Texture consoleInventoryNoCapacityTexture;

	final CommandCardIcon[][] commandCard = new CommandCardIcon[COMMAND_CARD_HEIGHT][COMMAND_CARD_WIDTH];

	RenderUnit selectedUnit;
	final List<Integer> subMenuOrderIdStack = new ArrayList<>();

	UIFrame inventoryCover;
	SpriteFrame cursorFrame;
	private Scene cursorScene;
	private boolean cursorHiddenForFinger;
	MeleeUIMinimap meleeUIMinimap;
	private MinimapLayerFrame minimapLayer;
	/**
	 * The multiboard, the leaderboard and the timer dialogs go under it, so the frames a map makes are always drawn
	 * over them whenever made. A deliberate choice: Reforged keeps creation order there, and a scoreboard made after a
	 * map's window covers that window.
	 */
	private UIFrame boardLayer;
	MeleeAllianceDialog allianceDialog;
	MeleeQuestDialog questDialog;
	MeleeChat chat;
	MeleeMessageLog messageLog;
	float questButtonFlashTime = ButtonFlash.OFF;
	MeleeScoreScreen scoreScreen;
	final CPlayerUnitOrderListener unitOrderListener;
	private final CPlayerUnitOrderListener minionOrders;
	CAbilityView activeCommand;
	int activeCommandOrderId;
	RenderUnit activeCommandUnit;
	MdxComplexInstance cursorModelInstance = null;
	MdxComplexInstance rallyPointInstance = null;
	Pixmap cursorModelUnderneathPathingRedGreenPixmap;
	Texture cursorModelUnderneathPathingRedGreenPixmapTexture;
	SplatModel cursorModelUnderneathPathingRedGreenSplatModel;
	SplatMover placementCursor = null;

	int selectedSoundCount = 0;

	// TODO these corrections are used for old hardcoded UI stuff, we should
	// probably remove them later
	final float widthRatioCorrection;
	final float heightRatioCorrection;
	ClickableFrame mouseDownUIFrame;
	ClickableFrame mouseOverUIFrame;
	SimpleFrame smashSimpleInfoPanel;
	final CPlayer localPlayer;
	MeleeUIAbilityActivationReceiver meleeUIAbilityActivationReceiver;
	List<RenderUnit> selectedUnits = Collections.emptyList();
	final List<List<RenderUnit>> controlGroups = new ArrayList<>();
	Set<RenderUnit> dragSelectPreviewUnits = new HashSet<>();
	private Set<RenderUnit> dragSelectPreviewUnitsUpcoming = new HashSet<>();
	private final Consumer<RenderUnit> dragSelectPreviewEnum = new Consumer<RenderUnit>() {
		@Override
		public void accept(final RenderUnit renderUnit) {
			final UnitFrameView view = MeleeUI.this.unitView;
			if (view.unit(renderUnit) && !view.isDead() && view.isSelectableByLocal()
					&& MeleeUI.this.dragSelectPreviewUnitsUpcoming.add(renderUnit)) {
				if (!view.isInvulnerable()) {
					MeleeUI.this.tooltips.positionUnitBars(renderUnit);
				}
				if (!MeleeUI.this.dragSelectPreviewUnits.contains(renderUnit) && isSelectionOn(DRAG_SELECT_UI_OFF)) {
					MeleeUI.this.war3MapViewer.showUnitMouseOverHighlight(renderUnit);
				}
			}
		}
	};
	private final int[] controlGroupBarSizes = new int[ControlGroupBar.SLOT_COUNT];
	private final Texture[] controlGroupBarIcons = new Texture[ControlGroupBar.SLOT_COUNT];
	// The Hero Arena scheme's bar of both teams' heroes and the ring under the left thumb, made on first use.
	private final HeroArenaRoster arenaRoster = new HeroArenaRoster();
	private HeroArenaBar arenaBar;
	private ThumbRingView ringView;
	private ArenaSkin arenaSkin;
	private HeroStick stick;
	private List<StickUnit> stickUnits = Collections.emptyList();
	private float stickAnchorX;
	private float stickAnchorY;
	private volatile CUnit arenaChosenHero;
	private RenderUnit arenaCheckedSelection;
	/** The chosen hero that was seen dead and has not yet come back. */
	private CUnit arenaDeadHero;
	private final ArenaHeroPick.Heroes<CUnit> arenaHeroCheck = new ArenaHeroPick.Heroes<CUnit>() {
		@Override
		public boolean counts(final CUnit hero) {
			return !hero.isIllusion() && !hero.isHideHeroBar() && (hero.getHeroData() != null);
		}

		@Override
		public boolean dead(final CUnit hero) {
			return hero.isDead();
		}
	};
	private int arenaHeldSlot = -1;
	private final float[] ringBounds = new float[4];
	private final float[] ringFingerPoint = new float[2];
	private ConsoleSideFill consoleSideFill;
	private final float[] heroDirection = new float[2];
	private float heroScreenX;
	private float heroScreenY;
	private boolean heroAway;
	/** The Hero Arena camera keeps to the hero since the player last acted with it, until a swipe moves it away. */
	boolean arenaFollow;
	/** The unit the Hero Arena camera follows now; a different one means the selection moved. */
	private int arenaFollowedHandle;
	/** The follow was asked for since it last looked, so that it goes on to a different unit instead of stopping. */
	private boolean arenaFollowAsked;
	private SetPoint hovertipSetPoint;
	private final Rectangle hovertipClipTemp = new Rectangle();
	private final Rectangle topHudTemp = new Rectangle();
	private UIFrame hovertipSetPointFrame;
	private final FreeTypeFontParameter textTagFontParam = new FreeTypeFontParameter();
	private final Color textTagShadowColor = new Color(0, 0, 0, 1);
	private final Color textTagDrawColor = new Color();
	CItem draggingItem;
	SimpleButtonFrame questsButton;
	private final Runnable exitGameRunnable;
	private boolean resultShownOutside;
	SimpleFrame smashEscMenu;
	MeleeGameMenu gameMenu;
	private String mapMusicField;
	private boolean mapMusicRandom;
	private int mapMusicIndex;
	private String playingMusicField;
	boolean menuFocusFromTouch;
	Runnable openMenuAction;
	FocusableFrame menuFocus;
	/** The text box of a map's own interface that holds the typed keys while the game menu is not up. */
	FocusableFrame scriptFocus;
	private UIFrame[] modalFrames;
	private boolean[] modalFramesShown;
	RenderWidget mouseOverUnit;
	final Vector3 lastMouseDragStart = new Vector3();
	final Vector3 lastMouseDragCameraTargetStart = new Vector3();
	final Vector3 lastMouseClickLocation = new Vector3();

	final List<SimpleStatusBarFrame> hpBarFrames = new ArrayList<>();
	int hpBarFrameIndex = 0;
	int heroBarIndex = 0;
	/** Whether this frame's bars of the unit under the mouse were drawn. */
	boolean mouseOverBarsShown;
	boolean allowDrag;
	String[] includeFrames;
	String[] ignoreFrames;
	private final ShapeRenderer shapeRenderer = new ShapeRenderer();
	int draggingMouseButton;
	MusicPlayer musicPlayer;
	private int shownButtonEffectsVersion;
	final List<CTimerDialog> timerDialogs = new ArrayList<>();
	final List<CScriptDialog> scriptDialogs = new ArrayList<>();
	int lastScriptDialogShown;
	/** The dialog shown last; the only one that can be on the screen. */
	CScriptDialog pausingScriptDialog;
	static final int SCRIPT_DIALOG_PAUSE_STEPS = 3;
	private int simulationDrivenDepth;
	/** How many moments the player marked in this game. */
	private int markedMoments;
	/** Capture a Bug asked for a screenshot of the next frame drawn. */
	private boolean bugShotWanted;
	private final CPlayerCommandHost commandHost = new CPlayerCommandHost() {
		@Override
		public void clickDialogButton(final int playerIndex, final int dialogHandleId, final int buttonHandleId) {
			// By handle id: the list of dialogs changes order when a script clears one.
			for (final CScriptDialog dialog : MeleeUI.this.scriptDialogs) {
				if (dialog.getHandleId() == dialogHandleId) {
					for (final CScriptDialogButton button : dialog.getButtons()) {
						if (button.getHandleId() == buttonHandleId) {
							runSimulationDriven(() -> button.click(dialog, MeleeUI.this.war3MapViewer.simulation.getPlayer(playerIndex), playerIndex == MeleeUI.this.war3MapViewer.getLocalPlayerIndex()));
							return;
						}
					}
					return;
				}
			}
		}

		@Override
		public void chatMessage(final int playerIndex, final int recipient, final int recipientPlayerIndex,
				final String message) {
			receivedChat(playerIndex, recipient, recipientPlayerIndex, message);
		}

		@Override
		public void setGamePaused(final int playerIndex, final boolean paused) {
			final War3MapViewer viewer = MeleeUI.this.war3MapViewer;
			final boolean lan = viewer.isLanGame();
			int remaining = -1;
			// A referee pauses from the seat nobody plays, and as often as it likes.
			final boolean referee = lan && viewer.simulation.getPlayer(playerIndex)
					.getSlotState() != CPlayerSlotState.PLAYING;
			final String who = referee ? MeleeUI.this.rootFrame.smashString("SMASH_A_REFEREE", "A referee")
					: viewer.simulation.getPlayer(playerIndex).getName();
			if (lan && paused && !referee) {
				// Counted from the commands every machine gets, so every machine refuses the same pauses.
				if (viewer.isGamePaused(War3MapViewer.PauseSource.PLAYER)) {
					return;
				}
				final int used = MeleeUI.this.pausesUsed.merge(playerIndex, 1, Integer::sum);
				if (used > LanPlay.PAUSES_PER_PLAYER) {
					MeleeUI.this.pausesUsed.put(playerIndex, LanPlay.PAUSES_PER_PLAYER);
					Log.warn("LAN: " + viewer.simulation.getPlayer(playerIndex).getName() + " has no pauses left");
					if (playerIndex == viewer.getLocalPlayerIndex()) {
						MeleeUI.this.messages.displayTimedText(0, 0, 5,
								MeleeUI.this.rootFrame.smashString("SMASH_NO_PAUSES_LEFT", "You have no pauses left."));
					}
					return;
				}
				remaining = LanPlay.PAUSES_PER_PLAYER - used;
			}
			viewer.setGamePaused(War3MapViewer.PauseSource.PLAYER, paused);
			if (paused) {
				String text = MeleeUI.this.rootFrame.getTemplates().getDecoratedString("PAUSE_GAME_NOTIFY_NO_TIMEOUT")
						.replace("%s", who);
				if (remaining >= 0) {
					text += " (" + String.format(Locale.ROOT, remaining == 1
							? MeleeUI.this.rootFrame.smashString("SMASH_PAUSE_REMAINING", "%d pause remaining")
							: MeleeUI.this.rootFrame.smashString("SMASH_PAUSES_REMAINING", "%d pauses remaining"),
							remaining) + ")";
					Log.warn("LAN: " + who + " paused the game, " + remaining + " pauses remaining");
				}
				MeleeUI.this.messages.displayTimedText(0, 0, 10, text);
			}
			else if (lan) {
				Log.warn("LAN: " + who + " resumed the game");
			}
		}

		@Override
		public void minimapSignal(final int playerIndex, final float x, final float y) {
			// The sender's own signal is already shown when it was sent.
			if ((playerIndex != MeleeUI.this.war3MapViewer.getLocalPlayerIndex())
					&& MeleeUI.this.war3MapViewer.simulation.getPlayer(playerIndex)
							.hasAlliance(MeleeUI.this.war3MapViewer.getLocalPlayerIndex(), CAllianceType.PASSIVE)) {
				MeleeUI.this.minimapPanel.showMinimapSignal(playerIndex, x, y);
			}
		}
	};
	/** Interface commands finish on the render thread before the simulation resumes. */
	private CPlayerCommandHost onRenderThread(final CPlayerCommandHost host) {
		final War3MapViewer viewer = this.war3MapViewer;
		return new CPlayerCommandHost() {
			@Override
			public void chatMessage(final int playerIndex, final int recipient, final int recipientPlayerIndex,
					final String message) {
				viewer.onRenderThread(() -> host.chatMessage(playerIndex, recipient, recipientPlayerIndex, message));
			}

			@Override
			public void clickDialogButton(final int playerIndex, final int dialogHandleId,
					final int buttonHandleId) {
				viewer.onRenderThread(() -> host.clickDialogButton(playerIndex, dialogHandleId, buttonHandleId));
			}

			@Override
			public void setGamePaused(final int playerIndex, final boolean paused) {
				viewer.onRenderThread(() -> host.setGamePaused(playerIndex, paused));
			}

			@Override
			public void minimapSignal(final int playerIndex, final float x, final float y) {
				viewer.onRenderThread(() -> host.minimapSignal(playerIndex, x, y));
			}
		};
	}

	/** Pauses each player of a LAN game has used. */
	private final Map<Integer, Integer> pausesUsed = new HashMap<>();
	private LanOverlay lanOverlay;
	int leaderboardSlot = -1;
	private final DataTable musicSLK;

	public int[][] commandCardGridHotkeys = { { Input.Keys.Q, Input.Keys.W, Input.Keys.E, Input.Keys.R },
			{ Input.Keys.A, Input.Keys.S, Input.Keys.D, Input.Keys.F },
			{ Input.Keys.Z, Input.Keys.X, Input.Keys.C, Input.Keys.V } };
	float simpleProgressIndicatorDurationRemaining;
	float simpleProgressIndicatorDurationMax;

	private boolean showing;
	UIFrame upperButtonBar;
	UIFrame cinematicPanel;
	UIFrame minimapButtonBar;
	boolean minimapSignalTargeting;
	final java.util.Map<UIFrame, Integer> timerDialogSlots = new java.util.IdentityHashMap<>();
	int hoveredPanelTip = -1;
	/** Where the mouse rests outside the clickable frames, in UI coordinates; NaN when nowhere. */
	float panelTipX = Float.NaN;
	float panelTipY;
	private float panelTipRefreshTime;
	UIFrame simpleInfoPanelItemDetail;
	StringFrame simpleItemNameValue;
	StringFrame simpleItemDescriptionValue;
	UIFrame simpleInfoPanelDestructableDetail;
	StringFrame simpleDestructableNameValue;
	SimpleFrame smashCommandButtons;
	/** A replay's panel in the command card's place; null in a game that is played. */
	ReplayPanel replayPanel;
	/** The game is played with the Reforged skin (the launcher's), which a replay's panel follows. */
	private boolean reforgedSkin;
	boolean userControlEnabled = true;
	private boolean scriptCursorHidden;
	/** EnableSelect, EnableDragSelect and EnablePreSelect: a state bit off stops the player's action, a UI bit off hides its feedback. */
	static final int SELECT_OFF = 1;
	static final int SELECT_UI_OFF = 2;
	static final int DRAG_SELECT_OFF = 4;
	static final int DRAG_SELECT_UI_OFF = 8;
	static final int PRE_SELECT_OFF = 16;
	static final int PRE_SELECT_UI_OFF = 32;
	int selectionOff;
	MeleeUICinematics.CinematicPortrait cinematicPortrait;
	boolean reforgedCinematics;
	Texture cinematicGradientTexture;
	private static final float CAMERA_HEIGHT_SIGMA = 500;
	private static final float CAMERA_HEIGHT_STEP = 128;
	private static final int CAMERA_HEIGHT_RADIUS = 8;
	private boolean worldFrameFullScreen;
	private Rectangle scriptWorldRect;
	private int worldFrameWidth;
	/** The picture shape the world was last laid out for, so a change from the panel takes effect at once. */
	private int appliedAspect = -1;
	private int lastResizeWidth;
	private int lastResizeHeight;
	private int worldFrameHeight;
	/** The black parts left around the world when the player asked for a fixed picture shape; none when it fills. */
	private final Rectangle[] worldBars = { new Rectangle(), new Rectangle() };
	private int worldBarCount;

	boolean swallowNextTypedChar;

	boolean chatOpenEntryAfterDialog;

	final UnitFrameView unitView;
	private final Thread renderThread = Thread.currentThread();
	/** Simulation thread: what it asked the interface to do, run on the render thread between frames. */
	private final ConcurrentLinkedQueue<Runnable> simulationCalls = new ConcurrentLinkedQueue<>();
	// Kinds of change of the selected unit, each sent at most once per step (see unitStateChanged).
	static final int UNIT_LIFE = 0;
	static final int UNIT_MANA = 1;
	static final int UNIT_HIDDEN = 2;
	static final int UNIT_ORDERS = 3;
	static final int UNIT_PANEL = 4;
	static final int UNIT_RALLY = 5;
	static final int UNIT_WAYPOINTS = 6;
	static final int UNIT_STATE_KINDS = 7;
	private final OncePerStep unitStateSent = new OncePerStep(UNIT_STATE_KINDS);

	public MeleeUI(final DataSource dataSource, final ExtendViewport uiViewport, final Scene uiScene,
			final Scene portraitScene, final CameraPreset[] cameraPresets, final CameraRates cameraRates,
			final War3MapViewer war3MapViewer, final RootFrameListener rootFrameListener,
			final CPlayerUnitOrderListener unitOrderListener, final Runnable exitGameRunnable) {
		this.dataSource = dataSource;
		this.uiViewport = uiViewport;
		this.uiScene = uiScene;
		this.portraitScene = portraitScene;
		this.war3MapViewer = war3MapViewer;
		this.unitView = new UnitFrameView(war3MapViewer);
		this.inventoryWidth = war3MapViewer.getGameData().isUseNineItemInventory() ? 3 : 2;
		this.inventoryIcons = new CommandCardIcon[INVENTORY_HEIGHT][this.inventoryWidth];
		this.rootFrameListener = rootFrameListener;
		this.minionOrders = unitOrderListener;
		this.unitOrderListener = unitOrderListener == null ? null
				: new ArenaOrderWatch(unitOrderListener, this::arenaUnitActed, new ArenaOrderWatch.Orders() {
					@Override
					public void targetOrder(final int unitHandleId, final int abilityHandleId, final int orderId,
							final int targetHandleId) {
						arenaMinionOrdered(unitHandleId, abilityHandleId, orderId);
						arenaTargetOrdered(unitHandleId, abilityHandleId, orderId, targetHandleId);
					}

					@Override
					public void otherOrder(final int unitHandleId, final int abilityHandleId, final int orderId) {
						arenaMinionOrdered(unitHandleId, abilityHandleId, orderId);
						arenaOtherOrdered(unitHandleId, orderId);
					}
				});
		this.exitGameRunnable = exitGameRunnable;
		war3MapViewer.setGameEndScreen(() -> endGame(true));

		this.cameraManager = new GameCameraManager(cameraPresets, cameraRates);

		this.cameraManager.setupCamera(war3MapViewer.worldScene);
		this.localPlayer = this.war3MapViewer.simulation.getPlayer(war3MapViewer.getLocalPlayerIndex());
		this.war3MapViewer.simulation.setPlayerCommandHost(onRenderThread(this.commandHost));
		final float[] startLocation = this.localPlayer.getStartLocation();
		this.cameraManager.target.x = startLocation[0];
		this.cameraManager.target.y = startLocation[1];
		this.cameraManager.setStepClock(this.war3MapViewer.simulation::getGameTurnTick,
				(x, y) -> Math.max(smoothedGroundHeight(x, y), war3MapViewer.terrain.getWaterHeight(x, y)));

		this.widthRatioCorrection = this.uiViewport.getMinWorldWidth() / 1600f;
		this.heightRatioCorrection = this.uiViewport.getMinWorldHeight() / 1200f;

		this.localPlayer.addStateListener(this);
		this.messages.watchSharedControl();

		this.musicSLK = new DataTable(StringBundle.EMPTY);
		final String musicSLKPath = "UI\\SoundInfo\\Music.SLK";
		if (war3MapViewer.dataSource.has(musicSLKPath)) {
			try (InputStream miscDataTxtStream = war3MapViewer.dataSource.getResourceAsStream(musicSLKPath)) {
				this.musicSLK.readSLK(miscDataTxtStream);
			}
			catch (final IOException e) {
				Log.error(e);
			}
		}

		if (war3MapViewer.getGameData().isEnableMusic()) {
			this.musicPlayer = new MusicPlayerLibGDX(dataSource, this.musicSLK);
		}
		else {
			this.musicPlayer = MusicPlayer.DO_NOTHING;
		}
		war3MapViewer.getSoundMixer().setMusicScaleListener(this.musicPlayer::optionsChanged);
		war3MapViewer.getSoundMixer().makeAudible();
	}

	/**
	 * The interface sounds a game plays from its start: clicks, rally points, item pick up, and the warnings and
	 * errors the skin names (no gold, under attack, ...).
	 */
	public List<String> getInterfaceSoundKeys() {
		final List<String> keys = new ArrayList<>(Arrays.asList(ClickableFrame.SOUND_KEY_INTERFACE_CLICK,
				ClickableFrame.SOUND_KEY_MENU_BUTTON_CLICK, ClickableFrame.SOUND_KEY_SUB_GROUP_SELECTION_CHANGE,
				"InterfaceError", "RallyPointPlace", "PlaceBuildingDefault", "AutoCastButtonClick", "MapPing",
				"ItemGet", "ItemDrop"));
		for (final String field : this.rootFrame.getSkinFieldNames()) {
			if (field.endsWith("Sound")) {
				keys.add(this.rootFrame.getSkinField(field));
			}
		}
		return keys;
	}

	/**
	 * Called "main" because this was originally written in JASS so that maps could
	 * override it, and I may convert it back to the JASS at some point.
	 */
	@Override
	public void main() {
		while (!mainNext()) {
		}
	}

	private int mainSlice;

	/**
	 * {@link #main} one slice at a time, the skin and templates, the console and its bars, the panels, then the rest, so a
	 * loading screen can draw between them.
	 *
	 * @return whether main is done
	 */
	public boolean mainNext() {
		switch (this.mainSlice++) {
		case 0:
			mainSkinAndTemplates();
			return false;
		case 1:
			mainConsoleAndBars();
			return false;
		case 2:
			mainPanels();
			return false;
		default:
			mainRest();
			return true;
		}
	}

	private void mainSkinAndTemplates() {
		// =================================
		// Load skins and templates
		// =================================
		long part = System.nanoTime();
		final CRace race = this.localPlayer.getRace();
		final CRaceManagerEntry raceEntry = this.war3MapViewer.getGameData().getRaceManager().get(race);
		final String racialSkinKey = raceEntry.getKey();
		final int racialCommandIndex = raceEntry.getRaceId() - 1;

		this.rootFrame = new GameUI(this.dataSource, GameUI.loadSkin(this.dataSource, racialSkinKey), this.uiViewport,
				this.uiScene, this.war3MapViewer, racialCommandIndex, this.war3MapViewer.getAllObjectData().getWts(),
				this.war3MapViewer.getGameData().getGameVersion());
		this.rootFrameListener.onCreate(this.rootFrame);
		// The interface templates are the game's: a map's file of the same name does not replace them.
		final DataSource gameData = this.war3MapViewer.getGameDataSource();
		final FrameTemplatePrefetch prefetch = this.war3MapViewer.takeFrameTemplatePrefetch();
		final FrameTemplateEnvironment readAhead = prefetch == null ? null : prefetch.await();
		if (readAhead != null) {
			this.rootFrame.adoptTemplates(readAhead, prefetch.getTocFilePaths(), gameData);
		}
		else {
			try {
				this.rootFrame.loadTOCFile(gameData, FRAME_DEF_TOC);
			}
			catch (final IOException exc) {
				throw new IllegalStateException("Unable to load FrameDef.toc", exc);
			}
			try {
				this.rootFrame.loadTOCFile(gameData, SMASH_FRAME_DEF_TOC);
			}
			catch (final IOException exc) {
				throw new IllegalStateException("Unable to load SmashFrameDef.toc", exc);
			}
		}
		if (this.rootFrame.getTemplates().getFrame("MinimapButtonBar") == null) {
			try {
				this.rootFrame.loadTOCFile(gameData, "UI\\FrameDef\\SmashMinimapFrameDef.toc");
			}
			catch (final IOException exc) {
				throw new IllegalStateException("Unable to load SmashMinimapFrameDef.toc", exc);
			}
		}
		this.infoPanel.createIconBackdrops();
		PerfStats.setupPart("interface skin and templates", part);
	}

	private void mainConsoleAndBars() {
		long part = System.nanoTime();
		// =================================
		// Load major UI components
		// =================================
		// Console UI is the background with the racial theme
		this.consoleUI = this.rootFrame.createSimpleFrame("ConsoleUI", this.rootFrame, 0);
		this.consoleUI.setSetAllPoints(true);
		// The console tiles leave their openings transparent for this black backdrop; the world is drawn a little
		// lower than the openings begin, so without it thin bands of the world show in the command card and info panel.
		if (this.consoleUI instanceof SimpleFrame) {
			final UIFrame consoleBackdrop = this.rootFrame.getTemplates().getFrame("ConsoleUIBackdrop") != null
					? this.rootFrame.createFrame("ConsoleUIBackdrop", this.consoleUI, 0, 0)
					: createClassicConsoleBackdrop();
			((SimpleFrame) this.consoleUI).add(0,
					consoleBackdrop instanceof BackdropFrame
							? new ConsoleBackdrop((BackdropFrame) consoleBackdrop, this.infoPanel, this.consoleUI)
							: consoleBackdrop);
			this.consoleSideFill = new ConsoleSideFill(this.rootFrame, this.dataSource, this.uiViewport, this.consoleUI);
			((SimpleFrame) this.consoleUI).add(0, this.consoleSideFill);
		}

		PerfStats.setupPart("interface console", part);
		part = System.nanoTime();
		this.menus.createTopBar();
		this.groups.createHeroBar();
		this.minimapPanel.createMinimapButtons();
		this.menus.createEscMenu();
		this.menus.createTimeIndicator();
		PerfStats.setupPart("interface bars and menus", part);
	}

	private void mainPanels() {
		long part = System.nanoTime();
		this.infoPanel.createPortrait();
		PerfStats.setupPart("interface portrait", part);
		part = System.nanoTime();
		this.infoPanel.createInfoPanel();
		this.infoPanel.createInfoPanelIcons();
		this.commands.createInventory();
		this.messages.createErrorMessageFrame();
		this.commands.createCommandCard();
		this.tooltips.createTooltips();
		this.cinematics.createCinematicPanel();
		PerfStats.setupPart("interface panels and command card", part);
	}

	private void mainRest() {
		long part = System.nanoTime();

		// this.tooltipFrame = this.rootFrame.createFrameByType("BACKDROP",
		// "SmashToolTipBackdrop", this.rootFrame, "", 0);

		if (this.war3MapViewer.getReplaySession() instanceof ReplayPlayback) {
			this.replayPanel = ReplayPanel.create(this.rootFrame, this.uiViewport, this.war3MapViewer,
					(ReplayPlayback) this.war3MapViewer.getReplaySession(), this.cameraManager, this.commandCard,
					new ReplayPanel.Host() {
						@Override
						public void restart(final int startTick) {
							restartReplay(startTick);
						}

						@Override
						public void viewingPlayerChanged() {
							MeleeUI.this.menus.refreshResourceBar();
						}
					}, this.reforgedSkin);
			((ReplayPlayback) this.war3MapViewer.getReplaySession()).setChatListener(this::replayChat);
			((ReplayPlayback) this.war3MapViewer.getReplaySession()).setSkipListener(this::showReplayMoment);
			if (this.replayPanel != null) {
				this.smashCommandButtons.setVisible(false);
			}
			this.questsButton.setEnabled(false);
		}

		this.cursorFrame = (SpriteFrame) this.rootFrame.createFrameByType("SPRITE", "SmashCursorFrame", this.rootFrame,
				"", 0);
		// The interface scene draws its translucent instances by depth, which put the cursor under the console's
		// layer; its own scene, drawn after the interface's, keeps it over every part of the interface.
		this.cursorScene = this.war3MapViewer.addSimpleScene();
		this.cursorScene.alpha = true;
		this.cursorFrame.setScene(this.cursorScene);
		this.rootFrame.setSpriteFrameModel(this.cursorFrame, this.rootFrame.getSkinField("Cursor"));
		this.cursorFrame.setSequence("Normal");
		this.cursorFrame.setZDepth(1.0f);
		if (this.war3MapViewer.getGameData().isCatchCursor()) {
			Gdx.input.setCursorCatched(true);
		}
		this.includeFrames = new String[] { "EscMenuBackdrop", "ScriptDialog", "SmashHoverTip", "SmashHpBar" };
		if (this.war3MapViewer.getGameTurnManager() instanceof LockstepTurnManager) {
			final LanPlay play = ((LockstepTurnManager) this.war3MapViewer.getGameTurnManager()).play();
			if (play != null) {
				this.lanOverlay = new LanOverlay(this.rootFrame, this.uiViewport, play, new LanOverlay.Host() {
					@Override
					public void showLine(final String line) {
						MeleeUI.this.messages.showChatMessage(line, CHAT_MESSAGE_SECONDS);
					}

					@Override
					public void showChat(final LanPlay.WatcherChat chat) {
						if (MeleeUI.this.chat != null) {
							MeleeUI.this.chat.showWatcherLine(chat.name,
									chat.channel == LanProtocol.CHAT_ALL ? MeleeChat.Recipient.ALL
											: MeleeChat.Recipient.OBSERVERS,
									chat.text);
						}
					}

					@Override
					public void leave() {
						quitMission();
					}
				});
			}
		}
		this.ignoreFrames = new String[] { "SmashHoverTip", "SmashHpBar", "SmashGameMessageFrame" };

		PerfStats.setupPart("interface cursor and replay panel", part);
		part = System.nanoTime();
		this.meleeUIMinimap = this.minimapPanel.createMinimap(this.war3MapViewer);
		this.meleeUIMinimap.setHeroAlertShown(this.groups::isHeroAlertMinimapShown);
		this.meleeUIMinimap.setAllyColorFilter(this.war3MapViewer.getAllyColorFilter());
		this.meleeUIMinimap.setTerrainVisible(GameOptions.get().isMinimapTerrain());
		this.meleeUIMinimap.setAltIconSource(this.war3MapViewer::getAltMinimapIcon,
				(path) -> ImageUtils.getAnyExtensionTexture(this.war3MapViewer.mapMpq, path));
		this.meleeUIMinimap.setScriptIconSource(this.war3MapViewer::getScriptMinimapIcons);
		this.meleeUIMinimap.setTerrainTextureSource(this.war3MapViewer.scriptUiState::getMinimapTerrainTexture);

		this.meleeUIAbilityActivationReceiver = new MeleeUIAbilityActivationReceiver(
				this.war3MapViewer.getLocalPlayerIndex(), this.messages::getUiSoundForError);

		this.commands.createRallyIndicators();
		this.minimapLayer = new MinimapLayerFrame(this.rootFrame, this::renderMinimapLayer);
		this.rootFrame.add(this.minimapLayer);

		this.modalFrames = new UIFrame[] { this.allianceDialog.getFrame(), this.questDialog.getFrame(),
				this.chat.getDialogFrame(), this.messageLog.getFrame(), this.smashEscMenu };
		this.modalFramesShown = new boolean[this.modalFrames.length];
		// Last among the root's children, so that the dialogs take clicks before the console frames under them.
		for (final UIFrame modalFrame : this.modalFrames) {
			this.rootFrame.remove(modalFrame);
			this.rootFrame.add(modalFrame);
		}
		final SimpleFrame boardLayer = new SimpleFrame("SmashBoardLayer", this.rootFrame);
		boardLayer.setVisible(false);
		this.rootFrame.add(boardLayer);
		this.boardLayer = boardLayer;

		PerfStats.setupPart("interface minimap", part);
		part = System.nanoTime();
		this.rootFrame.positionBounds(this.rootFrame, this.uiViewport);

		this.input.selectUnit(null);
		PerfStats.setupPart("interface layout", part);
	}

	@Override
	public void onClick(final int abilityHandleId, final int orderId, final boolean rightClick) {
		this.commands.onClick(abilityHandleId, orderId, rightClick);
	}

	@Override
	public void openMenu(final int orderId) {
		this.commands.openMenu(orderId);
	}

	/**
	 * A player command even when a script's ForceUIKey opened the menu: 1.29 replays hold opening the skill and build
	 * menus as player actions, and the event comes with the command, not in the middle of the script.
	 */
	void fireMenuGameEvent(final JassGameEventsWar3 event) {
		this.unitOrderListener.fireGameEvent(event.getEventId());
	}

	/**
	 * Scripts and the game's own changes reach the interface in the middle of a step. What they make it do belongs to
	 * the game already and happens again in a replay, so it stays out of the player's command stream.
	 */
	/**
	 * What the simulation tells the interface (a unit removed, a script selecting) happens in the next frame when the
	 * simulation runs on its own thread: that thread never touches what the interface draws from.
	 */
	boolean isSimulationThreadCall() {
		return this.unitView.isFrameMode() && (Thread.currentThread() != this.renderThread);
	}

	void afterSimulation(final Runnable action) {
		if (isSimulationThreadCall()) {
			if (SimThreadGuard.collecting()) {
				final StackTraceElement[] trace = new Throwable().getStackTrace();
				SimThreadGuard.count("afterSimulation",
						trace[1].getClassName().substring(trace[1].getClassName().lastIndexOf('.') + 1) + "."
								+ trace[1].getMethodName() + ":" + trace[1].getLineNumber());
			}
			this.simulationCalls.add(action);
		}
		else {
			action.run();
		}
	}

	/**
	 * A change the simulation tells of a unit the interface shows. The panels show the frame being presented, and
	 * laying out their text is the render thread's alone (libGDX shares the layout state of all text): with the
	 * simulation on its own thread the change is done when the frame of its step is played, once per step and kind,
	 * as it reads that frame; otherwise at once.
	 *
	 * @param sent the caller's own record of what it sent, of UNIT_STATE_KINDS kinds
	 */
	void unitStateChanged(final OncePerStep sent, final int kind, final Runnable action) {
		if (!isSimulationThreadCall()) {
			action.run();
			return;
		}
		final LocalUiLink link = this.war3MapViewer.localUiLink();
		if (link == null) {
			afterSimulation(action);
			return;
		}
		if (sent.first(kind, this.war3MapViewer.simulation.getGameTurnTick())) {
			link.send(RenderEvent.FRAME_COMMAND, action);
		}
	}

	@Override
	public boolean hasSimulationCalls() {
		return !this.simulationCalls.isEmpty();
	}

	@Override
	public void runSimulationCalls() {
		Runnable call;
		while ((call = this.simulationCalls.poll()) != null) {
			call.run();
		}
	}

	void runSimulationDriven(final Runnable action) {
		this.simulationDrivenDepth++;
		try {
			action.run();
		}
		finally {
			this.simulationDrivenDepth--;
		}
	}

	boolean isSimulationDriven() {
		return this.simulationDrivenDepth > 0;
	}

	public void setReservedLocalHeroButtons(final int reserved) {
		this.groups.setReservedLocalHeroButtons(reserved);
	}

	public void forceUIKey(final String key) {
		this.commands.forceUIKey(key);
	}

	@Override
	public void showInterfaceError(final int playerIndex, final String externStringKey) {
		this.messages.showInterfaceError(playerIndex, externStringKey);
	}

	@Override
	public void showCommandErrorWithoutSound(final int playerIndex, final String message) {
		this.messages.showCommandErrorWithoutSound(playerIndex, message);
	}

	public void showGameMessage(final String message, final float expireTime) {
		this.messages.showGameMessage(message, expireTime);
	}

	@Override
	public void showUpgradeCompleteAlert(final int playerIndex, final War3ID queuedRawcode, final int level) {
		this.messages.showUpgradeCompleteAlert(playerIndex, queuedRawcode, level);
	}

	@Override
	public void update(final float deltaTime) {
		showScoreScreenAfterLeave();
		this.menus.pollResourceBar();
		if (this.rpg != null) {
			this.rpg.update(deltaTime);
		}
		final boolean mobileLayout = this.rpg != null;
		final boolean hideConsole = mobileLayout && this.rpg.hidesConsole();
		if ((mobileLayout != this.mobileLayout) || (hideConsole != this.mobileConsoleHidden)) {
			this.mobileLayout = mobileLayout;
			this.mobileConsoleHidden = hideConsole;
			this.cinematics.refreshInterfaceVisibility();
		}
		this.input.flushScriptSelection();
		this.input.dropGoneWidgetSelection();
		this.war3MapViewer.scriptUiState.flushFrames();
		updateArenaHud();
		updateWorldFrameViewport();
		this.originFrames.update();
		this.menus.updateAlliesButton();
		if (this.replayPanel != null) {
			this.replayPanel.update(deltaTime);
			if (!this.unitView.isFrameMode()
					&& this.war3MapViewer.getViewingPlayerIndex() != this.war3MapViewer.getLocalPlayerIndex()) {
				// The resource bar's events are the local player's; another player's resources are looked up.
				this.menus.refreshResourceBar();
			}
		}
		this.cinematics.updateInterfaceFade(deltaTime);
		this.portrait.update(deltaTime);
		this.portrait.showWhenTexturesReady();
		if (this.lipSync != null) {
			this.lipSync.update();
		}
		this.cineFilter.update(deltaTime);
		this.input.flushMouseMove();
		this.questDialog.update();
		this.chat.followKeyboard();
		this.menus.followKeyboard();
		this.messages.liftGameMessages();
		this.messages.autoAnswerScriptDialog();
		if (this.questButtonFlashTime >= 0) {
			this.questButtonFlashTime += deltaTime;
			this.questsButton.setLit(ButtonFlash.isLit(this.questButtonFlashTime));
		}
		if (this.portrait.isResetNeeded()) {
			this.portrait.resetCinematicSequence();
			this.portrait.setSelectedUnit(this.selectedUnit);
		}
		this.cinematics.advanceScene(this.war3MapViewer.isGamePaused() ? 0
				: deltaTime * this.war3MapViewer.getTimeScale() * this.war3MapViewer.getReplaySpeed());
		if (this.cinematicPanel.isVisible()) {
			this.cinematicPortrait.update(deltaTime);
		}

		final int baseMouseX = VirtualCursor.getX();
		int mouseX = baseMouseX;
		final int baseMouseY = VirtualCursor.getY();
		int mouseY = baseMouseY;
		final int minX = this.uiViewport.getScreenX();
		final int maxX = minX + this.uiViewport.getScreenWidth();
		final int minY = this.uiViewport.getScreenY();
		final int maxY = minY + this.uiViewport.getScreenHeight();
		// Without a captured cursor (Android) only a real mouse scrolls at the edges, never a finger or pen.
		final boolean padMouse = !this.war3MapViewer.getGameData().isCatchCursor() && VirtualCursor.isMouseOver();
		final boolean edgeScroll = (this.war3MapViewer.getGameData().isCatchCursor() || padMouse)
				&& this.userControlEnabled && !GameOptions.get().isMouseScrollDisabled();
		final int edgeX = padMouse ? VirtualCursor.getMouseX() : mouseX;
		final int edgeY = padMouse ? VirtualCursor.getMouseY() : mouseY;
		final boolean left = (edgeX <= (minX + 3)) && edgeScroll;
		final boolean right = (edgeX >= (maxX - 3)) && edgeScroll;
		final boolean up = (edgeY <= (minY + 3)) && edgeScroll;
		final boolean down = (edgeY >= (maxY - 3)) && edgeScroll;
		this.cameraManager.applyVelocity(deltaTime, up, down, left, right);

		mouseX = Math.max(minX, Math.min(maxX, mouseX));
		mouseY = Math.max(minY, Math.min(maxY, mouseY));
		if (Gdx.input.isCursorCatched()) {
			if (this.war3MapViewer.getGameData().isCatchCursor() && this.showing) {
				Gdx.input.setCursorPosition(mouseX, mouseY);
			}
		}
		if (this.rpg != null) this.rpg.beginLolBars(deltaTime);
		this.hpBarFrameIndex = 0;
		this.heroBarIndex = 0;
		this.mouseOverBarsShown = false;
		// The score screen takes the whole screen: what lies under it gets no bars or hover text.
		final boolean scoreScreenShown = (this.scoreScreen != null) && this.scoreScreen.isVisible();
		if (!this.allowDrag) {
			// While a building's placement ghost follows the cursor, what it passes over gets no bar or hover text.
			if ((this.mouseOverUnit != null) && !scoreScreenShown && !mobileControlsActive()
					&& isSelectionOn(PRE_SELECT_OFF) && (this.cursorModelInstance == null)
					&& this.input.isUnitSelectable(this.mouseOverUnit)) {
				this.mouseOverBarsShown = true;
				final SimpleStatusBarFrame simpleStatusBarFrame;
				if (this.mouseOverUnit instanceof RenderUnit) {
					simpleStatusBarFrame = this.tooltips.positionUnitBars((RenderUnit) this.mouseOverUnit);
				}
				else {
					simpleStatusBarFrame = this.tooltips.getHpBar();
					this.tooltips.positionHealthBar(simpleStatusBarFrame, this.mouseOverUnit, 1.0f);
					this.tooltips.hideUnderTopHud(simpleStatusBarFrame, simpleStatusBarFrame);
				}
				final String hoverTipTextValue = this.tooltips.getWorldFrameHoverTipText(this.war3MapViewer.simulation,
						this.mouseOverUnit);
				this.hovertipFrame.setVisible(hoverTipTextValue != null);
				if (hoverTipTextValue != null) {
					this.rootFrame.setText(this.hovertipText, hoverTipTextValue);
					final float predictedViewportHeight = this.hovertipText.getPredictedViewportHeight()
							+ GameUI.convertY(this.uiViewport, 0.009f);
					this.hovertipFrame.setHeight(predictedViewportHeight);
					this.hovertipFrame.setWidth(
							this.hovertipText.getPredictedViewportWidth() + GameUI.convertX(this.uiViewport, 0.012f));
					final float hovertipGap = GameUI.convertY(this.uiViewport, 0.003f);
					if ((this.hovertipSetPointFrame != this.hovertipFrame)
							|| (this.hovertipSetPoint.getOther() != simpleStatusBarFrame)
							|| (this.hovertipSetPoint.getY() != hovertipGap)) {
						this.hovertipSetPoint = new SetPoint(FramePoint.BOTTOM, simpleStatusBarFrame, FramePoint.TOP, 0,
								hovertipGap);
						this.hovertipSetPointFrame = this.hovertipFrame;
						((AbstractRenderableFrame) this.hovertipFrame).clearFramePointAssignments();
						this.hovertipFrame.addSetPoint(this.hovertipSetPoint);
					}
					this.hovertipFrame.positionBounds(this.rootFrame, this.uiViewport);
					if (hovertipOverTopBar()) {
						// Too near the top of the screen: the tip goes below the unit's bar instead of over the top bar.
						this.hovertipSetPoint = new SetPoint(FramePoint.TOP, simpleStatusBarFrame, FramePoint.BOTTOM, 0,
								-hovertipGap);
						((AbstractRenderableFrame) this.hovertipFrame).clearFramePointAssignments();
						this.hovertipFrame.addSetPoint(this.hovertipSetPoint);
						this.hovertipFrame.positionBounds(this.rootFrame, this.uiViewport);
					}
				}
				if ((this.unitView.widget(this.mouseOverUnit) && this.unitView.isInvulnerable())
						|| (this.mouseOverUnit instanceof RenderItem)) {
					// this is a bit silly, for now I'm using it to position the "Gold" text on gold
					// mines even though they are invulnerable
					simpleStatusBarFrame.setVisible(false);
				}
			}
			else {
				this.hovertipFrame.setVisible(false);
			}
		}
		else if ((this.draggingMouseButton == Input.Buttons.LEFT) && isSelectionOn(DRAG_SELECT_OFF)) {
			final float minDragX = Math.min(this.lastMouseClickLocation.x, this.lastMouseDragStart.x);
			final float minDragY = Math.min(this.lastMouseClickLocation.y, this.lastMouseDragStart.y);
			final float maxDragX = Math.max(this.lastMouseClickLocation.x, this.lastMouseDragStart.x);
			final float maxDragY = Math.max(this.lastMouseClickLocation.y, this.lastMouseDragStart.y);
			this.tempRect.set(minDragX, minDragY, maxDragX - minDragX, maxDragY - minDragY);
			this.dragSelectPreviewUnitsUpcoming.clear();
			this.war3MapViewer.enumPresentedUnitsInRect(this.tempRect, this.dragSelectPreviewEnum);
			for (final RenderUnit unit : this.dragSelectPreviewUnits) {
				if (!this.dragSelectPreviewUnitsUpcoming.contains(unit)) {
					this.war3MapViewer.clearUnitMouseOverHighlight(unit);
				}
			}
			final Set<RenderUnit> temp = this.dragSelectPreviewUnits;
			this.dragSelectPreviewUnits = this.dragSelectPreviewUnitsUpcoming;
			this.dragSelectPreviewUnitsUpcoming = temp;
		}
		final com.etheller.warsmash.input.touch.ControlScheme activeScheme = currentControlScheme();
		if (!scoreScreenShown && activeScheme.isRpgLike()) {
			if ((this.rpg != null) && this.rpg.isActive() && RtsOverlayState.get().healthBars(activeScheme)) {
				this.tooltips.showStatusBars(true);
			}
		}
		else if (this.consoleUI.isVisible() && !scoreScreenShown && !mobileControlsActive()) {
			if (RtsOverlayState.supportsEnhancedOverlay(activeScheme)) {
				this.tooltips.showStatusBars(RtsOverlayState.get().healthBars(activeScheme) != MeleeUIInput.isAltDown());
			}
			else {
				// Alt shows every bar, or hides them when the option shows them always; the heroes' stay either way.
				this.tooltips.showStatusBars(GameOptions.get().isAlwaysShowStatusBars() != MeleeUIInput.isAltDown());
			}
		}
		for (int i = this.hpBarFrameIndex; i < this.hpBarFrames.size(); i++) {
			this.hpBarFrames.get(i).setVisible(false);
		}
		this.tooltips.hideUnusedHeroBars();
		this.tooltips.hideUnusedLockMarker();
		if (this.simpleProgressIndicator.isVisible() && (this.simpleProgressIndicatorDurationRemaining > 0)) {
			// NOTE: this is some approximation, not an accurate bar visual
			this.simpleProgressIndicatorDurationRemaining -= deltaTime;
			this.simpleProgressIndicator
					.setValue(this.simpleProgressIndicatorDurationRemaining / this.simpleProgressIndicatorDurationMax);
			;
		}

		this.cursorScene.show = this.uiScene.show;
		this.cursorScene.camera.copyProjection(this.uiScene.camera);
		screenCoordsVector.set(mouseX, mouseY);
		this.uiViewport.unproject(screenCoordsVector);
		this.cursorFrame.setFramePointX(FramePoint.LEFT, screenCoordsVector.x);
		this.cursorFrame.setFramePointY(FramePoint.BOTTOM, screenCoordsVector.y);
		if (!this.war3MapViewer.scriptUiState.isCursorEnabled()) {
			this.cursorFrame.setVisible(false);
			this.scriptCursorHidden = true;
		}
		else if (this.scriptCursorHidden) {
			this.scriptCursorHidden = false;
			this.cursorFrame.setVisible(true);
		}

		if (this.activeCommand != null) {
			if (this.draggingItem != null) {
				this.commands.setCursorState(MenuCursorState.HOLD_ITEM);
			}
			else {
				this.commands.setCursorState(MenuCursorState.TARGET_CURSOR);
				this.activeCommand.visit(this.commands.cursorTargetSetupVisitor.reset(baseMouseX, baseMouseY));
			}
		}
		else {
			if (this.cursorModelInstance != null) {
				this.cursorModelInstance.detach();
				this.cursorModelInstance = null;
				this.cursorFrame.setVisible(true);
			}
			if (this.placementCursor != null) {
				this.placementCursor.destroy(Gdx.gl30, this.war3MapViewer.terrain.centerOffset);
				this.placementCursor = null;
				this.cursorFrame.setVisible(true);
			}
			releaseBuildingPathingPreview();
			if (down) {
				if (left) {
					this.commands.setCursorState(MenuCursorState.SCROLL_DOWN_LEFT);
				}
				else if (right) {
					this.commands.setCursorState(MenuCursorState.SCROLL_DOWN_RIGHT);
				}
				else {
					this.commands.setCursorState(MenuCursorState.SCROLL_DOWN);
				}
			}
			else if (up) {
				if (left) {
					this.commands.setCursorState(MenuCursorState.SCROLL_UP_LEFT);
				}
				else if (right) {
					this.commands.setCursorState(MenuCursorState.SCROLL_UP_RIGHT);
				}
				else {
					this.commands.setCursorState(MenuCursorState.SCROLL_UP);
				}
			}
			else if (left) {
				this.commands.setCursorState(MenuCursorState.SCROLL_LEFT);
			}
			else if (right) {
				this.commands.setCursorState(MenuCursorState.SCROLL_RIGHT);
			}
			else if (this.minimapSignalTargeting) {
				this.commands.setCursorState(MenuCursorState.TARGET_CURSOR);
			}
			else if (this.mouseOverUnit != null) {
				if (this.mouseOverUnit instanceof RenderUnit) {
					final boolean inFrame = this.unitView.unit((RenderUnit) this.mouseOverUnit);
					if (inFrame && !this.unitView.isTeamAllied()) {
						this.commands.setCursorState(MenuCursorState.SELECT, Color.RED);
					}
					else if (inFrame && this.unitView.isTeamControlShared()) {
						this.commands.setCursorState(MenuCursorState.SELECT, Color.GREEN);
					}
					else {
						this.commands.setCursorState(MenuCursorState.SELECT, Color.YELLOW);
					}
				}
				else {
					this.commands.setCursorState(MenuCursorState.SELECT, Color.YELLOW);
				}
			}
			else {
				this.commands.setCursorState(MenuCursorState.NORMAL);
			}
		}
		if (this.selectedUnit != null) {
			this.infoPanel.updateBuildTimeIndicators();
			this.infoPanel.refreshCargoIfChanged();
		}
		if ((this.mouseOverUIFrame == null) && !Float.isNaN(this.panelTipX)) {
			this.panelTipRefreshTime += deltaTime;
			// Resources, the clock, the selection and its values change under a resting mouse.
			if (this.panelTipRefreshTime >= PANEL_TIP_REFRESH_PERIOD) {
				this.panelTipRefreshTime = 0;
				this.input.updatePanelTip(this.panelTipX, this.panelTipY, true);
			}
		}

		this.input.showSelectionOnceInFrame();
		updateArenaChosenHero();
		sampleArenaFrame();
		reselectRevivedArenaHero();
		followArenaHero(deltaTime);
		updateArenaMinions();
		this.cameraManager.frameTime(deltaTime, this.war3MapViewer.isGamePaused());
		this.cameraManager.updateCamera();
		if (this.allowDrag && (this.draggingMouseButton == Input.Buttons.MIDDLE)) {
			// in case camera updates while dragging mouse, update where we think mouse is
			// in 3d
			this.lastMouseDragCameraTargetStart.set(this.cameraManager.target);
		}

		final long currentMillis = TimeUtils.millis();
		this.messages.advanceGameClock(this.war3MapViewer.isGamePaused() ? 0
				: deltaTime * this.war3MapViewer.getTimeScale() * this.war3MapViewer.getReplaySpeed());
		this.messages.updateMessages(currentMillis);
		if (this.lanOverlay != null) {
			this.lanOverlay.update(deltaTime);
		}
		final int buttonEffectsVersion = this.war3MapViewer.scriptUiState.getCommandButtonEffectsVersion();
		if (buttonEffectsVersion != this.shownButtonEffectsVersion) {
			this.shownButtonEffectsVersion = buttonEffectsVersion;
			if (this.selectedUnit != null) {
				this.infoPanel.reloadSelectedUnitUI(this.selectedUnit);
			}
		}
		this.musicPlayer.setPausedByFocus(this.war3MapViewer.scriptUiState.isMusicHeldByFocus());
		this.musicPlayer.update();
		this.minimapPanel.updateMinimapPings(currentMillis);
		this.minimapPanel.updateCreepCamps(currentMillis);
		final CMultiboard scriptBoard = this.war3MapViewer.simulation.getShownMultiboard();
		// The score screen replaces the whole interface; a board still shown would show itself again every frame.
		this.multiboard.update(this.scoreScreen.isVisible() ? null
				: this.teamResources.update((scriptBoard != null) && scriptBoard.isDisplayed() ? scriptBoard : null));
		if (!this.scoreScreen.isVisible()) {
			this.messages.layoutTimerDialogs();
			this.messages.updateLeaderboard();
			if (!this.timerDialogs.isEmpty()) {
				// a timer is read at the simulation's time, which the simulation thread moves on
				this.war3MapViewer.whileSimulationHeld(() -> {
					for (final CTimerDialog timerDialog : this.timerDialogs) {
						timerDialog.update(this.rootFrame, (int) timerDialog.getRemainingSeconds(this.war3MapViewer.simulation));
					}
				});
			}
		}
		this.groups.updateHeroBar();
		updateArenaRoster();
		this.groups.updateIdleWorkers();
		// A carried item has no other sign than the cursor, so a finger carrying one shows it too.
		if (VirtualCursor.isCursorHidden() && (this.draggingItem == null)) {
			if (this.cursorFrame.isVisible()) {
				this.cursorFrame.setVisible(false);
				this.cursorHiddenForFinger = true;
			}
		}
		else if (this.cursorHiddenForFinger) {
			this.cursorHiddenForFinger = false;
			this.cursorFrame.setVisible(this.userControlEnabled && this.showing && (this.cursorModelInstance == null)
					&& (this.placementCursor == null));
		}
	}

	/** Measured on 1.29 with a dialog on the screen: the world keeps 0.39 of its brightness, the buttons about 0.47. */
	private static final float DIALOG_WORLD_DIM = 0.61f;
	private static final float DIALOG_BUTTON_DIM = 0.53f;
	private final Rectangle dialogDimPortrait = new Rectangle();

	boolean isModalOpen() {
		if (isScriptDialogShown() || ((this.scoreScreen != null) && this.scoreScreen.isVisible())) {
			return true;
		}
		if (this.modalFrames != null) {
			for (final UIFrame frame : this.modalFrames) {
				if (frame.isVisible()) {
					return true;
				}
			}
		}
		return false;
	}

	boolean isScriptDialogShown() {
		for (final CScriptDialog dialog : this.scriptDialogs) {
			if (dialog.isVisible()) {
				return true;
			}
		}
		return false;
	}

	/** The world darkens under a dialog, the portrait scene drawn before the interface stays as it is. */
	private void renderDialogWorldDim(final SpriteBatch batch, final Texture black) {
		final float left = (this.uiViewport.getMinWorldWidth() - this.uiViewport.getWorldWidth()) / 2;
		final float right = left + this.uiViewport.getWorldWidth();
		final float top = this.uiViewport.getWorldHeight();
		batch.setColor(1, 1, 1, DIALOG_WORLD_DIM);
		if (this.infoPanel.isPortraitShown()) {
			final Rectangle portrait = this.infoPanel.portraitBounds(this.dialogDimPortrait);
			final float openLeft = Math.max(left, Math.min(right, portrait.x));
			final float openRight = Math.max(openLeft, Math.min(right, portrait.x + portrait.width));
			final float openBottom = Math.max(0, Math.min(top, portrait.y));
			final float openTop = Math.max(openBottom, Math.min(top, portrait.y + portrait.height));
			batch.draw(black, left, 0, openLeft - left, top);
			batch.draw(black, openRight, 0, right - openRight, top);
			batch.draw(black, openLeft, 0, openRight - openLeft, openBottom);
			batch.draw(black, openLeft, openTop, openRight - openLeft, top - openTop);
		}
		else {
			batch.draw(black, left, 0, right - left, top);
		}
		batch.setColor(1, 1, 1, 1);
	}

	/** The hero buttons, the command card and the inventory darken under a dialog; the portrait and minimap do not. */
	private void renderDialogButtonDim(final SpriteBatch batch, final Texture black) {
		batch.setColor(1, 1, 1, DIALOG_BUTTON_DIM);
		for (final CommandCardIcon[] row : this.commandCard) {
			drawDialogDim(batch, black, row);
		}
		for (final CommandCardIcon[] row : this.inventoryIcons) {
			drawDialogDim(batch, black, row);
		}
		batch.setColor(1, 1, 1, 1);
		this.groups.renderDialogDim(batch, black, DIALOG_BUTTON_DIM);
	}

	private static void drawDialogDim(final SpriteBatch batch, final Texture black, final CommandCardIcon[] icons) {
		for (final CommandCardIcon icon : icons) {
			if ((icon != null) && icon.isVisible()) {
				final Rectangle bounds = icon.getRenderBounds();
				batch.draw(black, bounds.x, bounds.y, bounds.width, bounds.height);
			}
		}
	}

	@Override
	public void render(final SpriteBatch batch, final GlyphLayout glyphLayout) {
		applyAspectIfChanged();
		// The dialogs are drawn by renderModal, over the minimap and the interface's 3D models drawn after this.
		for (int i = 0; i < this.modalFrames.length; i++) {
			this.modalFramesShown[i] = this.modalFrames[i].isVisible();
			this.modalFrames[i].setVisible(false);
		}
		this.cineFilter.render(batch, this.rootFrame,
				(this.uiViewport.getMinWorldWidth() - this.uiViewport.getWorldWidth()) / 2, 0, this.uiViewport.getWorldWidth(),
				this.uiViewport.getWorldHeight());
		if (this.cinematics.isScriptDialogDim()) {
			final Texture black = this.rootFrame.loadTexture("Textures\\Black32.blp");
			if (black != null) {
				renderDialogWorldDim(batch, black);
			}
		}
		// The console and the minimap here; the frames made after the minimap are drawn by renderUpper, over the
		// console's models.
		this.rootFrame.setRenderedChildren(0, upperLayerStart());
		try {
			this.rootFrame.render(batch, this.rootFrame.getFont20(), glyphLayout);
		}
		finally {
			this.rootFrame.setRenderedChildren(0, Integer.MAX_VALUE);
		}
		if (this.arenaHudOn && arenaShown()) {
			arenaHud().renderLower(batch, arenaHudModel(), this.meleeUIMinimap.getFilledArea());
		}
		if (this.cinematics.isScriptDialogDim()) {
			final Texture black = this.rootFrame.loadTexture("Textures\\Black32.blp");
			if (black != null) {
				renderDialogButtonDim(batch, black);
			}
		}
		if (this.selectedUnit != null) {
			this.rootFrame.getFont20().setColor(Color.WHITE);
		}
		if (this.scoreScreen.isVisible()) {
			return;
		}
		if (this.rpg != null) {
			this.rpg.renderWorldBars(batch);
		}
		this.timeIndicator.setSequence(this.war3MapViewer.simulation.isFalseTimeOfDay() ? 1 : 0);
		this.timeIndicator.setFrameByRatio(this.war3MapViewer.simulation.getGameTimeOfDay()
				/ this.war3MapViewer.simulation.getGameplayConstants().getGameDayHours());
		for (final TextTag textTag : this.war3MapViewer.textTags) {
			final com.etheller.warsmash.input.touch.ControlScheme tagScheme = currentControlScheme();
			if (textTag.isVisible() && textTag.isShownTo(this.war3MapViewer.getLocalPlayerIndex())
					&& shouldRenderTextTag(textTag, tagScheme,
							com.etheller.warsmash.input.touch.RtsOverlayState.get().damageFloatText(tagScheme))) {
				this.war3MapViewer.worldScene.camera.worldToScreen(screenCoordsVector, textTag.getPosition());
				if (this.war3MapViewer.worldScene.camera.rect.contains(screenCoordsVector.x,
						(Gdx.graphics.getHeight() - screenCoordsVector.y))) {
					final Vector2 unprojected = this.uiViewport.unproject(screenCoordsVector);
					unprojected.add(this.uiViewport.getMinWorldWidth() * textTag.getScreenCoordTravelOffset().x,
							this.uiViewport.getMinWorldHeight() * textTag.getScreenCoordTravelOffset().y);
					final float fontSize = GameUI.convertY(this.uiViewport,
							textTag.getFontHeight() * TEXT_TAG_FONT_SIZE_PER_HEIGHT);
					this.textTagFontParam.size = Math.max(1, Math.round(fontSize));
					// below: generateFont is a caching call, so hopefully this is not allocating
					// font object on every loop, which would be wasteful
					final BitmapFont myTextTagFont = this.rootFrame.getFontGenerator()
							.generateFont(this.textTagFontParam);
					final ColorCodedText textTagText = textTag.getLayout();
					textTagText.set(textTag.getText(), myTextTagFont, glyphLayout,
							GameUI.convertY(this.uiViewport, textTag.getFontHeight() * TEXT_TAG_LINE_SPACING_PER_HEIGHT),
							GameUI.convertX(this.uiViewport, TEXT_TAG_WRAP_WIDTH));
					float x = unprojected.x;
					float y = unprojected.y;
					if (textTag.isCentered()) {
						x -= (textTagText.getWidth() / 2);
						y += (textTagText.getHeight() / 2);
					}
					else {
						if (textTag.isCenteredOnPoint()) {
							x -= (textTagText.getWidth() / 2);
						}
						// The point is the bottom of the last line, below its descenders.
						y += textTagText.getHeight() - myTextTagFont.getDescent();
					}
					final Color textTagColor = this.textTagDrawColor.set(textTag.getColor());
					textTagColor.a = textTag.getDrawAlpha();
					this.textTagShadowColor.a = textTagColor.a;
					textTagText.drawInColor(batch, x + GameUI.convertX(this.uiViewport, TEXT_TAG_SHADOW_OFFSET_X),
							y - GameUI.convertY(this.uiViewport, TEXT_TAG_SHADOW_OFFSET_Y), this.textTagShadowColor);
					textTagText.draw(batch, x, y, textTagColor);
				}
			}
		}
	}

	private com.etheller.warsmash.input.touch.ControlScheme currentControlScheme() {
		final TouchInputRouter router = TouchInputRouter.installedRouter();
		return router == null ? com.etheller.warsmash.input.touch.ControlScheme.MOUSE_KEYBOARD : router.scheme();
	}

	public static boolean shouldRenderTextTag(final TextTag textTag,
			final com.etheller.warsmash.input.touch.ControlScheme scheme, final boolean rpgDamageEnabled) {
		if (!textTag.isRpgOnly()) {
			return true;
		}
		if (textTag.getConfigType() == com.etheller.warsmash.viewer5.handlers.w3x.simulation.util.TextTagConfigType.DAMAGE) {
			return com.etheller.warsmash.input.touch.RtsOverlayState.supportsEnhancedOverlay(scheme)
					&& rpgDamageEnabled;
		}
		return scheme.isRpgLike();
	}

	private int upperLayerStart() {
		final int minimapIndex = this.minimapLayer == null ? -1
				: this.rootFrame.getChildFrames().indexOf(this.minimapLayer);
		return minimapIndex < 0 ? Integer.MAX_VALUE : minimapIndex + 1;
	}

	@Override
	public void renderUpper(final SpriteBatch batch, final GlyphLayout glyphLayout) {
		final int start = upperLayerStart();
		if (start < this.rootFrame.getChildFrames().size()) {
			this.rootFrame.setRenderedChildren(start, Integer.MAX_VALUE);
			try {
				this.rootFrame.render(batch, this.rootFrame.getFont20(), glyphLayout);
			}
			finally {
				this.rootFrame.setRenderedChildren(0, Integer.MAX_VALUE);
			}
		}
		for (int i = 0; i < this.modalFrames.length; i++) {
			this.modalFrames[i].setVisible(this.modalFramesShown[i]);
		}
		if (this.scoreScreen.isVisible()) {
			return;
		}
		final float gameInterfaceAlpha = this.cinematics.getGameInterfaceAlpha();
		final FadingSpriteBatch fadingBatch = (gameInterfaceAlpha < 1f) && (batch instanceof FadingSpriteBatch)
				? (FadingSpriteBatch) batch
				: null;
		if (fadingBatch != null) {
			fadingBatch.setAlphaScale(gameInterfaceAlpha);
		}
		final ControlGroupBar bar = gameInterfaceAlpha > 0f ? this.groups.getControlGroupBar() : null;
		if (bar != null) {
			final int[] groupSizes = this.controlGroupBarSizes;
			final Texture[] groupIcons = this.controlGroupBarIcons;
			for (int group = 0; group < ControlGroupBar.SLOT_COUNT; group++) {
				final List<RenderUnit> members = group < this.controlGroups.size() ? this.controlGroups.get(group)
						: Collections.<RenderUnit>emptyList();
				groupSizes[group] = MeleeUIControlGroups.livingCount(members);
				final CUnit strongest = MeleeUIControlGroups.strongestUnit(members);
				final UnitIconUI strongestUI = strongest == null ? null
						: this.war3MapViewer.getAbilityDataUI().getUnitUI(strongest.getTypeId());
				groupIcons[group] = strongestUI == null ? null : strongestUI.getIcon();
			}
			bar.render(batch, this.rootFrame.getFont20(), groupSizes, groupIcons);
		}
		if ((gameInterfaceAlpha > 0f) && arenaSchemeOn()) {
			renderArena(batch);
		}
		if (gameInterfaceAlpha > 0f) {
			renderItemPickup(batch);
		}
		if (fadingBatch != null) {
			fadingBatch.setAlphaScale(1f);
		}
		if (this.rpg != null) {
			this.rpg.render(batch);
		}
		if (this.layoutEditor != null) {
			this.layoutEditor.render(batch, this.rootFrame.getFont20());
		}
		final float screenLeft = (this.uiViewport.getMinWorldWidth() - this.uiViewport.getWorldWidth()) / 2;
		this.perfIndicator.draw(batch, this.rootFrame.getFont14(), System.nanoTime(), screenLeft + 8,
				Math.min(this.uiViewport.getMinWorldHeight(), this.uiViewport.getWorldHeight()) - 8);
		if ((this.draggingMouseButton == Input.Buttons.LEFT) && isSelectionOn(DRAG_SELECT_UI_OFF)
				&& isSelectionOn(DRAG_SELECT_OFF)) {
			batch.end();
			this.shapeRenderer.setProjectionMatrix(batch.getProjectionMatrix());
			this.shapeRenderer.setColor(Color.GREEN);
			Gdx.gl.glLineWidth(2);
			this.shapeRenderer.begin(ShapeType.Line);
			this.cameraManager.camera.worldToScreen(screenCoordsVector, this.lastMouseDragStart);
			final Vector2 unprojected = this.uiViewport.unproject(screenCoordsVector);
			final float x = unprojected.x;
			final float y = unprojected.y;
			this.cameraManager.camera.worldToScreen(screenCoordsVector, this.lastMouseClickLocation);
			final Vector2 unprojectedEnd = this.uiViewport.unproject(screenCoordsVector);
			final float minX = Math.min(x, unprojectedEnd.x);
			final float minY = Math.min(y, unprojectedEnd.y);
			this.shapeRenderer.rect(minX, minY, Math.max(x, unprojectedEnd.x) - minX,
					Math.max(y, unprojectedEnd.y) - minY);
			this.shapeRenderer.end();
			Gdx.gl.glLineWidth(1);
			batch.begin();
		}
	}

	private void renderMinimapLayer(final SpriteBatch batch) {
		if (this.scoreScreen.isVisible()) {
			return;
		}
		this.minimapPanel.updateMinimapCameraFootprint();
		final float gameInterfaceAlpha = this.cinematics.getGameInterfaceAlpha();
		final FadingSpriteBatch fadingBatch = (gameInterfaceAlpha < 1f) && (batch instanceof FadingSpriteBatch)
				? (FadingSpriteBatch) batch
				: null;
		if (fadingBatch != null) {
			fadingBatch.setAlphaScale(gameInterfaceAlpha);
		}
		this.meleeUIMinimap.render(this.war3MapViewer.simulation, batch, this.war3MapViewer.units,
				this.war3MapViewer.getFogGhosts(), this.war3MapViewer.simulation.getPathingGrid(),
				this.war3MapViewer.getFogOfWar(), this.localPlayer);
		if (fadingBatch != null) {
			fadingBatch.setAlphaScale(1f);
		}
	}

	/** Whether a frame drawn over the minimap takes the mouse at this point before the minimap does. */
	boolean isMinimapCovered(final float x, final float y) {
		final List<UIFrame> children = this.rootFrame.getChildFrames();
		for (int i = children.size() - 1; i >= 0; i--) {
			final UIFrame child = children.get(i);
			if (child == this.minimapLayer) {
				return false;
			}
			if (child.isVisible() && !((child instanceof AbstractRenderableFrame)
					&& ((AbstractRenderableFrame) child).isHiddenByAncestor())
					&& (child.getFrameChildUnderMouse(AbstractRenderableFrame.childX(this.rootFrame, child, x),
							AbstractRenderableFrame.childY(this.rootFrame, child, y)) != null)) {
				return true;
			}
		}
		return false;
	}

	/** Adds the frames the game makes for the multiboard, the leaderboard and the timer dialogs to their layer. */
	UIFrame enterBoardLayer() {
		return this.rootFrame.setAddUnder(this.boardLayer);
	}

	void leaveBoardLayer(final UIFrame previous) {
		this.rootFrame.setAddUnder(previous);
	}

	@Override
	public void renderModal(final SpriteBatch batch, final GlyphLayout glyphLayout) {
		for (final UIFrame modalFrame : this.modalFrames) {
			modalFrame.render(batch, this.rootFrame.getFont20(), glyphLayout);
		}
	}

	public void portraitTalk(final UnitSound us) {
		this.infoPanel.portraitTalk(us);
	}

	public void setDraggingItem(final CItem itemInSlot) {
		this.commands.setDraggingItem(itemInSlot);
	}

	public void selectUnit(RenderUnit unit) {
		this.input.selectUnit(unit);
	}

	@Override
	public void rallyPointChanged() {
		unitStateChanged(this.unitStateSent, UNIT_RALLY, this.commands::rallyPointChanged);
	}

	@Override
	public void waypointsChanged() {
		unitStateChanged(this.unitStateSent, UNIT_WAYPOINTS, this.commands::waypointsChanged);
	}

	@Override
	public void commandButton(final int buttonPositionX, final int buttonPositionY, final Texture icon,
			final int abilityHandleId, final int orderId, final int autoCastId, final boolean active,
			final boolean autoCastActive, final boolean menuButton, final String tip, final String uberTip,
			final char hotkey, final int goldCost, final int lumberCost, final int foodCost, final int manaCost,
			final float cooldownRemaining, final float cooldownMax, final int numberOverlay) {
		this.commands.commandButton(buttonPositionX, buttonPositionY, icon, abilityHandleId, orderId, autoCastId,
				active, autoCastActive, menuButton, tip, uberTip, hotkey, goldCost, lumberCost, foodCost, manaCost,
				cooldownRemaining, cooldownMax, numberOverlay);
	}

	@Override
	public void buff(final Texture icon, final int level, final String tip, final String uberTip,
			final boolean positive, final boolean leveled) {
		this.infoPanel.buff(icon, level, tip, uberTip, positive, leveled);
	}

	@Override
	public void timedLifeBar(final int level, final String toolTip, final float durationRemaining,
			final float durationMax) {
		this.infoPanel.timedLifeBar(level, toolTip, durationRemaining, durationMax);
	}

	@Override
	public void resize(final int width, final int height) {
		this.lastResizeWidth = width;
		this.lastResizeHeight = height;
		this.appliedAspect = RtsOverlayState.get().aspect();
		this.cameraManager.resize(setupWorldFrameViewport(width, height));
		this.infoPanel.positionPortrait();
		this.groups.anchorHeroBar();
		this.cinematics.anchorCinematicPanel();
		this.menus.anchorTimeIndicator();
		// Timer dialogs and the leaderboard follow the right screen edge, which moves with the window width.
		this.timerDialogSlots.clear();
		this.leaderboardSlot = -1;
		this.multiboard.resetAnchor();
		if (this.rootFrame.isAutoPosition()) {
			this.rootFrame.positionBounds(this.rootFrame, this.uiViewport);
		}
		// The frame under the mouse is another one now; the next mouse move shows its tooltip where it belongs.
		this.input.endTouchHover();
	}

	/**
	 * Reforged cinematics show the world on the whole screen, where the classic letterbox keeps the world in the
	 * area above the console.
	 */
	void updateWorldFrameViewport() {
		final boolean fullScreen = (this.reforgedCinematics && this.cinematicPanel.isVisible()) || this.mobileLayout || this.arenaHudOn;
		final Rectangle scriptRect = scriptWorldRectangle();
		final boolean scriptChanged = (scriptRect == null) ? (this.scriptWorldRect != null)
				: !scriptRect.equals(this.scriptWorldRect);
		if (((fullScreen != this.worldFrameFullScreen) || scriptChanged) && (this.worldFrameWidth > 0)) {
			this.worldFrameFullScreen = fullScreen;
			this.scriptWorldRect = scriptRect;
			this.cameraManager.resize(setupWorldFrameViewport(this.worldFrameWidth, this.worldFrameHeight));
		}
	}

	/**
	 * A script that hides the game's interface puts the world where its world frame is, which is the whole screen
	 * unless the script moves or sizes that frame; null while the classic console keeps the world to its strip.
	 */
	private Rectangle scriptWorldRectangle() {
		final ScriptUiState state = this.war3MapViewer.scriptUiState;
		if (!state.isOriginFramesHidden() || (this.worldFrameWidth <= 0)) {
			return null;
		}
		final UIFrame frame = state.getWorldFrame();
		if (frame == null) {
			return new Rectangle(0, 0, this.worldFrameWidth, this.worldFrameHeight);
		}
		final float uiWidth = this.uiViewport.getWorldWidth();
		final float uiHeight = this.uiViewport.getWorldHeight();
		final float left = frame.getFramePointX(FramePoint.LEFT);
		final float right = frame.getFramePointX(FramePoint.RIGHT);
		final float bottom = frame.getFramePointY(FramePoint.BOTTOM);
		final float top = frame.getFramePointY(FramePoint.TOP);
		if (!(right > left) || !(top > bottom) || !(uiWidth > 0) || !(uiHeight > 0)) {
			return new Rectangle(0, 0, this.worldFrameWidth, this.worldFrameHeight);
		}
		final float scaleX = this.worldFrameWidth / uiWidth;
		final float scaleY = this.worldFrameHeight / uiHeight;
		final int x0 = Math.max(0, Math.round(left * scaleX));
		final int y0 = Math.max(0, Math.round(bottom * scaleY));
		final int x1 = Math.min(this.worldFrameWidth, Math.round(right * scaleX));
		final int y1 = Math.min(this.worldFrameHeight, Math.round(top * scaleY));
		if ((x1 <= x0) || (y1 <= y0)) {
			return new Rectangle(0, 0, this.worldFrameWidth, this.worldFrameHeight);
		}
		return new Rectangle(x0, y0, x1 - x0, y1 - y0);
	}

	private float smoothedX = Float.NaN;
	private float smoothedY;
	private float smoothedHeight;

	/**
	 * The camera follows a blurred ground height, not the height under the target: on 1.29 it sits tens of units
	 * under a hilltop and above a valley floor. A Gaussian over the ground heights fits the measured points.
	 */
	private float smoothedGroundHeight(final float x, final float y) {
		if ((x == this.smoothedX) && (y == this.smoothedY)) {
			return this.smoothedHeight;
		}
		float sum = 0;
		float weights = 0;
		for (int dy = -CAMERA_HEIGHT_RADIUS; dy <= CAMERA_HEIGHT_RADIUS; dy++) {
			for (int dx = -CAMERA_HEIGHT_RADIUS; dx <= CAMERA_HEIGHT_RADIUS; dx++) {
				final float distance2 = ((dx * dx) + (dy * dy)) * CAMERA_HEIGHT_STEP * CAMERA_HEIGHT_STEP;
				final float weight = (float) Math.exp(-0.5 * distance2
						/ (CAMERA_HEIGHT_SIGMA * CAMERA_HEIGHT_SIGMA));
				sum += weight * this.war3MapViewer.terrain.getGroundHeight(x + (dx * CAMERA_HEIGHT_STEP),
						y + (dy * CAMERA_HEIGHT_STEP));
				weights += weight;
			}
		}
		this.smoothedX = x;
		this.smoothedY = y;
		this.smoothedHeight = sum / weights;
		return this.smoothedHeight;
	}

	/**
	 * The Classic console definitions (1.29 to 1.31) have no backdrop, yet their tiles are transparent in the lower part
	 * of the openings too, from about 0.117 down, where the world is still drawn to 0.111; the same black backdrop as
	 * the later definitions' fills that strip.
	 */
	private BackdropFrame createClassicConsoleBackdrop() {
		final BackdropFrame backdrop = new BackdropFrame("ConsoleUIBackdrop", this.consoleUI, false, false,
				this.rootFrame.loadTexture("Textures\\Black32.blp"), EnumSet.noneOf(BackdropCornerFlags.class), 0, 0,
				new Vector4Definition(0, 0, 0, 0), null, false);
		backdrop.setHeight(GameUI.convertY(this.uiViewport, CLASSIC_CONSOLE_BACKDROP_HEIGHT));
		backdrop.addSetPoint(new SetPoint(FramePoint.BOTTOMLEFT, this.consoleUI, FramePoint.BOTTOMLEFT, 0, 0));
		backdrop.addSetPoint(new SetPoint(FramePoint.BOTTOMRIGHT, this.consoleUI, FramePoint.BOTTOMRIGHT, 0, 0));
		return backdrop;
	}

	/** Whether the hover tip, as placed, reaches the top menu bar, the resource bar or above the world's top edge. */
	private boolean hovertipOverTopBar() {
		final Rectangle tip = ((AbstractRenderableFrame) this.hovertipFrame).getRenderBounds();
		final Rectangle menus = topBarBounds(this.upperButtonBar);
		final Rectangle resources = topBarBounds(this.resourceBar);
		final float worldTop = worldBarClip(this.hovertipClipTemp) ? this.hovertipClipTemp.y + this.hovertipClipTemp.height
				: Float.MAX_VALUE;
		return tipReachesTopBar(tip, worldTop, menus, resources);
	}

	private static Rectangle topBarBounds(final UIFrame bar) {
		return ((bar != null) && bar.isVisible() && (bar instanceof AbstractRenderableFrame))
				? ((AbstractRenderableFrame) bar).getRenderBounds() : null;
	}

	static boolean tipReachesTopBar(final Rectangle tip, final float worldTop, final Rectangle... bars) {
		for (final Rectangle bar : bars) {
			if ((bar != null) && tip.overlaps(bar)) {
				return true;
			}
		}
		return (tip.y + tip.height) > worldTop;
	}

	/**
	 * Whether a world bar with these bounds reaches into the interface at the top of the screen: the menu and resource
	 * bars, the clock, the Hero Arena scheme's bar and a shown multiboard. Such a bar is hidden whole, as nothing of the
	 * interface may be covered; the clock is a model, drawn under the bars, so it would not cover the bar itself.
	 */
	boolean worldBarUnderTopHud(final Rectangle bar) {
		if (!worldBarClip(this.topHudTemp)) {
			return false;
		}
		return this.multiboard.overlaps(bar) || reachesTopHud(bar, arenaTopLimit(), clockBounds(this.topHudTemp),
				topBarBounds(this.upperButtonBar), topBarBounds(this.resourceBar));
	}

	/**
	 * @param arenaLimit the bottom of the Hero Arena scheme's bar and board, NaN without them; across the whole width
	 * @param hud the rectangles of the interface, null for one not shown
	 */
	static boolean reachesTopHud(final Rectangle bar, final double arenaLimit, final Rectangle... hud) {
		for (final Rectangle frame : hud) {
			if ((frame != null) && bar.overlaps(frame)) {
				return true;
			}
		}
		return !Double.isNaN(arenaLimit) && ((bar.y + bar.height) > arenaLimit);
	}

	/** The clock's housing hangs from the middle of the top of the 4:3 design, lower than the bars beside it. */
	private Rectangle clockBounds(final Rectangle out) {
		final float minWidth = this.uiViewport.getMinWorldWidth();
		final float minHeight = this.uiViewport.getMinWorldHeight();
		final float top = minHeight + Math.min(0, this.uiViewport.getWorldHeight() - minHeight);
		final float halfWidth = GameUI.convertX(this.uiViewport, CLOCK_HALF_WIDTH);
		final float height = GameUI.convertY(this.uiViewport, CLOCK_HEIGHT);
		return out.set((minWidth / 2) - halfWidth, top - height, halfWidth * 2, height);
	}

	/**
	 * The part of the UI the world bars are shown in, for the classic console: below the top bar, above the console.
	 * False when the world fills the screen and nothing is to be clipped.
	 */
	boolean worldBarClip(final Rectangle out) {
		if (this.worldFrameFullScreen || (this.scriptWorldRect != null) || !this.consoleUI.isVisible()) {
			return false;
		}
		final boolean packageInterface = this.war3MapViewer.isPackageInterface();
		final float height = this.uiViewport.getWorldHeight();
		// A larger interface shows only the lower part of its design, so the console takes more of what is shown.
		final float designShare = Math.max(1, this.uiViewport.getMinWorldHeight() / height);
		final float bottom = (packageInterface ? 0.21333f : 0.21f) * height * designShare;
		final float top = height - (packageInterface ? 0 : 0.025f * height * designShare);
		final float left = (this.uiViewport.getMinWorldWidth() - this.uiViewport.getWorldWidth()) / 2;
		out.set(left, bottom, this.uiViewport.getWorldWidth(), top - bottom);
		return true;
	}

	private Rectangle setupWorldFrameViewport(final int width, final int height) {
		this.worldFrameWidth = width;
		this.worldFrameHeight = height;
		if (this.scriptWorldRect != null) {
			// A script that sets its own world rectangle knows what it wants, so no bar is put around it.
			this.tempRect.set(this.scriptWorldRect);
			this.cameraManager.setProjectionHeightScale(1);
			this.worldBarCount = 0;
			return this.tempRect;
		}
		this.tempRect.x = 0;
		this.tempRect.width = width;
		if (this.worldFrameFullScreen) {
			this.tempRect.y = 0;
			this.tempRect.height = height;
			this.cameraManager.setProjectionHeightScale(1);
			applyWorldAspect(width, height);
			return this.tempRect;
		}
		// The classic world is projected into the strip between the top bar (0.015 of the 0.6 high UI) and the console
		// (from 0.126), but drawn up to the screen edge, since the bar's tiles leave its corners clear; so the
		// viewport is as tall as that strip is far from the screen top, with the field of view stretched to match.
		// The packages' world is projected into everything above their console.
		final boolean packageInterface = this.war3MapViewer.isPackageInterface();
		final float bottomHeight = (packageInterface ? 0.21333f : 0.21f) * height;
		final float topHeight = packageInterface ? 0 : 0.025f * height;
		final float stripHeight = height - topHeight - bottomHeight;
		final float viewportHeight = packageInterface ? stripHeight : stripHeight + topHeight * 2;
		this.tempRect.y = height - (int) viewportHeight;
		this.tempRect.height = (int) viewportHeight;
		this.cameraManager.setProjectionHeightScale(viewportHeight / stripHeight);
		applyWorldAspect(width, height);
		return this.tempRect;
	}

	/**
	 * Shrinks the world to the picture shape the player chose and notes the bars that stay black, so a phone can show
	 * the same framing as a desktop. Only the world moves: the interface keeps the whole screen, because its layout is
	 * built from proportions of the screen and would be cut otherwise.
	 */
	private void applyWorldAspect(final int width, final int height) {
		this.worldBarCount = 0;
		final float ratio = RtsOverlayState.get().aspectRatio();
		if ((ratio <= 0) || (this.tempRect.width <= 0) || (this.tempRect.height <= 0)) {
			return;
		}
		final float current = this.tempRect.width / this.tempRect.height;
		float worldWidth = this.tempRect.width;
		float worldHeight = this.tempRect.height;
		if (current > ratio) {
			worldWidth = worldHeight * ratio;
		}
		else if (current < ratio) {
			worldHeight = worldWidth / ratio;
		}
		else {
			return;
		}
		final float left = this.tempRect.x + ((this.tempRect.width - worldWidth) / 2f);
		final float bottom = this.tempRect.y + ((this.tempRect.height - worldHeight) / 2f);
		if (current > ratio) {
			this.worldBars[0].set(0, 0, left, height);
			this.worldBars[1].set(left + worldWidth, 0, Math.max(0, width - (left + worldWidth)), height);
			this.worldBarCount = 2;
		}
		else {
			this.worldBars[0].set(0, 0, width, bottom);
			this.worldBars[1].set(0, bottom + worldHeight, width, Math.max(0, height - (bottom + worldHeight)));
			this.worldBarCount = 2;
		}
		this.tempRect.set(left, bottom, worldWidth, worldHeight);
	}

	/**
	 * Re-lays the world out when the player picks another picture shape while a game runs, so the choice needs no
	 * restart and no resize of the window.
	 */
	private void applyAspectIfChanged() {
		if (this.appliedAspect == RtsOverlayState.get().aspect()) {
			return;
		}
		this.appliedAspect = RtsOverlayState.get().aspect();
		if ((this.lastResizeWidth > 0) && (this.lastResizeHeight > 0)) {
			this.cameraManager.resize(setupWorldFrameViewport(this.lastResizeWidth, this.lastResizeHeight));
		}
	}

	/**
	 * @param out filled with the black bars around the world, if any
	 * @return how many of the two entries were filled
	 */
	public int worldBars(final Rectangle[] out) {
		final int count = this.worldBarCount;
		for (int i = 0; (i < count) && (i < out.length); i++) {
			out[i].set(this.worldBars[i]);
		}
		return Math.min(count, out.length);
	}

	public void positionPortrait() {
		this.infoPanel.positionPortrait();
	}

	@Override
	public void lifeChanged() {
		unitStateChanged(this.unitStateSent, UNIT_LIFE, this.infoPanel::lifeChanged);
	}

	@Override
	public void hideStateChanged() {
		unitStateChanged(this.unitStateSent, UNIT_HIDDEN, this.infoPanel::hideStateChanged);
	}

	@Override
	public void manaChanged() {
		unitStateChanged(this.unitStateSent, UNIT_MANA, this.infoPanel::manaChanged);
	}

	@Override
	public void goldChanged() {
		if (!isSimulationThreadCall()) {
			this.menus.goldChanged();
		}
	}

	@Override
	public void lumberChanged() {
		if (!isSimulationThreadCall()) {
			this.menus.lumberChanged();
		}
	}

	@Override
	public void foodChanged() {
		if (!isSimulationThreadCall()) {
			this.menus.foodChanged();
		}
	}

	/**
	 * A replay's Restart, or a seek back: the replay is loaded again and plays from its start at normal speed, on to
	 * the step undrawn.
	 */
	private void restartReplay(final int startTick) {
		final ReplaySession session = this.war3MapViewer.getReplaySession();
		if (!(session instanceof ReplayPlayback) || (((ReplayPlayback) session).getFile() == null)) {
			return;
		}
		final ReplayPlayback playback = (ReplayPlayback) session;
		this.war3MapViewer.getGameExit().setNextReplay(playback.getFile(), startTick, playback.isForced());
		this.war3MapViewer.setGamePaused(War3MapViewer.PauseSource.MENU, false);
		quitMission();
	}

	@Override
	public void upkeepChanged() {
		if (!isSimulationThreadCall()) {
			this.menus.upkeepChanged();
		}
	}

	@Override
	public void heroDeath() {
		afterSimulation(() -> {
			if (this.selectedUnit != null) {
				if (this.selectedUnit.getSimulationUnit().getUnitType().isRevivesHeroes()) {
					this.infoPanel.reloadSelectedUnitUI(this.selectedUnit);
				}
			}
		});
	}

	@Override
	public void heroTokensChanged() {
		// A hero token makes the heroes an altar trains free, which its buttons show.
		reloadSelectedUnitPanel();
	}

	@Override
	public void ordersChanged() {
		unitStateChanged(this.unitStateSent, UNIT_ORDERS, () -> {
			this.infoPanel.reloadSelectedUnitUI(this.selectedUnit);
			if (this.mouseOverUIFrame instanceof ClickableActionFrame) {
				this.tooltips.loadTooltip((ClickableActionFrame) this.mouseOverUIFrame);
			}
		});
	}

	private void reloadSelectedUnitPanel() {
		unitStateChanged(this.unitStateSent, UNIT_PANEL,
				() -> this.infoPanel.reloadSelectedUnitUI(this.selectedUnit));
	}

	@Override
	public void heroStatsChanged() {
		reloadSelectedUnitPanel();
	}

	@Override
	public void attacksChanged() {
		reloadSelectedUnitPanel();
	}

	@Override
	public void abilitiesChanged() {
		reloadSelectedUnitPanel();
	}

	@Override
	public void upgradesChanged() {
		reloadSelectedUnitPanel();
	}

	@Override
	public void inventoryChanged() {
		reloadSelectedUnitPanel();
	}

	@Override
	public void itemChargesChanged() {
		reloadSelectedUnitPanel();
	}

	@Override
	public void queueChanged() {
		reloadSelectedUnitPanel();
	}

	public RenderUnit getSelectedUnit() {
		return this.selectedUnit;
	}

	/** How many units the player has selected, which a map's platform natives can ask for. */
	public int getSelectedUnitCount() {
		return this.selectedUnits == null ? 0 : this.selectedUnits.size();
	}

	/** Window pixel (from the top left) of the middle of a command card button; false when it is not shown. */
	public boolean commandCardScreenPoint(final int column, final int row, final int[] out) {
		if ((row < 0) || (row >= COMMAND_CARD_HEIGHT) || (column < 0) || (column >= COMMAND_CARD_WIDTH)) {
			return false;
		}
		final CommandCardIcon icon = this.commandCard[row][column];
		if (!icon.isVisible()) {
			return false;
		}
		screenCoordsVector.set(icon.getFramePointX(FramePoint.CENTER), icon.getFramePointY(FramePoint.CENTER));
		this.uiViewport.project(screenCoordsVector);
		out[0] = Math.round(screenCoordsVector.x);
		out[1] = Gdx.graphics.getHeight() - Math.round(screenCoordsVector.y);
		return true;
	}

	/** Opens the editor of the touch buttons on this interface; the game stands still while it is open. */
	void openTouchLayoutEditor() {
		if (this.layoutEditor == null) {
			this.layoutEditor = new HudLayoutEditor(this.rootFrame, this.uiViewport,
					this.war3MapViewer::isPackageInterface, new HudLayoutEditor.Host() {
				@Override
				public void layoutChanged() {
					MeleeUI.this.groups.anchorHeroBar();
					MeleeUI.this.groups.positionHeroBar();
				}

				@Override
				public boolean stickOnly() {
					return arenaSchemeOn();
				}

				@Override
				public void stickUsual(final float[] screen, final float[] out) {
					ringView().usualRect(TouchInputRouter.hudScale(), screen, out);
				}

				@Override
				public boolean abilitiesUsual(final float[] screen, final float[] out) {
					if (!MeleeUI.this.arenaHudOn) {
						return false;
					}
					MeleeUI.this.arenaHud.editorBlockUsual(out);
					return true;
				}

				@Override
				public void closed() {
					if (isSinglePlayerGame()) {
						MeleeUI.this.war3MapViewer.setGamePaused(War3MapViewer.PauseSource.MENU, false);
					}
				}
			});
		}
		if (isSinglePlayerGame()) {
			this.war3MapViewer.setGamePaused(War3MapViewer.PauseSource.MENU, true);
		}
		this.layoutEditor.begin();
	}

	@Override
	public boolean keyDown(final int keycode) {
		if ((this.layoutEditor != null) && this.layoutEditor.isActive()) {
			if ((keycode == Input.Keys.ESCAPE) || (keycode == Input.Keys.BACK)) {
				this.layoutEditor.back();
			}
			return true;
		}
		if ((this.rpg != null) && ((keycode == Input.Keys.ESCAPE) || (keycode == Input.Keys.BACK))
				&& this.rpg.closeShop()) return true;
		sendScriptKeyEvent(keycode, true);
		return this.input.keyDown(keycode);
	}

	@Override
	public UIFrame getOriginFrame(final int originType, final int index) {
		return this.originFrames.get(originType, index);
	}

	@Override
	public UIFrame getNamedFrame(final String name) {
		return this.originFrames.getNamed(name);
	}

	@Override
	public void setFrameEventSink(final FrameEventSink sink) {
		this.frameEvents = sink;
	}

	@Override
	public void setScriptFocus(final UIFrame frame, final boolean focus) {
		if (focus) {
			if ((frame instanceof FocusableFrame) && ((FocusableFrame) frame).isFocusable()) {
				takeScriptFocus((FocusableFrame) frame);
			}
		}
		else if (frame == this.scriptFocus) {
			takeScriptFocus(null);
		}
	}

	void takeScriptFocus(final FocusableFrame frame) {
		if (frame == this.scriptFocus) {
			return;
		}
		if (this.scriptFocus != null) {
			this.scriptFocus.onFocusLost();
		}
		this.scriptFocus = frame;
		if (frame != null) {
			frame.onFocusGained();
		}
	}

	@Override
	public CPlayerUnitOrderListener getUnitOrderListener() {
		return this.unitOrderListener;
	}

	@Override
	public CUnit getMouseFocusUnit() {
		return this.mouseOverUnit instanceof RenderUnit ? ((RenderUnit) this.mouseOverUnit).getSimulationUnit() : null;
	}

	/**
	 * Whether a trigger of the local player listens for the input event. With the simulation on its own thread it is
	 * what the frame on screen says, since the player's trigger lists are changed by that thread; here the player.
	 */
	boolean localPlayerListens(final JassGameEventsWar3 eventType) {
		final CPlayer player = this.war3MapViewer.simulation.getPlayer(this.war3MapViewer.getLocalPlayerIndex());
		return (player != null) && player.hasPlayerEvents(eventType);
	}

	/** A key the player presses reaches the key triggers of a script as a player command, like every input. */
	private void sendScriptKeyEvent(final int keycode, final boolean down) {
		final int localPlayerIndex = this.war3MapViewer.getLocalPlayerIndex();
		if ((this.unitOrderListener == null) || (localPlayerIndex < 0)) {
			return;
		}
		final int virtualKey = OsKeys.toVirtual(keycode);
		final JassGameEventsWar3 arrowEvent = OsKeys.arrowEvent(keycode, down);
		if ((arrowEvent != null) && localPlayerListens(arrowEvent)) {
			this.unitOrderListener.issueGuiPlayerEvent(arrowEvent.getEventId());
		}
		if ((virtualKey >= 0) && localPlayerListens(
				down ? JassGameEventsWar3.EVENT_PLAYER_KEY_DOWN : JassGameEventsWar3.EVENT_PLAYER_KEY_UP)) {
			this.unitOrderListener.keyEvent(virtualKey, OsKeys.heldMetaKeys(Gdx.input), down);
		}
	}

	public boolean keyTyped(final char character) {
		return this.input.keyTyped(character);
	}

	@Override
	public boolean keyUp(final int keycode) {
		sendScriptKeyEvent(keycode, false);
		return this.input.keyUp(keycode);
	}

	@Override
	public boolean scrolled(final float amountX, final float amountY) {
		return this.input.scrolled(amountX, amountY);
	}

	@Override
	public boolean touchDown(final int screenX, final int screenY, final float worldScreenY, final int button) {
		if ((this.layoutEditor != null) && this.layoutEditor.mouse(0, screenX, screenY)) {
			return true;
		}
		if ((this.rpg != null) && (button == Input.Buttons.LEFT)
				&& this.rpg.pointerDown(MOUSE_POINTER, screenX, screenY)) {
			return true;
		}
		this.input.sendMouseEvent(JassGameEventsWar3.EVENT_PLAYER_MOUSE_DOWN, screenX, screenY, worldScreenY, button);
		return this.input.touchDown(screenX, screenY, worldScreenY, button);
	}

	@Override
	public boolean touchUp(final int screenX, final int screenY, final float worldScreenY, final int button) {
		if ((this.layoutEditor != null) && this.layoutEditor.mouse(1, screenX, screenY)) {
			return true;
		}
		if ((this.rpg != null) && this.rpg.pointerUp(MOUSE_POINTER, screenX, screenY, false)) {
			return true;
		}
		this.input.sendMouseEvent(JassGameEventsWar3.EVENT_PLAYER_MOUSE_UP, screenX, screenY, worldScreenY, button);
		return this.input.touchUp(screenX, screenY, worldScreenY, button);
	}

	@Override
	public boolean mobileControlPointer(final int pointerId, final int action, final float x, final float y) {
		if (this.rpg != null) {
			switch (action) {
			case com.etheller.warsmash.input.touch.TouchTarget.POINTER_DOWN:
				return this.rpg.pointerDown(pointerId, x, y);
			case com.etheller.warsmash.input.touch.TouchTarget.POINTER_MOVE: {
				final boolean taken = this.rpg.pointerMoved(pointerId, x, y);
				this.rpg.consumeTakeover();
				return taken;
			}
			case com.etheller.warsmash.input.touch.TouchTarget.POINTER_UP:
				return this.rpg.pointerUp(pointerId, x, y, false);
			case com.etheller.warsmash.input.touch.TouchTarget.POINTER_CANCEL:
				return this.rpg.pointerUp(pointerId, x, y, true);
			default:
				return false;
			}
		}
		return false;
	}

	public void assignControlGroup(final int group, final boolean add) {
		this.groups.assignControlGroup(group, add);
	}

	public boolean selectControlGroup(final int group) {
		return this.groups.selectControlGroup(group);
	}

	public List<RenderUnit> getControlGroup(final int group) {
		return this.groups.getControlGroup(group);
	}

	public boolean isOverSlider(final int screenX, final int screenY) {
		return this.input.isOverSlider(screenX, screenY);
	}

	@Override
	public boolean touchDragged(final int screenX, final int screenY, final float worldScreenY, final int pointer) {
		if ((this.layoutEditor != null) && this.layoutEditor.mouse(2, screenX, screenY)) {
			return true;
		}
		if ((this.rpg != null) && this.rpg.pointerMoved(MOUSE_POINTER, screenX, screenY)) {
			if (this.rpg.consumeTakeover()) {
				this.input.cancelPointerDrag();
			}
			return true;
		}
		this.input.sendMouseEvent(JassGameEventsWar3.EVENT_PLAYER_MOUSE_MOVE, screenX, screenY, worldScreenY, 0);
		return this.input.touchDragged(screenX, screenY, worldScreenY, pointer);
	}

	@Override
	public boolean isOverClickableUi(final int screenX, final int screenY) {
		return this.input.isOverClickableUi(screenX, screenY);
	}

	@Override
	public PointKind pointKindAt(final int screenX, final int screenY) {
		return this.input.pointKindAt(screenX, screenY);
	}

	@Override
	public boolean hasOrderableSelection() {
		return this.input.hasOrderableSelection();
	}

	@Override
	public int selectionRoles() {
		return this.input.selectionRoles();
	}

	@Override
	public boolean isOwnOrderTargetAt(final int screenX, final int screenY) {
		return this.input.isOwnOrderTargetAt(screenX, screenY);
	}

	@Override
	public boolean isOverMinimap(final int screenX, final int screenY) {
		return this.input.isOverMinimap(screenX, screenY);
	}

	@Override
	public int autoSelectionCapabilities() {
		return this.input.autoSelectionCapabilities();
	}

	@Override
	public com.etheller.warsmash.input.touch.AutoMouseResolver.TargetKind autoTargetKindAt(final int screenX,
			final int screenY) {
		return this.input.autoTargetKindAt(screenX, screenY);
	}

	@Override
	public void attackMoveAt(final int screenX, final int screenY) {
		this.input.attackMoveAt(screenX, screenY);
	}

	@Override
	public boolean isOverInventorySlot(final int screenX, final int screenY) {
		return this.commands.isOverInventorySlot(screenX, screenY);
	}

	@Override
	public boolean isOverAutocastButton(final int screenX, final int screenY) {
		return this.commands.isOverAutocastButton(screenX, screenY);
	}

	@Override
	public int inventorySlotAt(final int screenX, final int screenY) {
		return this.commands.inventorySlotAt(screenX, screenY);
	}

	@Override
	public boolean isCarryingItem() {
		return this.draggingItem != null;
	}

	@Override
	public void cancelCarriedItem() {
		this.commands.cancelCarriedItem();
	}

	@Override
	public boolean isOverInterface(final int screenX, final int screenY) {
		return this.input.isOverInterface(screenX, screenY);
	}

	@Override
	public boolean hasActiveCommand() {
		return this.commands.hasActiveCommand();
	}

	@Override
	public boolean isPlacingBuilding() {
		return this.commands.isPlacingBuilding();
	}

	@Override
	public boolean screenToWorld(final int screenX, final int screenY, final float[] out) {
		return this.input.screenToWorld(screenX, screenY, out);
	}

	@Override
	public void worldToScreen(final float[] world, final float[] out) {
		this.input.worldToScreen(world, out);
	}

	@Override
	public int touchOverlaySlotAt(final int screenX, final int screenY) {
		return this.groups.touchOverlaySlotAt(screenX, screenY);
	}

	@Override
	public void selectControlGroupSlot(final int slot) {
		this.groups.selectControlGroupSlot(slot);
	}

	@Override
	public void assignControlGroupSlot(final int slot, final boolean add) {
		this.groups.assignControlGroupSlot(slot, add);
	}

	@Override
	public void dragControlGroupSlot(final int slot, final int screenX, final int screenY, final boolean drop) {
		this.groups.dragControlGroupSlot(slot, screenX, screenY, drop);
	}

	@Override
	public void noteAlertPosition(final int playerIndex, final float x, final float y) {
		this.minimapPanel.noteAlertPosition(playerIndex, x, y);
	}

	@Override
	public void unitAttacked(final CUnit unit, final CUnit attacker) {
		this.minimapPanel.unitAttacked(unit, attacker);
		this.groups.unitAttacked(unit, attacker);
	}

	@Override
	public void heroDied(final CUnit hero) {
		this.messages.heroDied(hero);
	}

	@Override
	public void cancelPointerDrag() {
		this.input.cancelPointerDrag();
	}

	@Override
	public boolean skipCinematic() {
		return this.cinematics.skipCinematic();
	}

	@Override
	public void endTouchHover() {
		this.input.endTouchHover();
	}

	@Override
	public boolean touchScrollBounds(final float[] out) {
		if (!this.userControlEnabled || this.cinematicPanel.isVisible()) {
			return false;
		}
		final float left = this.uiViewport.getScreenX();
		final float top = this.uiViewport.getScreenY();
		final float height = this.uiViewport.getScreenHeight();
		out[0] = left;
		out[1] = top;
		out[2] = left + this.uiViewport.getScreenWidth();
		out[3] = top + height;
		if (worldBarClip(this.touchScrollRect)) {
			// The console's top edge, from the bottom of the interface as the viewport shows it.
			out[3] = top + (height * (1 - (this.touchScrollRect.y / this.uiViewport.getWorldHeight())));
		}
		return true;
	}

	@Override
	public void touchScroll(final float right, final float up) {
		if ((right != 0) || (up != 0)) {
			this.arenaFollow = false;
		}
		this.cameraManager.touchScroll(right, up);
	}

	private void closeArenaControls() {
		this.arenaFollow = false;
		this.arenaHeldSlot = -1;
		if (this.arenaLock != null) {
			this.arenaLock.clear();
		}
		this.arenaLockedUnit = null;
		this.stickDriving = false;
		if (this.stick != null) {
			this.stick.release();
			this.stick = null;
		}
		this.stickUnits = Collections.emptyList();
		if (this.arenaBar != null) {
			this.arenaBar.dispose();
			this.arenaBar = null;
		}
		if (this.ringView != null) {
			this.ringView.dispose();
			this.ringView = null;
		}
		this.arenaSkin = null;
		this.arenaChosenHero = null;
		this.arenaCheckedSelection = null;
		this.arenaDeadHero = null;
		this.arenaFollowAsked = false;
	}

	/** The player's Hero Arena settings, changed live from Options. */
	ArenaSettings arenaSettings() {
		return TouchInputRouter.installedArenaSettings();
	}

	/** Whether the Hero Arena scheme is in force, which brings the ring and the bar of the teams' heroes. */
	boolean arenaSchemeOn() {
		return TouchInputRouter.isHeroArenaActive()
				&& !this.war3MapViewer.isReplayPlayback();
	}

	/** Whether the player has the control of the game and no menu or screen covers it. */
	private boolean arenaShown() {
		return this.userControlEnabled && !this.cinematicPanel.isVisible() && !this.scoreScreen.isVisible()
				&& !this.smashEscMenu.isVisible();
	}

	/** The teams' bar takes the lists the frame carries; the simulation thread makes them. */
	private void updateArenaRoster() {
		if (arenaSchemeOn()) {
			this.arenaRoster.readFrom(this.commands.frameState(false).arena.roster);
		}
	}

	private ThumbRingView ringView() {
		if (this.ringView == null) {
			this.ringView = new ThumbRingView(this.uiViewport, this.war3MapViewer::isPackageInterface,
					arenaSkin());
		}
		return this.ringView;
	}

	private ArenaSkin arenaSkin() {
		if (this.arenaSkin == null) {
			this.arenaSkin = new ArenaSkin(this.rootFrame, this.war3MapViewer.isPackageInterface());
		}
		return this.arenaSkin;
	}

	private HeroArenaBar arenaBar() {
		if (this.arenaBar == null) {
			this.arenaBar = new HeroArenaBar(this.uiViewport, this.war3MapViewer::isPackageInterface,
					this::topBarFramesBottom,
					this.rootFrame.generateFont(0.011f), new HeroArenaBar.Texts() {
						@Override
						public String backIn(final String time) {
							return MeleeUI.this.rootFrame.smashString("SMASH_HERO_ARENA_BACK_IN", "Back in %s")
									.replace("%s", time);
						}

						@Override
						public String dead() {
							return MeleeUI.this.rootFrame.smashString("SMASH_HERO_ARENA_DEAD", "Dead");
						}

						@Override
						public String unknownHero() {
							return MeleeUI.this.rootFrame.smashString("SMASH_HERO_ARENA_UNSEEN", "Not seen yet");
						}

						@Override
						public String levelOf(final int level) {
							return MeleeUI.this.rootFrame.smashString("SMASH_HERO_ARENA_LEVEL", "level %d")
									.replace("%d", Integer.toString(level));
						}
					}, arenaSkin());
		}
		return this.arenaBar;
	}

	/** The lowest edge of the drawn top menu and resource bars in viewport units, NaN while neither is shown. */
	private double topBarFramesBottom() {
		float bottom = Float.NaN;
		for (final Rectangle bar : new Rectangle[] { topBarBounds(this.upperButtonBar), topBarBounds(this.resourceBar) }) {
			if (bar != null) {
				bottom = Float.isNaN(bottom) ? bar.y : Math.min(bottom, bar.y);
			}
		}
		return bottom;
	}

	private Texture arenaIcon(final War3ID type, final boolean dead) {
		final UnitIconUI ui = this.war3MapViewer.getAbilityDataUI().getUnitUI(type);
		return ui == null ? null : dead ? ui.getIconDisabled() : ui.getIcon();
	}

	/**
	 * The hero the stick walks and the ring brings the camera back to: of the player's heroes the one it selected alone
	 * last, while it lives, else the first living one, else the first.
	 */
	private CUnit arenaHero() {
		return ArenaHeroPick.pick(this.arenaChosenHero, this.localPlayer.getHeroes(), this.arenaHeroCheck);
	}

	private HeroArenaHud arenaHud() {
		if (this.arenaHud == null) {
			this.arenaHud = new HeroArenaHud(this);
		}
		return this.arenaHud;
	}

	/** Whether the Hero Arena console stands in the place of the classic one now. */
	boolean arenaHudOn() {
		return this.arenaHudOn;
	}

	/**
	 * Every frame: the Hero Arena scheme puts its console in the place of the classic one, which stays made and is only
	 * hidden, and gives it back when the scheme is left or a map script takes the interface over.
	 */
	private void updateArenaHud() {
		final boolean on = arenaSchemeOn() && !this.war3MapViewer.scriptUiState.isOriginFramesHidden();
		if (on != this.arenaHudOn) {
			this.arenaHudOn = on;
			this.arenaWriter.setOn(on);
			this.arenaWriter.setLocalPlayer(this.localPlayer.getId());
			arenaWriterSource();
			this.commands.frames().inputsChanged();
			if (on) {
				arenaHud();
				this.meleeUIMinimap.getDisplayArea(this.arenaHudMinimapBefore);
			}
			else {
				this.arenaHud.cancelPointer();
				this.arenaHud.window().reset();
				this.meleeUIMinimap.setDisplayArea(this.arenaHudMinimapBefore.x, this.arenaHudMinimapBefore.y,
						this.arenaHudMinimapBefore.width, this.arenaHudMinimapBefore.height);
			}
			replaceConsole(on);
			this.infoPanel.positionPortrait();
			this.groups.anchorHeroBar();
			this.groups.positionHeroBar();
			this.meleeUIMinimap.setKeepIconsInside(on);
		}
		if (!on) {
			return;
		}
		this.arenaHud.layout();
		this.arenaHud.minimapBounds(this.arenaHudMinimap);
		this.meleeUIMinimap.setDisplayArea(this.arenaHudMinimap[0], this.arenaHudMinimap[1], this.arenaHudMinimap[2],
				this.arenaHudMinimap[3]);
		this.infoPanel.positionPortrait();
	}

	/** Hides or shows again the frames of the classic console that the Hero Arena console takes the place of. */
	private void replaceConsole(final boolean replaced) {
		if (this.consoleUI instanceof AbstractUIFrame) {
			for (final UIFrame child : ((AbstractUIFrame) this.consoleUI).getChildFrames()) {
				// The top bar, its art and the resources stay; they belong to the console only as frames.
				if ((child != this.resourceBar) && (child != this.upperButtonBar) && !inConsoleTopStrip(child)) {
					replace(child, replaced);
				}
			}
		}
		replace(this.smashSimpleInfoPanel, replaced);
		replace(this.smashCommandButtons, replaced);
		replace(this.inventoryBarFrame, replaced);
		for (final CommandCardIcon[] row : this.commandCard) {
			for (final CommandCardIcon icon : row) {
				if (icon != null) {
					icon.setModelsReplaced(replaced);
				}
			}
		}
		for (final CommandCardIcon[] row : this.inventoryIcons) {
			for (final CommandCardIcon icon : row) {
				if (icon != null) {
					icon.setModelsReplaced(replaced);
				}
			}
		}
	}

	/**
	 * The art of the top bar, which the console's frame holds together with its bottom: a child of the console whose
	 * art lies wholly in the strip along the top of the screen, whatever its name or how the data groups it (a frame of
	 * textures in one skin, loose textures in another).
	 */
	private boolean inConsoleTopStrip(final UIFrame frame) {
		if (frame instanceof AbstractUIFrame) {
			final List<UIFrame> children = ((AbstractUIFrame) frame).getChildFrames();
			if (!children.isEmpty()) {
				for (final UIFrame child : children) {
					if (!inConsoleTopStrip(child)) {
						return false;
					}
				}
				return true;
			}
		}
		if (!(frame instanceof AbstractRenderableFrame)) {
			return false;
		}
		final Rectangle bounds = ((AbstractRenderableFrame) frame).getRenderBounds();
		return (bounds != null) && (bounds.height > 0) && (bounds.y >= (this.uiViewport.getWorldHeight() * 0.88f));
	}

	private static void replace(final UIFrame frame, final boolean replaced) {
		if (frame instanceof AbstractRenderableFrame) {
			((AbstractRenderableFrame) frame).setReplaced(replaced);
		}
	}

	/**
	 * What the frame says of the unit the Hero Arena console shows, null while the console shows none: nothing is
	 * selected, or the frame is older than the selection.
	 */
	private ArenaHudModel arenaHudModel() {
		final RenderUnit selected = this.selectedUnit;
		if (selected == null) {
			return null;
		}
		final ArenaHudModel model = this.commands.frameState(false).arena;
		return model.written && (model.unit == selected.getSimulationUnit().getHandleId()) ? model : null;
	}

	/** The unit the Hero Arena console shows: the selected one. */
	private CUnit arenaHudUnit() {
		return this.selectedUnit == null ? null : this.selectedUnit.getSimulationUnit();
	}

	/** The portrait's place while the Hero Arena console shows it, null while the classic console does. */
	Rectangle arenaHudPortraitBounds(final Rectangle out) {
		if (!this.arenaHudOn) {
			return null;
		}
		// With nothing selected, as after the hero dies, the portrait has no model and its window would stay black.
		if (this.arenaHud.window().isModal() || (arenaHudUnit() == null)) {
			return out.set(0, 0, 0, 0);
		}
		return this.arenaHud.portraitBounds(out);
	}

	/** The hero the Hero Arena console buys for and attacks with. */
	CUnit arenaHudBuyer() {
		return arenaHero();
	}

	@Override
	public boolean touchArenaHud(final PointerEvent.Action action, final int pointer, final float screenX,
			final float screenY, final long timeMillis) {
		if ((action == PointerEvent.Action.DOWN)
				&& (!this.arenaHudOn || !arenaShown() || (this.layoutEditor != null && this.layoutEditor.isActive()))) {
			return false;
		}
		if (this.arenaHud == null) {
			return false;
		}
		return this.arenaHud.pointer(action, pointer, screenX, screenY, timeMillis);
	}

	/**
	 * The Attack button: the hero attacks the target the player chose (the locked one, else an enemy or a gate
	 * selected), else the closest enemy in the search circle, and with no unit there a destructable the attack can hit
	 * (a gate), by an ordinary attack order, which the lock then keeps to as it keeps to one the player gave.
	 */
	void arenaHudAttack() {
		final CUnit hero = arenaHero();
		if ((hero == null) || hero.isDead() || (this.unitOrderListener == null)) {
			return;
		}
		final CAbilityAttack attack = hero.getFirstAbilityOfType(CAbilityAttack.class);
		if (attack == null) {
			return;
		}
		int chosen = this.arenaLock.target();
		CUnit chosenUnit = arenaLockUnit(chosen, this.arenaLock.targetSerial());
		if ((chosen == 0) && (this.selectedUnits.size() == 1)) {
			final CUnit selected = this.selectedUnits.get(0).getSimulationUnit();
			if ((selected != null) && (selected != hero) && !selected.isUnitAlly(this.localPlayer)) {
				chosen = selected.getHandleId();
				chosenUnit = selected;
			}
		}
		boolean chosenAttackable = (chosenUnit != null) && (arenaLockLost(chosenUnit) == null);
		final RenderDestructable selectedDestructable = this.input.selectedDestructable();
		if ((chosen == 0) && (selectedDestructable != null)
				&& arenaCanAttackDestructable(hero, attack, selectedDestructable.getSimulationDestructable())) {
			chosen = selectedDestructable.getSimulationDestructable().getHandleId();
			chosenAttackable = true;
		}
		final float radius = ArenaAttackPick.radius(arenaAttackRange(hero), arenaSettings().attackReachScale());
		this.arenaCandidates.clear();
		for (final CUnit unit : this.war3MapViewer.simulation.getUnits()) {
			if ((unit == hero) || unit.isDead() || (Math.abs(unit.getX() - hero.getX()) > radius)
					|| (Math.abs(unit.getY() - hero.getY()) > radius) || (arenaLockLost(unit) != null)) {
				continue;
			}
			this.arenaCandidates.add(unit);
		}
		final CSimulation game = this.war3MapViewer.simulation;
		game.getWorldCollision().enumDestructablesInRange(hero.getX(), hero.getY(), radius, (destructable) -> {
			if (arenaCanAttackDestructable(hero, attack, destructable)) {
				this.arenaCandidates.add(destructable);
			}
			return false;
		});
		final int target = ArenaAttackPick.pick(chosen, chosenAttackable, hero.getX(), hero.getY(), radius,
				this.arenaCandidates);
		TouchInputRouter.debug("arena attack button: target " + target);
		if (target == 0) {
			return;
		}
		issueArenaAttack(hero, target, 0, 0, false);
	}

	/**
	 * Whether the hero's attack order can be given on the destructable: it stands, can be damaged and the hero's
	 * attack is allowed to target it (a gate or rocks for most heroes, a tree only for attacks that hit trees).
	 */
	private boolean arenaCanAttackDestructable(final CUnit hero, final CAbilityAttack attack,
			final CDestructable destructable) {
		if (destructable.isDead() || destructable.isInvulnerable() || destructable.isRemovalQueued()
				|| destructable.isRemovedFromGame()) {
			return false;
		}
		CWidgetAbilityTargetCheckReceiver.INSTANCE.reset();
		attack.checkCanTarget(this.war3MapViewer.simulation, hero, this.localPlayer.getId(), OrderIds.attack, false,
				destructable, CWidgetAbilityTargetCheckReceiver.INSTANCE);
		return CWidgetAbilityTargetCheckReceiver.INSTANCE.getTarget() != null;
	}

	/**
	 * The Deny button: the hero attacks the closest unit of the player's side that is under half its life and that its
	 * attack can target, as sliding the Attack button's finger onto it does; a tower too. With none near, the
	 * interface error sound and a short message say so.
	 */
	void arenaHudDeny() {
		final CUnit hero = arenaHero();
		if ((hero == null) || hero.isDead() || (this.unitOrderListener == null)
				|| (hero.getFirstAbilityOfType(CAbilityAttack.class) == null)) {
			return;
		}
		if (!denyArenaAlly(hero, ArenaAttackPick.radius(arenaAttackRange(hero), arenaSettings().attackReachScale()))) {
			showInterfaceError(this.localPlayer.getId(),
					this.rootFrame.smashString("SMASH_ARENA_DENY_NONE", "No ally to deny"));
		}
	}

	private boolean denyArenaAlly(final CUnit hero, final float radius) {
		final CSimulation game = this.war3MapViewer.simulation;
		final CAbilityAttack attack = hero.getFirstAbilityOfType(CAbilityAttack.class);
		this.arenaCandidates.clear();
		for (final CUnit unit : game.getUnits()) {
			if ((unit == hero) || unit.isDead() || unit.isHidden() || !unit.isUnitAlly(this.localPlayer)
					|| (Math.abs(unit.getX() - hero.getX()) > radius) || (Math.abs(unit.getY() - hero.getY()) > radius)
					|| !unit.isVisible(game, this.localPlayer.getId())
					|| !ArenaAttackPick.deniable(unit.isHero(), unit.isIllusion(), unit.isInvulnerable(),
							unit.isBuilding(), arenaTower(unit), unit.getLife(), unit.getMaximumLife())) {
				continue;
			}
			CWidgetAbilityTargetCheckReceiver.INSTANCE.reset();
			attack.checkCanTarget(game, hero, this.localPlayer.getId(), OrderIds.attack, false, unit,
					CWidgetAbilityTargetCheckReceiver.INSTANCE);
			if (CWidgetAbilityTargetCheckReceiver.INSTANCE.getTarget() != null) {
				this.arenaCandidates.add(unit);
			}
		}
		final int ally = ArenaAttackPick.pickDeny(hero.getX(), hero.getY(), radius, this.arenaCandidates);
		TouchInputRouter.debug("arena deny button: deny " + ally);
		if (ally == 0) {
			return false;
		}
		issueArenaAttack(hero, ally, 0, 0, false);
		return true;
	}

	/** A tower: a building that attacks and is neither a base nor a town hall. */
	private static boolean arenaTower(final CUnit unit) {
		if (!unit.isBuilding() || unit.isUnitType(CUnitTypeJass.ANCIENT) || unit.isUnitType(CUnitTypeJass.TOWNHALL)) {
			return false;
		}
		final List<CUnitAttack> attacks = unit.getCurrentAttacks();
		return (attacks != null) && !attacks.isEmpty();
	}

	/**
	 * Attack orders of the Hero Arena console: the hero's, and, with several units selected, those of the other
	 * selected units of the player that can attack, as an ordinary attack order gives them all.
	 */
	private void issueArenaAttack(final CUnit hero, final int targetHandle, final float x, final float y,
			final boolean ground) {
		final int count = this.selectedUnits.size();
		for (int i = -1; i < (count > 1 ? count : 0); i++) {
			final CUnit unit = i < 0 ? hero : this.selectedUnits.get(i).getSimulationUnit();
			if ((unit == null) || ((i >= 0) && ((unit == hero) || unit.isDead() || unit.isHidden()
					|| (unit.getPlayerIndex() != this.localPlayer.getId())))) {
				continue;
			}
			final CAbilityAttack attack = unit.getFirstAbilityOfType(CAbilityAttack.class);
			if (attack == null) {
				continue;
			}
			if (ground) {
				this.unitOrderListener.issuePointOrder(unit.getHandleId(), attack.getHandleId(), OrderIds.attack, x, y,
						false);
			}
			else {
				this.unitOrderListener.issueTargetOrder(unit.getHandleId(), attack.getHandleId(), OrderIds.attack,
						targetHandle, false);
			}
		}
	}

	/** The second tap of a double tap on the Hero Arena Attack button: the hero stops, its swing cancelled. */
	void arenaHudStop() {
		final CUnit hero = arenaHero();
		if ((hero == null) || hero.isDead() || (this.unitOrderListener == null)) {
			return;
		}
		TouchInputRouter.debug("arena attack button: stop");
		this.unitOrderListener.issueImmediateOrder(hero.getHandleId(), 0, OrderIds.stop, false);
	}

	/**
	 * What the Hero Arena Attack button aimed at the window point (pixels, y down) would do, null when the hero cannot
	 * attack; the unit or destructable (a gate) it would attack goes to {@link #arenaAimTarget}.
	 */
	ArenaAttackButton.Aim arenaHudAimAt(final int screenX, final int screenY) {
		this.arenaAimTarget = null;
		final CUnit hero = arenaHero();
		if ((hero == null) || hero.isDead() || (hero.getFirstAbilityOfType(CAbilityAttack.class) == null)) {
			return null;
		}
		final float worldScreenY = this.war3MapViewer.canvas.getHeight() - screenY;
		final RenderWidget picked = this.war3MapViewer.rayPickUnit(screenX, worldScreenY);
		final CWidget widget = picked == null ? null : picked.getSimulationWidget();
		if (widget instanceof CDestructable) {
			// The pick gives the nearest unit or gate under the finger and a tree only when it hits no unit, so a
			// destructable here is the one the player aimed at.
			if (arenaCanAttackDestructable(hero, hero.getFirstAbilityOfType(CAbilityAttack.class),
					(CDestructable) widget)) {
				this.arenaAimTarget = widget;
				return ArenaAttackButton.Aim.ENEMY;
			}
			return ArenaAttackButton.Aim.GROUND;
		}
		final CUnit unit = widget instanceof CUnit ? (CUnit) widget : null;
		final boolean under = (unit != null) && !unit.isDead() && !unit.isHidden();
		final ArenaAttackButton.Aim aim = ArenaAttackButton.aimed(under, unit == hero,
				under && !unit.isUnitAlly(this.localPlayer),
				under && ArenaAttackPick.deniable(unit.isHero(), unit.isIllusion(), unit.isInvulnerable(),
						unit.isBuilding(), arenaTower(unit), unit.getLife(), unit.getMaximumLife()));
		if (aim != ArenaAttackButton.Aim.GROUND) {
			this.arenaAimTarget = unit;
		}
		return aim;
	}

	private CWidget arenaAimTarget;

	/**
	 * The Hero Arena Attack button let go over the world after aiming: the enemy there is attacked, an ally under half
	 * its life denied, and on the ground the hero attack-moves to the point.
	 */
	void arenaHudAim(final int screenX, final int screenY) {
		final ArenaAttackButton.Aim aim = arenaHudAimAt(screenX, screenY);
		final CUnit hero = arenaHero();
		if ((aim == null) || (hero == null) || (this.unitOrderListener == null)) {
			return;
		}
		TouchInputRouter.debug("arena attack aim: " + aim);
		if (aim == ArenaAttackButton.Aim.GROUND) {
			final float worldScreenY = this.war3MapViewer.canvas.getHeight() - screenY;
			if (this.war3MapViewer.getClickLocation(clickLocationTemp, screenX, (int) worldScreenY, true, true)) {
				issueArenaAttack(hero, 0, clickLocationTemp.x, clickLocationTemp.y, true);
			}
		}
		else {
			issueArenaAttack(hero, this.arenaAimTarget.getHandleId(), 0, 0, false);
		}
		this.arenaAimTarget = null;
	}

	/** An item carried off the Hero Arena inventory and let go over the world: dropped there, as a click would. */
	void arenaHudDropCarried(final int screenX, final int screenY) {
		if (this.draggingItem == null) {
			return;
		}
		final float worldScreenY = this.war3MapViewer.canvas.getHeight() - screenY;
		touchDown(screenX, screenY, worldScreenY, Input.Buttons.LEFT);
		touchUp(screenX, screenY, worldScreenY, Input.Buttons.LEFT);
	}

	/** The portrait of the Hero Arena console: brings the camera to the hero, as a tap on the ring does. */
	void arenaHudPortraitTapped() {
		touchCenterOnHero();
	}

	/** The units the Attack button chooses from, kept between presses. */
	/** The range of the hero's first attack, 0 for a hero that cannot attack. */
	static float arenaAttackRange(final CUnit hero) {
		final List<CUnitAttack> attacks = hero.getCurrentAttacks();
		return (attacks == null) || attacks.isEmpty() ? 0 : attacks.get(0).getRange();
	}

	private static final class ArenaCandidates implements ArenaAttackPick.Candidates {
		private final List<CWidget> widgets = new ArrayList<>();

		void clear() {
			this.widgets.clear();
		}

		void add(final CWidget widget) {
			this.widgets.add(widget);
		}

		@Override
		public int count() {
			return this.widgets.size();
		}

		@Override
		public int handleId(final int index) {
			return this.widgets.get(index).getHandleId();
		}

		@Override
		public float x(final int index) {
			return this.widgets.get(index).getX();
		}

		@Override
		public float y(final int index) {
			return this.widgets.get(index).getY();
		}

		@Override
		public boolean hero(final int index) {
			final CWidget widget = this.widgets.get(index);
			return (widget instanceof CUnit) && ((CUnit) widget).isHero();
		}

		@Override
		public boolean structure(final int index) {
			final CWidget widget = this.widgets.get(index);
			return (widget instanceof CUnit) && ((CUnit) widget).isBuilding();
		}

		@Override
		public boolean destructable(final int index) {
			return this.widgets.get(index) instanceof CDestructable;
		}
	}

	/** One of the player's heroes selected alone becomes the one the scheme acts for, a copy of the hero as well. */
	private void updateArenaChosenHero() {
		if ((this.selectedUnits.size() != 1) || !arenaSchemeOn()) {
			this.arenaCheckedSelection = null;
			return;
		}
		final RenderUnit selected = this.selectedUnits.get(0);
		if (selected == this.arenaCheckedSelection) {
			return;
		}
		final CUnit unit = selected.getSimulationUnit();
		if (this.war3MapViewer.tryWhileSimulationHeld(() -> chooseArenaHero(unit))) {
			this.arenaCheckedSelection = selected;
		}
	}

	/**
	 * A hero's death clears the selection and so hides the console; when the player's hero lives again and nothing is
	 * selected it is selected as its button on the hero bar would.
	 */
	private void reselectRevivedArenaHero() {
		if (!arenaSchemeOn() || !arenaSettings().on(ArenaSetting.RESELECT_HERO)) {
			this.arenaDeadHero = null;
			return;
		}
		// Read between two steps when one is not running; a frame that finds one running looks again on the next.
		final RenderUnit[] revived = new RenderUnit[1];
		if (!this.war3MapViewer.tryWhileSimulationHeld(() -> revived[0] = revivedArenaHeroPeer())) {
			return;
		}
		final RenderUnit renderUnit = revived[0];
		if (renderUnit == null) {
			return;
		}
		if (!this.selectedUnits.isEmpty()) {
			// The player selected something else meanwhile: that stays.
			this.arenaDeadHero = null;
			return;
		}
		if (!arenaShown() || !this.war3MapViewer.scriptUiState.isSelectionEnabled()) {
			return;
		}
		this.arenaDeadHero = null;
		final List<RenderWidget> selection = Collections.singletonList(renderUnit);
		this.input.selectWidgets(selection);
		this.war3MapViewer.doSelectUnit(selection);
	}

	/**
	 * With the simulation held: the render peer of the hero that came back to life, else null. The hero is the one
	 * chosen, or the one the stick walks when the player never chose one.
	 */
	private RenderUnit revivedArenaHeroPeer() {
		final CUnit chosen = this.arenaChosenHero != null ? this.arenaChosenHero : arenaHero();
		if ((chosen != null) && chosen.isDead()) {
			this.arenaDeadHero = chosen;
		}
		if (this.arenaDeadHero == null) {
			return null;
		}
		final CUnit hero = arenaHero();
		if ((hero == null) || hero.isDead()) {
			return null;
		}
		return this.war3MapViewer.getRenderPeer(hero);
	}

	private void chooseArenaHero(final CUnit unit) {
		if ((unit == null) || (unit == this.arenaChosenHero) || unit.isDead() || !this.arenaHeroCheck.counts(unit)
				|| (unit.getPlayerIndex() != this.localPlayer.getId()) || !this.localPlayer.getHeroes().contains(unit)) {
			return;
		}
		final CUnit before = arenaHero();
		this.arenaChosenHero = unit;
		if (before != unit) {
			// The target the other hero kept to is not this one's.
			dropArenaLock("another hero");
		}
	}

	/** A square of the Hero Arena console's row of a selection of several: that unit alone is selected. */
	void arenaHudSelectOnly(final CUnit unit) {
		final RenderUnit renderUnit = unit == null ? null : this.war3MapViewer.getRenderPeer(unit);
		if ((renderUnit == null) || !this.war3MapViewer.scriptUiState.isSelectionEnabled()) {
			return;
		}
		final List<RenderWidget> selection = Collections.singletonList(renderUnit);
		this.input.selectWidgets(selection);
		this.war3MapViewer.doSelectUnit(selection);
	}

	/** The handle of the player's own hero the bar of the teams shows, whose button is there; 0 without the bar. */
	int arenaBarOwnHero() {
		for (int i = 0; i < this.arenaRoster.allyCount(); i++) {
			final HeroArenaRoster.Slot place = this.arenaRoster.ally(i);
			if (place.mine) {
				return place.heroId;
			}
		}
		return 0;
	}

	private boolean arenaHeroKnown;
	private boolean arenaHeroDead;
	private War3ID arenaHeroType;
	private float arenaHeroX;
	private float arenaHeroY;
	private boolean arenaFocusKnown;
	private float arenaFocusX;
	private float arenaFocusY;
	private int arenaFocusHandle;

	/** With the simulation held: what the frame shows of the player's hero. */
	private void sampleArenaHero() {
		final CUnit hero = arenaHero();
		this.arenaHeroKnown = hero != null;
		if (hero != null) {
			this.arenaHeroDead = hero.isDead();
			this.arenaHeroType = hero.getTypeId();
			this.arenaHeroX = hero.getX();
			this.arenaHeroY = hero.getY();
		}
		final CUnit focus = arenaFocusUnit();
		this.arenaFocusKnown = focus != null;
		if (focus != null) {
			this.arenaFocusX = focus.getX();
			this.arenaFocusY = focus.getY();
			this.arenaFocusHandle = focus.getHandleId();
			this.arenaFocusRef = focus;
		}
	}

	private CUnit arenaFocusRef;

	/** Whether this frame's reading of the hero was taken; a kept one does not end the follow. */
	private boolean arenaFrameSampled;
	private final Runnable arenaFrameSample = () -> {
		sampleArenaHero();
		updateArenaLock();
	};

	/**
	 * Before the camera moves: the hero the camera follows and the locked target are read between two steps when one
	 * is not running; the last reading is kept meanwhile.
	 */
	private void sampleArenaFrame() {
		this.arenaFrameSampled = false;
		if (this.arenaLock.target() == 0) {
			this.arenaLockedUnit = null;
			if (!this.arenaFollow) {
				return;
			}
		}
		if (!arenaSchemeOn()) {
			this.arenaFollow = false;
			dropArenaLock("hero gone");
			return;
		}
		this.arenaFrameSampled = this.war3MapViewer.tryWhileSimulationHeld(this.arenaFrameSample);
	}

	/** Whether the pick-up buttons over items on the ground are shown: under a touch scheme, game in the player's hands. */
	private boolean itemPickupShown() {
		return TouchInputRouter.isNativeTouch() && arenaShown() && arenaSettings().on(ArenaSetting.ITEM_PICKUP)
				&& !this.war3MapViewer.isReplayPlayback()
				&& (this.activeCommand == null) && (this.draggingItem == null)
				&& !(this.arenaHudOn && this.arenaHud.window().isModal());
	}

	private void renderPathDebug(final SpriteBatch batch) {
		if (this.pathDebug == null) {
			this.pathDebug = new PathDebugOverlay(this);
		}
		this.pathDebug.render(batch);
	}

	private void renderItemPickup(final SpriteBatch batch) {
		final boolean shown = itemPickupShown();
		if (!shown && (this.itemPickupHud == null)) {
			return;
		}
		if (this.itemPickupHud == null) {
			this.itemPickupHud = new ItemPickupHud(this);
		}
		this.itemPickupHud.update(TimeUtils.millis(), shown);
		if (shown) {
			this.itemPickupHud.render(batch);
		}
	}

	@Override
	public boolean touchItemPickup(final PointerEvent.Action action, final int pointer, final float screenX,
			final float screenY) {
		if ((this.itemPickupHud == null) || ((action == PointerEvent.Action.DOWN) && !itemPickupShown())) {
			return false;
		}
		return this.itemPickupHud.pointer(action, pointer, screenX, screenY);
	}

	private void renderArena(final SpriteBatch batch) {
		if (!arenaShown()) {
			return;
		}
		if (this.arenaHudOn) {
			final long now = TimeUtils.millis();
			// The console draws from what the frame says of the unit, its skills, items and the minions.
			this.arenaHud.update(now);
			this.arenaHud.render(batch, arenaHudModel(), now);
		}
		if (arenaBarOn()) {
			arenaBar().render(batch, this.arenaRoster, this::arenaIcon, TimeUtils.millis(), this.arenaHeldSlot);
		}
		if ((this.arenaHudOn && this.arenaHud.window().isModal()) || !touchScrollBounds(this.ringBounds)) {
			return;
		}
		ringView().layout(TouchInputRouter.hudScale());
		// The hero is read between two steps when one is not running; the last reading is shown meanwhile.
		this.war3MapViewer.tryWhileSimulationHeld(this::sampleArenaHero);
		Texture heroIcon = null;
		boolean away = false;
		if (this.arenaHeroKnown) {
			final UnitIconUI ui = this.war3MapViewer.getAbilityDataUI()
					.getUnitUI(this.arenaHeroType);
			heroIcon = ui == null ? null : ui.getIcon();
			clickLocationTemp.set(this.arenaHeroX, this.arenaHeroY, 0);
			final Camera camera = this.war3MapViewer.worldScene.camera;
			camera.worldToScreen(screenCoordsVector, clickLocationTemp);
			this.heroScreenX = screenCoordsVector.x;
			this.heroScreenY = screenCoordsVector.y;
			// Behind the camera the projection mirrors through the middle, so the point says nothing about the way.
			final float[] m = camera.viewProjectionMatrix.val;
			final boolean behind = ((m[3] * clickLocationTemp.x) + (m[7] * clickLocationTemp.y)
					+ (m[11] * clickLocationTemp.z) + m[15]) <= 0;
			ThumbRingView.screenDirection(this.arenaHeroX - this.cameraManager.target.x,
					this.arenaHeroY - this.cameraManager.target.y, camera.directionX.x, camera.directionX.y,
					camera.directionY.x, camera.directionY.y, -camera.directionZ.x, -camera.directionZ.y,
					this.heroDirection);
			final float width = this.uiViewport.getScreenWidth();
			final float height = this.uiViewport.getScreenHeight();
			final float dx = this.heroScreenX - (this.uiViewport.getScreenX() + (width / 2));
			final float dy = this.heroScreenY - (this.uiViewport.getScreenY() + (height / 2));
			away = behind || (Math.abs(dx) > (width / 2)) || (Math.abs(dy) > (height / 2))
					|| (((dx * dx) + (dy * dy)) > ((height * 0.5f) * (height * 0.5f)));
		}
		this.heroAway = away;
		final boolean held = TouchInputRouter.ringFinger(this.ringFingerPoint);
		this.ringView.render(batch, held, this.ringFingerPoint[0], this.ringFingerPoint[1], heroIcon, away,
				this.heroDirection[0], this.heroDirection[1], TimeUtils.millis());
	}

	/**
	 * The stick moves what the player has selected that it can order to move, and the hero when nothing of the
	 * selection is that, by ordinary move orders to a point ahead of each unit, given again only as the lean turns or as
	 * the last one ages, and a stop order when the stick lets go; the selection is left alone (the hero is selected
	 * only when the stick takes it over) and the camera follows the first unit, gliding back to it when the stick is
	 * used after the camera was swiped away.
	 */
	@Override
	public void touchStick(final float right, final float up, final boolean held) {
		if (this.stick == null) {
			this.stick = new HeroStick(new HeroStick.Orders() {
				@Override
				public void move(final float x, final float y) {
					final List<StickUnit> units = MeleeUI.this.stickUnits;
					if (units.isEmpty() || (MeleeUI.this.unitOrderListener == null)) {
						return;
					}
					final float dx = x - MeleeUI.this.stickAnchorX;
					final float dy = y - MeleeUI.this.stickAnchorY;
					final int count = units.size();
					final int[] unitHandleIds = new int[count];
					final int[] abilityHandleIds = new int[count];
					final float[] xs = new float[count];
					final float[] ys = new float[count];
					int given = 0;
					boolean hasHero = false;
					for (final StickUnit unit : units) {
						if (unit.move == 0) {
							continue;
						}
						unitHandleIds[given] = unit.handle;
						abilityHandleIds[given] = unit.move;
						xs[given] = unit.x + dx;
						ys[given] = unit.y + dy;
						hasHero |= unit.hero;
						given++;
					}
					if (given == 0) {
						return;
					}
					MeleeUI.this.arenaOwnOrder = true;
					try {
						if (given == 1) {
							MeleeUI.this.unitOrderListener.issuePointOrder(unitHandleIds[0], abilityHandleIds[0],
									OrderIds.move, xs[0], ys[0], false);
						}
						else {
							MeleeUI.this.unitOrderListener.issueGroupPointOrder(Arrays.copyOf(unitHandleIds, given),
									Arrays.copyOf(abilityHandleIds, given), OrderIds.move, Arrays.copyOf(xs, given),
									Arrays.copyOf(ys, given), false);
						}
					}
					finally {
						MeleeUI.this.arenaOwnOrder = false;
					}
					if (hasHero) {
						MeleeUI.this.arenaLock.steered();
					}
				}

				@Override
				public void stop() {
					if (MeleeUI.this.unitOrderListener == null) {
						return;
					}
					for (final StickUnit unit : MeleeUI.this.stickUnits) {
						stopUnit(unit);
					}
				}

				private void stopUnit(final StickUnit unit) {
					if (unit.hero && resumeArenaAttackOf(unit.handle, false)) {
						return;
					}
					MeleeUI.this.arenaOwnOrder = true;
					try {
						MeleeUI.this.unitOrderListener.issueImmediateOrder(unit.handle, 0, OrderIds.stop, false);
					}
					finally {
						MeleeUI.this.arenaOwnOrder = false;
					}
				}

				@Override
				public boolean busy() {
					for (final StickUnit unit : MeleeUI.this.stickUnits) {
						if (unit.busy) {
							return true;
						}
					}
					return false;
				}

				@Override
				public void letGoWhileBusy() {
					if (MeleeUI.this.unitOrderListener == null) {
						return;
					}
					for (final StickUnit unit : MeleeUI.this.stickUnits) {
						if (!unit.busy) {
							stopUnit(unit);
						}
						else if (unit.hero) {
							// Queued, so the spell the hero is casting is not cut and the attack follows it.
							resumeArenaAttackOf(unit.handle, true);
						}
					}
				}
			});
		}
		final List<StickUnit> driven = (held && arenaSchemeOn() && arenaShown()) ? stickUnitsOfFrame()
				: Collections.<StickUnit>emptyList();
		if (driven.isEmpty()) {
			this.stickDriving = false;
			this.stick.release();
			return;
		}
		if (!driven.equals(this.stickUnits)) {
			// Units that are not the ones given orders before get no stop from the old ones' stick.
			this.stick.release();
		}
		this.stickUnits = driven;
		if (!this.stickDriving) {
			this.stickDriving = true;
			if (stickSelectsHero(driven)) {
				this.war3MapViewer.whileSimulationHeld(this::selectArenaHeroAlone);
			}
		}
		final StickUnit anchor = driven.get(0);
		arenaFollowOn();
		final float centerX = this.uiViewport.getScreenX() + (this.uiViewport.getScreenWidth() / 2);
		final float centerY = this.uiViewport.getScreenY() + (this.uiViewport.getScreenHeight() / 2);
		this.stickPoint[0] = 0;
		this.stickPointB[0] = 0;
		if (!screenToWorld(Math.round(centerX), Math.round(centerY), this.stickPoint)
				|| !screenToWorld(Math.round(centerX + (right * 200)), Math.round(centerY - (up * 200)),
						this.stickPointB)) {
			// Screen centre or the stick target is off the map: there is no ground direction to walk.
			return;
		}
		this.stickAnchorX = anchor.x;
		this.stickAnchorY = anchor.y;
		this.stick.update(TimeUtils.millis(), this.stickPointB[0] - this.stickPoint[0],
				this.stickPointB[1] - this.stickPoint[1], anchor.x, anchor.y);
	}

	/** What the stick knows of a unit it may walk, from the frame: the units are never read for it. */
	private static final class StickUnit {
		final int handle;
		final boolean hero;
		final boolean drivable;
		final boolean busy;
		final int move;
		final float x;
		final float y;

		StickUnit(final int handle, final boolean hero, final boolean drivable, final boolean busy, final int move,
				final float x, final float y) {
			this.handle = handle;
			this.hero = hero;
			this.drivable = drivable;
			this.busy = busy;
			this.move = move;
			this.x = x;
			this.y = y;
		}

		@Override
		public boolean equals(final Object other) {
			return (other instanceof StickUnit) && (((StickUnit) other).handle == this.handle);
		}

		@Override
		public int hashCode() {
			return this.handle;
		}
	}

	/**
	 * The units the stick walks, by {@link ArenaStickPick} from the frame: the units of the selection it can drive, else
	 * the hero when it can be driven.
	 */
	private List<StickUnit> stickUnitsOfFrame() {
		final ArenaHudModel model = this.commands.frameState(false).arena;
		if (model.stickCount == 0) {
			return Collections.emptyList();
		}
		final List<StickUnit> selection = new ArrayList<>(model.stickCount);
		StickUnit hero = null;
		for (int i = 0; i < model.stickCount; i++) {
			final boolean isHero = model.stickUnit[i] == model.schemeHero;
			final StickUnit unit = new StickUnit(model.stickUnit[i], isHero, model.stickDrivable[i],
					model.stickBusy[i], model.stickMove[i], model.stickX[i], model.stickY[i]);
			if (isHero) {
				hero = unit;
			}
			if (i < model.selectedCount) {
				selection.add(unit);
			}
		}
		return ArenaStickPick.pick(selection, hero, STICK_DRIVABLE);
	}

	private static final ArenaStickPick.Units<StickUnit> STICK_DRIVABLE = unit -> unit.drivable;

	/** Whether the stick has to select the hero first: it walks the hero and the selection does not hold it. */
	private boolean stickSelectsHero(final List<StickUnit> driven) {
		return (driven.size() == 1) && driven.get(0).hero && !selectedHandle(driven.get(0).handle);
	}

	private boolean selectedHandle(final int handle) {
		for (int i = 0; i < this.selectedUnits.size(); i++) {
			if (this.selectedUnits.get(i).getSimulationUnit().getHandleId() == handle) {
				return true;
			}
		}
		return false;
	}

	/** The hero of the scheme, when it is the unit, stops walking and attacks the locked target again. */
	private boolean resumeArenaAttackOf(final int handle, final boolean queue) {
		final boolean[] resumed = new boolean[1];
		this.war3MapViewer.whileSimulationHeld(() -> {
			final CUnit hero = arenaHero();
			resumed[0] = (hero != null) && (hero.getHandleId() == handle) && resumeArenaAttack(hero, queue);
		});
		return resumed[0];
	}

	private final ArenaStickPick.Units<CUnit> arenaStickCheck = this::arenaDrivable;

	private boolean arenaDrivable(final CUnit unit) {
		return arenaDrivable(this.war3MapViewer.simulation, this.localPlayer.getId(), unit);
	}

	/** Whether the unit is the player's (or a shared one), alive, and able to move: the stick may walk it. */
	static boolean arenaDrivable(final CSimulation game, final int localPlayer, final CUnit unit) {
		return !unit.isHidden() && !unit.isDead()
				&& ((unit.getPlayerIndex() == localPlayer)
						|| game.getPlayer(unit.getPlayerIndex()).hasAlliance(localPlayer, CAllianceType.SHARED_CONTROL))
				&& (unit.getFirstAbilityOfType(CAbilityMove.class) != null);
	}

	private List<CUnit> selectedSimulationUnits() {
		if (this.selectedUnits.isEmpty()) {
			return Collections.emptyList();
		}
		final List<CUnit> units = new ArrayList<>(this.selectedUnits.size());
		for (final RenderUnit unit : this.selectedUnits) {
			units.add(unit.getSimulationUnit());
		}
		return units;
	}

	/** The unit the Hero Arena camera follows: what the stick walks, which is the hero unless the player selected others. */
	private CUnit arenaFocusUnit() {
		final CUnit hero = arenaHero();
		final List<CUnit> driven = ArenaStickPick.pick(selectedSimulationUnits(), hero, this.arenaStickCheck);
		if (driven.isEmpty()) {
			return null;
		}
		return driven.contains(hero) ? hero : driven.get(0);
	}

	/**
	 * Whether the unit casts a spell or uses an item now, or walks into range for one; its own move, stop, attack and
	 * smart orders are not that, and neither is the backswing after the effect or idling after the cast.
	 */
	static boolean isCarryingOutSpell(final CUnit unit) {
		final com.etheller.warsmash.viewer5.handlers.w3x.simulation.behaviors.CBehavior behavior = unit
				.getCurrentBehavior();
		if (behavior == null) {
			return false;
		}
		switch (behavior.getBehaviorCategory()) {
		case SPELL:
			return !behavior.isInBackswing();
		case MOVEMENT: {
			final com.etheller.warsmash.viewer5.handlers.w3x.simulation.orders.COrder order = unit.getCurrentOrder();
			if (order == null) {
				return false;
			}
			switch (order.getOrderId()) {
			case com.etheller.warsmash.viewer5.handlers.w3x.simulation.orders.OrderIds.move:
			case com.etheller.warsmash.viewer5.handlers.w3x.simulation.orders.OrderIds.stop:
			case com.etheller.warsmash.viewer5.handlers.w3x.simulation.orders.OrderIds.smart:
			case com.etheller.warsmash.viewer5.handlers.w3x.simulation.orders.OrderIds.attack:
			case com.etheller.warsmash.viewer5.handlers.w3x.simulation.orders.OrderIds.attackground:
			case com.etheller.warsmash.viewer5.handlers.w3x.simulation.orders.OrderIds.patrol:
			case com.etheller.warsmash.viewer5.handlers.w3x.simulation.orders.OrderIds.holdposition:
				return false;
			default:
				return true;
			}
		}
		default:
			return false;
		}
	}

	private boolean stickDriving;
	/** The enemy the hero keeps to in the Hero Arena scheme, and the unit drawn with the lock marker this frame. */
	private final ArenaTargetLock arenaLock = new ArenaTargetLock();
	/** The Hero Arena console, made when the scheme is first used. */
	HeroArenaHud arenaHud;
	/** The round buttons over items on the ground of the touch schemes, made when first shown. */
	private ItemPickupHud itemPickupHud;
	private PathDebugOverlay pathDebug;
	private ArenaMinions arenaMinions;
	private boolean arenaMinionsOn;
	private boolean arenaHudOn;
	private final Rectangle arenaHudMinimapBefore = new Rectangle();
	private final float[] arenaHudMinimap = new float[4];
	private final ArenaCandidates arenaCandidates = new ArenaCandidates();
	private final ArenaTargetLock.Targets arenaTargets = new ArenaTargetLock.Targets() {
		@Override
		public boolean attackable(final int targetHandleId, final int targetSerial) {
			return arenaLockAttackable(arenaLockUnit(targetHandleId, targetSerial));
		}

		@Override
		public float distance(final int targetHandleId, final int targetSerial) {
			final CUnit hero = arenaHero();
			final CUnit target = arenaLockUnit(targetHandleId, targetSerial);
			return (hero == null) || (target == null) ? Float.MAX_VALUE
					: (float) hero.distance(target.getX(), target.getY());
		}

		@Override
		public float acquisitionRange() {
			final CUnit hero = arenaHero();
			return hero == null ? 0 : hero.getAcquisitionRange();
		}
	};
	private RenderUnit arenaLockedUnit;
	/** Set while the stick or the lock gives the hero an order of their own, which the lock must not read as the player's. */
	private boolean arenaOwnOrder;
	private final float[] stickPoint = new float[3];
	private final float[] stickPointB = new float[3];

	@Override
	public boolean touchRing(final float[] out) {
		if (!arenaSchemeOn() || !arenaShown() || (this.ringView == null) || !touchScrollBounds(this.ringBounds)
				|| (this.arenaHudOn && this.arenaHud.window().isModal())) {
			return false;
		}
		this.ringView.layout(TouchInputRouter.hudScale());
		this.ringView.box(out);
		return true;
	}

	@Override
	public boolean touchCameraAwayFromHero() {
		return this.heroAway;
	}

	@Override
	public void touchCenterOnHero() {
		final CUnit hero = arenaHero();
		if (hero != null) {
			// Only the camera: a summon or other unit selected for its own orders keeps that selection, and the
			// follow, which tracks the selection's stick unit, would carry the camera back to it.
			this.arenaFollow = !hero.isDead() && (arenaFocusUnit() == hero)
					&& arenaSettings().on(ArenaSetting.CAMERA_FOLLOW);
			this.arenaFollowAsked |= this.arenaFollow;
			this.cameraManager.panToTimed(hero.getX(), hero.getY(), 0.25f);
		}
	}

	@Override
	public boolean touchSelectArenaHero() {
		return arenaSchemeOn() && selectArenaHeroAlone();
	}

	@Override
	public boolean touchClearSelection() {
		if (this.selectedUnits.isEmpty() || !this.war3MapViewer.scriptUiState.isSelectionEnabled()) {
			return false;
		}
		final List<RenderWidget> none = new ArrayList<>(0);
		this.input.selectWidgets(none);
		this.war3MapViewer.doSelectUnit(none);
		return true;
	}

	/** Selects the player's living hero alone, as its hero key does, unless it already is. */
	private boolean selectArenaHeroAlone() {
		final CUnit hero = arenaHero();
		if ((hero == null) || hero.isDead() || !this.war3MapViewer.scriptUiState.isSelectionEnabled()) {
			return false;
		}
		final RenderUnit renderUnit = this.war3MapViewer.getRenderPeer(hero);
		if (renderUnit == null) {
			return false;
		}
		if ((this.selectedUnits.size() != 1) || (this.selectedUnits.get(0) != renderUnit)) {
			final List<RenderWidget> selection = new ArrayList<>(1);
			selection.add(renderUnit);
			this.input.selectWidgets(selection);
			this.war3MapViewer.doSelectUnit(selection);
		}
		return true;
	}

	/** A unit the player gave an order or selected: the hero of the Hero Arena scheme takes the camera back. */
	private void arenaUnitActed(final int unitHandleId) {
		if (!this.arenaFollow && arenaSchemeOn()) {
			onSimulationSide(() -> {
				final CUnit hero = arenaHero();
				if ((hero != null) && !hero.isDead() && (hero.getHandleId() == unitHandleId)) {
					afterSimulation(this::arenaFollowOn);
				}
			});
		}
	}

	/**
	 * Runs the job between two steps of the simulation, on its thread when it has one and without the render thread
	 * waiting for a step; what the job decides for the interface goes through {@link #afterSimulation}.
	 */
	private void onSimulationSide(final Runnable job) {
		if (this.war3MapViewer.isSimulationThreaded()) {
			this.war3MapViewer.postToSimulation(job);
		}
		else {
			job.run();
		}
	}

	/**
	 * An order on a target: the hero sent to attack an enemy locks it, the hero sent to anything else lets the lock go,
	 * and a spell leaves it as it is.
	 */
	private void arenaTargetOrdered(final int unitHandleId, final int abilityHandleId, final int orderId,
			final int targetHandleId) {
		if (this.arenaOwnOrder || !arenaSchemeOn()) {
			return;
		}
		onSimulationSide(() -> arenaTargetOrderedBetweenSteps(unitHandleId, abilityHandleId, orderId, targetHandleId));
	}

	private void arenaTargetOrderedBetweenSteps(final int unitHandleId, final int abilityHandleId, final int orderId,
			final int targetHandleId) {
		final CUnit hero = arenaHero();
		if ((hero == null) || (hero.getHandleId() != unitHandleId)
				|| ((orderId != OrderIds.smart) && (orderId != OrderIds.attack))) {
			return;
		}
		final CAbilityAttack attack = hero.getFirstAbilityOfType(CAbilityAttack.class);
		final CUnit target = this.war3MapViewer.simulation.getUnit(targetHandleId);
		if ((attack != null) && (attack.getHandleId() == abilityHandleId) && (target != null)
				&& !target.isUnitAlly(this.localPlayer)) {
			final String targetName = target.getUnitType().getName();
			final int targetSerial = target.getCreationSerial();
			afterSimulation(() -> {
				if ((this.arenaLock.target() != targetHandleId) || (this.arenaLock.targetSerial() != targetSerial)) {
					TouchInputRouter.debug("arena lock: " + targetHandleId + " " + targetName);
				}
				this.arenaLock.attacked(targetHandleId, targetSerial);
			});
		}
		else {
			afterSimulation(() -> dropArenaLock("order on another target"));
		}
	}

	/** A walk, an attack on the ground, a stop or a hold: the player took the hero off the locked target. */
	private void arenaOtherOrdered(final int unitHandleId, final int orderId) {
		if (this.arenaOwnOrder || !arenaSchemeOn()) {
			return;
		}
		switch (orderId) {
		case OrderIds.smart:
		case OrderIds.move:
		case OrderIds.attack:
		case OrderIds.attackground:
		case OrderIds.patrol:
		case OrderIds.stop:
		case OrderIds.holdposition:
			onSimulationSide(() -> {
				final CUnit hero = arenaHero();
				if ((hero != null) && (hero.getHandleId() == unitHandleId)) {
					afterSimulation(() -> dropArenaLock("order " + orderId));
				}
			});
			break;
		default:
			break;
		}
	}

	private void dropArenaLock(final String why) {
		if (this.arenaLock.target() != 0) {
			TouchInputRouter.debug("arena lock cleared: " + why);
		}
		this.arenaLock.clear();
		this.arenaLockedUnit = null;
	}

	/**
	 * With the simulation held: lets go of a locked target the hero can no longer attack, and finds the unit the marker
	 * is drawn on.
	 */
	private void updateArenaLock() {
		this.arenaLockedUnit = null;
		if (this.arenaLock.target() == 0) {
			return;
		}
		final CUnit hero = arenaHero();
		if ((hero == null) || hero.isDead()) {
			dropArenaLock("hero gone");
			return;
		}
		checkArenaLock();
	}

	private void checkArenaLock() {
		final int locked = this.arenaLock.target();
		final int lockedSerial = this.arenaLock.targetSerial();
		if (!this.arenaLock.check(this.arenaTargets)) {
			TouchInputRouter.debug("arena lock cleared: target lost at distance "
					+ Math.round(this.arenaTargets.distance(locked, lockedSerial)) + ", acquisition "
					+ Math.round(this.arenaTargets.acquisitionRange()));
			return;
		}
		final CUnit target = arenaLockUnit(locked, lockedSerial);
		this.arenaLockedUnit = target == null ? null : this.war3MapViewer.getRenderPeer(target);
	}

	/** The minions of the Hero Arena scheme, made when the scheme is first used. */
	ArenaMinions arenaMinions() {
		if (this.arenaMinions == null) {
			this.arenaMinions = new ArenaMinions(new ArenaMinions.Host() {
				@Override
				public CSimulation simulation() {
					return MeleeUI.this.war3MapViewer.simulation;
				}

				@Override
				public CPlayer localPlayer() {
					return MeleeUI.this.localPlayer;
				}

				@Override
				public CPlayerUnitOrderListener orders() {
					return MeleeUI.this.unitOrderListener;
				}

				@Override
				public void held(final Runnable action) {
					MeleeUI.this.war3MapViewer.whileSimulationHeld(PerfStats.Micro.HOLD_THINK,
							PerfStats.Count.HOLDS_THINK, action);
				}
			});
			this.arenaWriter.setMinions(this.arenaMinions);
		}
		return this.arenaMinions;
	}

	/**
	 * The minions of the Hero Arena scheme think while the scheme is in force, and are forgotten when it is left. The
	 * think itself is made by the thread that runs the steps, with the frame; here the orders it came to are given.
	 */
	private void updateArenaMinions() {
		final boolean scheme = arenaSchemeOn();
		if (scheme != this.arenaSchemeWritten) {
			this.arenaSchemeWritten = scheme;
			this.arenaWriter.setSchemeOn(scheme);
			this.arenaWriter.setLocalPlayer(this.localPlayer.getId());
			this.arenaWriter.setTimerDialogs(this.timerDialogs);
			arenaWriterSource();
			this.commands.frames().inputsChanged();
		}
		final ArenaSettings settings = arenaSettings();
		if (settings != this.arenaSettingsWritten) {
			this.arenaSettingsWritten = settings;
			this.arenaWriter.setSettings(settings);
			this.commands.frames().inputsChanged();
		}
		if (!scheme) {
			if (this.arenaMinionsOn) {
				this.arenaMinionsOn = false;
				this.war3MapViewer.whileSimulationHeld(this.arenaMinions::reset);
			}
			return;
		}
		this.arenaMinionsOn = true;
		final ArenaMinions minions = arenaMinions();
		this.arenaWriter.setHero(this.arenaHeroSource, this.arenaLock.target(), this.arenaLock.targetSerial());
		minions.giveQueued(this.minionOrders);
	}

	private final Supplier<CUnit> arenaHeroSource = this::arenaHero;
	private boolean arenaSchemeWritten;
	private ArenaSettings arenaSettingsWritten = ArenaSettings.DEFAULTS;

	/** The writer of the frame has work while the scheme is in force or its console is up. */
	private void arenaWriterSource() {
		this.commands.frames().writer()
				.setArenaSource(this.arenaSchemeWritten || this.arenaHudOn ? this.arenaWriter : null);
	}

	private void arenaMinionOrdered(final int unitHandleId, final int abilityHandleId, final int orderId) {
		// The minions' own orders are told apart here, where they are given, not when the simulation side sees them.
		if (this.arenaMinionsOn && !this.arenaMinions.isGivingOwnOrders()) {
			onSimulationSide(() -> this.arenaMinions.orderedByPlayer(unitHandleId, abilityHandleId, orderId));
		}
	}

	/**
	 * Where a finger dragged from a minion button of the Hero Arena console points (window pixels, y down): an enemy
	 * there is attacked, anywhere else the minions walk to; the enemy goes to {@link #arenaMinionEnemy}.
	 */
	ArenaAttackButton.Aim arenaMinionAimAt(final int screenX, final int screenY) {
		this.arenaMinionEnemy = null;
		final float worldScreenY = this.war3MapViewer.canvas.getHeight() - screenY;
		final RenderWidget picked = this.war3MapViewer.rayPickUnit(screenX, worldScreenY);
		final CWidget widget = picked == null ? null : picked.getSimulationWidget();
		final CUnit unit = widget instanceof CUnit ? (CUnit) widget : null;
		if ((unit != null) && !unit.isDead() && !unit.isHidden() && !unit.isUnitAlly(this.localPlayer)
				&& unit.isVisible(this.war3MapViewer.simulation, this.localPlayer.getId())) {
			this.arenaMinionEnemy = unit;
			return ArenaAttackButton.Aim.ENEMY;
		}
		// Each minion attacks the destructable only when its own attack can hit it, else walks there; a tree, which
		// few attacks hit and which stands everywhere, counts as ground.
		if ((widget instanceof CDestructable) && !widget.isDead() && !widget.isInvulnerable()
				&& !((CDestructable) widget).getDestType().getTargetedAs().contains(CTargetType.TREE)) {
			this.arenaMinionEnemy = widget;
			return ArenaAttackButton.Aim.ENEMY;
		}
		return ArenaAttackButton.Aim.GROUND;
	}

	/**
	 * What a finger of the chain gesture over the world points at (window pixels, y down): the unit, gate or tree the
	 * skill's flags take, as a click on an active command picks it (the pick looks past what the skill does not take),
	 * or null, with the ground under the finger in the first two elements of {@code ground}. With the simulation held.
	 */
	CWidget arenaChainPick(final int screenX, final int screenY, final float[] ground,
			final CWidgetFilterFunction filter) {
		final float worldScreenY = this.war3MapViewer.canvas.getHeight() - screenY;
		if (this.war3MapViewer.getClickLocation(clickLocationTemp, screenX, (int) worldScreenY, true, true)) {
			ground[0] = clickLocationTemp.x;
			ground[1] = clickLocationTemp.y;
		}
		final RenderWidget picked = this.war3MapViewer.rayPickUnit(screenX, worldScreenY, filter);
		return picked == null ? null : picked.getSimulationWidget();
	}

	/** Whether the unit is an ally of the local player; with the simulation held. */
	boolean arenaAllied(final CUnit unit) {
		return unit.isUnitAlly(this.localPlayer);
	}

	private CWidget arenaMinionEnemy;
	private final ArenaHudWriter arenaWriter = new ArenaHudWriter();

	/** A finger dragged from a minion button let go over the world: the minions of the group attack or walk there. */
	void arenaMinionCommand(final War3ID skill, final War3ID type, final int screenX, final int screenY) {
		if (!this.arenaMinionsOn) {
			return;
		}
		this.war3MapViewer.whileSimulationHeld(() -> {
			final ArenaMinions.Group group = skill != null ? this.arenaMinions.groupOf(skill)
					: this.arenaMinions.extraGroupOf(type);
			if (group == null) {
				return;
			}
			final ArenaAttackButton.Aim aim = arenaMinionAimAt(screenX, screenY);
			final float worldScreenY = this.war3MapViewer.canvas.getHeight() - screenY;
			final boolean onMap = this.war3MapViewer.getClickLocation(clickLocationTemp, screenX, (int) worldScreenY,
					true, true);
			TouchInputRouter.debug("arena minion drag: " + aim);
			if (onMap || (aim == ArenaAttackButton.Aim.ENEMY)) {
				this.arenaMinions.command(group, aim == ArenaAttackButton.Aim.ENEMY ? this.arenaMinionEnemy : null,
						clickLocationTemp.x, clickLocationTemp.y);
			}
			this.arenaMinionEnemy = null;
		});
	}

	/** A second tap on a minion button: the minions of the skill, or of the unit type, walk back to the hero. */
	void arenaMinionsRecall(final War3ID skill, final War3ID type) {
		if (!this.arenaMinionsOn) {
			return;
		}
		this.war3MapViewer.whileSimulationHeld(() -> this.arenaMinions
				.recall(skill != null ? this.arenaMinions.groupOf(skill) : this.arenaMinions.extraGroupOf(type)));
	}

	/** A tap on a minion button of the Hero Arena console: its units are selected, for their own commands. */
	void arenaHudSelectGroup(final int[] unitHandles) {
		if ((unitHandles.length == 0) || !this.war3MapViewer.scriptUiState.isSelectionEnabled()) {
			return;
		}
		final List<RenderWidget> selection = new ArrayList<>(unitHandles.length);
		this.war3MapViewer.whileSimulationHeld(() -> {
			for (final int handle : unitHandles) {
				final CUnit unit = this.war3MapViewer.simulation.getUnit(handle);
				final RenderUnit renderUnit = (unit == null) || unit.isDead() ? null
						: this.war3MapViewer.getRenderPeer(unit);
				if (renderUnit != null) {
					selection.add(renderUnit);
				}
			}
		});
		if (selection.isEmpty()) {
			return;
		}
		this.input.selectWidgets(selection);
		this.war3MapViewer.doSelectUnit(selection);
	}

	/** The unit the Hero Arena lock marker is drawn on this frame, or null. */
	RenderUnit arenaLockedUnit() {
		return this.arenaLockedUnit;
	}

	/** Whether the hero can still attack the locked unit: it lives, the player sees it and it can be attacked. */
	private boolean arenaLockAttackable(final CUnit target) {
		final String lost = arenaLockLost(target);
		if (lost != null) {
			TouchInputRouter.debug("arena lock target: " + lost);
			return false;
		}
		return true;
	}

	/** The unit of a handle and serial, null when the handle names no unit now or a later one. */
	private CUnit arenaLockUnit(final int handle, final int serial) {
		final CUnit unit = handle == 0 ? null : this.war3MapViewer.simulation.getUnit(handle);
		return (unit != null) && (unit.getCreationSerial() == serial) ? unit : null;
	}

	private String arenaLockLost(final CUnit target) {
		final CUnit hero = arenaHero();
		final CSimulation simulation = this.war3MapViewer.simulation;
		if ((hero == null) || hero.isDead()) {
			return "hero dead";
		}
		if ((target == null) || target.isDead()) {
			return "dead";
		}
		if (target.isHidden() || !target.isVisible(simulation, this.localPlayer.getId())) {
			return "not visible";
		}
		if (target.isInvulnerable() || target.isUnitAlly(this.localPlayer)) {
			return "invulnerable or allied";
		}
		final CAbilityAttack attack = hero.getFirstAbilityOfType(CAbilityAttack.class);
		if (attack == null) {
			return "no attack";
		}
		CWidgetAbilityTargetCheckReceiver.INSTANCE.reset();
		attack.checkCanTarget(simulation, hero, this.localPlayer.getId(), OrderIds.attack, false, target,
				CWidgetAbilityTargetCheckReceiver.INSTANCE);
		return CWidgetAbilityTargetCheckReceiver.INSTANCE.getTarget() != null ? null : "attack cannot target";
	}

	/**
	 * The stick let go after walking the hero: it attacks the locked target again with an ordinary attack order,
	 * queued behind a spell the hero is casting.
	 */
	private boolean resumeArenaAttack(final CUnit hero, final boolean queue) {
		if (!arenaSettings().on(ArenaSetting.ATTACK_RESUME)) {
			return false;
		}
		final int[] target = { 0, 0 };
		this.war3MapViewer.whileSimulationHeld(() -> {
			target[0] = this.arenaLock.released(this.arenaTargets);
			final CAbilityAttack attack = hero.getFirstAbilityOfType(CAbilityAttack.class);
			target[1] = attack == null ? 0 : attack.getHandleId();
		});
		if ((target[0] == 0) || (target[1] == 0)) {
			return false;
		}
		TouchInputRouter.debug("arena resume attack: " + target[0] + (queue ? " queued" : ""));
		this.arenaOwnOrder = true;
		try {
			this.unitOrderListener.issueTargetOrder(hero.getHandleId(), target[1], OrderIds.attack, target[0],
					queue);
		}
		finally {
			this.arenaOwnOrder = false;
		}
		return true;
	}

	/** The player pressed the hero's own button: in the Hero Arena scheme that is acting with it too. */
	void arenaHeroButtonPressed(final int heroHandle) {
		if (!arenaSchemeOn()) {
			return;
		}
		this.war3MapViewer.whileSimulationHeld(() -> {
			for (final CUnit hero : this.localPlayer.getHeroes()) {
				if (hero.getHandleId() == heroHandle) {
					chooseArenaHero(hero);
					if (hero == arenaHero()) {
						arenaFollowOn();
					}
					break;
				}
			}
		});
	}

	private void arenaFollowOn() {
		if (!arenaSettings().on(ArenaSetting.CAMERA_FOLLOW)) {
			return;
		}
		this.arenaFollow = true;
		this.arenaFollowAsked = true;
	}

	/**
	 * While the camera follows the hero it glides after it on every frame; a hero that died ends the follow, and a
	 * camera a script ties to a unit is left to the script.
	 */
	private void followArenaHero(final float deltaTime) {
		if (!this.arenaFollow) {
			return;
		}
		final ArenaSettings settings = arenaSettings();
		if (!arenaSchemeOn() || !settings.on(ArenaSetting.CAMERA_FOLLOW)) {
			this.arenaFollow = false;
			return;
		}
		if (!arenaShown() || (this.cameraManager.getTargetControllerUnit() != null)) {
			return;
		}
		if (!this.arenaFocusKnown) {
			if (this.arenaFrameSampled) {
				this.arenaFollow = false;
			}
			return;
		}
		final boolean asked = this.arenaFollowAsked;
		this.arenaFollowAsked = false;
		if ((this.arenaFollowedHandle != 0) && (this.arenaFocusHandle != this.arenaFollowedHandle) && !asked) {
			// The selection moved to other units (a control group, a minion button) while nothing asked the camera
			// to go along: it stays where it is, as in the other schemes.
			this.arenaFollowedHandle = this.arenaFocusHandle;
			this.arenaFollow = false;
			return;
		}
		this.arenaFollowedHandle = this.arenaFocusHandle;
		float heroX = this.arenaFocusX;
		float heroY = this.arenaFocusY;
		final RenderUnit peer = this.arenaFocusRef == null ? null : this.war3MapViewer.getRenderPeer(this.arenaFocusRef);
		if (peer != null) {
			// The camera trails the hero as it is drawn, which moves smoothly between steps; the game's own position
			// moves a step at a time and made the hero shake against the picture.
			heroX = peer.getX();
			heroY = peer.getY();
		}
		final float dx = heroX - this.cameraManager.target.x;
		final float dy = heroY - this.cameraManager.target.y;
		if (((dx * dx) + (dy * dy)) > 1) {
			final float keep = (float) Math.exp(-deltaTime / settings.cameraSeconds());
			this.cameraManager.panToTimed(heroX - (dx * keep), heroY - (dy * keep), 0);
		}
	}

	@Override
	public int touchArenaSlotAt(final int screenX, final int screenY) {
		if (!arenaSchemeOn() || !arenaShown() || (this.arenaBar == null) || !arenaBarOn()) {
			return -1;
		}
		return this.arenaBar.slotAt(this.arenaRoster, screenX, screenY);
	}

	@Override
	public void touchArenaHold(final int slot) {
		this.arenaHeldSlot = slot;
	}

	/** The player's own heroes on the bar do what the hero buttons do; other places of the bar give no order. */
	@Override
	public void touchArenaTap(final int slot) {
		if (!arenaBarActive() || (slot < 0)) {
			return;
		}
		final int index = slot % HeroArenaBar.SIDE_STRIDE;
		if ((slot >= HeroArenaBar.SIDE_STRIDE) || (index >= this.arenaRoster.allyCount())) {
			return;
		}
		final HeroArenaRoster.Slot place = this.arenaRoster.ally(index);
		if (place.mine && place.known && (place.heroId != 0)) {
			// Held by the touch target; the slot is the roster's copy, made while the simulation was held.
			final int handle = place.heroId;
			if (!place.dead) {
				this.groups.heroButtonPressed(this.war3MapViewer.simulation.getUnit(handle));
			}
		}
	}

	/** Whether the map has teams' heroes to show and the player has not turned their bar off. */
	private boolean arenaBarOn() {
		return this.arenaRoster.isArena() && arenaSettings().on(ArenaSetting.HERO_BAR);
	}

	/** Whether the bar of the teams' heroes is drawn and so takes the place of the hero buttons. */
	boolean arenaBarActive() {
		return arenaSchemeOn() && arenaShown() && (this.arenaBar != null) && arenaBarOn();
	}

	/** The bottom of the bar of the teams' heroes in viewport units, or NaN while the bar is not shown. */
	float arenaBarBottom() {
		if (!arenaSchemeOn() || !arenaShown() || (this.arenaBar == null) || !arenaBarOn()) {
			return Float.NaN;
		}
		return this.arenaBar.bottom(this.arenaRoster);
	}

	/**
	 * Where the multiboard hangs under the Hero Arena scheme: right of the enemy heroes, level with the top of their
	 * bar.
	 *
	 * @param out the board's top y, the right edge of the enemy heroes and the bottom of the bar, in viewport units
	 * @return false when the bar is not shown
	 */
	boolean arenaBoardSpot(final float[] out) {
		if (!arenaSchemeOn() || !arenaShown() || (this.arenaBar == null) || !arenaBarOn()) {
			return false;
		}
		out[0] = this.arenaBar.top(this.arenaRoster);
		out[1] = this.arenaBar.enemyRight(this.arenaRoster);
		out[2] = this.arenaBar.bottom(this.arenaRoster);
		return true;
	}

	/** How high the console's art stands over a stretch of its right edge, in design units; NaN where it has none. */
	float consoleRightTop(final float fromX, final float toX) {
		if (this.arenaHudOn) {
			return this.arenaHud.blockTopDesign(fromX, toX);
		}
		if (toX <= TouchHudGeometry.DESIGN_WIDTH) {
			return Float.NaN;
		}
		return this.consoleSideFill == null ? Float.NaN
				: this.consoleSideFill.rightTop(Math.max(fromX, TouchHudGeometry.DESIGN_WIDTH), toX);
	}

	/** The right and top of the Hero Arena console's minimap frame in design units; false while the classic console is shown. */
	boolean arenaMinimapFrame(final float[] out) {
		if (!this.arenaHudOn) {
			return false;
		}
		this.arenaHud.minimapFrameDesign(out);
		return true;
	}

	/** The y that the Hero Arena scheme's group buttons stay under: the bar's bottom and the shown board's. */
	double arenaTopLimit() {
		float limit = arenaBarBottom();
		if (!Float.isNaN(limit) && this.multiboard.isShowing()) {
			limit = Math.min(limit, this.multiboard.getBottom());
		}
		return limit;
	}

	/** Whether the point is on the bar of the teams' heroes, where a tap gives no order. */
	boolean isOverArena(final int screenX, final int screenY) {
		if (this.arenaHudOn && arenaShown() && this.arenaHud.covers(screenX, screenY)) {
			return true;
		}
		return arenaSchemeOn() && arenaShown() && (this.arenaBar != null) && arenaBarOn()
				&& this.arenaBar.contains(this.arenaRoster, screenX, screenY);
	}

	@Override
	public boolean mouseMoved(final int screenX, final int screenY, final float worldScreenY) {
		this.input.sendMouseEvent(JassGameEventsWar3.EVENT_PLAYER_MOUSE_MOVE, screenX, screenY, worldScreenY, 0);
		return this.input.mouseMoved(screenX, screenY, worldScreenY);
	}

	public float getHeightRatioCorrection() {
		return this.heightRatioCorrection;
	}

	@Override
	public void queueIconClicked(final int index) {
		this.infoPanel.queueIconClicked(index);
	}

	/**
	 * Takes the red and green pathing square of a building being placed off the ground and frees its texture; a new
	 * one is made for the next building.
	 */
	void releaseBuildingPathingPreview() {
		if (this.cursorModelUnderneathPathingRedGreenSplatModel != null) {
			if (this.placementCursor != null) {
				this.placementCursor.destroy(Gdx.gl30, this.war3MapViewer.terrain.centerOffset);
				this.placementCursor = null;
			}
			this.war3MapViewer.terrain.removeSplatBatchModel(BUILDING_PATHING_PREVIEW_KEY);
			this.cursorModelUnderneathPathingRedGreenSplatModel = null;
		}
		if (this.cursorModelUnderneathPathingRedGreenPixmapTexture != null) {
			this.cursorModelUnderneathPathingRedGreenPixmapTexture.dispose();
			this.cursorModelUnderneathPathingRedGreenPixmapTexture = null;
		}
		if (this.cursorModelUnderneathPathingRedGreenPixmap != null) {
			this.cursorModelUnderneathPathingRedGreenPixmap.dispose();
			this.cursorModelUnderneathPathingRedGreenPixmap = null;
		}
	}

	@Override
	public void dispose() {
		this.rpgAdapter.close();
		if (this.layoutEditor != null) {
			this.layoutEditor.dispose();
		}
		if (this.rootFrame != null) {
			this.rootFrame.dispose();
		}
		this.shapeRenderer.dispose();
		this.meleeUIMinimap.dispose();
		if (this.arenaHud != null) {
			this.arenaHud.dispose();
		}
		if (this.cursorModelUnderneathPathingRedGreenPixmapTexture != null) {
			this.cursorModelUnderneathPathingRedGreenPixmapTexture.dispose();
		}
		if (this.cursorModelUnderneathPathingRedGreenPixmap != null) {
			this.cursorModelUnderneathPathingRedGreenPixmap.dispose();
		}
		if (this.cinematicGradientTexture != null) {
			this.cinematicGradientTexture.dispose();
		}
		if (this.arenaBar != null) {
			this.arenaBar.dispose();
		}
		if (this.ringView != null) {
			this.ringView.dispose();
		}
	}

	@Override
	public GameCameraManager getCameraManager() {
		return this.cameraManager;
	}

	@Override
	public Music playMusic(final String musicField, final boolean random, final int index) {
		return playMusicEx(musicField, random, index, 0, -1);
	}

	@Override
	public Music setMapMusic(final String musicField, final boolean random, final int index) {
		this.mapMusicField = musicField;
		this.mapMusicRandom = random;
		this.mapMusicIndex = index;
		return this.musicPlayer.setDefaultMusic(musicField, random, index);
	}

	@Override
	public void playMapMusic() {
		this.musicPlayer.playDefaultMusic();
	}

	@Override
	public Music playMusicEx(final String musicField, final boolean random, final int index, final int fromMSecs,
			final int fadeInMSecs) {
		this.playingMusicField = musicField;
		return this.musicPlayer.playMusicEx(musicField, random, index, fromMSecs, fadeInMSecs);
	}

	@Override
	public void stopMusic(final boolean fadeOut) {
		this.playingMusicField = null;
		this.musicPlayer.stopMusic();
	}

	@Override
	public void resumeMusic() {
		this.musicPlayer.resumeMusic();
	}

	@Override
	public void setMusicVolume(final int volume) {
		this.musicPlayer.setVolume(volume);
	}

	@Override
	public void setMusicPlayPosition(final int millisecs) {
		this.musicPlayer.setMusicPosition(millisecs);
	}

	@Override
	public void gameClosed() {
		this.musicPlayer.stopMusic();
		CSoundMixer.audible().stopLoops();
	}

	@Override
	public Scene getUiScene() {
		return this.uiScene;
	}

	@Override
	public void scriptSelectUnit(final CUnit unit, final boolean select) {
		afterSimulation(() -> this.input.scriptSelectUnit(unit, select));
	}

	@Override
	public void scriptClearSelection() {
		afterSimulation(() -> this.input.scriptClearSelection());
	}

	@Override
	public void flashQuestDialogButton() {
		this.menus.flashQuestDialogButton();
	}

	@Override
	public void forceQuestDialogUpdate() {
		this.menus.forceQuestDialogUpdate();
	}

	@Override
	public void pingMinimap(final float x, final float y, final float duration) {
		this.minimapPanel.pingMinimap(x, y, duration);
	}

	@Override
	public void pingMinimap(final float x, final float y, final float duration, final int red, final int green,
			final int blue, final boolean extraEffects) {
		this.minimapPanel.pingMinimap(x, y, duration, red, green, blue, extraEffects);
	}

	@Override
	public void setLeaderboard(final CLeaderboard leaderboard) {
		this.messages.setLeaderboard(leaderboard);
	}

	@Override
	public void removeTimerDialog(final CTimerDialog dialog) {
		this.messages.removeTimerDialog(dialog);
	}

	@Override
	public CTimerDialog createTimerDialog(final CTimer timer) {
		return this.messages.createTimerDialog(timer);
	}

	@Override
	public void displayTimedText(final float x, final float y, final float duration, final String message) {
		this.messages.displayTimedText(x, y, duration, message);
	}

	@Override
	public void clearTextMessages() {
		this.messages.clearTextMessages();
	}

	@Override
	public CScriptDialog createScriptDialog(final GlobalScope globalScope) {
		return this.messages.createScriptDialog(globalScope);
	}

	@Override
	public CScriptDialogButton createScriptDialogButton(final CScriptDialog scriptDialog, final String text,
			final char hotkey) {
		return this.messages.createScriptDialogButton(scriptDialog, text, hotkey);
	}

	/**
	 * The game menu pauses a game with one human player, as in the original game.
	 */
	/**
	 * A game without the network is single player, as in the original (a -loadfile or campaign game pauses for its
	 * menu): the map's other user slots do not make it a multiplayer game.
	 */
	boolean isSinglePlayerGame() {
		return !this.war3MapViewer.isNetworkGame();
	}

	/**
	 * Capture a Bug: the step, the camera and the selected units go to the game's marks file, beside its replay,
	 * for a problem report. Nothing reaches the game.
	 */
	void markThisMoment() {
		final ReplaySession session = this.war3MapViewer.getReplaySession();
		final boolean recorded = session instanceof ReplayRecording;
		final FileHandle file = recorded ? ((ReplayRecording) session).marksFile() : GameMarks.unrecorded();
		final List<GameMarks.Unit> units = new ArrayList<>();
		final int[] tickRead = new int[1];
		final String[] aiReport = new String[1];
		// the units and the step are read between two steps: with the simulation on its own thread they change meanwhile
		this.war3MapViewer.whileSimulationHeld(() -> {
			aiReport[0] = AITrace.report(this.war3MapViewer.simulation);
			for (final RenderUnit renderUnit : this.selectedUnits) {
				final CUnit unit = renderUnit.getSimulationUnit();
				units.add(new GameMarks.Unit(unit.getHandleId(), unit.getTypeId().asStringValue(),
						unit.getPlayerIndex(), unit.getX(), unit.getY(), unit.getLife(), unit.getMaximumLife()));
			}
			tickRead[0] = this.war3MapViewer.simulation.getGameTurnTick();
		});
		final int tick = tickRead[0];
		final int number = this.markedMoments + 1;
		try {
			GameMarks.write(file, number == 1, GameMarks.head(this.war3MapViewer.getMapFileName(), recorded),
					GameMarks.text(number, tick, tick * WarsmashConstants.SIMULATION_STEP_TIME,
							this.cameraManager.target.x, this.cameraManager.target.y, units));
			this.markedMoments = number;
			if (number == 1) {
				BugShot.forget();
				AITrace.forget();
			}
			AITrace.write(aiReport[0], AITrace.file());
			this.bugShotWanted = true;
			// The session log shows where in the game's own lines the player saw the bug.
			Log.info(String.format(Locale.ROOT, "BUG-MARK #%d tick=%d time=%s camera=%.0f,%.0f units=%d map=%s", number,
					tick, gameClock(tick * WarsmashConstants.SIMULATION_STEP_TIME), this.cameraManager.target.x,
					this.cameraManager.target.y, units.size(), this.war3MapViewer.getMapFileName()));
			this.messages.showGameMessage(String.format(Locale.ROOT, this.rootFrame.smashString("SMASH_BUG_CAPTURED", "Bug %d captured (%s)."),
					number, gameClock(tick * WarsmashConstants.SIMULATION_STEP_TIME)), 6);
		}
		catch (final IOException e) {
			Log.error("The moment could not be marked", e);
			this.messages.showGameMessage(this.rootFrame.smashString("SMASH_BUG_FAILED", "The moment could not be marked."), 6);
		}
	}

	/** After the frame is drawn: the screenshot Capture a Bug asked for. */
	@Override
	public void afterFrame() {
		if (this.bugShotWanted) {
			this.bugShotWanted = false;
			BugShot.capture();
		}
	}

	private static String gameClock(final float seconds) {
		final int whole = (int) seconds;
		return String.format(Locale.ROOT, "%d:%02d:%02d", whole / 3600, (whole / 60) % 60, whole % 60);
	}

	/**
	 * A replay played on to a marked moment (a problem report): the camera goes where the player looked, the units the
	 * player had selected are selected, and the replay pauses there, as the playback's options ask.
	 */
	private void showReplayMoment() {
		final float[] look = GameReplays.lookAt();
		if (look != null) {
			this.cameraManager.target.x = look[0];
			this.cameraManager.target.y = look[1];
		}
		final int[] select = GameReplays.selectAtMoment();
		if (select != null) {
			runSimulationDriven(() -> this.input.selectUnits(unitsOf(select)));
		}
		if (GameReplays.pauseAtMoment()) {
			if (this.replayPanel == null) {
				this.war3MapViewer.setGamePaused(War3MapViewer.PauseSource.REPLAY, true);
			}
			else if (!this.replayPanel.isPaused()) {
				this.replayPanel.togglePause();
			}
		}
	}

	public void quitMission() {
		this.war3MapViewer.gameEnded();
		this.exitGameRunnable.run();
	}

	@Override
	public SavedInterfaceState captureInterfaceState() {
		final SavedInterfaceState state = new SavedInterfaceState();
		state.cameraX = this.cameraManager.target.x;
		state.cameraY = this.cameraManager.target.y;
		state.selectedUnitHandleIds = handleIdsOf(this.selectedUnits);
		state.controlGroupHandleIds = new int[this.controlGroups.size()][];
		for (int i = 0; i < this.controlGroups.size(); i++) {
			state.controlGroupHandleIds[i] = handleIdsOf(this.controlGroups.get(i));
		}
		state.userControlEnabled = this.userControlEnabled;
		state.userUIEnabled = this.userUIEnabled;
		state.interfaceShown = this.cinematics.isInterfaceShown();
		state.cinematicPanelsHidden = this.cinematics.isCinematicPanelsHidden();
		state.subtitlesForced = this.cinematics.isSubtitleDisplayOverride();
		this.cinematics.captureScene(state);
		state.cineFilter = this.cineFilter.capture();
		state.cineFilterTexture = this.cineFilter.getTexturePath();
		state.selectionOff = this.selectionOff;
		state.allyFilterButtonEnabled = this.minimapPanel.allyFilterEnabled;
		state.creepFilterButtonEnabled = this.minimapPanel.creepFilterEnabled;
		state.timerDialogs = new ArrayList<>(this.timerDialogs);
		state.scriptDialogs = new ArrayList<>(this.scriptDialogs);
		final CCameraField[] cameraFields = CCameraField.values();
		state.cameraFields = new float[cameraFields.length];
		for (int i = 0; i < cameraFields.length; i++) {
			state.cameraFields[i] = this.cameraManager.getField(cameraFields[i]);
		}
		final Rectangle bounds = this.cameraManager.getCameraBounds();
		if (bounds != null) {
			state.cameraBounds = new float[] { bounds.x, bounds.y, bounds.width, bounds.height };
		}
		state.mapMusic = this.mapMusicField;
		state.mapMusicRandom = this.mapMusicRandom;
		state.mapMusicIndex = this.mapMusicIndex;
		state.playingMusic = this.playingMusicField;
		return state;
	}

	private static int[] handleIdsOf(final List<RenderUnit> units) {
		final int[] handleIds = new int[units.size()];
		for (int i = 0; i < handleIds.length; i++) {
			handleIds[i] = units.get(i).getSimulationUnit().getHandleId();
		}
		return handleIds;
	}

	private List<RenderUnit> unitsOf(final int[] handleIds) {
		final List<RenderUnit> units = new ArrayList<>();
		if (handleIds != null) {
			for (final int handleId : handleIds) {
				final CUnit unit = this.war3MapViewer.simulation.getUnit(handleId);
				final RenderUnit renderUnit = unit == null ? null : this.war3MapViewer.getRenderPeer(unit);
				if (renderUnit != null) {
					units.add(renderUnit);
				}
			}
		}
		return units;
	}

	@Override
	public void restoreInterfaceState(final SavedInterfaceState state) {
		this.localPlayer.addStateListener(this);
		this.messages.watchSharedControl();
		this.menus.goldChanged();
		this.menus.lumberChanged();
		this.menus.foodChanged();
		this.menus.upkeepChanged();
		if (state.cameraBounds != null) {
			this.cameraManager.setCameraBounds(new Rectangle(state.cameraBounds[0], state.cameraBounds[1],
					state.cameraBounds[2], state.cameraBounds[3]));
		}
		if (state.mapMusic != null) {
			setMapMusic(state.mapMusic, state.mapMusicRandom, state.mapMusicIndex);
		}
		if (state.playingMusic != null) {
			playMusic(state.playingMusic, true, 0);
		}
		this.cinematics.forceCinematicSubtitles(state.subtitlesForced);
		this.cinematics.hideCinematicPanels(state.cinematicPanelsHidden);
		this.cinematics.showInterface(state.interfaceShown, 0f);
		this.cinematics.enableUserUI(state.userUIEnabled);
		this.cinematics.restoreScene(state);
		if (state.cineFilter != null) {
			this.cineFilter.restore(state.cineFilterTexture, state.cineFilter);
		}
		this.selectionOff = state.selectionOff;
		this.minimapPanel.enableFilterButtons(state.allyFilterButtonEnabled, state.creepFilterButtonEnabled);
		if (state.timerDialogs != null) {
			for (final CTimerDialog dialog : state.timerDialogs) {
				final UIFrame previous = enterBoardLayer();
				final UIFrame frame;
				try {
					frame = this.rootFrame.createFrame("TimerDialog", this.rootFrame, 0, 0);
				}
				finally {
					leaveBoardLayer(previous);
				}
				dialog.attachFrames(this.rootFrame, frame,
						(StringFrame) this.rootFrame.getFrameByName("TimerDialogValue", 0),
						(StringFrame) this.rootFrame.getFrameByName("TimerDialogTitle", 0));
				this.timerDialogs.add(dialog);
			}
		}
		if (state.scriptDialogs != null) {
			final List<CScriptDialog> byShownOrder = new ArrayList<>(state.scriptDialogs);
			byShownOrder.sort(Comparator.comparingInt(CScriptDialog::getShownOrder));
			final CScriptDialog lastShown = CScriptDialog.shownLast(state.scriptDialogs);
			for (final CScriptDialog dialog : byShownOrder) {
				dialog.setShownOrder(++this.lastScriptDialogShown);
			}
			this.pausingScriptDialog = lastShown;
			for (final CScriptDialog dialog : state.scriptDialogs) {
				final String title = dialog.getTitle();
				final boolean visible = dialog == lastShown;
				final boolean titleLost = dialog.isTitleLost();
				final boolean titleApplied = dialog.isTitleApplied();
				final List<CScriptDialogButton> buttons = new ArrayList<>(dialog.getButtons());
				this.messages.clearDialog(dialog);
				if (title != null) {
					dialog.setTitle(this.rootFrame, title);
				}
				for (final CScriptDialogButton button : buttons) {
					this.messages.attachScriptDialogButton(dialog, button);
					if (button.isQuitButton()) {
						final boolean toScoreScreen = button.isQuitToScoreScreen();
						button.setQuitAction(toScoreScreen, () -> endGame(toScoreScreen));
					}
				}
				dialog.setVisible(visible);
				if (titleLost) {
					dialog.loseTitle(this.rootFrame, this.uiViewport);
				}
				dialog.setTitleApplied(titleApplied);
			}
		}
		if (state.cameraFields != null) {
			final CCameraField[] cameraFields = CCameraField.values();
			for (int i = 0; i < cameraFields.length; i++) {
				final CCameraField field = cameraFields[i];
				if (Math.abs(this.cameraManager.getField(field) - state.cameraFields[i]) < 0.0001f) {
					continue;
				}
				// The camera reports angles in radians but is set in degrees.
				final boolean angle = (field == CCameraField.ANGLE_OF_ATTACK) || (field == CCameraField.ROTATION)
						|| (field == CCameraField.FIELD_OF_VIEW) || (field == CCameraField.ROLL);
				this.cameraManager.setField(field,
						angle ? (float) Math.toDegrees(state.cameraFields[i]) : state.cameraFields[i], 0);
			}
		}
		this.cameraManager.target.x = state.cameraX;
		this.cameraManager.target.y = state.cameraY;
		if (state.controlGroupHandleIds != null) {
			for (int i = 0; (i < state.controlGroupHandleIds.length) && (i < this.controlGroups.size()); i++) {
				this.controlGroups.set(i, unitsOf(state.controlGroupHandleIds[i]));
			}
		}
		this.cinematics.enableUserControl(state.userControlEnabled);
		runSimulationDriven(() -> this.input.selectUnits(unitsOf(state.selectedUnitHandleIds)));
	}

	private String savedReplayName() {
		String map = this.war3MapViewer.getMapFileName().replace('\\', '/');
		map = map.substring(map.lastIndexOf('/') + 1);
		final int dot = map.lastIndexOf('.');
		if (dot > 0) {
			map = map.substring(0, dot);
		}
		return CSaveStorage.safeName(map + " " + new SimpleDateFormat("yyyy-MM-dd HH.mm.ss", Locale.ROOT).format(new Date()));
	}

	/**
	 * Set when what started the game shows its result on its own page, as a launcher does after a campaign mission:
	 * the game then ends without its score screen.
	 */
	public void setReforgedSkin(final boolean reforgedSkin) {
		this.reforgedSkin = reforgedSkin;
	}

	/**
	 * A chat line a recorded player sent, shown when the player whose view the replay shows would have got it: all
	 * players' lines with All Players, else those to everyone, to that player or to the allies of the sender.
	 */
	private void replayChat(final int senderIndex, final int recipient, final int recipientPlayerIndex,
			final String message) {
		if (this.war3MapViewer.isFastForwarding() || (recipient < 0) || (recipient >= MeleeChat.Recipient.values().length)
				|| (this.chat == null)) {
			return;
		}
		final MeleeChat.Recipient kind = MeleeChat.Recipient.values()[recipient];
		final int vision = this.war3MapViewer.getReplayVisionPlayer();
		final CPlayer sender = this.war3MapViewer.simulation.getPlayer(senderIndex);
		boolean shown = vision == War3MapViewer.REPLAY_VISION_ALL_PLAYERS;
		if (!shown) {
			switch (kind) {
			case ALL:
			case OBSERVERS:
				shown = true;
				break;
			case ALLIES:
				shown = (senderIndex == vision) || sender.hasAlliance(vision, CAllianceType.PASSIVE);
				break;
			default:
				shown = (senderIndex == vision) || (recipientPlayerIndex == vision);
				break;
			}
		}
		if (shown) {
			this.chat.showReceived(sender, kind, message);
		}
	}

	/**
	 * A line another player of a LAN game sent, shown to this player when it was meant for them: to everyone, to
	 * their allies, or to them alone.
	 */
	private void receivedChat(final int senderIndex, final int recipient, final int recipientPlayerIndex,
			final String message) {
		final War3MapViewer viewer = this.war3MapViewer;
		final int local = viewer.getLocalPlayerIndex();
		if (!viewer.isLanGame() || (senderIndex == local) || viewer.isFastForwarding()
				|| (recipient < 0) || (recipient >= MeleeChat.Recipient.values().length)) {
			return;
		}
		Log.warn("LAN: chat line from " + viewer.simulation.getPlayer(senderIndex).getName() + ", shown "
				+ (this.chat != null));
		if (this.chat == null) {
			return;
		}
		final MeleeChat.Recipient kind = MeleeChat.Recipient.values()[recipient];
		final CPlayer sender = viewer.simulation.getPlayer(senderIndex);
		final boolean shown;
		switch (kind) {
		case ALL:
			shown = true;
			break;
		case ALLIES:
			shown = sender.hasAlliance(local, CAllianceType.PASSIVE);
			break;
		case PLAYER:
			shown = recipientPlayerIndex == local;
			break;
		default:
			shown = false;
			break;
		}
		if (shown) {
			this.chat.showReceived(sender, kind, message);
		}
	}

	/** What the LAN game of this machine knows of the others, or null when this is not a LAN game. */
	LanPlay lanPlay() {
		return this.war3MapViewer.getGameTurnManager() instanceof LockstepTurnManager
				? ((LockstepTurnManager) this.war3MapViewer.getGameTurnManager()).play()
				: null;
	}

	public void setResultShownOutside(final boolean resultShownOutside) {
		this.resultShownOutside = resultShownOutside;
	}

	/**
	 * Whether a game's end leaves its result to the launcher: only a campaign mission has it, on the campaign's page;
	 * any other game, custom or loaded, shows the score screen here before it returns.
	 */
	static boolean resultShownByLauncher(final boolean launcherShowsResult, final int campaign) {
		return launcherShowsResult && (campaign >= 0);
	}

	@Override
	public void endGame(final boolean showScoreScreen) {
		if (showScoreScreen
				&& !resultShownByLauncher(this.resultShownOutside, this.war3MapViewer.getCampaign())) {
			this.war3MapViewer.gameEnded();
			this.cinematics.updateInterfaceVisibility(false);
			this.cinematicPanel.setVisible(false);
			this.war3MapViewer.setWorldHidden(true);
			final ReplaySession replay = this.war3MapViewer.getReplaySession();
			if ((replay instanceof ReplayRecording) && ((ReplayRecording) replay).isSaved()) {
				this.scoreScreen.setReplaySaver(() -> ((ReplayRecording) replay).saveAs(savedReplayName()) != null);
			}
			this.scoreScreen.show();
			this.cursorFrame.setVisible(true);
		}
		else {
			quitMission();
		}
	}

	@Override
	public void destroyDialog(final CScriptDialog dialog) {
		this.messages.destroyDialog(dialog);
	}

	@Override
	public void displayScriptDialog(final CScriptDialog dialog, final boolean flag) {
		this.messages.displayScriptDialog(dialog, flag);
	}

	@Override
	public void setScriptDialogTitle(final CScriptDialog dialog, final String text) {
		this.messages.setScriptDialogTitle(dialog, text);
	}

	/**
	 * A dialog on the screen stops a single player game, but not at once: the game goes on for a few steps first. Every
	 * dialog's part in it is in the simulation's steps, so a replay needs no stop of its own (the click that ends it is
	 * in its record at the step it came at), and a network game, where only some of the machines show a dialog, never
	 * stops.
	 */
	boolean isScriptDialogPause() {
		final CScriptDialog dialog = this.pausingScriptDialog;
		return (dialog != null) && dialog.isVisible() && !this.war3MapViewer.isLanGame()
				&& !this.war3MapViewer.isReplayPlayback() && !localPlayerLeft()
				&& (this.war3MapViewer.simulation.getGameTurnTick() >= (dialog.getShownTick()
						+ SCRIPT_DIALOG_PAUSE_STEPS));
	}

	@Override
	public void clearDialog(final CScriptDialog dialog) {
		this.messages.clearDialog(dialog);
	}

	@Override
	public void removedUnit(final CUnit whichUnit) {
		afterSimulation(() -> runSimulationDriven(() -> deselectRemovedUnit(whichUnit)));
	}

	// A reused handle must never deselect a newer unit.
	private void deselectRemovedUnit(final CUnit removed) {
		if (this.selectedUnits != null) {
			for (final RenderUnit selected : this.selectedUnits) {
				if (selected.getSimulationUnit() == removed) {
					final List<RenderUnit> newSelectedUnits = new ArrayList<>(this.selectedUnits);
					newSelectedUnits.remove(selected);
					this.input.selectUnits(newSelectedUnits);
					return;
				}
			}
		}
		if ((this.selectedUnit != null) && (this.selectedUnit.getSimulationUnit() == removed)) {
			this.input.selectUnit(null);
		}
	}

	@Override
	public void removedItem(final CItem whichItem) {
		this.input.dropGoneWidgetSelection();
	}

	@Override
	public void onHide() {
		this.timeIndicator.setVisible(false);
		this.cursorFrame.setVisible(false);
		this.showing = false;
	}

	@Override
	public void onShow() {
		this.timeIndicator.setVisible(true);
		this.cursorFrame.setVisible(true);
		this.showing = true;
	}

	@Override
	public void showInterface(final boolean show, final float fadeDuration) {
		this.cinematics.showInterface(show, fadeDuration);
	}

	@Override
	public void enableUserUI(final boolean enable) {
		this.cinematics.enableUserUI(enable);
	}

	@Override
	public CineFilter getCineFilter() {
		return this.cinematics.getCineFilter();
	}

	@Override
	public void setCinematicScene(final int portraitUnitId, final CPlayerColor color, final String speakerTitle,
			final String text, final float sceneDuration, final float voiceoverDuration) {
		this.cinematics.setCinematicScene(portraitUnitId, color, speakerTitle, text, sceneDuration, voiceoverDuration);
	}

	@Override
	public void dialogueSoundStarted(final String soundPath) {
		lipSync().soundStarted(soundPath);
	}

	/** Lists the faces' animations of spoken lines while the map loads, which the first line did before. */
	public void prepareLipSync() {
		lipSync().prepare();
	}

	/** The most kinds of unit whose first selection is read ahead. */
	private static final int WARM_SELECTION_KINDS = 8;
	/** The most time the read-ahead takes, so that it never lengthens a game's start by more than a few percent. */
	private static final long WARM_SELECTION_BUDGET_NANOS = 600_000_000L;

	private static final CommandButtonListener NO_COMMAND_BUTTONS = new CommandButtonListener() {
		@Override
		public void commandButton(final int buttonPositionX, final int buttonPositionY, final Texture icon,
				final int abilityHandleId, final int orderId, final int autoCastOrderId, final boolean active,
				final boolean autoCastActive, final boolean menuButton, final String tip, final String uberTip,
				final char hotkey, final int goldCost, final int lumberCost, final int foodCost, final int manaCost,
				final float cooldownRemaining, final float cooldownMax, final int numberOverlay) {
		}

		@Override
		public void buff(final Texture icon, final int level, final String tip, final String uberTip,
				final boolean positive, final boolean leveled) {
		}

		@Override
		public void timedLifeBar(final int level, final String toolTip, final float durationRemaining,
				final float durationMax) {
		}
	};

	/**
	 * Builds the command card of the selected units again, as a map platform's X_RefreshCommandBar asks, so that a
	 * button the script has just changed shows as it is now.
	 */
	public void refreshCommandBar() {
		if (this.selectedUnit != null) {
			this.commands.clearAndRepopulateCommandCard();
		}
	}

	/**
	 * The first tap on one of the player's units reads, in the frame of the tap, what a game otherwise reads only
	 * then: the icons of the unit's command card (read on first use to keep a game's load short), the bars over it
	 * and the top of its model. Reading them for one unit of each kind the player starts with, behind the loading
	 * screen, keeps the first taps of a game from stalling for a few hundred milliseconds.
	 */
	public void warmSelection() {		final long start = System.nanoTime();
		final Set<War3ID> kinds = new HashSet<>();
		final int localPlayerIndex = this.war3MapViewer.getLocalPlayerIndex();
		for (final RenderWidget widget : this.war3MapViewer.widgets) {
			if (!(widget instanceof RenderUnit)) {
				continue;
			}
			final RenderUnit unit = (RenderUnit) widget;
			final CUnit simulationUnit = unit.getSimulationUnit();
			if ((simulationUnit.getPlayerIndex() != localPlayerIndex) || simulationUnit.isHidden()
					|| !kinds.add(simulationUnit.getTypeId())) {
				continue;
			}
			unit.populateCommandCard(this.war3MapViewer.simulation, this.rootFrame, NO_COMMAND_BUTTONS,
					this.war3MapViewer.getAbilityDataUI(), 0, false, localPlayerIndex);
			this.tooltips.positionUnitBars(unit);
			if ((kinds.size() >= WARM_SELECTION_KINDS) || ((System.nanoTime() - start) > WARM_SELECTION_BUDGET_NANOS)) {
				break;
			}
		}
		for (final SimpleStatusBarFrame bar : this.hpBarFrames) {
			bar.setVisible(false);
		}
		this.hpBarFrameIndex = 0;
		this.heroBarIndex = 0;
		this.tooltips.hideUnusedHeroBars();
		this.tooltips.hideUnusedLockMarker();
	}

	PortraitLipSync lipSync() {
		if (this.lipSync == null) {
			this.lipSync = new PortraitLipSync(this.war3MapViewer.faceFxLibrary(), this.war3MapViewer.dataSource);
		}
		return this.lipSync;
	}

	@Override
	public void endCinematicScene() {
		this.cinematics.endCinematicScene();
	}

	@Override
	public void forceCinematicSubtitles(final boolean value) {
		this.cinematics.forceCinematicSubtitles(value);
	}

	@Override
	public void hideCinematicPanels(final boolean hide) {
		this.cinematics.hideCinematicPanels(hide);
	}

	public boolean getCreepCampFilterState() {
		return GameOptions.get().isMinimapCreeps();
	}

	public void setCreepCampFilterState(final boolean shown) {
		this.minimapPanel.setCreepCampFilterState(shown);
	}

	public void enableMinimapFilterButtons(final boolean ally, final boolean creep) {
		this.minimapPanel.enableFilterButtons(ally, creep);
	}

	public void displayLoadDialog() {
		this.menus.displayLoadDialog();
	}

	public void enableSelect(final boolean state, final boolean ui) {
		setSelectionBits(SELECT_OFF, !state, SELECT_UI_OFF, !ui);
	}

	public void enableDragSelect(final boolean state, final boolean ui) {
		setSelectionBits(DRAG_SELECT_OFF, !state, DRAG_SELECT_UI_OFF, !ui);
	}

	public void enablePreSelect(final boolean state, final boolean ui) {
		setSelectionBits(PRE_SELECT_OFF, !state, PRE_SELECT_UI_OFF, !ui);
		if (!isSelectionOn(PRE_SELECT_UI_OFF)) {
			this.war3MapViewer.clearUnitMouseOverHighlight();
		}
	}

	private void setSelectionBits(final int stateBit, final boolean stateOff, final int uiBit, final boolean uiOff) {
		this.selectionOff = (this.selectionOff & ~(stateBit | uiBit)) | (stateOff ? stateBit : 0)
				| (uiOff ? uiBit : 0);
	}

	boolean isSelectionOn(final int offBit) {
		// BlzEnableSelections(false, ...) stops the player's click and box selection.
		if (((offBit & (SELECT_OFF | DRAG_SELECT_OFF)) != 0) && !this.war3MapViewer.scriptUiState.isSelectionEnabled()) {
			return false;
		}
		return (this.selectionOff & offBit) == 0;
	}

	@Override
	public void enableUserControl(final boolean value) {
		this.cinematics.enableUserControl(value);
	}

	private static final int LEAVE_WAIT_FRAMES = 300;
	private int leaveWaitFrames = -1;

	void endGameAfterLeave() {
		this.leaveWaitFrames = 0;
	}

	private void showScoreScreenAfterLeave() {
		if (this.leaveWaitFrames < 0) {
			return;
		}
		final boolean[] left = new boolean[1];
		this.war3MapViewer.whileSimulationHeld(() -> left[0] = localPlayerLeft());
		if (left[0] || (++this.leaveWaitFrames >= LEAVE_WAIT_FRAMES)) {
			this.leaveWaitFrames = -1;
			endGame(true);
		}
	}

	private boolean localPlayerLeft() {
		return this.war3MapViewer.simulation.getPlayer(this.war3MapViewer.getLocalPlayerIndex())
				.getRemovedResult() != null;
	}
}
