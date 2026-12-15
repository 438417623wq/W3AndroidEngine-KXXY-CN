package com.etheller.warsmash.parsers.jass;

import java.io.IOException;
import java.util.ArrayList;
import java.util.Collections;
import java.util.IdentityHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.utils.TimeUtils;
import com.badlogic.gdx.utils.viewport.Viewport;
import com.etheller.interpreter.ast.util.EventLists;
import com.etheller.interpreter.ast.function.ConvertedConstant;
import com.etheller.interpreter.ast.function.JassFunction;
import com.etheller.interpreter.ast.scope.GlobalScope;
import com.etheller.interpreter.ast.scope.trigger.RemovableTriggerEvent;
import com.etheller.interpreter.ast.scope.trigger.Trigger;
import com.etheller.warsmash.util.Log;
import com.etheller.warsmash.viewer5.handlers.w3x.save.SavedTransient;
import com.etheller.interpreter.ast.util.JassProgram;
import com.etheller.interpreter.ast.value.BooleanJassValue;
import com.etheller.interpreter.ast.value.HandleJassType;
import com.etheller.interpreter.ast.value.HandleJassValue;
import com.etheller.interpreter.ast.value.IntegerJassValue;
import com.etheller.interpreter.ast.value.JassValue;
import com.etheller.interpreter.ast.value.RealJassValue;
import com.etheller.interpreter.ast.value.StringJassValue;
import com.etheller.interpreter.ast.value.visitor.BooleanJassValueVisitor;
import com.etheller.interpreter.ast.value.visitor.IntegerJassValueVisitor;
import com.etheller.interpreter.ast.value.visitor.ObjectJassValueVisitor;
import com.etheller.interpreter.ast.value.visitor.RealJassValueVisitor;
import com.etheller.interpreter.ast.value.visitor.StringJassValueVisitor;
import com.etheller.warsmash.parsers.fdf.GameUI;
import com.etheller.warsmash.parsers.fdf.datamodel.FramePoint;
import com.etheller.warsmash.parsers.fdf.datamodel.TextJustify;
import com.etheller.warsmash.parsers.fdf.frames.AbstractRenderableFrame;
import com.etheller.warsmash.parsers.fdf.frames.AbstractUIFrame;
import com.etheller.warsmash.parsers.fdf.frames.BackdropFrame;
import com.etheller.warsmash.parsers.fdf.frames.CheckBoxFrame;
import com.etheller.warsmash.parsers.fdf.frames.EditBoxFrame;
import com.etheller.warsmash.parsers.fdf.frames.GlueButtonFrame;
import com.etheller.warsmash.parsers.fdf.frames.PopupMenuFrame;
import com.etheller.warsmash.parsers.fdf.frames.ScrollBarFrame;
import com.etheller.warsmash.parsers.fdf.frames.SetPoint;
import com.etheller.warsmash.parsers.fdf.frames.GlueTextButtonFrame;
import com.etheller.warsmash.parsers.fdf.frames.SimpleButtonFrame;
import com.etheller.warsmash.parsers.fdf.frames.SimpleCheckBoxFrame;
import com.etheller.warsmash.parsers.fdf.frames.SimpleStatusBarFrame;
import com.etheller.warsmash.parsers.fdf.frames.StatusBarSpriteFrame;
import com.etheller.warsmash.parsers.fdf.frames.SpriteFrame;
import com.etheller.warsmash.parsers.fdf.frames.StringFrame;
import com.etheller.warsmash.parsers.fdf.frames.TextAreaFrame;
import com.etheller.warsmash.parsers.fdf.frames.TextureFrame;
import com.etheller.warsmash.parsers.fdf.frames.UIFrame;
import com.etheller.warsmash.parsers.jass.scope.CommonTriggerExecutionScope;
import com.etheller.warsmash.viewer5.handlers.w3x.War3MapViewer;
import com.etheller.warsmash.viewer5.handlers.w3x.simthread.LocalUiLink;
import com.etheller.warsmash.viewer5.handlers.w3x.simthread.SimThreadGuard;
import com.etheller.warsmash.viewer5.handlers.w3x.simthread.RenderCommands;
import com.etheller.warsmash.viewer5.handlers.w3x.simulation.CSimulation;
import com.etheller.warsmash.viewer5.handlers.w3x.simulation.players.CPlayer;
import com.etheller.warsmash.viewer5.handlers.w3x.simulation.players.CPlayerUnitOrderListener;
import com.etheller.warsmash.viewer5.handlers.w3x.ui.FrameEventSink;
import com.etheller.warsmash.viewer5.handlers.w3x.ui.WarsmashUI;
import com.etheller.warsmash.viewer5.handlers.w3x.ui.command.ClickableFrame;

/**
 * The Frame API of Reforged (BlzCreateFrame, BlzFrameSetPoint and the rest): a map script makes frames from the
 * templates of the game's FDF files or from a frame type, places them on the screen of this machine and reacts to
 * what the player does to them. The frames are the ones the game's own interface is made of.
 *
 * What a player does to a frame (a click, a value change, a text entry) travels as a player command, as all input
 * does, and the triggers registered for that frame run in the same step for every player and replay, with
 * GetTriggerPlayer the one who did it. A frame is told by its number in the order the script made them known
 * (created or looked up), so scripts that make frames for one player only keep the same numbers on every machine
 * only when they make them in the same order everywhere.
 */
public final class FrameNatives implements FrameEventSink {
	private static final int EVENT_CONTROL_CLICK = 1;
	private static final int EVENT_MOUSE_ENTER = 2;
	private static final int EVENT_MOUSE_LEAVE = 3;
	private static final int EVENT_MOUSE_UP = 4;
	private static final int EVENT_MOUSE_DOWN = 5;
	private static final int EVENT_MOUSE_WHEEL = 6;
	private static final int EVENT_CHECKBOX_CHECKED = 7;
	private static final int EVENT_CHECKBOX_UNCHECKED = 8;
	private static final int EVENT_EDITBOX_TEXT_CHANGED = 9;
	private static final int EVENT_POPUPMENU_ITEM_CHANGED = 10;
	private static final int EVENT_MOUSE_DOUBLECLICK = 11;
	private static final int EVENT_SLIDER_VALUE_CHANGED = 13;
	private static final int EVENT_EDITBOX_ENTER = 16;
	private static final int ORIGIN_GAME_UI = 0;
	private static final int ORIGIN_WORLD_FRAME = 17;
	private static final int ORIGIN_SIMPLE_UI_PARENT = 18;
	private static final int ORIGIN_MINIMAP = 8;
	private static final int ORIGIN_CHAT_MSG = 13;
	private static final int ORIGIN_UNIT_MSG = 14;
	private static final int ORIGIN_PORTRAIT = 16;
	private static final long DOUBLE_CLICK_MILLIS = 300;

	private final JassProgram program;
	private final War3MapViewer viewer;
	private final Viewport uiViewport;
	private final WarsmashUI ui;
	private final CSimulation simulation;

	private final RenderCommands commands;
	private final LocalUiLink link;
	// The numbers are given where the script makes a frame known and looked up where an event of the interface or a
	// command reaches the simulation, so both threads use them.
	private final List<UIFrame> frames = new ArrayList<>();
	private final Map<UIFrame, Integer> frameIds = new IdentityHashMap<>();
	private final Set<UIFrame> scriptFrames = java.util.Collections.synchronizedSet(new LinkedHashSet<>());
	private final Map<Integer, List<Registration>> registrations = new java.util.concurrent.ConcurrentHashMap<>();
	private final Map<UIFrame, UIFrame> tooltips = new IdentityHashMap<>();
	private final Map<UIFrame, Integer> textSizeLimits = new IdentityHashMap<>();
	/** Minimum, maximum and step a script gave a slider or a status bar; the frames count in whole steps. */
	private final Map<UIFrame, float[]> ranges = new IdentityHashMap<>();
	private final Set<UIFrame> layoutDirty = new LinkedHashSet<>();
	/** What scripts read of the frames' structure, answered here while the simulation runs on its own thread. */
	private final FrameReadCache reads = new FrameReadCache();
	private final boolean readsCached = !Boolean.getBoolean("warsmash.frames.cache.off");
	private final boolean readsVerified = Boolean.getBoolean("warsmash.frames.cache.verify");
	private final java.util.concurrent.atomic.AtomicInteger readHits = new java.util.concurrent.atomic.AtomicInteger();
	private final java.util.concurrent.atomic.AtomicInteger readMismatches = new java.util.concurrent.atomic.AtomicInteger();
	/** Set on the render thread by a creation native: the frame it made and what is under it, read for the copy. */
	private volatile FrameReadCache.Fresh fresh;
	/** The names the frame being made gave its frames (render thread). */
	private Map<String, UIFrame> madeNames;
	private UIFrame lastClicked;
	private long lastClickMillis;
	private UIFrame worldFrame;
	private final List<UIFrame> hiddenByScript = new ArrayList<>();

	/**
	 * A BlzTriggerRegisterFrameEvent registration. It is part of a save through its trigger; the frames and this
	 * class's owner are not, so a loaded game gives the registrations back to its own frame natives.
	 */
	public static final class Registration extends RemovableTriggerEvent {
		final GlobalScope globalScope;
		final Trigger trigger;
		final int frameId;
		final int eventType;
		private boolean platformCallback;
		@SavedTransient
		private FrameNatives owner;

