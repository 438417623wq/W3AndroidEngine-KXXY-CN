package com.etheller.warsmash.viewer5.handlers.w3x.simulation.orders;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;

import java.util.List;
import java.util.Map;

import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

import com.etheller.warsmash.testing.TestObjects;
import com.etheller.warsmash.util.War3ID;
import com.etheller.warsmash.viewer5.handlers.w3x.simulation.CItemType;
import com.etheller.warsmash.viewer5.handlers.w3x.simulation.CUnitTypeRequirement;
import com.etheller.warsmash.viewer5.handlers.w3x.simulation.abilities.item.shop.CAbilitySellItems;
import com.etheller.warsmash.viewer5.handlers.w3x.simulation.orders.RpgShopOrderTest.NativeShop;
import com.etheller.warsmash.viewer5.handlers.w3x.simulation.timers.CTimer;

class MeleeShopStockTest {
    @ParameterizedTest
    @CsvSource({"stwp,TWN2,325", "shea,unp2,250"})
    void neutralShopRestocksAndSellsWithoutRaceTech(String code, String tech, int price) {
        NativeShop f = new NativeShop();
        War3ID id = War3ID.fromString(code);
        War3ID requirement = War3ID.fromString(tech);
        CItemType scroll = new CItemType(id, List.of(), null, false, 1, true, true, false,
                price, 0, 2, 120, 440, 75, "", 2, 0, 0, true, true, false, true, true, false, null,
                List.of(new CUnitTypeRequirement(requirement, 1)));
        TestObjects.set(f.game.getItemData(), "availableItemTypes", Map.of(id, scroll));
        CAbilitySellItems merchant = new CAbilitySellItems(501, List.of(id), false);
        CAbilitySellItems racialShop = new CAbilitySellItems(502, List.of(id), true);
        f.abilities.put(501, merchant);
        merchant.onAdd(f.game, f.shop);
        racialShop.onAdd(f.game, f.shop);
        int start = CTimer.wholeSteps(440);
        int interval = CTimer.wholeSteps(120);
        TestObjects.set(f.game, "gameTurnTick", start - 1);
        merchant.onTick(f.game, f.shop);
        assertEquals(0, merchant.getStock(id));
        TestObjects.set(f.game, "gameTurnTick", start);
        merchant.onTick(f.game, f.shop);
        racialShop.onTick(f.game, f.shop);
        assertEquals(0, racialShop.getStock(id));
        assertEquals(1, merchant.getStock(id));

        int gold = f.p2.getGold();
        new COrderNoTarget(1, 501, id.getValue(), false).begin(f.game, f.shop);
        assertEquals(gold - price, f.p2.getGold());
        assertNotNull(f.inventory.getItemInSlot(0));
        assertEquals(id, f.inventory.getItemInSlot(0).getTypeId());
        assertEquals(0, merchant.getStock(id));
        TestObjects.set(f.game, "gameTurnTick", start + interval - 1);
        merchant.onTick(f.game, f.shop);
        assertEquals(0, merchant.getStock(id));
        for (int i = 1; i <= 3; i++) {
            TestObjects.set(f.game, "gameTurnTick", start + i * interval);
            merchant.onTick(f.game, f.shop);
            assertEquals(Math.min(i, 2), merchant.getStock(id));
        }
        TestObjects.set(f.owner, "rawcodeToTechtreeUnlocked", Map.of(requirement, 1));
        racialShop.onTick(f.game, f.shop);
        assertEquals(1, racialShop.getStock(id));
    }
}
