package com.etheller.warsmash.viewer5.handlers.w3x.simulation.item;

import com.etheller.warsmash.viewer5.handlers.w3x.simulation.*;
import com.etheller.warsmash.viewer5.handlers.w3x.simulation.abilities.inventory.CAbilityInventory;
import com.etheller.warsmash.viewer5.handlers.w3x.simulation.abilities.item.shop.CAbilityShopPurhaseItem;
import com.etheller.warsmash.viewer5.handlers.w3x.simulation.orders.OrderIds;
import com.etheller.warsmash.viewer5.handlers.w3x.simulation.players.CPlayer;
import com.etheller.warsmash.viewer5.handlers.w3x.simulation.util.*;

/** The native pawn transaction, shared by world hand-over and the RPG shop. */
public final class CItemPawn {
    private CItemPawn() { }

    public static boolean accepts(final CSimulation game, final CUnit shop) {
        if (shop == null) return false;
        final CAbilityShopPurhaseItem ability = shop.getFirstAbilityOfType(CAbilityShopPurhaseItem.class);
        final CAbilityInventory bag = shop.getInventoryData();
        // Native hand-over gives to an enabled receiving inventory before considering pawn.
        return ability != null && !ability.isDisabled() && !ability.isClickDisabled()
                && (bag == null || !bag.isCanGetItems() || !bag.isRequirementsMet(game, shop));
    }

    public static String rejection(final CSimulation game, final CUnit carrier, final CAbilityInventory bag,
            final CItem item, final CUnit shop, final int player) {
        if (carrier == null || carrier.isDead() || carrier.isHidden() || carrier.isRemovedFromGame()
                || carrier.getPlayerIndex() != player) return "出售单位已不可用";
        if (shop == null || shop == carrier || shop.isDead() || shop.isHidden() || shop.isRemovedFromGame()
                || !shop.isVisible(game, player)) return "商店已不可用";
        if (!accepts(game, shop)) return "该商店不收购物品";
        if (bag == null || !carrier.getAbilities().contains(bag) || item == null || item.isRemoved()
                || item.isDead() || bag.getSlot(item) < 0 || item.isPawnInProgress()) return "物品已不在背包中";
        if (bag.isDisabled() || !bag.isRequirementsMet(game, carrier)) return CommandStringErrorKeys.THIS_UNIT_HAS_A_DISABLED_INVENTORY;
        if (!item.isPawnable()) return CommandStringErrorKeys.ITEM_CANNOT_BE_PAWNED;
        final ExternStringMsgAbilityActivationReceiver use = new ExternStringMsgAbilityActivationReceiver();
        bag.checkCanUse(game, carrier, player, OrderIds.dropitem, false, use);
        if (!use.isUseOk()) return use.getExternStringKey();
        final ExternStringMsgTargetCheckReceiver<CWidget> target = new ExternStringMsgTargetCheckReceiver<>();
        bag.checkCanTarget(game, carrier, player, OrderIds.dropitem, false, shop, target);
        return target.getTarget() == null ? "无法向此商店出售物品" : null;
    }

    public static boolean pawn(final CSimulation game, final CUnit carrier, final CAbilityInventory bag,
            final CItem item, final CUnit shop) {
        final String error = rejection(game, carrier, bag, item, shop, carrier.getPlayerIndex());
        if (error != null) {
            game.getCommandErrorListener().showInterfaceError(carrier.getPlayerIndex(), error);
            return false;
        }
        item.setPawnInProgress(true);
        try {
            final CAbilityShopPurhaseItem ability = shop.getFirstAbilityOfType(CAbilityShopPurhaseItem.class);
            bag.dropItem(game, carrier, item, shop.getX(), shop.getY(), true);
            // A drop trigger may consume, replace or transfer the item. Never pay for that item again.
            if (item.isRemoved() || item.isDead() || item.getContainedInventory() != null || bag.getSlot(item) >= 0) return false;
            final CPlayer owner = game.getPlayer(carrier.getPlayerIndex());
            final int gold = game.getGameplayConstants().getPawnItemValue(item.getItemType().getGoldCost());
            final int lumber = game.getGameplayConstants().getPawnItemValue(item.getItemType().getLumberCost());
            if (gold != 0) {
                owner.addGold(gold);
                game.unitGainResourceEvent(shop, owner.getId(), ResourceType.GOLD, gold);
            }
            if (lumber != 0) {
                owner.addLumber(lumber);
                game.unitGainResourceEvent(shop, owner.getId(), ResourceType.LUMBER, lumber);
            }
            CShopEvents.firePawnItemEvents(game, carrier, item, shop);
            if (!item.isRemoved()) game.removeItem(item);
            game.unitSoundEffectEvent(shop, ability.getAlias());
            return true;
        }
        finally { item.setPawnInProgress(false); }
    }
}
