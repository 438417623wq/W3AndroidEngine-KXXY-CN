package com.etheller.warsmash.viewer5.handlers.w3x.ui.dialog;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.util.ArrayList;
import java.util.List;

import org.junit.jupiter.api.Test;

import com.etheller.interpreter.ast.scope.GlobalScope;
import com.etheller.interpreter.ast.scope.TriggerExecutionScope;
import com.etheller.interpreter.ast.scope.trigger.Trigger;
import com.etheller.warsmash.parsers.jass.scope.CommonTriggerExecutionScope;
import com.etheller.warsmash.viewer5.handlers.w3x.simulation.config.War3MapConfigPlayer;
import com.etheller.warsmash.viewer5.handlers.w3x.simulation.trigger.JassGameEventsWar3;

/**
 * A click's triggers run while the click is handed out, and a map's dialog handler often registers the next dialog's
 * events or removes its own (Footmen Frenzy's game type dialog): the click goes to the triggers registered when it
 * came, without failing.
 */
class CScriptDialogClickTest {
	private static final class RecordingTrigger extends Trigger {
		private final String name;
		private final List<String> fired;
		private Runnable onFire;

		RecordingTrigger(final String name, final List<String> fired) {
			this.name = name;
			this.fired = fired;
		}

		@Override
		public void fire(final GlobalScope globalScope, final TriggerExecutionScope evaluateScope,
				final TriggerExecutionScope executeScope) {
			this.fired.add(this.name);
			if (this.onFire != null) {
				this.onFire.run();
			}
		}
	}

	@Test
	void dialogClickTriggersMayRegisterEventsOnTheDialog() {
		final CScriptDialog dialog = new CScriptDialog(new GlobalScope(), null, null);
		final CScriptDialogButton button = new CScriptDialogButton(null, null, "Normal", 0);
		final List<String> fired = new ArrayList<>();
		final RecordingTrigger first = new RecordingTrigger("first", fired);
		final RecordingTrigger second = new RecordingTrigger("second", fired);
		final RecordingTrigger later = new RecordingTrigger("later", fired);
		dialog.addEvent(first);
		dialog.addEvent(second);
		first.onFire = () -> dialog.addEvent(later);
		button.click(dialog, null);
		assertEquals(List.of("first", "second"), fired);
		fired.clear();
		first.onFire = null;
		dialog.onButtonClick(button, null);
		assertEquals(List.of("first", "second", "later"), fired);
	}

	@Test
	void bothEventsUseThePlayerWhoIssuedEachClick() {
		final CScriptDialog dialog = new CScriptDialog(new GlobalScope(), null, null);
		final CScriptDialogButton button = new CScriptDialogButton(null, null, "Resource", 0);
		final List<Integer> senders = new ArrayList<>();
		final List<JassGameEventsWar3> events = new ArrayList<>();
		final Trigger capture = new Trigger() {
			@Override
			public void fire(final GlobalScope globals, final TriggerExecutionScope evaluate, final TriggerExecutionScope execute) {
				final CommonTriggerExecutionScope scope = CommonTriggerExecutionScope.of(execute);
				assertEquals(dialog, scope.getClickedDialog());
				assertEquals(button, scope.getClickedButton());
				senders.add(scope.getTriggeringPlayer().getId());
				events.add(scope.getTriggerEventId());
			}
		};
		button.addEvent(capture);
		dialog.addEvent(capture);
		button.click(dialog, new War3MapConfigPlayer(1, 16));
		button.click(dialog, new War3MapConfigPlayer(0, 16));
		assertEquals(List.of(1, 1, 0, 0), senders);
		assertEquals(List.of(JassGameEventsWar3.EVENT_DIALOG_BUTTON_CLICK, JassGameEventsWar3.EVENT_DIALOG_CLICK,
				JassGameEventsWar3.EVENT_DIALOG_BUTTON_CLICK, JassGameEventsWar3.EVENT_DIALOG_CLICK), events);
	}

	@Test
	void buttonClickTriggersMayRemoveTheirEvents() {
		final CScriptDialog dialog = new CScriptDialog(new GlobalScope(), null, null);
		final CScriptDialogButton button = new CScriptDialogButton(null, null, "Normal", 0);
		final List<String> fired = new ArrayList<>();
		final RecordingTrigger first = new RecordingTrigger("first", fired);
		final RecordingTrigger second = new RecordingTrigger("second", fired);
		final var registration = button.addEvent(first);
		button.addEvent(second);
		first.onFire = registration::remove;
		button.click(dialog, null);
		assertEquals(List.of("first", "second"), fired);
		fired.clear();
		button.click(dialog, null);
		assertEquals(List.of("second"), fired);
	}
}
