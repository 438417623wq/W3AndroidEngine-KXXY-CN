package com.etheller.warsmash.viewer5.handlers.w3x.simulation.players;

import com.etheller.interpreter.ast.scope.GlobalScope;
import com.etheller.interpreter.ast.scope.TriggerExecutionScope;
import com.etheller.interpreter.ast.scope.trigger.Trigger;
import com.etheller.warsmash.parsers.jass.scope.CommonTriggerExecutionScope;
import com.etheller.warsmash.viewer5.handlers.w3x.simulation.trigger.JassGameEventsWar3;

/** Platform button listeners also receive clicks consumed by script frames. */
public final class CPlayerMouseButtonEvent extends CPlayerEvent {
	private final int button;

	public CPlayerMouseButtonEvent(final GlobalScope globals, final CPlayer player, final Trigger trigger,
			final int button, final boolean down) {
		super(globals, player, trigger, down ? JassGameEventsWar3.EVENT_PLAYER_MOUSE_DOWN
				: JassGameEventsWar3.EVENT_PLAYER_MOUSE_UP, null);
		this.button = button;
	}

	@Override
	public void fire(final CPlayer player, final TriggerExecutionScope scope) {
		if (scope instanceof CommonTriggerExecutionScope && ((CommonTriggerExecutionScope) scope).getMouseButton() == this.button) {
			super.fire(player, scope);
		}
	}
}
