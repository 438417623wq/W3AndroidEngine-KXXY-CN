package com.etheller.warsmash.parsers.jass;

import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import com.etheller.interpreter.ast.debug.DebuggingJassStatement;
import com.etheller.interpreter.ast.definition.JassCodeDefinitionBlock;
import com.etheller.interpreter.ast.definition.JassDefinitionBlock;
import com.etheller.interpreter.ast.definition.JassFunctionDefinitionBlock;
import com.etheller.interpreter.ast.definition.JassGlobalsDefinitionBlock;
import com.etheller.interpreter.ast.definition.JassNativeDefinitionBlock;
import com.etheller.interpreter.ast.definition.JassParameterDefinition;
import com.etheller.interpreter.ast.definition.JassTypeDefinitionBlock;
import com.etheller.interpreter.ast.expression.ArrayRefJassExpression;
import com.etheller.interpreter.ast.expression.FunctionCallJassExpression;
import com.etheller.interpreter.ast.expression.FunctionReferenceJassExpression;
import com.etheller.interpreter.ast.expression.JassExpression;
import com.etheller.interpreter.ast.expression.LiteralJassExpression;
import com.etheller.interpreter.ast.expression.ReferenceJassExpression;
import com.etheller.interpreter.ast.statement.JassGlobalDefinitionStatement;
import com.etheller.interpreter.ast.statement.JassGlobalStatement;
import com.etheller.interpreter.ast.statement.JassIfElseIfStatement;
import com.etheller.interpreter.ast.statement.JassIfElseStatement;
import com.etheller.interpreter.ast.statement.JassIfStatement;
import com.etheller.interpreter.ast.statement.JassLocalDefinitionStatement;
import com.etheller.interpreter.ast.statement.JassLoopStatement;
import com.etheller.interpreter.ast.statement.JassReturnStatement;
import com.etheller.interpreter.ast.statement.JassStatement;
import com.etheller.interpreter.ast.type.JassTypeToken;
import com.etheller.interpreter.ast.value.BooleanJassValue;
import com.etheller.interpreter.ast.value.IntegerJassValue;
import com.etheller.interpreter.ast.value.JassValue;
import com.etheller.interpreter.ast.value.RealJassValue;
import com.etheller.interpreter.ast.value.StringJassValue;

/**
 * The return type mismatches the original game's script check refuses. Measured on 1.29: a function that returns a
 * handle, a string, a boolean or a function value as an integer, an integer as a function value, a string or a
 * handle, or a whole array, is not compiled, even when a return of the right type follows it, and the game shows an
 * error instead of the map. Only the memory-access signatures are refused here (code and integer for each other,
 * an array as a value): a map that builds on them cannot run in this engine either. Handle returns stay accepted.
 */
final class ReturnTypeCheck {
	private static final String ARRAY_SUFFIX = " array";

	private ReturnTypeCheck() {
	}

	/**
	 * @param engineBlocks what common.j and blizzard.j defined before the map script
	 * @param mapBlocks what the map script defines
	 * @return why the map script is refused, or null
	 */
	static String refusal(final List<JassDefinitionBlock> engineBlocks, final List<JassDefinitionBlock> mapBlocks) {
		final Map<String, String> functionTypes = new HashMap<>();
		final Map<String, String> globalTypes = new HashMap<>();
		final Map<String, String> supertypes = new HashMap<>();
		collect(engineBlocks, functionTypes, globalTypes, supertypes);
		collect(mapBlocks, functionTypes, globalTypes, supertypes);
		for (final JassDefinitionBlock block : mapBlocks) {
			if (!(block instanceof JassFunctionDefinitionBlock)) {
				continue;
			}
			final JassFunctionDefinitionBlock function = (JassFunctionDefinitionBlock) block;
			final String returns = function.getReturnType().typeName();
			if ((returns == null) || "nothing".equals(returns)) {
				continue;
			}
			final Map<String, String> locals = new HashMap<>();
			for (final JassParameterDefinition parameter : function.getParameterDefinitions()) {
				final String type = parameter.getTypeToken().typeName();
				if (type != null) {
					locals.put(parameter.getIdentifier(), type);
				}
			}
			final String refusal = refusal(function, returns, function.getStatements(), locals, functionTypes,
					globalTypes, supertypes);
			if (refusal != null) {
				return refusal;
			}
		}
		return null;
	}

	private static void collect(final List<JassDefinitionBlock> blocks, final Map<String, String> functionTypes,
			final Map<String, String> globalTypes, final Map<String, String> supertypes) {
		for (final JassDefinitionBlock block : blocks) {
			if (block instanceof JassTypeDefinitionBlock) {
				supertypes.put(((JassTypeDefinitionBlock) block).getId(), ((JassTypeDefinitionBlock) block).getSupertype());
			}
			else if (block instanceof JassCodeDefinitionBlock) {
				final String type = ((JassCodeDefinitionBlock) block).getReturnType().typeName();
				if (type != null) {
					functionTypes.put(((JassCodeDefinitionBlock) block).getName(), type);
				}
			}
			else if (block instanceof JassNativeDefinitionBlock) {
				final JassTypeToken returnType = ((JassNativeDefinitionBlock) block).getReturnType();
				final String type = returnType == null ? null : returnType.typeName();
				if (type != null) {
					functionTypes.put(((JassNativeDefinitionBlock) block).getName(), type);
				}
			}
			else if (block instanceof JassGlobalsDefinitionBlock) {
				for (final JassStatement wrapped : ((JassGlobalsDefinitionBlock) block).getGlobalStatements()) {
					final JassStatement statement = unwrap(wrapped);
					if (statement instanceof JassGlobalDefinitionStatement) {
						final JassGlobalDefinitionStatement global = (JassGlobalDefinitionStatement) statement;
						final String type = global.getType().typeName();
						if (type != null) {
							globalTypes.put(global.getIdentifier(), type);
						}
					}
					else if (statement instanceof JassGlobalStatement) {
						final JassGlobalStatement global = (JassGlobalStatement) statement;
						final String type = global.getType().typeName();
						if (type != null) {
							globalTypes.put(global.getIdentifier(), type);
						}
					}
				}
			}
		}
	}

