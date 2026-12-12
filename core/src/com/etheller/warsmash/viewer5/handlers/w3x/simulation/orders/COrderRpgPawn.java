package com.etheller.warsmash.viewer5.handlers.w3x.simulation.orders;

import com.etheller.warsmash.viewer5.handlers.w3x.simulation.*;
import com.etheller.warsmash.viewer5.handlers.w3x.simulation.abilities.inventory.CAbilityInventory;
import com.etheller.warsmash.viewer5.handlers.w3x.simulation.behaviors.CBehavior;
import com.etheller.warsmash.viewer5.handlers.w3x.simulation.item.CItemPawn;

/** A proximity-bound pawn carried in the existing drop-at-unit network/replay message. */
public final class COrderRpgPawn extends COrderDropItemAtTargetWidget {
    private final int itemHandle;
    public COrderRpgPawn(final int player, final int inventory, final int item, final int shop) {
        super(player, inventory, OrderIds.dropitem, item, shop, false);
        this.itemHandle = item;
    }

    public static String rejection(final CSimulation game, final CUnit carrier, final CAbilityInventory bag,
            final CItem item, final CUnit shop, final int player) {
        final String error = CItemPawn.rejection(game, carrier, bag, item, shop, player);
        if (error != null) return error;
        final float range = Math.min(COrderRpgShop.reach(shop), game.getGameplayConstants().getPawnItemRange());
        return carrier.canReach(shop, range) ? null : "请靠近商店";
    }

    @Override public boolean isValid(final CSimulation game, final CUnit caster) {
        final CWidget target = getTarget(game), item = game.getWidget(this.itemHandle);
        final Object ability = game.getAbility(getAbilityHandleId());
        final String error = rejection(game, caster, ability instanceof CAbilityInventory ? (CAbilityInventory) ability : null,
                item instanceof CItem ? (CItem) item : null, target instanceof CUnit ? (CUnit) target : null, getPlayerIndex());
        if (error != null) COrderRpgShop.feedback(game, getPlayerIndex(), error);
        return error == null;
    }

    @Override public CBehavior begin(final CSimulation game, final CUnit caster) {
        if (!isValid(game, caster)) return caster.pollNextOrderBehavior(game);
        final CWidget expectedItem = game.getWidget(this.itemHandle), expectedShop = getTarget(game);
        final Object expectedBag = game.getAbility(getAbilityHandleId());
        // Map issued-order triggers run before the final transaction check, as for other shop orders.
        caster.fireOrderEvents(game, new COrderTargetWidget(getPlayerIndex(), getAbilityHandleId(),
                OrderIds.dropitem, getTarget(game).getHandleId(), false));
        if (!isValid(game, caster)) return caster.pollNextOrderBehavior(game);
        if (game.getWidget(this.itemHandle) != expectedItem || getTarget(game) != expectedShop
                || game.getAbility(getAbilityHandleId()) != expectedBag) return caster.pollNextOrderBehavior(game);
        final boolean sold = CItemPawn.pawn(game, caster, (CAbilityInventory) game.getAbility(getAbilityHandleId()),
                (CItem) game.getWidget(this.itemHandle), (CUnit) getTarget(game));
        COrderRpgShop.feedback(game, getPlayerIndex(), sold ? "出售成功" : "物品已被地图处理");
        return caster.pollNextOrderBehavior(game);
    }
}
