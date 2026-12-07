package com.etheller.interpreter.ast.expression;

import java.util.ArrayList;
import java.util.List;

/**
 * A step of an unparenthesized chain of "and" / "or". JASS reads "or" before "and" ("a and b or c" is "a and (b or
 * c)"), the reverse of C, while the grammar groups "and" first; the finished chain is regrouped by {@link #regroup}.
 */
public class AndOrRunJassExpression extends ArithmeticJassExpression {
	public AndOrRunJassExpression(final JassExpression leftExpression, final JassExpression rightExpression,
			final ArithmeticSign arithmeticSign) {
		super(leftExpression, rightExpression, arithmeticSign);
	}

	/** The expression with each unparenthesized chain of "and" / "or" grouped the way JASS reads it. */
	public static JassExpression regroup(final JassExpression expression) {
		if (!(expression instanceof AndOrRunJassExpression)) {
			return expression;
		}
		final List<JassExpression> operands = new ArrayList<>();
		final List<ArithmeticSign> signs = new ArrayList<>();
		flatten(expression, operands, signs);
		final List<JassExpression> conjuncts = new ArrayList<>();
		JassExpression current = operands.get(0);
		for (int i = 0; i < signs.size(); i++) {
			if (signs.get(i) == ArithmeticSigns.OR) {
				current = new ArithmeticJassExpression(current, operands.get(i + 1), ArithmeticSigns.OR);
			}
			else {
				conjuncts.add(current);
				current = operands.get(i + 1);
			}
		}
		JassExpression result = null;
		for (final JassExpression conjunct : conjuncts) {
			result = result == null ? conjunct
					: new ArithmeticJassExpression(result, conjunct, ArithmeticSigns.AND);
		}
		return result == null ? current : new ArithmeticJassExpression(result, current, ArithmeticSigns.AND);
	}

	private static void flatten(final JassExpression expression, final List<JassExpression> operands,
			final List<ArithmeticSign> signs) {
		if (expression instanceof AndOrRunJassExpression) {
			final AndOrRunJassExpression run = (AndOrRunJassExpression) expression;
			flatten(run.getLeftExpression(), operands, signs);
			signs.add(run.getArithmeticSign());
			flatten(run.getRightExpression(), operands, signs);
		}
		else {
			operands.add(expression);
		}
	}
}
