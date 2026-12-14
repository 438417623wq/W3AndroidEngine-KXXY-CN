package com.etheller.warsmash.viewer5.handlers.w3x.simulation.abilities.channel;

import com.etheller.warsmash.units.GameObject;
import com.etheller.warsmash.util.War3ID;
import com.etheller.warsmash.viewer5.handlers.w3x.simulation.CSimulation;
import com.etheller.warsmash.viewer5.handlers.w3x.simulation.CUnit;
import com.etheller.warsmash.viewer5.handlers.w3x.simulation.behaviors.CBehavior;
import com.etheller.warsmash.viewer5.handlers.w3x.simulation.abilities.skills.CAbilityUnitOrPointTargetSpellBase;
import com.etheller.warsmash.viewer5.handlers.w3x.simulation.abilities.targeting.AbilityPointTarget;
import com.etheller.warsmash.viewer5.handlers.w3x.simulation.abilities.targeting.AbilityTarget;
import com.etheller.warsmash.viewer5.handlers.w3x.simulation.util.AbilityTargetCheckReceiver;

/** Channel that targets a unit or a point. */
public class CAbilityChannelUnitOrPointTarget extends CAbilityUnitOrPointTargetSpellBase implements ChannelAbility {
	private final ChannelSpell spell = new ChannelSpell();

	@Override
	public ChannelSpell getChannelSpell() {
		return this.spell;
	}

	public CAbilityChannelUnitOrPointTarget(final int handleId, final War3ID alias) {
		super(handleId, alias);
	}

	// Measured on 1.29: a Channel ability's cast ends at its effect (or when its follow through ends), without the
	// backswing of the caster.
	@Override
	public boolean hasCastBackswing() {
		return false;
	}

	@Override
	protected void innerCheckCanTarget(final CSimulation game, final CUnit unit, final int orderId,
			final AbilityPointTarget target, final AbilityTargetCheckReceiver<AbilityPointTarget> receiver) {
		if (game.getAbilityData().isChannelPointOrderRefused(this.spell.getBaseOrderId())) {
			receiver.orderIdNotAccepted();
			return;
		}
		super.innerCheckCanTarget(game, unit, orderId, target, receiver);
	}

	// Measured on 1.29: a point order given to a unit-or-point Channel is accepted, but the spell is never cast.
	@Override
	public CBehavior begin(final CSimulation game, final CUnit caster, final int playerIndex, final int orderId,
			final boolean autoOrder, final AbilityPointTarget point) {
		return caster.pollNextOrderBehavior(game);
	}

	@Override
	public int getBaseOrderId() {
		return this.spell.getBaseOrderId();
	}

	@Override
	public void populateData(final GameObject worldEditorAbility, final int level) {
		this.spell.populate(worldEditorAbility, level);
		if (!this.spell.isVisible()) {
			setIconShowing(false);
		}
	}

	@Override
	public boolean doEffect(final CSimulation simulation, final CUnit caster, final AbilityTarget target) {
		return this.spell.begin(simulation, caster, this);
	}

	@Override
	public boolean doChannelTick(final CSimulation simulation, final CUnit caster, final AbilityTarget target) {
		return this.spell.tick(simulation, caster, getAlias());
	}

	@Override
	public void doChannelEnd(final CSimulation game, final CUnit unit, final AbilityTarget target,
			final boolean interrupted) {
		this.spell.end(unit, this);
	}

	@Override
	public boolean isUniqueCast() {
		return this.spell.isUniqueCast();
	}

	@Override
	public boolean isPhysical() {
		return this.spell.isPhysical();
	}

	@Override
	public boolean isUniversal() {
		return this.spell.isUniversal();
	}

	@Override
	public boolean isMagic() {
		return !this.spell.isPhysical();
	}
}
