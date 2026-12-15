package com.etheller.warsmash.viewer5.handlers.w3x.simulation.players;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;

import java.util.ArrayList;
import java.util.EnumMap;
import java.util.List;

import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;

import com.etheller.interpreter.ast.scope.GlobalScope;
import com.etheller.interpreter.ast.scope.trigger.Trigger;
import com.etheller.interpreter.ast.scope.trigger.TriggerBooleanExpression;
import com.etheller.warsmash.parsers.jass.scope.CommonTriggerExecutionScope;
import com.etheller.warsmash.testing.TestObjects;
import com.etheller.warsmash.viewer5.handlers.w3x.simulation.CItem;
import com.etheller.warsmash.viewer5.handlers.w3x.simulation.CUnit;
import com.etheller.warsmash.viewer5.handlers.w3x.simulation.trigger.JassGameEventsWar3;

class CPlayerEventMutationTest {
	// The three dispatch paths named by the December 7 crash report.
	enum Event {
		ATTACKED(JassGameEventsWar3.EVENT_PLAYER_UNIT_ATTACKED),
		SELECTED(JassGameEventsWar3.EVENT_PLAYER_UNIT_SELECTED),
		PICKUP(JassGameEventsWar3.EVENT_PLAYER_UNIT_PICKUP_ITEM);

		final JassGameEventsWar3 type;

		Event(final JassGameEventsWar3 type) {
			this.type = type;
		}
	}

	private final GlobalScope globals = new GlobalScope();
	private final CPlayer player = TestObjects.allocate(CPlayer.class);
	private final CUnit unit = TestObjects.allocate(CUnit.class);
	private final CUnit attacker = TestObjects.allocate(CUnit.class);
	private final CItem item = TestObjects.allocate(CItem.class);
	private final List<String> calls = new ArrayList<>();

	CPlayerEventMutationTest() {
		TestObjects.set(this.player, "eventTypeToEvents",
				new EnumMap<JassGameEventsWar3, List<CPlayerEvent>>(JassGameEventsWar3.class));
	}

	private Trigger listen(final Event event, final String name, final TriggerBooleanExpression filter) {
		final Trigger trigger = new Trigger();
		trigger.addAction((arguments, globalScope, triggerScope) -> {
			final CommonTriggerExecutionScope scope = (CommonTriggerExecutionScope) triggerScope;
			assertEquals(event.type, scope.getTriggerEventId());
			assertSame(this.unit, scope.getTriggeringUnit());
			this.calls.add(name);
			return null;
		});
		this.player.addUnitEvent(this.globals, trigger, event.type, filter);
		return trigger;
	}

	private void fire(final Event event) {
		switch (event) {
		case ATTACKED:
			this.player.fireUnitAttackedEvents(this.unit, this.attacker);
			break;
		case SELECTED:
			this.player.fireSimpleUnitEvents(this.unit, event.type, null);
			break;
		case PICKUP:
			this.player.firePickUpItemEvents(this.unit, this.item, null);
			break;
		}
	}

	@ParameterizedTest
	@EnumSource(Event.class)
	void selfDestructionDoesNotCrashOrSkipTheFollowingTrigger(final Event event) {
		final Trigger first = listen(event, "first", null);
		first.addAction((arguments, globalScope, scope) -> {
			first.destroy();
			return null;
		});
		listen(event, "second", null);
		listen(event, "third", null);
		fire(event);
		assertEquals(List.of("first", "second", "third"), this.calls);
		this.calls.clear();
		fire(event);
		assertEquals(List.of("second", "third"), this.calls);
	}

	@ParameterizedTest
	@EnumSource(Event.class)
	void registrationFromAFilterStartsWithTheNextDispatch(final Event event) {
		final boolean[] registered = { false };
		listen(event, "first", (globalScope, scope) -> {
			if (!registered[0]) {
				registered[0] = true;
				listen(event, "added", null);
			}
			return true;
		});
		listen(event, "second", null);
		fire(event);
		assertEquals(List.of("first", "second"), this.calls);
		this.calls.clear();
		fire(event);
		assertEquals(List.of("first", "second", "added"), this.calls);
	}

	@ParameterizedTest
	@EnumSource(Event.class)
	void nestedDispatchSeesNewRegistrationsWithoutChangingTheOuterDispatch(final Event event) {
		final boolean[] nested = { false };
		final Trigger first = listen(event, "first", null);
		first.addAction((arguments, globalScope, scope) -> {
			if (!nested[0]) {
				nested[0] = true;
				listen(event, "added", null);
				fire(event);
			}
			return null;
		});
		listen(event, "second", null);
		fire(event);
		assertEquals(List.of("first", "first", "second", "added", "second"), this.calls);
	}
}
