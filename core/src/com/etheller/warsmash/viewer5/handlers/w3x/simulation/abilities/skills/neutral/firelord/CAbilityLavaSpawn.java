package com.etheller.warsmash.viewer5.handlers.w3x.simulation.abilities.skills.neutral.firelord;

import com.etheller.warsmash.units.GameObject;
import com.etheller.warsmash.util.War3ID;
import com.etheller.warsmash.viewer5.handlers.w3x.simulation.CSimulation;
import com.etheller.warsmash.viewer5.handlers.w3x.simulation.CUnit;
import com.etheller.warsmash.viewer5.handlers.w3x.simulation.CUnitClassification;
import com.etheller.warsmash.viewer5.handlers.w3x.simulation.abilities.skills.CAbilityNoTargetSpellBase;
import com.etheller.warsmash.viewer5.handlers.w3x.simulation.abilities.targeting.AbilityTarget;
import com.etheller.warsmash.viewer5.handlers.w3x.simulation.abilities.types.definitions.impl.AbilityFields;
import com.etheller.warsmash.viewer5.handlers.w3x.simulation.abilities.types.definitions.impl.AbstractCAbilityTypeDefinition;
import com.etheller.warsmash.viewer5.handlers.w3x.simulation.orders.OrderIds;
import com.etheller.warsmash.viewer5.handlers.w3x.simulation.trigger.enumtypes.CEffectType;

/**
 * Summon Lava Spawn: a Lava Spawn stands in front of the caster. Measured on 1.29: once it has hit its enemies often
 * enough it splits in two (see {@link CBuffLavaSpawn}).
 */
public class CAbilityLavaSpawn extends CAbilityNoTargetSpellBase {
	private War3ID summonUnitId;
	private War3ID buffId;
	private float areaOfEffect;
	private float splitDelay;
	private int splitAttackCount;
	private float maxLifeFactor;
	private float lifeSplitBonus;
	private int generationCount;

	public CAbilityLavaSpawn(final int handleId, final War3ID alias) {
		super(handleId, alias);
	}

	@Override
	public int getBaseOrderId() {
		return OrderIds.lavamonster;
	}

	@Override
	public void populateData(final GameObject worldEditorAbility, final int level) {
		final String unitType = worldEditorAbility.getFieldAsString(AbilityFields.UNIT_ID + level, 0);
		this.summonUnitId = unitType.length() == 4 ? War3ID.fromString(unitType) : War3ID.NONE;
		this.buffId = AbstractCAbilityTypeDefinition.getBuffId(worldEditorAbility, level);
		this.areaOfEffect = worldEditorAbility.getFieldAsFloat(AbilityFields.AREA_OF_EFFECT + level, 0);
		this.splitDelay = worldEditorAbility.getFieldAsFloat(AbilityFields.DATA_B + level, 0);
		this.splitAttackCount = worldEditorAbility.getFieldAsInteger(AbilityFields.DATA_C + level, 0);
		this.maxLifeFactor = worldEditorAbility.getFieldAsFloat(AbilityFields.DATA_D + level, 0);
		this.lifeSplitBonus = worldEditorAbility.getFieldAsFloat(AbilityFields.DATA_E + level, 0);
		this.generationCount = worldEditorAbility.getFieldAsInteger(AbilityFields.DATA_F + level, 0);
	}

	@Override
	public boolean doEffect(final CSimulation simulation, final CUnit caster, final AbilityTarget target) {
		final float facing = caster.getFacing();
		final float facingRad = (float) StrictMath.toRadians(facing);
		final float x = caster.getX() + ((float) StrictMath.cos(facingRad) * this.areaOfEffect);
		final float y = caster.getY() + ((float) StrictMath.sin(facingRad) * this.areaOfEffect);
		final CUnit spawn = simulation.createUnitSimple(this.summonUnitId, caster.getPlayerIndex(), x, y, facing);
		if (spawn == null) {
			return false;
		}
		spawn.addClassification(CUnitClassification.SUMMONED);
		simulation.unitSummoned(caster, spawn);
		spawn.add(simulation, new CBuffLavaSpawn(simulation.getHandleIdAllocator().createId(), this.buffId, caster,
				getDuration(), this.splitDelay, this.splitAttackCount, this.maxLifeFactor, this.lifeSplitBonus,
				this.generationCount, 1));
		simulation.createTemporarySpellEffectOnUnit(spawn, getAlias(), CEffectType.TARGET);
		return false;
	}
}
