package com.etheller.interpreter.ast.type;

import com.etheller.interpreter.ast.scope.Scope;
import com.etheller.interpreter.ast.value.JassType;

public interface JassTypeToken {
	JassType resolve(Scope globalScope);

	/** The name the script wrote for the type ("integer", "unit array"), or null when it is not known without a scope. */
	default String typeName() {
		return null;
	}
}