		Registration(final FrameNatives owner, final GlobalScope globalScope, final Trigger trigger, final int frameId,
				final int eventType) {
			super(trigger);
			this.owner = owner;
			this.globalScope = globalScope;
			this.trigger = trigger;
			this.frameId = frameId;
			this.eventType = eventType;
		}

		@Override
		public void remove() {
			if (this.owner != null) {
				this.owner.forget(this);
			}
		}
	}

	/** Takes the registrations a loaded game brought back; their frames are made again by the script, not by the save. */
	private void adopt(final List<Object> restored) {
		for (final Object object : restored) {
			final Registration registration = (Registration) object;
			registration.owner = this;
			this.registrations.computeIfAbsent(registration.frameId, key -> new java.util.concurrent.CopyOnWriteArrayList<>())
					.add(registration);
		}
	}

	private void forget(final Registration registration) {
		final List<Registration> list = this.registrations.get(registration.frameId);
		if (list != null) {
			list.remove(registration);
		}
	}

	/** IDs are never recycled: delayed events must not point at a later frame. */
	private void unregisterFrameTree(final UIFrame frame) {
		if (frame instanceof AbstractUIFrame) {
			for (final UIFrame child : new ArrayList<>(((AbstractUIFrame) frame).getChildFrames())) {
				unregisterFrameTree(child);
			}
		}
		final Integer id = this.frameIds.remove(frame);
		if (id != null) {
			this.frames.set(id - 1, null);
			final List<Registration> removed = this.registrations.remove(id);
			if (removed != null) {
				for (final Registration event : removed) {
					event.trigger.removeEvent(event);
				}
			}
		}
		this.scriptFrames.remove(frame);
		this.tooltips.entrySet().removeIf(entry -> (entry.getKey() == frame) || (entry.getValue() == frame));
		this.textSizeLimits.remove(frame);
		this.ranges.remove(frame);
		this.layoutDirty.remove(frame);
		this.hiddenByScript.remove(frame);
		if (this.lastClicked == frame) {
			this.lastClicked = null;
		}
		if (this.worldFrame == frame) {
			this.worldFrame = null;
			this.viewer.scriptUiState.setWorldFrame(null);
		}
	}

	private FrameNatives(final JassProgram program, final War3MapViewer viewer, final Viewport uiViewport,
			final WarsmashUI ui) {
		this.program = program;
		this.viewer = viewer;
		this.uiViewport = uiViewport;
		this.ui = ui;
		this.simulation = viewer.simulation;
		this.link = LocalUiLink.of(viewer, ui);
		this.commands = this.link.commands();
	}

	static void register(final JassProgram program, final War3MapViewer viewer, final Viewport uiViewport,
			final WarsmashUI ui) {
		final FrameNatives natives = new FrameNatives(program, viewer, uiViewport, ui);
		natives.registerCreation();
		natives.registerLayout();
		natives.registerContent();
		natives.registerState();
		natives.registerEvents();
		natives.registerCoordinates();
		natives.registerPlatformFrames();
		natives.simulation.setFrameEventHandler(natives::onFrameEvent);
		if (ui != null) {
			ui.setFrameEventSink(natives);
		}
		viewer.scriptUiState.setFrameFlush(natives::flushLayout);
		viewer.scriptUiState.setFrameRegistrationRestore(natives::adopt);
	}

	private void add(final String name, final JassFunction function) {
		this.program.getJassNativeManager().createNative(name, function);
	}

	/** A native that changes a frame and returns nothing: it runs on the render side in the frame's order. */
	private void addCommand(final String name, final JassFunction function) {
		add(name, (arguments, globalScope, triggerScope) -> {
			if (!this.commands.isQueued()) {
				function.call(arguments, globalScope, triggerScope);
				return null;
			}
			final List<JassValue> copy = new ArrayList<>(arguments);
			this.commands.sendFrame(() -> function.call(copy, globalScope, triggerScope));
			return null;
		});
	}

	/** A command that changes the visibility of frames and nothing else the copy of the frames keeps. */
	private void addVisibility(final String name, final JassFunction function) {
		add(name, (arguments, globalScope, triggerScope) -> {
			if (!this.commands.isQueued()) {
				function.call(arguments, globalScope, triggerScope);
				return null;
			}
			final List<JassValue> copy = new ArrayList<>(arguments);
			this.commands.sendVisibility(() -> function.call(copy, globalScope, triggerScope));
			return null;
		});
	}

	/** A command that cannot change a frame's visibility, parent, children or name. */
	private void addQuiet(final String name, final JassFunction function) {
		add(name, (arguments, globalScope, triggerScope) -> {
			if (!this.commands.isQueued()) {
				function.call(arguments, globalScope, triggerScope);
				return null;
			}
			final List<JassValue> copy = new ArrayList<>(arguments);
			this.commands.send(() -> function.call(copy, globalScope, triggerScope));
			return null;
		});
	}

	/**
	 * A native that reads the structure of a frame. {@code live} reads the frames themselves (the only thread, or the
	 * render thread while the caller waits); {@code kept} answers on the simulation thread from {@link #stateOf}.
	 */
	private void addRead(final String name, final JassFunction live, final JassFunction kept) {
		add(name, (arguments, globalScope, triggerScope) -> {
			if (!this.commands.isQueued()) {
				return live.call(arguments, globalScope, triggerScope);
			}
			if (!this.readsCached) {
				return this.commands.call(name, () -> live.call(arguments, globalScope, triggerScope));
			}
			return kept.call(arguments, globalScope, triggerScope);
		});
	}

	/**
	 * The frame's structure from the copy, or from one read on the render thread (with the frames under it) when there
	 * is no copy or a command that could have changed it is still waiting. Null for no frame.
	 */
	private FrameReadCache.State stateOf(final String name, final UIFrame frame, final boolean visibility) {
		if (frame == null) {
			return null;
		}
		// a command that only shows or hides frames does not change what the structure reads tell
		if (visibility ? !this.commands.hasPending() : !this.commands.hasPendingStructure()) {
			final FrameReadCache.State kept = this.reads.lookup(frame);
			if (kept != null) {
				if (this.readsVerified) {
					verifyRead(name, frame, kept, visibility);
				}
				else {
					SimThreadGuard.count("kept", name);
				}
				return kept;
			}
		}
		final List<FrameReadCache.Capture> captures = this.commands.call(name, () -> this.reads.capture(frame));
		this.reads.install(captures);
		return captures.get(0).state();
	}

	private void verifyNamed(final String name, final int createContext, final UIFrame kept) {
		final UIFrame live = this.commands.call("BlzGetFrameByName verify", () -> {
			UIFrame frame = gameUI().getFrameByNameInContext(name, createContext);
			if ((frame == null) && (this.ui != null)) {
				frame = this.ui.getNamedFrame(name);
			}
			return frame;
		});
		final int hits = this.readHits.incrementAndGet();
		if (live != kept) {
			Log.error("frame found by name differs from the frame: " + name + " (mismatches "
					+ this.readMismatches.incrementAndGet() + ")");
		}
		if ((hits % 500) == 0) {
			Log.info("frame reads kept: " + hits + " answered, " + this.readMismatches.get() + " differed");
		}
	}

	private void verifyRead(final String name, final UIFrame frame, final FrameReadCache.State kept,
			final boolean visibility) {
		final FrameReadCache.State live = this.commands.call(name + " verify", () -> FrameReadCache.read(frame));
		final int hits = this.readHits.incrementAndGet();
		if (!kept.children.equals(live.children) || (kept.parent != live.parent)
				|| (visibility && (kept.visible != live.visible)) || !java.util.Objects.equals(kept.name, live.name)) {
			Log.error("frame read differs from the frame: " + name + " " + live.name + " children " + kept.children.size()
					+ "/" + live.children.size() + " visible " + kept.visible + "/" + live.visible + " parent "
					+ (kept.parent == live.parent) + " (mismatches " + this.readMismatches.incrementAndGet() + ")");
		}
		if ((hits % 500) == 0) {
			Log.info("frame reads kept: " + hits + " answered, " + this.readMismatches.get() + " differed");
		}
	}

	/**
	 * A native that makes a frame: as {@link #addCall}, and the frame it made is read for the copy on the render
	 * thread, where it is made, so that the script's first reads of it need no second wait.
	 */
	private void addCreate(final String name, final JassFunction function) {
		add(name, (arguments, globalScope, triggerScope) -> {
			if (!this.commands.isQueued()) {
				return function.call(arguments, globalScope, triggerScope);
			}
			final JassValue result = this.commands.call(name, () -> function.call(arguments, globalScope, triggerScope));
			final FrameReadCache.Fresh made = this.fresh;
			if (made != null) {
				this.fresh = null;
				this.reads.install(made);
			}
			return result;
		});
	}

	/** A native that makes or reads frames: the render thread runs it, after the commands sent before it. */
	private void addCall(final String name, final JassFunction function) {
		add(name, (arguments, globalScope, triggerScope) -> {
			if (!this.commands.isQueued()) {
				return function.call(arguments, globalScope, triggerScope);
			}
			return this.commands.call(name, () -> function.call(arguments, globalScope, triggerScope));
		});
	}

	private GameUI gameUI() {
		return this.viewer.getGameUI();
	}

