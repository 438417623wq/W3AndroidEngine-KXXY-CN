package com.etheller.warsmash.compat;

import java.util.List;

import com.etheller.interpreter.ast.value.BooleanJassValue;
import com.etheller.interpreter.ast.value.IntegerJassValue;
import com.etheller.interpreter.ast.value.JassValue;
import com.etheller.interpreter.ast.value.RealJassValue;
import com.etheller.interpreter.ast.value.StringJassValue;
import com.etheller.interpreter.ast.value.visitor.BooleanJassValueVisitor;
import com.etheller.interpreter.ast.value.visitor.IntegerJassValueVisitor;
import com.etheller.interpreter.ast.value.visitor.RealJassValueVisitor;
import com.etheller.interpreter.ast.value.visitor.StringJassValueVisitor;

/**
 * Reads the arguments of a native call as the types a map platform's script declares them with, and builds the values
 * those calls answer. Every family reads its arguments the same way, so the conversions live here once.
 */
public final class Arguments {
	private Arguments() {
	}

	public static int integer(final List<JassValue> arguments, final int index) {
		return arguments.get(index).visit(IntegerJassValueVisitor.getInstance());
	}

	public static double real(final List<JassValue> arguments, final int index) {
		return arguments.get(index).visit(RealJassValueVisitor.getInstance());
	}

	public static boolean bool(final List<JassValue> arguments, final int index) {
		return arguments.get(index).visit(BooleanJassValueVisitor.getInstance());
	}

	/** A string argument, with the empty string in place of a null, as the scripts' own strings read. */
	public static String string(final List<JassValue> arguments, final int index) {
		final JassValue value = arguments.get(index);
		final String text = value == null ? null : value.visit(StringJassValueVisitor.getInstance());
		return text == null ? "" : text;
	}

	public static JassValue text(final String value) {
		return StringJassValue.of(value);
	}

	public static JassValue integerValue(final int value) {
		return IntegerJassValue.of(value);
	}

	public static JassValue realValue(final double value) {
		return RealJassValue.of(value);
	}

	public static JassValue boolValue(final boolean value) {
		return BooleanJassValue.of(value);
	}
}
