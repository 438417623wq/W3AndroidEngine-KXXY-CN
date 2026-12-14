package com.etheller.warsmash.compat;

import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;

import com.badlogic.gdx.Gdx;
import com.etheller.interpreter.ast.function.JassFunction;
import com.etheller.interpreter.ast.scope.GlobalScope;
import com.etheller.interpreter.ast.scope.trigger.Trigger;
import com.etheller.interpreter.ast.value.BooleanJassValue;
import com.etheller.interpreter.ast.value.HandleJassValue;
import com.etheller.interpreter.ast.value.IntegerJassValue;
import com.etheller.interpreter.ast.value.JassValue;
import com.etheller.interpreter.ast.value.RealJassValue;
import com.etheller.interpreter.ast.value.visitor.BooleanJassValueVisitor;
import com.etheller.interpreter.ast.value.visitor.ObjectJassValueVisitor;
import com.etheller.warsmash.util.War3ID;
import com.etheller.warsmash.viewer5.handlers.w3x.rendersim.RenderUnit;
import com.etheller.warsmash.viewer5.handlers.w3x.simulation.CSimulation;
import com.etheller.warsmash.viewer5.handlers.w3x.simulation.CUnit;
import com.etheller.warsmash.viewer5.handlers.w3x.simulation.players.CPlayer;
import com.etheller.warsmash.viewer5.handlers.w3x.ui.MeleeUI;

/**
 * The DzAPI calls of the Chinese map platforms: the account and map values a map keeps on the platform's server, the
 * sync messages it sends to the other players, the unit and selection calls it reaches the game with, and the window
 * and clock it reads.
 *
 * <p>
 * A game on its own has no server and one player. So a server value lasts for the length of the game and reads back
 * what the map set, a sync message reaches the map's own handlers at once, the local player is the host, and a call
 * whose answer lives on the platform (a mall item, a guild name, a map's configuration) answers the empty value its
 * type needs and says why once. The DzAPI natives of the game's frames are registered by the frame natives, where the
 * frames themselves live.
 */
public final class DzApiFamily implements NativeFamily {
	private static final Set<String> NAMES = Set.of("IsHostPlayer", "IsReplayMode", "RequestExtraIntegerData",
			"RequestExtraBooleanData", "RequestExtraStringData", "RequestExtraRealData");

	private CompatContext context;
	private Map<String, Object> accounts = new HashMap<>();
	private Map<String, Integer> unitDataCache = new HashMap<>();

	@Override
	public String id() {
		return "dz";
	}

	@Override
	public boolean provides(final String name) {
		return startsFamily(name, "Dz") || startsFamily(name, "JN") || NAMES.contains(name);
	}

	/** A native of a family is the prefix and a capital, as the platforms name them; the bare prefix is no native. */
	private static boolean startsFamily(final String name, final String prefix) {
		return name.startsWith(prefix) && (name.length() > prefix.length())
				&& Character.isUpperCase(name.charAt(prefix.length()));
	}

	@Override
	public void register(final CompatContext context) {
		this.context = context;
		this.accounts = new HashMap<>();
		this.unitDataCache = new HashMap<>();
		registerSystem();
		registerAccounts();
		registerSync();
		registerUnits();
		registerPlatformValues();
	}

	private void add(final String name, final JassFunction function) {
		this.context.add(name, function);
	}