	/**
	 * The children of a frame as scripts count them: a button's are the frames its definition gives it (its backdrops,
	 * highlight and text), which the engine keeps apart from the frames laid out in it.
	 */
	static List<UIFrame> scriptChildren(final UIFrame frame) {
		if (frame instanceof GlueButtonFrame) {
			return ((GlueButtonFrame) frame).getScriptChildren();
		}
		if (frame instanceof AbstractUIFrame) {
			return ((AbstractUIFrame) frame).getChildFrames();
		}
		return Collections.emptyList();
	}

	private static <T> T object(final List<JassValue> arguments, final int index) {
		final JassValue value = arguments.get(index);
		return value == null ? null : value.visit(ObjectJassValueVisitor.<T>getInstance());
	}

	private static String string(final List<JassValue> arguments, final int index) {
		final JassValue value = arguments.get(index);
		return value == null ? null : value.visit(StringJassValueVisitor.getInstance());
	}

	/** A text the script gives a frame: a null string shows as nothing. */
	private static String text(final List<JassValue> arguments, final int index) {
		final String text = string(arguments, index);
		return text == null ? "" : text;
	}

	private static int integer(final List<JassValue> arguments, final int index) {
		return arguments.get(index).visit(IntegerJassValueVisitor.getInstance());
	}

	private static float real(final List<JassValue> arguments, final int index) {
		return arguments.get(index).visit(RealJassValueVisitor.getInstance()).floatValue();
	}

	private static boolean bool(final List<JassValue> arguments, final int index) {
		return arguments.get(index).visit(BooleanJassValueVisitor.getInstance());
	}

	private static int constant(final List<JassValue> arguments, final int index) {
		final Object value = FrameNatives.<Object>object(arguments, index);
		return value instanceof ConvertedConstant ? ((ConvertedConstant) value).getValue() : -1;
	}

	private static FramePoint framePoint(final List<JassValue> arguments, final int index) {
		final int value = constant(arguments, index);
		return (value >= 0) && (value < FramePoint.values().length) ? FramePoint.values()[value] : null;
	}

	private HandleJassValue handle(final GlobalScope globalScope, final UIFrame frame) {
		if (frame != null) {
			idOf(frame);
		}
		return new HandleJassValue(globalScope.getHandleType("framehandle"), frame);
	}

	private int idOf(final UIFrame frame) {
		synchronized (this.frames) {
			Integer id = this.frameIds.get(frame);
			if (id == null) {
				this.frames.add(frame);
				id = this.frames.size();
				this.frameIds.put(frame, id);
			}
			return id;
		}
	}

	private Integer knownId(final UIFrame frame) {
		synchronized (this.frames) {
			return this.frameIds.get(frame);
		}
	}

	private float frameX(final float x) {
		return GameUI.convertX(this.uiViewport, x);
	}

	private float frameY(final float y) {
		return GameUI.convertY(this.uiViewport, y);
	}

	private static void anchorsDecideSize(final UIFrame frame) {
		if (frame instanceof com.etheller.warsmash.parsers.fdf.frames.AbstractRenderableFrame) {
			((com.etheller.warsmash.parsers.fdf.frames.AbstractRenderableFrame) frame).anchorsDecideSize();
		}
	}

	/** A frame the script made or changed is laid out again before the next draw. */
	private void markDirty(final UIFrame frame) {
		if (frame != null) {
			this.layoutDirty.add(frame);
		}
	}

	private void flushLayout() {
		if (this.layoutDirty.isEmpty()) {
			return;
		}
		final List<UIFrame> dirty = new ArrayList<>(this.layoutDirty);
		this.layoutDirty.clear();
		// Twice, as a frame set relative to another one that is laid out after it.
		for (int pass = 0; pass < (dirty.size() > 1 ? 2 : 1); pass++) {
			for (final UIFrame frame : dirty) {
				frame.positionBounds(gameUI(), this.uiViewport);
			}
		}
	}

	/** A frame the script made, or one inside such a frame; the others are the game's own. */
	private boolean isScriptOwned(final UIFrame frame) {
		for (UIFrame owner = frame; owner != null; owner = owner.getParent()) {
			if (this.scriptFrames.contains(owner)) {
				return true;
			}
		}
		return false;
	}

	/** Makes the frame, noting the names it gives, when the copy is kept. */
	private UIFrame making(final java.util.function.Supplier<UIFrame> make) {
		this.madeNames = null;
		if (!this.commands.isQueued() || !this.readsCached) {
			return make.get();
		}
		gameUI().startNameLog();
		try {
			return make.get();
		}
		finally {
			this.madeNames = gameUI().stopNameLog();
		}
	}

	private void created(final UIFrame frame, final int createContext) {
		if (frame != null) {
			markDirty(frame);
			if (frame instanceof StringFrame) {
				((StringFrame) frame).setWrapToAnchors(true);
			}
			this.scriptFrames.add(frame);
			showChosenItems(frame);
			raiseModels(frame);
			if (this.viewer.scriptUiState.isOriginFramesHidden()) {
				idOf(frame);
			}
			if (this.commands.isQueued() && this.readsCached) {
				final FrameReadCache.Fresh made = new FrameReadCache.Fresh();
				made.captures.addAll(this.reads.capture(frame));
				// the frame's owner has one child more, which a script may read next
				if (frame.getParent() != null) {
					made.captures.add(this.reads.captureOne(frame.getParent()));
				}
				// the script finds what the template made by name, in the context it gave
				if (this.madeNames != null) {
					for (final Map.Entry<String, UIFrame> named : this.madeNames.entrySet()) {
						if (gameUI().getFrameByNameInContext(named.getKey(), createContext) == named.getValue()) {
							made.named(named.getKey(), createContext, gameUI().getNameStamp(named.getKey(), createContext),
									named.getValue());
						}
					}
				}
				this.fresh = made;
			}
		}
	}

	/** The models of the script's frames are drawn over the frames that cover the console and the minimap. */
	private static void raiseModels(final UIFrame frame) {
		if (frame instanceof SpriteFrame) {
			((SpriteFrame) frame).setZDepth(GameUI.SCRIPT_SPRITE_DEPTH);
		}
		if (frame instanceof AbstractUIFrame) {
			for (final UIFrame child : ((AbstractUIFrame) frame).getChildFrames()) {
				raiseModels(child);
			}
		}
	}

	/** A popup menu of the script's frames shows the item chosen in it, whether or not the script listens for it. */
	private void showChosenItems(final UIFrame frame) {
		if (frame instanceof PopupMenuFrame) {
			final PopupMenuFrame popup = (PopupMenuFrame) frame;
			popup.setMenuClickListener((button, index) -> popup.setSelectedIndex(gameUI(), index));
			popup.setSelectedIndex(gameUI(), 0);
		}
		if (frame instanceof AbstractUIFrame) {
			for (final UIFrame child : ((AbstractUIFrame) frame).getChildFrames()) {
				showChosenItems(child);
			}
		}
	}

	private UIFrame ownerOrRoot(final List<JassValue> arguments, final int index) {
		final UIFrame owner = object(arguments, index);
		return owner == null ? gameUI() : owner;
	}

	private UIFrame platformFrame(final int id) {
		synchronized (this.frames) {
			return id > 0 && id <= this.frames.size() ? this.frames.get(id - 1) : null;
		}
	}

	private void platformAlias(final String name, final String target, final boolean returnsFrame,
			final int[] frameArguments, final int... pointArguments) {
		final JassFunction backend = this.program.getJassNativeManager().getUndeclaredNative(target);
		if (backend == null) throw new IllegalStateException("Missing frame backend: " + target);
		add(name, (arguments, globals, scope) -> {
			final List<JassValue> converted = new ArrayList<>(arguments);
			for (final int index : frameArguments) {
				converted.set(index, handle(globals, platformFrame(integer(arguments, index))));
			}
			for (final int index : pointArguments) {
				converted.set(index, this.program.getJassNativeManager().convertedConstant(
						globals.getHandleType("framepointtype"), integer(arguments, index)));
			}
			if (name.equals("DzCreateFrame")) converted.add(2, IntegerJassValue.ZERO);
			final JassValue result = backend.call(converted, globals, scope);
			if (returnsFrame) {
				final UIFrame frame = result == null ? null : result.visit(ObjectJassValueVisitor.<UIFrame>getInstance());
				return IntegerJassValue.of(frame == null ? 0 : idOf(frame));
			}
			if (name.equals("DzFrameSetAllPoints") || name.equals("DzFrameSetFocus")) {
				return BooleanJassValue.of(platformFrame(integer(arguments, 0)) != null);
			}
			return result;
		});
	}

	static int platformEvent(final int event) {
		switch (event) {
		case 10: return EVENT_MOUSE_UP;
		case 11: return EVENT_POPUPMENU_ITEM_CHANGED;
		case 12: return EVENT_MOUSE_DOUBLECLICK;
		case 14: return EVENT_SLIDER_VALUE_CHANGED;
		case 15: return EVENT_EDITBOX_ENTER;
		default: return ((event >= 1 && event <= 4) || (event >= 6 && event <= 9)) ? event : -1;
		}
	}

