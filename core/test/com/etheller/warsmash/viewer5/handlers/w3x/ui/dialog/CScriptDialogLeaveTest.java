package com.etheller.warsmash.viewer5.handlers.w3x.ui.dialog;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.lang.reflect.Proxy;
import java.util.ArrayList;
import java.util.List;

import org.junit.jupiter.api.Test;

import com.etheller.interpreter.ast.scope.GlobalScope;
import com.etheller.interpreter.ast.scope.TriggerExecutionScope;
import com.etheller.interpreter.ast.scope.trigger.Trigger;
import com.etheller.warsmash.parsers.jass.scope.CommonTriggerExecutionScope;
import com.etheller.warsmash.viewer5.handlers.w3x.simulation.players.CPlayerJass;

/**
 * A dialog button's click is a player command every machine of a network game applies: the map's triggers run on all
 * of them, but the quit button leaves the game on the machine of the player who clicked only.
 */
class CScriptDialogLeaveTest {
	private static CPlayerJass player(final int id) {
		return (CPlayerJass) Proxy.newProxyInstance(CPlayerJass.class.getClassLoader(),
				new Class<?>[] { CPlayerJass.class }, (proxy, method, args) -> {
					if (method.getName().equals("getId")) {
						return id;
					}
					if (method.getName().equals("hashCode")) {
						return id;
					}
					if (method.getName().equals("equals")) {
						return proxy == args[0];
					}
					throw new UnsupportedOperationException(method.getName());
				});
	}

	private static final class Recording extends Trigger {
		private final List<TriggerExecutionScope> scopes = new ArrayList<>();

		@Override
		public void fire(final GlobalScope globalScope, final TriggerExecutionScope evaluateScope,
				final TriggerExecutionScope executeScope) {
			this.scopes.add(executeScope);
		}
	}

	@Test
	void quitButtonLeavesOnlyWhereItWasClicked() {
		final CScriptDialog dialog = new CScriptDialog(new GlobalScope(), null, null);
		final CScriptDialogButton quit = new CScriptDialogButton(null, null, "Quit Game", 0);
		final int[] left = new int[1];
		quit.setQuitAction(true, () -> left[0]++);
		final CPlayerJass host = player(0);
		final CPlayerJass guest = player(1);

		// the host's click, on the guest's machine: the host leaves, the guest goes on
		quit.click(dialog, host, false);
		assertEquals(0, left[0]);
		// the host's click, on the host's own machine
		quit.click(dialog, host, true);
		assertEquals(1, left[0]);
		// the guest's click, on the host's machine
		quit.click(dialog, guest, false);
		assertEquals(1, left[0]);
	}

	@Test
	void theMapsTriggersRunOnEveryMachineAndNameTheClickingPlayer() {
		final CScriptDialog dialog = new CScriptDialog(new GlobalScope(), null, null);
		final CScriptDialogButton quit = new CScriptDialogButton(null, null, "Quit Game", 0);
		quit.setQuitAction(true, () -> {
		});
		final Recording onButton = new Recording();
		final Recording onDialog = new Recording();
		quit.addEvent(onButton);
		dialog.addEvent(onDialog);
		final CPlayerJass host = player(0);

		quit.click(dialog, host, false);
		assertEquals(1, onButton.scopes.size());
		assertEquals(1, onDialog.scopes.size());
		for (final TriggerExecutionScope scope : List.of(onButton.scopes.get(0), onDialog.scopes.get(0))) {
			final CommonTriggerExecutionScope common = CommonTriggerExecutionScope.of(scope);
			assertSame(host, common.getTriggeringPlayer());
			assertSame(quit, common.getClickedButton());
			assertSame(dialog, common.getClickedDialog());
		}
	}

	@Test
	void aClickOfAnotherPlayerLeavesTheDialogOpenHere() {
		final CScriptDialog dialog = new CScriptDialog(new GlobalScope(), null, null);
		final CScriptDialogButton button = new CScriptDialogButton(null, null, "Continue", 0);
		dialog.setVisible(true);
		button.click(dialog, player(1), false);
		assertTrue(dialog.isVisible());
		button.click(dialog, player(0), true);
		assertFalse(dialog.isVisible());
	}

	@Test
	void scriptsThatLeaveTellWhoseClickRunsThem() {
		final CScriptDialog dialog = new CScriptDialog(new GlobalScope(), null, null);
		final CScriptDialogButton button = new CScriptDialogButton(null, null, "Quit Mission", 0);
		final Recording action = new Recording();
		button.addEvent(action);
		button.click(dialog, player(1), false);
		final CommonTriggerExecutionScope scope = CommonTriggerExecutionScope.of(action.scopes.get(0));
		// local player 0: the click was another player's
		assertTrue(scope.isDialogClickOfOtherPlayer(0));
		// local player 1: it was this machine's own
		assertFalse(scope.isDialogClickOfOtherPlayer(1));
		// a script outside any click
		assertFalse(CommonTriggerExecutionScope.of(null).isDialogClickOfOtherPlayer(0));
	}
}
