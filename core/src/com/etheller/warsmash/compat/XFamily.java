package com.etheller.warsmash.compat;

import java.util.Set;

import com.etheller.interpreter.ast.scope.trigger.Trigger;
import com.etheller.interpreter.ast.value.visitor.ObjectJassValueVisitor;
import com.etheller.warsmash.util.Log;
import com.etheller.warsmash.viewer5.handlers.w3x.simulation.players.CPlayer;
import com.etheller.warsmash.viewer5.handlers.w3x.simulation.trigger.JassGameEventsWar3;
import com.etheller.warsmash.viewer5.handlers.w3x.ui.MeleeUI;

/**
 * The "X_" calls of the maps built on the Chinese platforms. They are not one family with a common prefix meaning: the
 * platforms let a map declare any name starting with "X_", so only the calls with a meaning here are let in, one by
 * one, and the rest of the family stays undeclared, as nothing would run it.
 */
public final class XFamily implements NativeFamily {
	private static final Set<String> NAMES = Set.of("X_EnableCrashDump", "X_TriggerRegisterPlayerUnitEventSimple",
			"X_RefreshCommandBar");

	@Override
	public String id() {
		return "x";
	}

	@Override
	public boolean provides(final String name) {
		return NAMES.contains(name);
	}

	@Override
	public void register(final CompatContext context) {
		context.silentNative("X_EnableCrashDump",
				"the map asks for a dump of a crash; this game keeps its session and crash logs either way");
		context.add("X_TriggerRegisterPlayerUnitEventSimple", (arguments, globalScope, triggerScope) -> {
			final Trigger trigger = arguments.get(0).visit(ObjectJassValueVisitor.<Trigger>getInstance());
			final CPlayer player = arguments.get(1).visit(ObjectJassValueVisitor.<CPlayer>getInstance());
			final int eventId = Arguments.integer(arguments, 2);
			// The same events as TriggerRegisterPlayerUnitEvent, which takes the event object the script gets from
			// ConvertPlayerUnitEvent; this one passes the event's number.
			final JassGameEventsWar3 event = JassGameEventsWar3.getByEventId(eventId);
			if ((trigger == null) || (player == null) || (event == null)) {
				Log.warn("X_TriggerRegisterPlayerUnitEventSimple: no such player unit event " + eventId);
				return null;
			}
			player.addUnitEvent(globalScope, trigger, event, null);
			return null;
		});
		context.add("X_RefreshCommandBar", (arguments, globalScope, triggerScope) -> {
			// The card of the selected units is built again, so that a button the script just changed shows as it is
			// now. It runs in the frame, like the other natives that change the interface.
			final MeleeUI meleeUI = context.meleeUI();
			if (meleeUI != null) {
				meleeUI.refreshCommandBar();
			}
			return null;
		});
	}
}