	private void registerPlatformFrames() {
		platformAlias("DzCreateFrame", "BlzCreateFrame", true, new int[] { 1 });
		platformAlias("DzCreateSimpleFrame", "BlzCreateSimpleFrame", true, new int[] { 1 });
		platformAlias("DzCreateFrameByTagName", "BlzCreateFrameByType", true, new int[] { 2 });
		for (final String name : new String[] { "DzFrameFindByName", "DzSimpleFrameFindByName",
				"DzSimpleFontStringFindByName", "DzSimpleTextureFindByName" }) {
			platformAlias(name, "BlzGetFrameByName", true, new int[0]);
		}
		platformAlias("DzLoadToc", "BlzLoadTOCFile", false, new int[0]);
		platformAlias("DzDestroyFrame", "BlzDestroyFrame", false, new int[] { 0 });
		platformAlias("DzFrameSetPoint", "BlzFrameSetPoint", false, new int[] { 0, 2 }, 1, 3);
		platformAlias("DzFrameSetAbsolutePoint", "BlzFrameSetAbsPoint", false, new int[] { 0 }, 1);
		platformAlias("DzFrameSetAllPoints", "BlzFrameSetAllPoints", false, new int[] { 0, 1 });
		platformAlias("DzFrameSetParent", "BlzFrameSetParent", false, new int[] { 0, 1 });
		platformAlias("DzFrameGetParent", "BlzFrameGetParent", true, new int[] { 0 });
		platformAlias("DzFrameSetTooltip", "BlzFrameSetTooltip", false, new int[] { 0, 1 });
		for (final String suffix : new String[] { "ClearAllPoints", "SetSize", "GetWidth", "GetHeight", "SetText",
				"GetText", "SetTextSizeLimit", "GetTextSizeLimit", "SetTextColor", "SetVertexColor", "SetTexture",
				"SetModel", "SetEnable", "GetEnable", "SetAlpha", "GetAlpha", "SetValue", "GetValue", "SetScale",
				"SetFont", "SetMinMaxValue", "SetFocus", "IsVisible" }) {
			platformAlias("DzFrame" + suffix, "BlzFrame" + suffix, false, new int[] { 0 });
		}
		platformAlias("DzFrameShow", "BlzFrameSetVisible", false, new int[] { 0 });
		platformAlias("DzFrameSetPriority", "BlzFrameSetLevel", false, new int[] { 0 });
		platformAlias("DzFrameSetStepValue", "BlzFrameSetStepSize", false, new int[] { 0 });
		platformAlias("DzFrameSetAnimate", "BlzFrameSetSpriteAnimate", false, new int[] { 0 });
		// The platform numbers an alignment as bits: 1, 2 and 4 for the top, middle and bottom of the text's box,
		// 8, 16 and 32 for its left, centre and right, so 18 is the middle and the centre. A number without one of
		// them leaves that side as the layout has it.
		addCommand("DzFrameSetTextAlignment", (arguments, globalScope, triggerScope) -> {
			final StringFrame target = textFrame(platformFrame(integer(arguments, 0)));
			final int alignment = integer(arguments, 1);
			if (target != null) {
				final int vertical = alignment & 7;
				if (vertical == 1) {
					target.setJustifyV(TextJustify.TOP);
				}
				else if (vertical == 2) {
					target.setJustifyV(TextJustify.MIDDLE);
				}
				else if (vertical == 4) {
					target.setJustifyV(TextJustify.BOTTOM);
				}
				final int horizontal = alignment & 56;
				if (horizontal == 8) {
					target.setJustifyH(TextJustify.LEFT);
				}
				else if (horizontal == 16) {
					target.setJustifyH(TextJustify.CENTER);
				}
				else if (horizontal == 32) {
					target.setJustifyH(TextJustify.RIGHT);
				}
			}
			return null;
		});
		// An offset picks the moment of a sprite's animation; the model instance of a frame here keeps its own.
		add("DzFrameSetAnimateOffset", (arguments, globalScope, triggerScope) -> null);
		platformAlias("DzClickFrame", "BlzFrameClick", false, new int[] { 0 });
		platformAlias("DzOriginalUIAutoResetPoint", "BlzEnableUIAutoPosition", false, new int[0]);
		platformAlias("DzGetTriggerUIEventFrame", "BlzGetTriggerFrame", true, new int[0]);
		add("DzGetMouseFocus", (args, globals, context) -> {
			final Object focus = context instanceof CommonTriggerExecutionScope
					? ((CommonTriggerExecutionScope) context).getFrame() : null;
			final Integer id = focus instanceof UIFrame ? knownId((UIFrame) focus) : null;
			return id == null ? IntegerJassValue.ZERO : IntegerJassValue.of(id);
		});
		final String[] originNames = { "DzGetGameUI", "DzFrameGetCommandBarButton", "", "DzFrameGetHeroBarButton",
				"DzFrameGetHeroHPBar", "DzFrameGetHeroManaBar", "", "DzFrameGetItemBarButton", "DzFrameGetMinimap",
				"DzFrameGetMinimapButton", "DzFrameGetUpperButtonBarButton", "DzFrameGetTooltip", "", "DzFrameGetChatMessage",
				"DzFrameGetUnitMessage", "DzFrameGetTopMessage", "DzFrameGetPortrait" };
		for (int origin = 0; origin < originNames.length; origin++) {
			if (originNames[origin].isEmpty()) continue;
			final int type = origin;
			addCall(originNames[origin], (arguments, globals, scope) -> {
				final int index = arguments.isEmpty() ? 0 : type == 1
						? integer(arguments, 0) * 4 + integer(arguments, 1) : integer(arguments, 0);
				final UIFrame frame = type == 0 ? gameUI() : this.ui == null ? null : this.ui.getOriginFrame(type, index);
				return IntegerJassValue.of(frame == null ? 0 : idOf(frame));
			});
		}
		add("DzGetTriggerUIEventPlayer", (arguments, globals, scope) -> {
			final CommonTriggerExecutionScope eventScope = scope instanceof CommonTriggerExecutionScope
					? (CommonTriggerExecutionScope) scope : null;
			return new HandleJassValue(globals.getHandleType("player"), eventScope == null ? null : eventScope.getTriggeringPlayer());
		});
		for (final String name : new String[] { "DzFrameSetScript", "DzFrameSetScriptByCode", "DzFrameSetScriptByCodeAsync" }) {
			add(name, (arguments, globals, scope) -> {
				final UIFrame frame = platformFrame(integer(arguments, 0));
				if (frame == null) return null;
				final int frameId = idOf(frame), event = platformEvent(integer(arguments, 1));
				if (event < 0) return null;
				final List<Registration> list = this.registrations.computeIfAbsent(frameId,
						key -> new java.util.concurrent.CopyOnWriteArrayList<>());
				for (final Registration old : new ArrayList<>(list)) {
					if (old.platformCallback && old.eventType == event) forget(old);
				}
				final Trigger trigger = new Trigger();
				if (name.equals("DzFrameSetScript")) {
					final Integer pointer = globals.getUserFunctionInstructionPtr(string(arguments, 2));
					if (pointer == null) return null;
					trigger.addAction((args, globalScope, triggerScope) -> {
						globalScope.runThreadUntilSleep(globalScope.createThread(pointer, triggerScope));
						return null;
					});
				}
				else {
					final com.etheller.interpreter.ast.value.CodeJassValue callback = (com.etheller.interpreter.ast.value.CodeJassValue) arguments.get(2);
					if (callback == null || callback.isNull()) return null;
					trigger.addAction(callback);
				}
				final Registration registration = new Registration(this, globals, trigger, frameId, event);
				registration.platformCallback = true;
				list.add(registration);
				this.commands.send(() -> hook(frame, frameId));
				return null;
			});
		}
	}

