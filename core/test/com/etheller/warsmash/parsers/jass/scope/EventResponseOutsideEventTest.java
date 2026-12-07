package com.etheller.warsmash.parsers.jass.scope;

import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;

import org.junit.jupiter.api.Test;

import com.etheller.interpreter.ast.scope.TriggerExecutionScope;
import com.etheller.interpreter.ast.scope.trigger.Trigger;

/**
 * A script thread that no event started (the map's main, config, ExecuteFunc) has a plain scope; a script that reads an
 * event response there, such as GetTriggerPlayer in an init function, gets the null response and goes on.
 */
class EventResponseOutsideEventTest {
	@Test
	void plainScopeReadsAsEmptyEventScope() {
		final CommonTriggerExecutionScope scope = CommonTriggerExecutionScope.of(TriggerExecutionScope.EMPTY);
		assertNotNull(scope);
		assertNull(scope.getTriggeringPlayer());
		assertNull(scope.getTriggeringUnit());
		assertNull(scope.getEnumPlayer());
	}

	@Test
	void eventScopeIsUsedAsIs() {
		final CommonTriggerExecutionScope event = new CommonTriggerExecutionScope((Trigger) null);
		assertSame(event, CommonTriggerExecutionScope.of(event));
	}

	@Test
	void missingScopeReadsAsEmptyEventScope() {
		assertNull(CommonTriggerExecutionScope.of(null).getTriggeringPlayer());
	}
}