	private static String refusal(final JassFunctionDefinitionBlock function, final String returns,
			final List<JassStatement> statements, final Map<String, String> locals,
			final Map<String, String> functionTypes, final Map<String, String> globalTypes,
			final Map<String, String> supertypes) {
		for (final JassStatement wrapped : statements) {
			final JassStatement statement = unwrap(wrapped);
			String refusal = null;
			if (statement instanceof JassLocalDefinitionStatement) {
				final JassLocalDefinitionStatement local = (JassLocalDefinitionStatement) statement;
				final String type = local.getType().typeName();
				if (type != null) {
					locals.put(local.getIdentifier(), type);
				}
			}
			else if (statement instanceof JassReturnStatement) {
				final String value = typeOf(((JassReturnStatement) statement).getExpression(), locals, functionTypes,
						globalTypes);
				if (refuses(returns, value, supertypes)) {
					refusal = "Function " + function.getName() + " returns " + value + " from a function that returns "
							+ returns;
				}
			}
			else if (statement instanceof JassLoopStatement) {
				refusal = refusal(function, returns, ((JassLoopStatement) statement).getStatements(), locals,
						functionTypes, globalTypes, supertypes);
			}
			else if (statement instanceof JassIfStatement) {
				refusal = refusal(function, returns, ((JassIfStatement) statement).getThenStatements(), locals,
						functionTypes, globalTypes, supertypes);
			}
			else if (statement instanceof JassIfElseStatement) {
				final JassIfElseStatement branch = (JassIfElseStatement) statement;
				refusal = refusal(function, returns, branch.getThenStatements(), locals, functionTypes, globalTypes, supertypes);
				if (refusal == null) {
					refusal = refusal(function, returns, branch.getElseStatements(), locals, functionTypes,
							globalTypes, supertypes);
				}
			}
			else if (statement instanceof JassIfElseIfStatement) {
				final JassIfElseIfStatement branch = (JassIfElseIfStatement) statement;
				refusal = refusal(function, returns, branch.getThenStatements(), locals, functionTypes, globalTypes, supertypes);
				if ((refusal == null) && (branch.getElseifTail() != null)) {
					refusal = refusal(function, returns, Collections.singletonList(branch.getElseifTail()), locals,
							functionTypes, globalTypes, supertypes);
				}
			}
			if (refusal != null) {
				return refusal;
			}
		}
		return null;
	}

	/** The statement a line-number wrapper holds. */
	private static JassStatement unwrap(final JassStatement statement) {
		JassStatement inner = statement;
		while (inner instanceof DebuggingJassStatement) {
			inner = ((DebuggingJassStatement) inner).getDelegate();
		}
		return inner;
	}

	/** The type a returned expression has when it is a variable, a function value or a call; null when unknown. */
	private static String typeOf(final JassExpression expression, final Map<String, String> locals,
			final Map<String, String> functionTypes, final Map<String, String> globalTypes) {
		if (expression instanceof ReferenceJassExpression) {
			final String name = ((ReferenceJassExpression) expression).getIdentifier();
			final String local = locals.get(name);
			return local != null ? local : globalTypes.get(name);
		}
		if (expression instanceof ArrayRefJassExpression) {
			final String array = typeOf(((ArrayRefJassExpression) expression).getIdentifierExpression(), locals,
					functionTypes, globalTypes);
			return (array != null) && array.endsWith(ARRAY_SUFFIX)
					? array.substring(0, array.length() - ARRAY_SUFFIX.length())
					: null;
		}
		if (expression instanceof LiteralJassExpression) {
			final JassValue value = ((LiteralJassExpression) expression).getValue();
			if (value instanceof IntegerJassValue) {
				return "integer";
			}
			if (value instanceof RealJassValue) {
				return "real";
			}
			if (value instanceof StringJassValue) {
				return "string";
			}
			if (value instanceof BooleanJassValue) {
				return "boolean";
			}
			return null;
		}
		if (expression instanceof FunctionReferenceJassExpression) {
			return "code";
		}
		if (expression instanceof FunctionCallJassExpression) {
			return functionTypes.get(((FunctionCallJassExpression) expression).getFunctionName());
		}
		return null;
	}

	/**
	 * Whether a value of type value may not be returned from a function that returns returns: the memory-access
	 * signatures of scripts made for Warcraft III 1.26 to 1.28, which 1.29 does not compile and this engine cannot
	 * run: a code returned as an integer, an integer returned as a code, and a whole array returned as a value. The
	 * handle and real conversions that 1.29 also refuses are kept, since maps that use them (integer tables of
	 * handles) run here.
	 */
	static boolean refuses(final String returns, final String value, final Map<String, String> supertypes) {
		if ((value == null) || value.equals(returns)) {
			return false;
		}
		if (value.endsWith(ARRAY_SUFFIX)) {
			return true;
		}
		return ("integer".equals(returns) && "code".equals(value)) || ("code".equals(returns) && "integer".equals(value));
	}
}
