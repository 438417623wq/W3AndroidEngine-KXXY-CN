package com.etheller.warsmash.viewer5.handlers.w3x.simulation.behaviors.inventory;

import com.etheller.warsmash.viewer5.handlers.w3x.simulation.CItem;
import com.etheller.warsmash.viewer5.handlers.w3x.simulation.CSimulation;
import com.etheller.warsmash.viewer5.handlers.w3x.simulation.CUnit;
import com.etheller.warsmash.viewer5.handlers.w3x.simulation.abilities.inventory.CAbilityInventory;
import com.etheller.warsmash.viewer5.handlers.w3x.simulation.abilities.item.shop.CAbilityShopPurhaseItem;
import com.etheller.warsmash.viewer5.handlers.w3x.simulation.abilities.targeting.AbilityTargetStillAliveVisitor;
import com.etheller.warsmash.viewer5.handlers.w3x.simulation.behaviors.CAbstractRangedBehavior;
import com.etheller.warsmash.viewer5.handlers.w3x.simulation.behaviors.CBehavior;
import com.etheller.warsmash.viewer5.handlers.w3x.simulation.behaviors.CBehaviorCategory;
import com.etheller.warsmash.viewer5.handlers.w3x.simulation.orders.OrderIds;

public class CBehaviorGiveItemToHero extends CAbstractRangedBehavior {
	private final CAbilityInventory inventory;
	private CItem targetItem;
	private CUnit targetHero;

	public CBehaviorGiveItemToHero(final CUnit unit, final CAbilityInventory inventory) {
		super(unit);
		this.inventory = inventory;
	}

	public CBehavior reset(final CSimulation game, final CItem targetItem, final CUnit targetHero) {
		this.targetItem = targetItem;
		this.targetHero = targetHero;
		return innerReset(game, targetHero);
	}

	@Override
	public boolean isWithinRange(final CSimulation simulation) {
		if (receivesItems(simulation)) {
			// Measured on 1.29: the hand-over counts from the centers and needs the distance below the range.
			return distanceBetweenCenters() < simulation.getGameplayConstants().getGiveItemRange();
		}
		if (this.targetHero.getFirstAbilityOfType(CAbilityShopPurhaseItem.class) != null) {
			return this.unit.canReach(this.target, simulation.getGameplayConstants().getPawnItemRange());
		}
		// Measured on 1.29: a unit without an inventory or a shop gets the item dropped at its feet, from the drop range.
		return distanceBetweenCenters() <= simulation.getGameplayConstants().getDropItemRange();
	}

	private boolean receivesItems(final CSimulation simulation) {
		final CAbilityInventory targetInventory = this.targetHero.getInventoryData();
		return (targetInventory != null) && targetInventory.isCanGetItems()
				&& targetInventory.isRequirementsMet(simulation, this.targetHero);
	}

	private double distanceBetweenCenters() {
		final double dx = this.target.getX() - this.unit.getX();
		final double dy = this.target.getY() - this.unit.getY();
		return StrictMath.sqrt((dx * dx) + (dy * dy));
	}

	@Override
	public void endMove(final CSimulation game, final boolean interrupted) {
	}

	@Override
	public void begin(final CSimulation game) {
	}

	@Override
	public void end(final CSimulation game, final boolean interrupted) {
	}

	@Override
	public int getHighlightOrderId() {
		return OrderIds.dropitem;
	}

	@Override
	protected CBehavior update(final CSimulation simulation, final boolean withinFacingWindow) {
		if (receivesItems(simulation)) {
			// Measured on 1.29: the item keeps the position it had, it does not move to the new holder.
			this.inventory.dropItem(simulation, this.unit, this.targetItem, this.targetItem.getX(),
					this.targetItem.getY(), true);
			this.targetHero.getInventoryData().giveItem(simulation, this.targetHero, this.targetItem, false);
		}
		else {
			final CAbilityShopPurhaseItem shopPurchaseItemAbility = this.targetHero
					.getFirstAbilityOfType(CAbilityShopPurhaseItem.class);
			if (shopPurchaseItemAbility != null) {
				com.etheller.warsmash.viewer5.handlers.w3x.simulation.item.CItemPawn.pawn(
						simulation, this.unit, this.inventory, this.targetItem, this.targetHero);
			}
			else {
				this.inventory.dropItem(simulation, this.unit, this.targetItem, this.target.getX(),
						this.target.getY(), true);
			}
		}
		return this.unit.pollNextOrderBehavior(simulation);
	}

	@Override
	protected CBehavior updateOnInvalidTarget(final CSimulation simulation) {
		return this.unit.pollNextOrderBehavior(simulation);
	}

	@Override
	protected boolean checkTargetStillValid(final CSimulation simulation) {
		return this.inventory.getSlot(this.targetItem) >= 0 && !this.targetItem.isRemoved()
				&& this.target.visit(AbilityTargetStillAliveVisitor.INSTANCE);
	}

	@Override
	protected void resetBeforeMoving(final CSimulation simulation) {

	}

	@Override
	public boolean interruptable() {
		return true;
	}

	@Override
	public CBehaviorCategory getBehaviorCategory() {
		return CBehaviorCategory.MOVEMENT;
	}

}