	private void registerCreation() {
		addCall("BlzLoadTOCFile", (arguments, globalScope, triggerScope) -> {
			try {
				gameUI().loadTOCFile(string(arguments, 0));
				return BooleanJassValue.TRUE;
			}
			catch (final IOException | RuntimeException exc) {
				Log.error("BlzLoadTOCFile " + string(arguments, 0) + " failed", exc);
				return BooleanJassValue.FALSE;
			}
		});
		addCreate("BlzCreateFrame", (arguments, globalScope, triggerScope) -> {
			final UIFrame frame = making(() -> gameUI().createScriptFrame(string(arguments, 0),
					ownerOrRoot(arguments, 1), integer(arguments, 2), integer(arguments, 3)));
			created(frame, integer(arguments, 3));
			return handle(globalScope, frame);
		});
		addCreate("BlzCreateSimpleFrame", (arguments, globalScope, triggerScope) -> {
			final UIFrame frame = making(() -> gameUI().createSimpleFrame(string(arguments, 0),
					ownerOrRoot(arguments, 1), integer(arguments, 2)));
			created(frame, integer(arguments, 2));
			return handle(globalScope, frame);
		});
		addCreate("BlzCreateFrameByType", (arguments, globalScope, triggerScope) -> {
			final UIFrame frame = making(() -> gameUI().createScriptFrameByType(string(arguments, 0),
					string(arguments, 1), ownerOrRoot(arguments, 2), string(arguments, 3), integer(arguments, 4)));
			created(frame, integer(arguments, 4));
			return handle(globalScope, frame);
		});
		addRead("BlzGetFrameByName", (arguments, globalScope, triggerScope) -> {
			final String name = string(arguments, 0);
			UIFrame frame = gameUI().getFrameByNameInContext(name, integer(arguments, 1));
			// The frames the game's own interface is made of carry the names of its data.
			if ((frame == null) && (this.ui != null) && (name != null)) {
				frame = this.ui.getNamedFrame(name);
			}
			return handle(globalScope, frame);
		}, (arguments, globalScope, triggerScope) -> {
			final String name = string(arguments, 0);
			final int createContext = integer(arguments, 1);
			if ((name != null) && !this.commands.hasPendingStructure()) {
				final FrameReadCache.Named kept = this.reads.named(name, createContext, gameUI().getNameStamp(name, createContext));
				if (kept != null) {
					if (this.readsVerified) {
						verifyNamed(name, createContext, kept.frame);
					}
					else {
						SimThreadGuard.count("kept", "BlzGetFrameByName");
					}
					return handle(globalScope, kept.frame);
				}
			}
			// The game's own interface makes some frames when they are asked for by name, so a lookup is kept only
			// when the data's names answered, or when no name of the interface could.
			final FrameReadCache.Named found = this.commands.call("BlzGetFrameByName", () -> {
				final int stamp = gameUI().getNameStamp(name, createContext);
				UIFrame frame = gameUI().getFrameByNameInContext(name, createContext);
				final boolean keep = (frame != null) || ((name != null) && ((this.ui == null) || !this.ui.mayNameFrame(name)));
				if ((frame == null) && (this.ui != null) && (name != null)) {
					frame = this.ui.getNamedFrame(name);
				}
				return new FrameReadCache.Named(keep ? stamp : -1, frame);
			});
			if ((found.stamp >= 0) && (name != null)) {
				this.reads.putNamed(name, createContext, found.stamp, found.frame);
			}
			return handle(globalScope, found.frame);
		});
		addRead("BlzFrameGetName", (arguments, globalScope, triggerScope) -> {
			final UIFrame frame = object(arguments, 0);
			return new StringJassValue(frame == null || frame.getName() == null ? "" : frame.getName());
		}, (arguments, globalScope, triggerScope) -> {
			final FrameReadCache.State state = stateOf("BlzFrameGetName", object(arguments, 0), false);
			return new StringJassValue(state == null || state.name == null ? "" : state.name);
		});
		addCommand("BlzDestroyFrame", (arguments, globalScope, triggerScope) -> {
			final UIFrame frame = object(arguments, 0);
			if ((frame != null) && (frame != gameUI())) {
				gameUI().destroyFrame(frame, this::unregisterFrameTree);
			}
			return null;
		});
		addCall("BlzGetOriginFrame", (arguments, globalScope, triggerScope) -> {
			final int type = constant(arguments, 0);
			if ((type == ORIGIN_GAME_UI) || (type == ORIGIN_SIMPLE_UI_PARENT)) {
				return handle(globalScope, gameUI());
			}
			if (type == ORIGIN_WORLD_FRAME) {
				if (this.worldFrame == null) {
					this.worldFrame = gameUI().createSimpleFrame("WorldFrame", gameUI(), 0);
					this.worldFrame.setSetAllPoints(true);
					this.worldFrame.setVisible(true);
					this.viewer.scriptUiState.setWorldFrame(this.worldFrame);
				}
				return handle(globalScope, this.worldFrame);
			}
			return handle(globalScope, this.ui == null ? null : this.ui.getOriginFrame(type, integer(arguments, 1)));
		});
		addCommand("BlzEnableUIAutoPosition", (arguments, globalScope, triggerScope) -> {
			this.viewer.scriptUiState.setUiAutoPosition(bool(arguments, 0));
			gameUI().setAutoPosition(bool(arguments, 0));
			return null;
		});
		// The interface of the game goes out of sight while the script's own frames stay; false brings it back.
		addCommand("BlzHideOriginFrames", (arguments, globalScope, triggerScope) -> {
			final boolean hide = bool(arguments, 0);
			this.viewer.scriptUiState.setOriginFramesHidden(hide);
			if (hide) {
				// The minimap, the portrait and the message lines hide through place holder frames.
				if (this.ui != null) {
					for (final int type : new int[] { ORIGIN_MINIMAP, ORIGIN_CHAT_MSG, ORIGIN_UNIT_MSG,
							ORIGIN_PORTRAIT }) {
						this.ui.getOriginFrame(type, 0);
					}
				}
				for (final UIFrame child : new ArrayList<>(gameUI().getChildFrames())) {
					if (!this.scriptFrames.contains(child) && child.isVisible() && (child != this.worldFrame)) {
						this.hiddenByScript.add(child);
						child.setVisible(false);
					}
				}
			}
			else {
				for (final UIFrame child : this.hiddenByScript) {
					child.setVisible(true);
				}
				this.hiddenByScript.clear();
			}
			return null;
		});
	}

	private void registerLayout() {
		addQuiet("BlzFrameSetPoint", (arguments, globalScope, triggerScope) -> {
			final UIFrame frame = object(arguments, 0);
			final FramePoint point = framePoint(arguments, 1);
			final UIFrame relative = ownerOrRoot(arguments, 2);
			final FramePoint relativePoint = framePoint(arguments, 3);
			if ((frame != null) && (point != null) && (relativePoint != null)) {
				frame.addSetPoint(new SetPoint(point, relative, relativePoint, frameX(real(arguments, 4)),
						frameY(real(arguments, 5))));
					anchorsDecideSize(frame);
				markDirty(frame);
			}
			return null;
		});
		addQuiet("BlzFrameSetAbsPoint", (arguments, globalScope, triggerScope) -> {
			final UIFrame frame = object(arguments, 0);
			final FramePoint point = framePoint(arguments, 1);
			if ((frame != null) && (point != null)) {
				// Kept as a point of the screen's corner, so that laying the frame out again keeps it there.
				frame.addSetPoint(new SetPoint(point, gameUI(), FramePoint.BOTTOMLEFT,
						frameX(real(arguments, 2)) - gameUI().getFramePointX(FramePoint.LEFT),
						frameY(real(arguments, 3)) - gameUI().getFramePointY(FramePoint.BOTTOM)));
					anchorsDecideSize(frame);
				markDirty(frame);
			}
			return null;
		});
		addQuiet("BlzFrameClearAllPoints", (arguments, globalScope, triggerScope) -> {
			final UIFrame frame = object(arguments, 0);
			if (frame instanceof com.etheller.warsmash.parsers.fdf.frames.AbstractRenderableFrame) {
				((com.etheller.warsmash.parsers.fdf.frames.AbstractRenderableFrame) frame)
						.clearFramePointAssignments();
				markDirty(frame);
			}
			return null;
		});
		addQuiet("BlzFrameSetAllPoints", (arguments, globalScope, triggerScope) -> {
			final UIFrame frame = object(arguments, 0);
			final UIFrame relative = ownerOrRoot(arguments, 1);
			// A missing frame to follow leaves the frame where it is instead of stretching it over the screen.
			if ((frame != null) && (object(arguments, 1) != null)) {
				frame.addSetPoint(new SetPoint(FramePoint.TOPLEFT, relative, FramePoint.TOPLEFT, 0, 0));
				frame.addSetPoint(new SetPoint(FramePoint.BOTTOMRIGHT, relative, FramePoint.BOTTOMRIGHT, 0, 0));
				// Opposite corners decide the size; a size set before them no longer applies.
				frame.setWidth(0);
				frame.setHeight(0);
				markDirty(frame);
			}
			return null;
		});
		addQuiet("BlzFrameSetSize", (arguments, globalScope, triggerScope) -> {
			final UIFrame frame = object(arguments, 0);
			if (frame != null) {
				frame.setWidth(frameX(real(arguments, 1)));
				frame.setHeight(frameY(real(arguments, 2)));
				markDirty(frame);
			}
			return null;
		});
		addCall("BlzFrameGetWidth", (arguments, globalScope, triggerScope) -> {
			final UIFrame frame = object(arguments, 0);
			if (frame == null) {
				return RealJassValue.ZERO;
			}
			final float width = frame.getFramePointX(FramePoint.RIGHT) - frame.getFramePointX(FramePoint.LEFT);
			return RealJassValue.of(GameUI.unconvertX(this.uiViewport, width != 0 ? width : frame.getAssignedWidth()));
		});
		addCall("BlzFrameGetHeight", (arguments, globalScope, triggerScope) -> {
			final UIFrame frame = object(arguments, 0);
			if (frame == null) {
				return RealJassValue.ZERO;
			}
			final float height = frame.getFramePointY(FramePoint.TOP) - frame.getFramePointY(FramePoint.BOTTOM);
			return RealJassValue.of(
					GameUI.unconvertY(this.uiViewport, height != 0 ? height : frame.getAssignedHeight()));
		});
		addCommand("BlzFrameSetParent", (arguments, globalScope, triggerScope) -> {
			final UIFrame frame = object(arguments, 0);
			final UIFrame parent = ownerOrRoot(arguments, 1);
			if ((frame != null) && (frame != parent)) {
				final List<UIFrame> heldUnder = gameUI().takeHeldUnder(frame);
				final AbstractUIFrame holder = gameUI().holderOf(frame);
				if (holder != null) {
					holder.remove(frame);
				}
				frame.setParent(parent);
				if (parent instanceof AbstractUIFrame) {
					((AbstractUIFrame) parent).add(frame);
				}
				else if (holder != null) {
					gameUI().addAbove(frame, parent);
				}
				for (final UIFrame held : heldUnder) {
					gameUI().addAbove(held, held.getParent());
				}
				markDirty(frame);
			}
			return null;
		});
		addRead("BlzFrameGetParent", (arguments, globalScope, triggerScope) -> {
			final UIFrame frame = object(arguments, 0);
			return handle(globalScope, frame == null ? null : frame.getParent());
		}, (arguments, globalScope, triggerScope) -> {
			final FrameReadCache.State state = stateOf("BlzFrameGetParent", object(arguments, 0), false);
			return handle(globalScope, state == null ? null : state.parent);
		});
		addRead("BlzFrameGetChildrenCount", (arguments, globalScope, triggerScope) -> {
			final UIFrame frame = object(arguments, 0);
			return IntegerJassValue.of(scriptChildren(frame).size());
		}, (arguments, globalScope, triggerScope) -> {
			final FrameReadCache.State state = stateOf("BlzFrameGetChildrenCount", object(arguments, 0), false);
			return IntegerJassValue.of(state == null ? 0 : state.children.size());
		});
		addRead("BlzFrameGetChild", (arguments, globalScope, triggerScope) -> {
			final UIFrame frame = object(arguments, 0);
			final int index = integer(arguments, 1);
			final List<UIFrame> children = scriptChildren(frame);
			if ((index >= 0) && (index < children.size())) {
				return handle(globalScope, children.get(index));
			}
			return handle(globalScope, null);
		}, (arguments, globalScope, triggerScope) -> {
			final FrameReadCache.State state = stateOf("BlzFrameGetChild", object(arguments, 0), false);
			final int index = integer(arguments, 1);
			if ((state != null) && (index >= 0) && (index < state.children.size())) {
				return handle(globalScope, state.children.get(index));
			}
			return handle(globalScope, null);
		});
		// A frame of a higher level is drawn over its siblings of lower levels and takes the mouse before them, also
		// over those made after it; within one level the later made is on top.
		addCommand("BlzFrameSetLevel", (arguments, globalScope, triggerScope) -> {
			final UIFrame frame = object(arguments, 0);
			if (frame instanceof AbstractRenderableFrame) {
				((AbstractRenderableFrame) frame).setLevel(integer(arguments, 1));
				if (frame.getParent() instanceof AbstractUIFrame) {
					((AbstractUIFrame) frame.getParent()).placeByLevel(frame);
				}
			}
			return null;
		});
	}

