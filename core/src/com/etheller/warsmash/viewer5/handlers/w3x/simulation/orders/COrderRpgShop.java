package com.etheller.warsmash.viewer5.handlers.w3x.simulation.orders;

import com.etheller.warsmash.util.War3ID;
import com.etheller.warsmash.viewer5.handlers.w3x.simulation.CItemType;
import com.etheller.warsmash.viewer5.handlers.w3x.simulation.CSimulation;
import com.etheller.warsmash.viewer5.handlers.w3x.simulation.CUnit;
import com.etheller.warsmash.viewer5.handlers.w3x.simulation.abilities.CAbility;
import com.etheller.warsmash.viewer5.handlers.w3x.simulation.abilities.item.shop.CAbilityNeutralBuilding;
import com.etheller.warsmash.viewer5.handlers.w3x.simulation.abilities.item.shop.CAbilitySellItems;
import com.etheller.warsmash.viewer5.handlers.w3x.simulation.abilities.inventory.CAbilityInventory;
import com.etheller.warsmash.viewer5.handlers.w3x.simulation.abilities.item.shop.CAbilitySellUnits;
import com.etheller.warsmash.viewer5.handlers.w3x.simulation.behaviors.CBehavior;
import com.etheller.warsmash.viewer5.handlers.w3x.simulation.players.CPlayerUnitOrderExecutor;
import com.etheller.warsmash.viewer5.handlers.w3x.simulation.util.CommandStringErrorKeys;
import com.etheller.warsmash.viewer5.handlers.w3x.simulation.util.ExternStringMsgAbilityActivationReceiver;

/** A proximity-bound RPG command. The buyer travels with the order, including delayed/network/replay orders. */
public final class COrderRpgShop extends COrderNoTarget {
    public static final float MAX_REACH = 350f;
    private final int buyerHandleId;

    public COrderRpgShop(final int player, final int ability, final int order, final int buyer) {
        super(player, ability, order, false);
        this.buyerHandleId = buyer;
    }

    /** Negative ability handles are reserved for this envelope in the existing target-order wire format.
     * Real ability handles are positive. Old peers reject this envelope rather than execute an unguarded sale. */
    public static int encodeAbility(final int ability) {
        if (ability <= 0) throw new IllegalArgumentException("RPG shop requires a positive ability handle");
        return -ability;
    }

    public static float reach(final CUnit shop) {
        final float mapReach = CAbilityNeutralBuilding.shopReach(shop);
        return Float.isFinite(mapReach) && mapReach > 0 ? Math.min(MAX_REACH, mapReach) : MAX_REACH;
    }

    private static boolean alive(final CUnit unit) {
        return unit != null && !unit.isDead() && !unit.isHidden() && !unit.isRemovedFromGame();
    }

    public static boolean inRange(final CUnit shop, final CUnit buyer, final int player) {
        return alive(shop) && alive(buyer) && buyer.getPlayerIndex() == player && shop != buyer
                && buyer.canReach(shop, reach(shop));
    }

    /** Match the native transaction's recipient without changing the shop's synchronized patron selection. */
    public static CUnit recipient(final CSimulation game, final CUnit shop, final int player,
            final CAbility ability, final CUnit requester) {
        if (!(ability instanceof CAbilitySellItems) && !(ability instanceof CAbilitySellUnits)) return requester;
        final CAbilityNeutralBuilding neutral = shop.getNeutralBuildingData();
        final CUnit selected = neutral == null ? null : neutral.getSelectedPlayerUnit(player);
        return selected != null ? selected : CAbilityNeutralBuilding.patronAt(game, shop, player,
                ability instanceof CAbilitySellItems);
    }

