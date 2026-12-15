package com.etheller.warsmash.parsers.jass;

import static org.junit.jupiter.api.Assertions.*;

import java.util.*;
import org.junit.jupiter.api.Test;
import com.etheller.interpreter.ast.scope.TriggerExecutionScope;
import com.etheller.interpreter.ast.scope.trigger.Trigger;
import com.etheller.interpreter.ast.util.JassProgram;
import com.etheller.interpreter.ast.value.*;
import com.etheller.interpreter.ast.value.visitor.*;
import com.etheller.warsmash.compat.CompatModule;
import com.etheller.warsmash.parsers.jass.scope.CommonTriggerExecutionScope;
import com.etheller.warsmash.testing.TestObjects;
import com.etheller.warsmash.viewer5.handlers.w3x.War3MapViewer;
import com.etheller.warsmash.viewer5.handlers.w3x.simulation.CSimulation;
import com.etheller.warsmash.viewer5.handlers.w3x.simulation.players.CPlayer;
import com.etheller.warsmash.viewer5.handlers.w3x.simulation.trigger.JassGameEventsWar3;

class PlatformInputTest {
	private final JassProgram program = new JassProgram();
	private final CPlayer player = TestObjects.allocate(CPlayer.class);

	PlatformInputTest() {
		final War3MapViewer viewer = TestObjects.allocate(War3MapViewer.class);
		final CSimulation game = TestObjects.allocate(CSimulation.class);
		TestObjects.set(player, "eventTypeToEvents", new EnumMap<>(JassGameEventsWar3.class));
		TestObjects.set(game, "players", List.of(player));
		TestObjects.set(game, "startTimeSeconds", 1780000000L);
		TestObjects.set(viewer, "simulation", game);
		program.globalScope.registerHandleType("player");
		program.globalScope.registerHandleType("trigger");
		CompatModule.registerNatives(program, viewer, null);
		ReforgedInputNatives.register(program, viewer, null);
	}

	private JassValue call(String name, TriggerExecutionScope context, JassValue... args) {
		return program.jassNativeManager.getUndeclaredNative(name).call(List.of(args), program.globalScope, context);
	}

	private HandleJassValue handle(Trigger trigger) {
		return new HandleJassValue(program.globalScope.getHandleType("trigger"), trigger);
	}

	@Test void nestedSyncKeepsSenderPrefixAndData() {
		final List<String> calls = new ArrayList<>();
		for (String prefix : List.of("outer", "inner", "server")) {
			final Trigger trigger = new Trigger();
			trigger.addAction((args, globals, context) -> {
				assertSame(player, call("DzGetTriggerSyncPlayer", context).visit(ObjectJassValueVisitor.getInstance()));
				if (prefix.equals("outer")) call("DzSyncDataImmediately", context, StringJassValue.of("inner"), StringJassValue.of("B"));
				calls.add(call("DzGetTriggerSyncPrefix", context).visit(StringJassValueVisitor.getInstance())
						+ call("DzGetTriggerSyncData", context).visit(StringJassValueVisitor.getInstance()));
				return null;
			});
			call("DzTriggerRegisterSyncData", null, handle(trigger), StringJassValue.of(prefix), BooleanJassValue.of(prefix.equals("server")));
		}
		call("DzSyncData", null, StringJassValue.of("server"), StringJassValue.of("X"));
		call("DzSyncData", null, StringJassValue.of("outer"), StringJassValue.of("A"));
		assertEquals(List.of("innerB", "outerA"), calls);
		assertEquals(1780000000, call("RequestExtraIntegerData", null, IntegerJassValue.of(11)).visit(IntegerJassValueVisitor.getInstance()));
	}

	@Test void frameReleaseOnlyReachesLeftButtonListener() {
		final Object frame = new Object();
		final List<Integer> calls = new ArrayList<>();
		for (int key : new int[] {1, 2, 4}) {
			final Trigger trigger = new Trigger();
			trigger.addAction((args, globals, context) -> {
				assertSame(frame, ((CommonTriggerExecutionScope) context).getFrame());
				assertEquals(key, call("DzGetTriggerKey", context).visit(IntegerJassValueVisitor.getInstance()));
				calls.add(key);
				return null;
			});
			call("DzTriggerRegisterMouseEvent", null, handle(trigger), IntegerJassValue.of(key), IntegerJassValue.ZERO,
					BooleanJassValue.FALSE, StringJassValue.of(""));
		}
		player.fireFrameButtonEvents(frame, true);
		player.fireFrameButtonEvents(frame, false);
		assertEquals(List.of(1), calls);
	}

	@Test void xTriggerRegisterPlayerUnitEventSimpleTakesTheEventNumber() {
		final HandleJassValue playerValue = new HandleJassValue(program.globalScope.getHandleType("player"), player);
		final Trigger trigger = new Trigger();
		// 308 is the event number of EVENT_PLAYER_UNIT_DAMAGED, which the zombie map registers for every player.
		call("X_TriggerRegisterPlayerUnitEventSimple", null, handle(trigger), playerValue, IntegerJassValue.of(308));
		assertTrue(player.hasPlayerEvents(JassGameEventsWar3.EVENT_PLAYER_UNIT_DAMAGED));
		// An event number the game does not have registers nothing, and ends nothing.
		call("X_TriggerRegisterPlayerUnitEventSimple", null, handle(trigger), playerValue,
				IntegerJassValue.of(9999));
		// The command bar refresh has no interface to refresh here, and must not end the game either.
		call("X_RefreshCommandBar", null, BooleanJassValue.TRUE);
		call("X_EnableCrashDump", null);
	}
}