	/** The text part of a frame: the frame itself, or its text child when it is a button, a box or a list. */
	private StringFrame textFrame(final UIFrame frame) {
		if (frame instanceof StringFrame) {
			return (StringFrame) frame;
		}
		// A button keeps its label apart from its other children, and the other text children (the highlight or
		// disabled labels) are not the one the script means.
		final UIFrame label = frame instanceof PopupMenuFrame ? popupTitleText((PopupMenuFrame) frame)
				: frame instanceof GlueTextButtonFrame ? ((GlueTextButtonFrame) frame).getButtonText()
				: frame instanceof SimpleButtonFrame ? ((SimpleButtonFrame) frame).getButtonText() : null;
		if (label instanceof StringFrame) {
			return (StringFrame) label;
		}
		if (frame instanceof AbstractUIFrame) {
			for (final UIFrame child : ((AbstractUIFrame) frame).getChildFrames()) {
				if (child instanceof StringFrame) {
					return (StringFrame) child;
				}
			}
		}
		return null;
	}

	private static UIFrame popupTitleText(final PopupMenuFrame popup) {
		final UIFrame title = popup.getPopupTitleFrame();
		return title instanceof GlueTextButtonFrame ? ((GlueTextButtonFrame) title).getButtonText() : title;
	}

	private static Color argb(final int color) {
		final int a = (color >> 24) & 0xFF;
		final int r = (color >> 16) & 0xFF;
		final int g = (color >> 8) & 0xFF;
		final int b = color & 0xFF;
		return new Color(r / 255f, g / 255f, b / 255f, a / 255f);
	}

	private TextureFrame textureOf(final UIFrame frame) {
		if (frame instanceof TextureFrame) {
			return (TextureFrame) frame;
		}
		if (frame instanceof AbstractUIFrame) {
			for (final UIFrame child : ((AbstractUIFrame) frame).getChildFrames()) {
				if (child instanceof TextureFrame) {
					return (TextureFrame) child;
				}
			}
		}
		return null;
	}

	private void registerContent() {
		addQuiet("BlzFrameSetText", (arguments, globalScope, triggerScope) -> {
			final UIFrame frame = object(arguments, 0);
			final String text = gameUI().getTrigStr(text(arguments, 1));
			if (frame instanceof EditBoxFrame) {
				((EditBoxFrame) frame).setText(text, gameUI(), this.uiViewport);
			}
			else if (frame instanceof TextAreaFrame) {
				((TextAreaFrame) frame).setText(text, gameUI(), this.uiViewport);
			}
			else {
				final StringFrame target = textFrame(frame);
				if (target != null) {
					gameUI().setText(target, text);
				}
			}
			return null;
		});
		addCall("BlzFrameGetText", (arguments, globalScope, triggerScope) -> {
			final UIFrame frame = object(arguments, 0);
			final String text;
			if (frame instanceof EditBoxFrame) {
				text = ((EditBoxFrame) frame).getText();
			}
			else {
				final StringFrame target = textFrame(frame);
				text = target == null ? "" : target.getText();
			}
			return new StringJassValue(text == null ? "" : text);
		});
		addCommand("BlzFrameAddText", (arguments, globalScope, triggerScope) -> {
			final UIFrame frame = object(arguments, 0);
			if (frame instanceof TextAreaFrame) {
				((TextAreaFrame) frame).addItem(gameUI().getTrigStr(text(arguments, 1)), gameUI(), this.uiViewport);
			}
			return null;
		});
		addQuiet("BlzFrameSetTextSizeLimit", (arguments, globalScope, triggerScope) -> {
			final UIFrame frame = object(arguments, 0);
			if (frame != null) {
				this.textSizeLimits.put(frame, Math.max(0, integer(arguments, 1)));
			}
			return null;
		});
		addCall("BlzFrameGetTextSizeLimit", (arguments, globalScope, triggerScope) -> {
			final UIFrame frame = object(arguments, 0);
			final Integer limit = frame == null ? null : this.textSizeLimits.get(frame);
			return IntegerJassValue.of(limit == null ? 0 : limit);
		});
		addQuiet("BlzFrameSetTextColor", (arguments, globalScope, triggerScope) -> {
			final StringFrame target = textFrame(object(arguments, 0));
			if (target != null) {
				target.setColor(argb(integer(arguments, 1)));
			}
			return null;
		});
		addQuiet("BlzFrameSetVertexColor", (arguments, globalScope, triggerScope) -> {
			final UIFrame frame = object(arguments, 0);
			final Color color = argb(integer(arguments, 1));
			if (frame instanceof SpriteFrame) {
				((SpriteFrame) frame).setVertexColor(color);
				return null;
			}
			final TextureFrame texture = textureOf(frame);
			if (texture != null) {
				texture.setColor(color.r, color.g, color.b, color.a);
			}
			return null;
		});
		addQuiet("BlzFrameSetTextAlignment", (arguments, globalScope, triggerScope) -> {
			final StringFrame target = textFrame(object(arguments, 0));
			final int vertical = constant(arguments, 1);
			final int horizontal = constant(arguments, 2);
			if (target != null) {
				if ((vertical >= 0) && (vertical <= 2)) {
					target.setJustifyV(TextJustify.values()[vertical]);
				}
				if ((horizontal >= 3) && (horizontal <= 5)) {
					target.setJustifyH(TextJustify.values()[horizontal]);
				}
			}
			return null;
		});
		addQuiet("BlzFrameSetTexture", (arguments, globalScope, triggerScope) -> {
			final UIFrame frame = object(arguments, 0);
			final String file = string(arguments, 1);
			if (file == null) {
				return null;
			}
			final TextureFrame texture = textureOf(frame);
			if (texture != null) {
				texture.setTexture(file, gameUI());
			}
			else if (frame instanceof BackdropFrame) {
				((BackdropFrame) frame).setBackground(gameUI().loadTexture(file));
			}
			return null;
		});
		addCommand("BlzFrameSetModel", (arguments, globalScope, triggerScope) -> {
			final UIFrame frame = object(arguments, 0);
			final String file = string(arguments, 1);
			if ((frame instanceof SpriteFrame) && (file != null)) {
				gameUI().setSpriteFrameModel((SpriteFrame) frame, file);
			}
			return null;
		});
		addCommand("BlzFrameSetSpriteAnimate", (arguments, globalScope, triggerScope) -> {
			final UIFrame frame = object(arguments, 0);
			if (frame instanceof SpriteFrame) {
				((SpriteFrame) frame).setSequence(Math.max(0, integer(arguments, 1)));
			}
			return null;
		});
	}