	private void registerSystem() {
		add("IsHostPlayer", (arguments, globalScope, triggerScope) -> BooleanJassValue.TRUE);
		add("IsReplayMode", (arguments, globalScope, triggerScope) -> BooleanJassValue
				.of(this.context.viewer() != null && this.context.viewer().isReplayPlayback()));
		add("JNGetLocalUnixTime", (arguments, globalScope, triggerScope) -> IntegerJassValue
				.of((int) (System.currentTimeMillis() / 1000)));
		add("JNServerUnixTime", (arguments, globalScope, triggerScope) -> IntegerJassValue
				.of((int) (System.currentTimeMillis() / 1000)));
		add("JNGetLocalDateTime",
				(arguments, globalScope, triggerScope) -> Arguments.text(dateTime("yyyy-MM-dd HH:mm:ss")));
		add("JNServerTime", (arguments, globalScope, triggerScope) -> Arguments.text(dateTime("yyyy-MM-dd HH:mm:ss")));
		add("DzGetLocale", (arguments, globalScope, triggerScope) -> Arguments.text("enUS"));
		add("DzIsWindowActive", (arguments, globalScope, triggerScope) -> BooleanJassValue.TRUE);
		add("DzGetWindowWidth", (arguments, globalScope, triggerScope) -> IntegerJassValue
				.of(Gdx.graphics == null ? 0 : Gdx.graphics.getWidth()));
		add("DzGetWindowHeight", (arguments, globalScope, triggerScope) -> IntegerJassValue
				.of(Gdx.graphics == null ? 0 : Gdx.graphics.getHeight()));
		add("DzExecuteFunc", (arguments, globalScope, triggerScope) -> {
			final Integer function = globalScope.getUserFunctionInstructionPtr(Arguments.string(arguments, 0));
			if (function != null) {
				globalScope.runThreadUntilSleep(globalScope.createThread(function, triggerScope));
			}
			return null;
		});
		// The writes the platforms make into the game's own memory have nothing to write to: the game keeps its
		// state in its own objects, and a script that patches memory is patching a game that is not this one.
		final String noMemory = "the platform writes into the game's memory, which this game does not expose";
		this.context.silentNative("JNMemorySetByte", noMemory);
		this.context.silentNative("JNMemorySetInteger", noMemory);
		this.context.silentNative("JNMemorySetReal", noMemory);
		this.context.silentNative("JNMemorySetString", noMemory);
		this.context.silentNative("DzSetMemory", noMemory);
	}

	private static String dateTime(final String format) {
		return new SimpleDateFormat(format, Locale.ROOT).format(new Date());
	}

