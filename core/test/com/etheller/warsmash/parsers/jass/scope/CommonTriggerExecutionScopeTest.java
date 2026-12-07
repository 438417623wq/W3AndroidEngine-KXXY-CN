package com.etheller.warsmash.parsers.jass.scope;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;

import org.junit.jupiter.api.Test;

import com.etheller.warsmash.util.War3ID;
import com.etheller.warsmash.viewer5.handlers.w3x.simulation.CUnit;
import com.etheller.warsmash.viewer5.handlers.w3x.simulation.abilities.targeting.AbilityPointTarget;
import com.etheller.warsmash.viewer5.handlers.w3x.simulation.trigger.JassGameEventsWar3;

class CommonTriggerExecutionScopeTest {
	@Test
	void aGroupCallbackAndAFilterOfASpellEventStillSeeWhatTheSpellSays() {
		final War3ID ability = War3ID.fromString("A0EY");
		final AbilityPointTarget point = new AbilityPointTarget(10f, 20f);
		final CommonTriggerExecutionScope spell = CommonTriggerExecutionScope.unitSpellPointScope(
				JassGameEventsWar3.EVENT_PLAYER_UNIT_SPELL_EFFECT, null, null, null, point, ability);
		final CommonTriggerExecutionScope callback = CommonTriggerExecutionScope.enumScope(spell, (CUnit) null);
		assertEquals(ability.getValue(), callback.getSpellAbilityId().getValue());
		assertSame(point, callback.getSpellTargetPoint());
		final CommonTriggerExecutionScope filter = CommonTriggerExecutionScope.filterScope(spell, (CUnit) null);
		assertEquals(ability.getValue(), filter.getSpellAbilityId().getValue());
		assertSame(point, filter.getSpellTargetPoint());
	}
}
