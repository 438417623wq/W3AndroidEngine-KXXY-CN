package com.etheller.warsmash.viewer5.handlers.w3x.simulation.abilities.skills.item;

import com.etheller.warsmash.units.GameObject;
import com.etheller.warsmash.util.War3ID;
import com.etheller.warsmash.viewer5.handlers.w3x.simulation.CSimulation;
import com.etheller.warsmash.viewer5.handlers.w3x.simulation.CUnit;
import com.etheller.warsmash.viewer5.handlers.w3x.simulation.abilities.skills.CAbilityTargetSpellBase;
import com.etheller.warsmash.viewer5.handlers.w3x.simulation.abilities.skills.util.CIllusions;
import com.etheller.warsmash.viewer5.handlers.w3x.simulation.abilities.targeting.AbilityTarget;
import com.etheller.warsmash.viewer5.handlers.w3x.simulation.abilities.targeting.AbilityTargetVisitor;
import com.etheller.warsmash.viewer5.handlers.w3x.simulation.abilities.types.definitions.impl.AbilityFields;
import com.etheller.warsmash.viewer5.handlers.w3x.simulation.abilities.types.definitions.impl.AbstractCAbilityTypeDefinition;
import com.etheller.warsmash.viewer5.handlers.w3x.simulation.orders.OrderIds;
import com.etheller.warsmash.viewer5.handlers.w3x.simulation.trigger.enumtypes.CEffectType;

/**
 * Wand of Illusion: creates one illusion of the target unit for the caster's player beside it.
 */
public class CAbilityWandOfIllusion extends CAbilityTargetSpellBase {
	private static final float RADIUS = 200;
	private static final float CELL = 32;
	private float damageDealtFactor;
	private float damageTakenFactor;
	private War3ID buffId;

	public CAbilityWandOfIllusion(final int handleId, final War3ID alias) {
		super(handleId, alias);
	}

	@Override
	public int getBaseOrderId() {
		return OrderIds.wandOfIllusion;
	}

	@Override
	public void populateData(final GameObject worldEditorAbility, final int level) {
		this.damageDealtFactor = worldEditorAbility.getFieldAsFloat(AbilityFields.DATA_A + level, 0);
		this.damageTakenFactor = worldEditorAbility.getFieldAsFloat(AbilityFields.DATA_B + level, 0);
		this.buffId = AbstractCAbilityTypeDefinition.getBuffId(worldEditorAbility, level);
	}

	@Override
	public boolean doEffect(final CSimulation simulation, final CUnit caster, final AbilityTarget target) {
		final CUnit targetUnit = target.visit(AbilityTargetVisitor.UNIT);
		if (targetUnit == null) {
			return false;
		}
		final double angle = StrictMath.toRadians(targetUnit.getFacing());
		final float x = cellCentre(targetUnit.getX() + (float) (StrictMath.cos(angle) * RADIUS));
		final float y = cellCentre(targetUnit.getY() + (float) (StrictMath.sin(angle) * RADIUS));
		final CUnit image = CIllusions.create(simulation, targetUnit, caster.getPlayerIndex(), x, y,
				targetUnit.getFacing(), this.damageDealtFactor, this.damageTakenFactor,
				getDurationForTarget(targetUnit), this.buffId);
		if (image != null) {
			// Measured: the copy never stands on the cell ahead of the target nor on the eight round it; it takes the
			// first free cell of the placement spiral outside them, which is one cell west and two south of that cell
			// where nothing else is in the way.
			// When no cell of the spiral is free the copy stays where its creation put it.
			final float[] free = image.findFreePointBeyond(x, y, simulation, 1);
			if (free != null) {
				image.setPointAndCheckUnstuck(free[0], free[1], simulation);
			}
			simulation.createTemporarySpellEffectOnUnit(image, getAlias(), CEffectType.TARGET);
		}
		return false;
	}

	private static float cellCentre(final float value) {
		return ((float) StrictMath.floor(value / CELL) * CELL) + (CELL / 2);
	}
}