	/**
	 * The values a map keeps on the platform's server by user, character, score and map. There is no server, so they
	 * last for the game only; what is not set reads as 0, false or the empty string.
	 */
	private void registerAccounts() {
		// KK's generic request entry points ask a remote platform for account/map data.
		// Offline there is no response: preserve the declared JASS type and never report a successful write.
		add("RequestExtraIntegerData", (arguments, globalScope, triggerScope) -> !arguments.isEmpty()
				&& (Arguments.integer(arguments, 0) == 11)
						? IntegerJassValue.of((int) this.context.simulation().getStartTimeSeconds())
						: IntegerJassValue.ZERO);
		add("DzAPI_Map_GetGameStartTime", (args, globals, scope) -> IntegerJassValue
				.of((int) this.context.simulation().getStartTimeSeconds()));
		add("DzAPI_Map_GetMapLevel", (args, globals, scope) -> IntegerJassValue.ZERO);
		add("RequestExtraBooleanData", (arguments, globalScope, triggerScope) -> BooleanJassValue.FALSE);
		add("RequestExtraStringData", (arguments, globalScope, triggerScope) -> Arguments.text(""));
		add("RequestExtraRealData", (arguments, globalScope, triggerScope) -> RealJassValue.of(0));
		add("DzAPI_Map_HasMallItem", (arguments, globalScope, triggerScope) -> BooleanJassValue.FALSE);
		for (final String family : new String[] { "User", "Character" }) {
			final String prefix = "JNObject" + family;
			add(prefix + "SetInt", (arguments, globalScope, triggerScope) -> {
				store(family, arguments, IntegerJassValue.of(Arguments.integer(arguments, 2)));
				return null;
			});
			add(prefix + "GetInt", (arguments, globalScope, triggerScope) -> {
				final Object value = this.accounts.get(key(family, arguments));
				return IntegerJassValue.of(value instanceof Integer ? (Integer) value : 0);
			});
			add(prefix + "SetReal", (arguments, globalScope, triggerScope) -> {
				store(family, arguments, RealJassValue.of(Arguments.real(arguments, 2)));
				return null;
			});
			add(prefix + "GetReal", (arguments, globalScope, triggerScope) -> {
				final Object value = this.accounts.get(key(family, arguments));
				return RealJassValue.of(value instanceof Double ? (Double) value : 0);
			});
			add(prefix + "SetString", (arguments, globalScope, triggerScope) -> {
				store(family, arguments, Arguments.text(Arguments.string(arguments, 2)));
				return null;
			});
			add(prefix + "GetString", (arguments, globalScope, triggerScope) -> {
				final Object value = this.accounts.get(key(family, arguments));
				return Arguments.text(value instanceof String ? (String) value : "");
			});
			add(prefix + "SetBoolean", (arguments, globalScope, triggerScope) -> {
				store(family, arguments, BooleanJassValue.of(Arguments.bool(arguments, 2)));
				return null;
			});
			add(prefix + "GetBoolean", (arguments, globalScope, triggerScope) -> BooleanJassValue
					.of(Boolean.TRUE.equals(this.accounts.get(key(family, arguments)))));
			add(prefix + "RemoveField", (arguments, globalScope, triggerScope) -> {
				this.accounts.remove(key(family, arguments));
				return null;
			});
			add(prefix + "ClearField", (arguments, globalScope, triggerScope) -> {
				final String start = family + "|" + Arguments.string(arguments, 0) + "|";
				this.accounts.keySet().removeIf(name -> name.startsWith(start));
				return null;
			});
		}
		add("JNObjectScoreSet", (arguments, globalScope, triggerScope) -> {
			this.accounts.put(key("Score", arguments), Arguments.integer(arguments, 2));
			return null;
		});
		add("JNObjectScoreAdd", (arguments, globalScope, triggerScope) -> {
			final Object value = this.accounts.get(key("Score", arguments));
			this.accounts.put(key("Score", arguments),
					(value instanceof Integer ? (Integer) value : 0) + Arguments.integer(arguments, 2));
			return null;
		});
		add("JNObjectScoreGet", (arguments, globalScope, triggerScope) -> {
			final Object value = this.accounts.get(key("Score", arguments));
			return IntegerJassValue.of(value instanceof Integer ? (Integer) value : 0);
		});
		add("DzAPI_Map_GetMapConfig", (arguments, globalScope, triggerScope) -> Arguments.text(""));
		add("DzAPI_Map_GetGuildName", (arguments, globalScope, triggerScope) -> Arguments.text(""));
		add("DzAPI_Map_IsRPGLobby", (arguments, globalScope, triggerScope) -> BooleanJassValue.FALSE);
		add("DzAPI_Map_SaveServerValue", (arguments, globalScope, triggerScope) -> {
			this.accounts.put(serverKey(arguments), Arguments.string(arguments, 2));
			return BooleanJassValue.TRUE;
		});
		add("DzAPI_Map_GetServerValue", (arguments, globalScope, triggerScope) -> {
			final Object value = this.accounts.get(serverKey(arguments));
			return Arguments.text(value instanceof String ? (String) value : "");
		});
	}

	private static String key(final String family, final List<JassValue> arguments) {
		return family + "|" + Arguments.string(arguments, 0) + "|" + Arguments.string(arguments, 1);
	}

	private void store(final String family, final List<JassValue> arguments, final JassValue value) {
		final Object stored;
		if (value instanceof IntegerJassValue) {
			stored = ((IntegerJassValue) value).getValue();
		}
		else if (value instanceof RealJassValue) {
			stored = ((RealJassValue) value).getValue();
		}
		else if (value instanceof com.etheller.interpreter.ast.value.StringJassValue) {
			stored = ((com.etheller.interpreter.ast.value.StringJassValue) value).getValue();
		}
		else {
			stored = value.visit(BooleanJassValueVisitor.getInstance());
		}
		this.accounts.put(key(family, arguments), stored);
	}