	private void registerState() {
		addVisibility("BlzFrameSetVisible", (arguments, globalScope, triggerScope) -> {
			final UIFrame frame = object(arguments, 0);
			if (frame != null) {
				// The game keeps showing and hiding its own frames; the script's hiding is a layer over that.
				if ((frame instanceof AbstractRenderableFrame) && !isScriptOwned(frame)) {
					((AbstractRenderableFrame) frame).setScriptHidden(!bool(arguments, 1));
				}
				else {
					frame.setVisible(bool(arguments, 1));
				}
			}
			return null;
		});
		addRead("BlzFrameIsVisible", (arguments, globalScope, triggerScope) -> {
			final UIFrame frame = object(arguments, 0);
			return BooleanJassValue.of((frame != null) && frame.isVisible());
		}, (arguments, globalScope, triggerScope) -> {
			final FrameReadCache.State state = stateOf("BlzFrameIsVisible", object(arguments, 0), true);
			return BooleanJassValue.of((state != null) && state.visible);
		});
		addCommand("BlzFrameSetEnable", (arguments, globalScope, triggerScope) -> {
			final UIFrame frame = object(arguments, 0);
			final boolean enabled = bool(arguments, 1);
			if (frame instanceof GlueButtonFrame) {
				((GlueButtonFrame) frame).setEnabled(enabled);
			}
			else if (frame instanceof SimpleButtonFrame) {
				((SimpleButtonFrame) frame).setEnabled(enabled);
			}
			else if (frame instanceof SimpleCheckBoxFrame) {
				((SimpleCheckBoxFrame) frame).setEnabled(enabled);
			}
			return null;
		});
		addCall("BlzFrameGetEnable", (arguments, globalScope, triggerScope) -> {
			final UIFrame frame = object(arguments, 0);
			if (frame instanceof GlueButtonFrame) {
				return BooleanJassValue.of(((GlueButtonFrame) frame).isEnabled());
			}
			return BooleanJassValue.of(frame != null);
		});
		addQuiet("BlzFrameSetAlpha", (arguments, globalScope, triggerScope) -> {
			final UIFrame frame = object(arguments, 0);
			if (frame instanceof com.etheller.warsmash.parsers.fdf.frames.AbstractRenderableFrame) {
				((com.etheller.warsmash.parsers.fdf.frames.AbstractRenderableFrame) frame)
						.setRenderAlpha(Math.max(0, Math.min(255, integer(arguments, 1))) / 255f);
			}
			return null;
		});
		addCall("BlzFrameGetAlpha", (arguments, globalScope, triggerScope) -> {
			final UIFrame frame = object(arguments, 0);
			return IntegerJassValue.of(frame instanceof com.etheller.warsmash.parsers.fdf.frames.AbstractRenderableFrame
					? Math.round(((com.etheller.warsmash.parsers.fdf.frames.AbstractRenderableFrame) frame)
							.getRenderAlpha() * 255f)
					: 255);
		});
		addCommand("BlzFrameSetValue", (arguments, globalScope, triggerScope) -> {
			final UIFrame frame = object(arguments, 0);
			final float value = real(arguments, 1);
			final float[] range = this.ranges.get(frame);
			if (frame instanceof SimpleStatusBarFrame) {
				final float ratio = range == null ? value : (value - range[0]) / (range[1] - range[0]);
				((SimpleStatusBarFrame) frame).setValue(Math.max(0, Math.min(1, ratio)));
			}
			else if (frame instanceof StatusBarSpriteFrame) {
				((StatusBarSpriteFrame) frame)
						.setValue(range == null ? value : (value - range[0]) / (range[1] - range[0]));
			}
			else if (frame instanceof ScrollBarFrame) {
				((ScrollBarFrame) frame).setValue(gameUI(), this.uiViewport,
						range == null ? Math.round(value) : toStep(range, value));
			}
			return null;
		});
		addCall("BlzFrameGetValue", (arguments, globalScope, triggerScope) -> {
			final UIFrame frame = object(arguments, 0);
			return RealJassValue.of(valueOf(frame));
		});
		addCommand("BlzFrameClick", (arguments, globalScope, triggerScope) -> {
			final UIFrame frame = object(arguments, 0);
			if (frame instanceof ClickableFrame) {
				((ClickableFrame) frame).onClick(1);
				// The game's own frames tell the script through the interface's input, which a call does not pass.
				if (!isScriptOwned(frame)) {
					click(frame);
				}
			}
			return null;
		});
		addCommand("BlzFrameSetTooltip", (arguments, globalScope, triggerScope) -> {
			final UIFrame frame = object(arguments, 0);
			final UIFrame tooltip = object(arguments, 1);
			if (frame != null) {
				this.tooltips.put(frame, tooltip);
				// Shown while the pointer is over the frame, not before.
				if (tooltip != null) {
					tooltip.setVisible(false);
				}
			}
			return null;
		});
	}

	private int stepsOf(final float[] range) {
		return range[2] > 0 ? Math.max(1, Math.round((range[1] - range[0]) / range[2])) : 1000;
	}

	private int toStep(final float[] range, final float value) {
		return Math.round(((value - range[0]) / (range[1] - range[0])) * stepsOf(range));
	}

	private float fromStep(final float[] range, final int step) {
		return range[0] + ((step / (float) stepsOf(range)) * (range[1] - range[0]));
	}

	/** What BlzFrameGetValue tells: the slider's value or the status bar's fill in the script's units. */
	private float valueOf(final UIFrame frame) {
		final float[] range = this.ranges.get(frame);
		if (frame instanceof PopupMenuFrame) {
			return ((PopupMenuFrame) frame).getSelectedIndex();
		}
		if (frame instanceof ScrollBarFrame) {
			final int step = ((ScrollBarFrame) frame).getValue();
			return range == null ? step : fromStep(range, step);
		}
		if (frame instanceof SimpleStatusBarFrame) {
			final float ratio = ((SimpleStatusBarFrame) frame).getValue();
			return range == null ? ratio : range[0] + (ratio * (range[1] - range[0]));
		}
		if (frame instanceof StatusBarSpriteFrame) {
			final float ratio = ((StatusBarSpriteFrame) frame).getValue();
			return range == null ? ratio : range[0] + (ratio * (range[1] - range[0]));
		}
		return 0;
	}

	/** A slider counts whole steps inside its range; the range or the step changed keeps its value in place. */
	private void rangeChanged(final UIFrame frame, final float[] range) {
		if (frame instanceof ScrollBarFrame) {
			final ScrollBarFrame slider = (ScrollBarFrame) frame;
			final float value = valueOf(frame);
			this.ranges.put(frame, range);
			final float kept = Math.max(range[0], Math.min(range[1], value));
			slider.setMinValue(0);
			slider.setMaxValue(stepsOf(range));
			slider.setStepSize(1);
			slider.setRange(stepsOf(range), toStep(range, kept));
			markDirty(frame);
		}
		else {
			this.ranges.put(frame, range);
		}
	}

	private void registerEvents() {
		add("BlzTriggerRegisterFrameEvent", (arguments, globalScope, triggerScope) -> {
			final Trigger trigger = object(arguments, 0);
			final UIFrame frame = object(arguments, 1);
			final int eventType = constant(arguments, 2);
			final HandleJassType eventHandleType = globalScope.getHandleType("event");
			if ((trigger == null) || (frame == null) || (eventType < 0)) {
				return new HandleJassValue(eventHandleType, null);
			}
			final int frameId = idOf(frame);
			final Registration registration = new Registration(this, globalScope, trigger, frameId, eventType);
			this.registrations.computeIfAbsent(frameId, key -> new java.util.concurrent.CopyOnWriteArrayList<>())
					.add(registration);
			this.commands.send(() -> hook(frame, frameId));
			return new HandleJassValue(eventHandleType, registration);
		});
		add("BlzGetTriggerFrame", (arguments, globalScope, triggerScope) -> {
			final CommonTriggerExecutionScope scope = triggerScope instanceof CommonTriggerExecutionScope
					? (CommonTriggerExecutionScope) triggerScope
					: null;
			return handle(globalScope, scope == null ? null : (UIFrame) scope.getFrame());
		});
		add("BlzGetTriggerFrameEvent", (arguments, globalScope, triggerScope) -> {
			final CommonTriggerExecutionScope scope = triggerScope instanceof CommonTriggerExecutionScope
					? (CommonTriggerExecutionScope) triggerScope
					: null;
			final HandleJassType type = globalScope.getHandleType("frameeventtype");
			return scope == null || scope.getFrame() == null ? type.getNullValue()
					: this.program.getJassNativeManager().convertedConstant(type, scope.getFrameEventType());
		});
		add("BlzGetTriggerFrameValue", (arguments, globalScope, triggerScope) -> {
			final CommonTriggerExecutionScope scope = triggerScope instanceof CommonTriggerExecutionScope
					? (CommonTriggerExecutionScope) triggerScope
					: null;
			return RealJassValue.of(scope == null ? 0 : scope.getFrameValue());
		});
		add("BlzGetTriggerFrameText", (arguments, globalScope, triggerScope) -> {
			final CommonTriggerExecutionScope scope = triggerScope instanceof CommonTriggerExecutionScope
					? (CommonTriggerExecutionScope) triggerScope
					: null;
			return new StringJassValue(scope == null || scope.getFrameText() == null ? "" : scope.getFrameText());
		});
		// Frame handles in a hashtable, as the other handles.
		// The frame keeps what the script gave it, so it reads back.
		// The frame and what it holds are drawn larger or smaller about the frame's center, text and textures
		// alike, and the pointer finds them where they are drawn; models of the interface scene keep their size.
		addQuiet("BlzFrameSetScale", (arguments, globalScope, triggerScope) -> {
			final UIFrame frame = object(arguments, 0);
			final float scale = real(arguments, 1);
			if ((frame instanceof AbstractRenderableFrame) && (scale > 0)) {
				((AbstractRenderableFrame) frame).setRenderScale(scale);
			}
			return null;
		});
		// The font file of the data at the height of the script (in the 0.6 high screen), for the frame's text.
		addCommand("BlzFrameSetFont", (arguments, globalScope, triggerScope) -> {
			final StringFrame target = textFrame(object(arguments, 0));
			if ((target != null) && (real(arguments, 2) > 0)) {
				target.setFrameFont(gameUI().generateFont(string(arguments, 1), real(arguments, 2)));
				gameUI().setText(target, target.getText());
			}
			return null;
		});
		addCommand("BlzFrameSetMinMaxValue", (arguments, globalScope, triggerScope) -> {
			final UIFrame frame = object(arguments, 0);
			final float min = real(arguments, 1);
			final float max = real(arguments, 2);
			if (((frame instanceof ScrollBarFrame) || (frame instanceof SimpleStatusBarFrame)
					|| (frame instanceof StatusBarSpriteFrame)) && (max > min)) {
				final float[] old = this.ranges.get(frame);
				rangeChanged(frame, new float[] { min, max, old == null ? 0 : old[2] });
			}
			return null;
		});
		addCommand("BlzFrameSetStepSize", (arguments, globalScope, triggerScope) -> {
			final UIFrame frame = object(arguments, 0);
			final float step = real(arguments, 1);
			if ((frame instanceof ScrollBarFrame) || (frame instanceof SimpleStatusBarFrame)
					|| (frame instanceof StatusBarSpriteFrame)) {
				final float[] old = this.ranges.get(frame);
				rangeChanged(frame, new float[] { old == null ? 0 : old[0], old == null ? 100 : old[1],
						Math.max(0, step) });
			}
			return null;
		});
		// the focus brings up the screen keyboard, which only the render thread may do
		addCommand("BlzFrameSetFocus", (arguments, globalScope, triggerScope) -> {
			final UIFrame frame = object(arguments, 0);
			if ((frame != null) && (this.ui != null)) {
				this.ui.setScriptFocus(frame, bool(arguments, 1));
			}
			return null;
		});
		// No mouse capture in the game's frames: a frame takes input where it is clicked, nothing else holds it.
		add("BlzFrameCageMouse", (arguments, globalScope, triggerScope) -> null);
		add("BlzTextAreaFrameSetAutoScroll", (arguments, globalScope, triggerScope) -> {
			final UIFrame frame = object(arguments, 0);
			if (frame instanceof TextAreaFrame) {
				((TextAreaFrame) frame).setAutoScroll(bool(arguments, 1));
			}
			return null;
		});
	}

