package com.etheller.warsmash.viewer5.handlers.w3x.simulation.abilities.item;

import com.etheller.warsmash.units.GameObject;
import com.etheller.warsmash.util.War3ID;
import com.etheller.warsmash.viewer5.handlers.w3x.simulation.CSimulation;
import com.etheller.warsmash.viewer5.handlers.w3x.simulation.CUnit;
import com.etheller.warsmash.viewer5.handlers.w3x.simulation.abilities.CAbilityCategory;
import com.etheller.warsmash.viewer5.handlers.w3x.simulation.abilities.hero.CAbilityHero;
import com.etheller.warsmash.viewer5.handlers.w3x.simulation.abilities.targeting.AbilityTarget;
import com.etheller.warsmash.viewer5.handlers.w3x.simulation.abilities.types.definitions.impl.AbilityFields;
import com.etheller.warsmash.viewer5.handlers.w3x.simulation.orders.OrderIds;
import com.etheller.warsmash.viewer5.handlers.w3x.simulation.trigger.enumtypes.CEffectType;

/**
 * Tomes of Strength, Agility, Intelligence and of all three: permanent attributes for the user, at once. The mana cost
 * and cooldown of the ability data apply, and the use fires the spell events of an instant spell, all in the same
 * moment; maps build item actives on these (DotA's Shiva's Guard is an Agility tome giving nothing, run from its spell
 * effect event).
 */
public class CAbilityItemPermanentStatGain extends AbstractCAbilityItemInstantUse {
	private int strength;
	private int agility;
	private int intelligence;

	public CAbilityItemPermanentStatGain(final int handleId, final War3ID alias) {
		super(handleId, alias);
	}

	@Override
	public void populateData(final GameObject worldEditorAbility, final int level) {
		this.strength = worldEditorAbility.getFieldAsInteger(AbilityFields.DATA_C + level, 0);
		this.agility = worldEditorAbility.getFieldAsInteger(AbilityFields.DATA_A + level, 0);
		this.intelligence = worldEditorAbility.getFieldAsInteger(AbilityFields.DATA_B + level, 0);
	}

	@Override
	protected boolean usesItemCastWhenOwn() {
		return true;
	}

	@Override
	public int getBaseOrderId() {
		return OrderIds.itemstatgain;
	}

	@Override
	public boolean checkBeforeQueue(final CSimulation game, final CUnit caster, final int playerIndex,
			final int orderId, final boolean autoOrder, final AbilityTarget target) {
		if (orderId != OrderIds.itemstatgain) {
			return true;
		}
		useNow(game, caster, () -> {
			final CAbilityHero heroData = caster.getHeroData();
			if (heroData != null) {
				heroData.addStrengthBase(game, caster, this.strength);
				heroData.addAgilityBase(game, caster, this.agility);
				heroData.addIntelligenceBase(game, caster, this.intelligence);
			}
			game.createTemporarySpellEffectOnUnit(caster, getAlias(), CEffectType.TARGET);
		});
		return false;
	}

	@Override
	public boolean isMagic() {
		return false;
	}

	@Override
	public CAbilityCategory getAbilityCategory() {
		return CAbilityCategory.ITEM;
	}
}