	/** A server value is one player's: the game keeps them per player for its length, as it keeps accounts. */
	private String serverKey(final List<JassValue> arguments) {
		final CPlayer player = arguments.get(0).visit(ObjectJassValueVisitor.<CPlayer>getInstance());
		return "Server|" + (player == null ? "-" : Integer.toHexString(System.identityHashCode(player))) + "|"
				+ Arguments.string(arguments, 1);
	}

	/**
	 * DzSyncData sends a string to every player's handlers of its prefix; one player gets it at once, from himself.
	 */
	private void registerSync() {
		add("DzTriggerRegisterSyncData", (arguments, globalScope, triggerScope) -> {
			final Trigger trigger = arguments.get(0).visit(ObjectJassValueVisitor.<Trigger>getInstance());
			// A local message cannot stand in for a server-originated event.
			if ((trigger != null) && !Arguments.bool(arguments, 2)) {
				localPlayer().addSyncEvent(globalScope, trigger, Arguments.string(arguments, 1));
			}
			return null;
		});
		final JassFunction send = (arguments, globalScope, triggerScope) -> {
			localPlayer().fireSyncEvents(Arguments.string(arguments, 0), Arguments.string(arguments, 1));
			return null;
		};
		add("DzSyncData", send);
		add("DzSyncDataImmediately", send);
	}

	private CPlayer localPlayer() {
		return this.context.simulation().getPlayer(this.context.viewer().getLocalPlayerIndex());
	}

	private void registerUnits() {
		add("DzSetUnitPosition", (arguments, globalScope, triggerScope) -> {
			final CUnit unit = arguments.get(0).visit(ObjectJassValueVisitor.<CUnit>getInstance());
			if (unit != null) {
				unit.setRegionEventsDeferred(true);
				unit.setPointAndCheckUnstuck((float) Arguments.real(arguments, 1), (float) Arguments.real(arguments, 2),
						this.context.simulation());
				unit.setRegionEventsDeferred(false);
			}
			return null;
		});
		add("DzGetSelectedLeaderUnit", (arguments, globalScope, triggerScope) -> {
			final MeleeUI meleeUI = this.context.meleeUI();
			final RenderUnit selected = meleeUI == null ? null : meleeUI.getSelectedUnit();
			return unitHandle(globalScope, selected == null ? null : selected.getSimulationUnit());
		});
		add("DzGetLocalSelectUnitCount", (arguments, globalScope, triggerScope) -> {
			final MeleeUI meleeUI = this.context.meleeUI();
			return IntegerJassValue.of(meleeUI == null ? 0 : meleeUI.getSelectedUnitCount());
		});
		add("DzRemovePlayerTechResearched", (arguments, globalScope, triggerScope) -> {
			final CPlayer player = arguments.get(0).visit(ObjectJassValueVisitor.<CPlayer>getInstance());
			if (player != null) {
				final CSimulation simulation = this.context.simulation();
				player.decTechResearched(simulation, new War3ID(Arguments.integer(arguments, 1)),
						Arguments.integer(arguments, 2));
			}
			return null;
		});
		add("DzSetUnitDataCacheInteger", (arguments, globalScope, triggerScope) -> {
			this.unitDataCache.put(unitDataKey(arguments), Arguments.integer(arguments, 3));
			return null;
		});
	}

	private static JassValue unitHandle(final GlobalScope globalScope, final CUnit unit) {
		return new HandleJassValue(globalScope.getHandleType("unit"), unit);
	}

	private static String unitDataKey(final List<JassValue> arguments) {
		return Arguments.integer(arguments, 0) + "/" + Arguments.integer(arguments, 1) + "/"
				+ Arguments.integer(arguments, 2);
	}

	/** The calls whose answer is a value of the platform, which a game on its own has to make up. */
	private void registerPlatformValues() {
		this.context.stubNative("DzSetUnitMissileModel", BooleanJassValue.TRUE,
				"the map restyles a unit's attack projectile; the attack runs on the simulation data and the drawn art is built from the object data at load, so the call is accepted and the model stays as loaded");
		this.context.silentNative("DzTriggerClearEvents",
				"the platform clears the events a trigger holds; this game's triggers are cleared by the standard natives");
	}
}