	/** What this machine's player does to the frame becomes the command every machine turns into the event. */
	private void send(final int frameId, final int eventType, final float value, final String text) {
		final CPlayerUnitOrderListener listener = this.ui == null ? null : this.ui.getUnitOrderListener();
		if (listener != null) {
			listener.frameEvent(frameId, eventType, value, text);
		}
	}

	private void hook(final UIFrame frame, final int frameId) {
		// The game's own frames keep their click handling; what is done to them comes by the interface's input.
		if (!isScriptOwned(frame)) {
			return;
		}
		if (frame instanceof CheckBoxFrame) {
			final CheckBoxFrame box = (CheckBoxFrame) frame;
			box.setOnClick(() -> {
				send(frameId, EVENT_CONTROL_CLICK, 0, "");
				send(frameId, box.isChecked() ? EVENT_CHECKBOX_CHECKED : EVENT_CHECKBOX_UNCHECKED, 0, "");
			});
		}
		else if (frame instanceof PopupMenuFrame) {
			// The click that opens the list stays the popup's own; choosing an item changes the title and the value.
			final PopupMenuFrame popup = (PopupMenuFrame) frame;
			popup.setMenuClickListener((button, index) -> {
				popup.setSelectedIndex(gameUI(), index);
				send(frameId, EVENT_POPUPMENU_ITEM_CHANGED, index, "");
			});
		}
		else if (frame instanceof GlueButtonFrame) {
			final GlueButtonFrame button = (GlueButtonFrame) frame;
			button.setOnClick(() -> send(frameId, EVENT_CONTROL_CLICK, 0, ""));
			button.setButtonListener(new GlueButtonFrame.ButtonListener() {
				@Override
				public void mouseDown(final GameUI gameUI, final Viewport viewport) {
					send(frameId, EVENT_MOUSE_DOWN, 0, "");
				}

				@Override
				public void mouseUp(final GameUI gameUI, final Viewport viewport) {
					send(frameId, EVENT_MOUSE_UP, 0, "");
				}

				@Override
				public void mouseDragged(final GameUI rootFrame, final Viewport viewport, final float x,
						final float y) {
				}
			});
		}
		else if (frame instanceof SimpleCheckBoxFrame) {
			final SimpleCheckBoxFrame box = (SimpleCheckBoxFrame) frame;
			box.setOnClick(() -> {
				send(frameId, EVENT_CONTROL_CLICK, 0, "");
				send(frameId, box.isChecked() ? EVENT_CHECKBOX_CHECKED : EVENT_CHECKBOX_UNCHECKED, 0, "");
			});
		}
		else if (frame instanceof SimpleButtonFrame) {
			((SimpleButtonFrame) frame).setOnClick(() -> send(frameId, EVENT_CONTROL_CLICK, 0, ""));
		}
		else if (frame instanceof EditBoxFrame) {
			final EditBoxFrame box = (EditBoxFrame) frame;
			box.setFilterAllowAny();
			box.setOnChange(() -> send(frameId, EVENT_EDITBOX_TEXT_CHANGED, 0, box.getText()));
			box.setOnEnter(() -> send(frameId, EVENT_EDITBOX_ENTER, 0, box.getText()));
		}
		else if (frame instanceof ScrollBarFrame) {
			((ScrollBarFrame) frame).setChangeListener((gameUI, viewport, newValue) -> {
				final float[] range = this.ranges.get(frame);
				send(frameId, EVENT_SLIDER_VALUE_CHANGED, range == null ? newValue : fromStep(range, newValue), "");
			});
		}
	}

	/** The frame's events go out only when a trigger listens for the frame, as the registration made it known. */
	private void deliver(final UIFrame frame, final int eventType, final float value) {
		final Integer frameId = knownId(frame);
		if ((frameId != null) && this.registrations.containsKey(frameId)) {
			send(frameId, eventType, value, "");
		}
	}

	@Override
	public void mouseEnter(final UIFrame frame) {
		final UIFrame tooltip = this.tooltips.get(frame);
		if (tooltip != null) {
			tooltip.setVisible(true);
		}
		deliver(frame, EVENT_MOUSE_ENTER, 0);
	}

	@Override
	public void mouseLeave(final UIFrame frame) {
		final UIFrame tooltip = this.tooltips.get(frame);
		if (tooltip != null) {
			tooltip.setVisible(false);
		}
		deliver(frame, EVENT_MOUSE_LEAVE, 0);
	}

	// The buttons the script made hook their own press and click; only the game's frames come here for these.
	@Override
	public void mouseDown(final UIFrame frame) {
		if (!isScriptOwned(frame)) {
			deliver(frame, EVENT_MOUSE_DOWN, 0);
		}
	}

	@Override
	public void mouseUp(final UIFrame frame) {
		if (!isScriptOwned(frame)) {
			deliver(frame, EVENT_MOUSE_UP, 0);
		}
	}

	@Override
	public void click(final UIFrame frame) {
		final long now = TimeUtils.millis();
		final boolean doubled = (frame == this.lastClicked) && ((now - this.lastClickMillis) <= DOUBLE_CLICK_MILLIS);
		this.lastClicked = doubled ? null : frame;
		this.lastClickMillis = now;
		if (!isScriptOwned(frame)) {
			deliver(frame, EVENT_CONTROL_CLICK, 0);
		}
		if (doubled) {
			deliver(frame, EVENT_MOUSE_DOUBLECLICK, 0);
		}
	}

	@Override
	public void mouseWheel(final UIFrame frame, final float amount) {
		deliver(frame, EVENT_MOUSE_WHEEL, amount);
	}

	/** The command of a frame event came: the triggers registered for that frame and event run. */
	private void onFrameEvent(final CPlayer player, final int frameId, final int eventType, final float value,
			final String text) {
		final List<Registration> list = this.registrations.get(frameId);
		final UIFrame frame;
		synchronized (this.frames) {
			if ((list == null) || (frameId < 1) || (frameId > this.frames.size())) {
				return;
			}
			frame = this.frames.get(frameId - 1);
		}
		for (final Registration registration : EventLists.firing(list)) {
			if (registration.eventType == eventType) {
				final CommonTriggerExecutionScope scope = CommonTriggerExecutionScope.frameScope(registration.trigger,
						player, frame, eventType, value, text);
				registration.globalScope.queueTrigger(null, null, registration.trigger, scope, scope);
			}
		}
	}

	private void registerCoordinates() {
		// A pixel of this client's window to the 0.8 by 0.6 space of the frames, and back; the pixel row 0 is the top.
		add("BlzPixelToFrameX", (arguments, globalScope, triggerScope) -> RealJassValue
				.of((integer(arguments, 0) / (float) Math.max(1, this.link.input().width())) * 0.8f));
		add("BlzPixelToFrameY", (arguments, globalScope, triggerScope) -> RealJassValue
				.of((1f - (integer(arguments, 0) / (float) Math.max(1, this.link.input().height()))) * 0.6f));
		add("BlzFrameToPixelX", (arguments, globalScope, triggerScope) -> IntegerJassValue
				.of(Math.round((real(arguments, 0) / 0.8f) * this.link.input().width())));
		add("BlzFrameToPixelY", (arguments, globalScope, triggerScope) -> IntegerJassValue
				.of(Math.round((1f - (real(arguments, 0) / 0.6f)) * this.link.input().height())));
	}
}
