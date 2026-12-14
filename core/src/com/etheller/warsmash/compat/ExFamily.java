package com.etheller.warsmash.compat;

import com.etheller.interpreter.ast.value.BooleanJassValue;
import com.etheller.interpreter.ast.value.HandleJassValue;
import com.etheller.interpreter.ast.value.visitor.ObjectJassValueVisitor;
import com.etheller.warsmash.util.War3ID;
import com.etheller.warsmash.viewer5.handlers.w3x.simulation.CUnit;
import com.etheller.warsmash.viewer5.handlers.w3x.simulation.abilities.CAbility;

/**
 * The EX calls of the Chinese map platforms' script server: the Lua a map runs beside its JASS, and the ability values
 * that script writes.
 *
 * <p>
 * The Lua is not JASS and does not run here. The maps ship it as bytecode of KK's own Lua virtual machine, whose header
 * differs from the Lua 5.3 the engine carries (a five-byte size field, the integer marker at offset 17 rather than 15),
 * and it calls bindings that exist only in KK's engine, so no real implementation is possible without that engine.
 * {@code EXExecuteScript} therefore answers the empty string, once said in the log and counted in the report. The
 * ability writes are refused the same way: ability data is read from the object data when the map loads, so a write
 * during the game has nothing to change, and answering false is what a refused write answers.
 */
public final class ExFamily implements NativeFamily {
	@Override
	public String id() {
		return "ex";
	}

	@Override
	public boolean provides(final String name) {
		return name.startsWith("EX") && (name.length() > 2) && Character.isUpperCase(name.charAt(2));
	}

	@Override
	public void register(final CompatContext context) {
		context.stubNative("EXExecuteScript", Arguments.text(""),
				"the platform's Lua scripts are bytecode of KK's own virtual machine and bind to calls only its engine has, so a call reads as the empty string");
		context.add("EXGetUnitAbility", (arguments, globalScope, triggerScope) -> {
			final CUnit unit = arguments.get(0).visit(ObjectJassValueVisitor.<CUnit>getInstance());
			final CAbility ability = unit == null ? null
					: unit.getAbilityByRawcode(new War3ID(Arguments.integer(arguments, 1)));
			return new HandleJassValue(globalScope.getHandleType("ability"), ability);
		});
		final String refused = "ability data is read from the object data when the map loads, so a write during the game is refused";
		context.stubNative("EXSetAbilityDataString", BooleanJassValue.FALSE, refused);
		context.stubNative("EXSetAbilityDataInteger", BooleanJassValue.FALSE, refused);
		context.stubNative("EXSetAbilityDataReal", BooleanJassValue.FALSE, refused);
		context.add("EXPauseUnit", (arguments, globalScope, triggerScope) -> {
			final CUnit unit = arguments.get(0).visit(ObjectJassValueVisitor.<CUnit>getInstance());
			if (unit != null) {
				unit.pauseByScript(Arguments.bool(arguments, 1), context.simulation());
			}
			return null;
		});
		context.add("EXSetUnitFacing", (arguments, globalScope, triggerScope) -> {
			final CUnit unit = arguments.get(0).visit(ObjectJassValueVisitor.<CUnit>getInstance());
			if (unit != null) {
				context.simulation().setUnitFacingTimed(unit, (float) Arguments.real(arguments, 1), 0);
			}
			return null;
		});
	}
}