    /** Pure preflight for both the command card and simulation. An order of zero checks the recipient only. */
    public static String rejection(final CSimulation game, final CUnit shop, final CUnit buyer, final int player,
            final CAbility ability, final int order) {
        if (!alive(shop)) return "商店已不可用";
        if (!alive(buyer) || buyer == shop || buyer.getPlayerIndex() != player) return "购买单位已不可用";
        if (!inRange(shop, buyer, player)) return "请靠近商店";
        if (ability == null || !shop.getAbilities().contains(ability)) return "商品或指令已不存在";
        if (ability.isDisabled() || ability.isClickDisabled()) return "当前指令已禁用";
        if (!(ability instanceof CAbilitySellItems) && !(ability instanceof CAbilitySellUnits)) return null;
        if (!CAbilityNeutralBuilding.hasPatron(shop, player)) return CommandStringErrorKeys.A_VALID_PATRON_MUST_BE_NEARBY;
        final CUnit patron = recipient(game, shop, player, ability, buyer);
        if (!alive(patron) || patron.getPlayerIndex() != player) return CommandStringErrorKeys.A_VALID_PATRON_MUST_BE_NEARBY;
        if (!inRange(shop, patron, player)) return "接收单位太远";
        if (ability instanceof CAbilitySellItems) {
            final CAbilityInventory bag = patron.getInventoryData();
            if (bag == null || bag.getItemCapacity() <= 0) return CommandStringErrorKeys.SELECT_A_UNIT_WITH_AN_INVENTORY;
            if (bag.isDisabled() || !bag.isRequirementsMet(game, patron)) return CommandStringErrorKeys.THIS_UNIT_HAS_A_DISABLED_INVENTORY;
            if (!bag.isCanGetItems()) return CommandStringErrorKeys.UNABLE_TO_PICK_UP_THIS_ITEM;
            if (patron.isIllusion()) return CommandStringErrorKeys.ILLUSIONS_CANNOT_PICK_UP_ITEMS;
            if (order != 0) {
                final War3ID id = new War3ID(order);
                final CAbilitySellItems sale = (CAbilitySellItems) ability;
                if (!sale.getItemsSold().contains(id)) return "商品已下架";
                if (sale.getStock(id) <= 0) return CommandStringErrorKeys.OUT_OF_STOCK;
                final CItemType type = game.getItemData().getItemType(id);
                if (type == null) return "商品已不可用";
                if (type.isUseAutomaticallyWhenAcquired() && !bag.isCanUseItems()) return "请改用能使用物品的英雄购买";
                if (!bag.canReceiveAll(type)) return CommandStringErrorKeys.INVENTORY_IS_FULL;
            }
        }
        else if (order != 0) {
            final CAbilitySellUnits sale = (CAbilitySellUnits) ability;
            final War3ID id = new War3ID(order);
            if (!sale.getUnitsSold().contains(id)) return "该单位已不可招募";
            if (sale.getStock(id) <= 0) return CommandStringErrorKeys.OUT_OF_STOCK;
        }
        return null;
    }

    public static void feedback(final CSimulation game, final int player, final String message) {
        if (game.getCommandErrorListener() != null) game.getCommandErrorListener().showCommandErrorWithoutSound(player, message);
    }

    @Override public boolean isValid(final CSimulation game, final CUnit caster) {
        final int player = getPlayerIndex();
        String error = rejection(game, caster, game.getUnit(this.buyerHandleId), player,
                game.getAbility(getAbilityHandleId()), getOrderId());
        if (error == null && player != caster.getPlayerIndex() && !CPlayerUnitOrderExecutor.sharedControl(game, caster, player)) {
            error = "无法控制此商店或 NPC";
        }
        if (error != null) feedback(game, player, error);
        return error == null;
    }

    @Override protected void showError(final CSimulation game, final CUnit caster, final String error) {
        feedback(game, getPlayerIndex(), error == null || error.isEmpty() ? "未满足商品或指令的使用条件" : error);
    }

    @Override protected CBehavior beginAbility(final CSimulation game, final CUnit caster, final CAbility ability) {
        if (game.getAbility(getAbilityHandleId()) != ability) {
            showError(game, caster, "商品或指令已被替换");
            return caster.pollNextOrderBehavior(game);
        }
        if (!(ability instanceof CAbilitySellItems) && !(ability instanceof CAbilitySellUnits)) {
            return super.beginAbility(game, caster, ability); // NPC skills are not purchases.
        }
        // An issued-order trigger may have spent the money, revoked research, or picked a different patron.
        final int player = getPlayerIndex(), order = getOrderId();
        final ExternStringMsgAbilityActivationReceiver check = new ExternStringMsgAbilityActivationReceiver();
        ability.checkCanUse(game, caster, player, order, false, check);
        if (!check.isUseOk()) {
            showError(game, caster, check.getExternStringKey());
            return caster.pollNextOrderBehavior(game);
        }
        final CUnit patron = recipient(game, caster, player, ability, game.getUnit(this.buyerHandleId));
        if (ability instanceof CAbilitySellItems) {
            final String error = ((CAbilitySellItems) ability).sell(game, caster, player, order, patron);
            feedback(game, player, error == null ? "购买成功" : error);
        }
        else {
            feedback(game, player, ((CAbilitySellUnits) ability).sell(game, caster, player, order, patron) ? "招募成功" : "招募未完成");
        }
        return null;
    }
}
