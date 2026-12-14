package com.etheller.warsmash.viewer5.handlers.w3x.ui;

import static org.junit.jupiter.api.Assertions.*;

import java.lang.reflect.Field;
import java.lang.reflect.Proxy;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.Graphics;
import com.badlogic.gdx.graphics.Texture;
import com.etheller.warsmash.input.touch.ControlScheme;
import com.etheller.warsmash.input.touch.RpgHudLayout;
import com.etheller.warsmash.input.touch.RtsOverlayState;
import com.etheller.warsmash.input.touch.TouchInputRouter;
import com.etheller.warsmash.input.touch.TouchSettings;
import com.etheller.warsmash.testing.TestObjects;
import com.etheller.warsmash.util.War3ID;
import com.etheller.warsmash.viewer5.handlers.w3x.War3MapViewer;
import com.etheller.warsmash.viewer5.handlers.w3x.rendersim.ability.AbilityDataUI;
import com.etheller.warsmash.viewer5.handlers.w3x.rendersim.ability.IconUI;
import com.etheller.warsmash.viewer5.handlers.w3x.rendersim.ability.ItemUI;
import com.etheller.warsmash.viewer5.handlers.w3x.simulation.CItem;
import com.etheller.warsmash.viewer5.handlers.w3x.simulation.CItemType;
import com.etheller.warsmash.viewer5.handlers.w3x.simulation.CSimulation;
import com.etheller.warsmash.viewer5.handlers.w3x.simulation.CUnit;
import com.etheller.warsmash.viewer5.handlers.w3x.simulation.abilities.CAbility;
import com.etheller.warsmash.viewer5.handlers.w3x.simulation.abilities.inventory.CAbilityInventory;
import com.etheller.warsmash.viewer5.handlers.w3x.simulation.orders.OrderIds;
import com.etheller.warsmash.viewer5.handlers.w3x.simulation.players.CPlayer;
import com.etheller.warsmash.viewer5.handlers.w3x.simulation.players.CPlayerUnitOrderListener;

class RpgLootGestureTest {
    private static final long HOLD = 450_000_000L;
    private static final int POINTER = 7;
    private static final float ROW_X = 250f, ROW_Y = 260f, PICK_X = 800f, PICK_Y = 130f;
    private Field installed;
    private Object previousRouter;
    private Graphics previousGraphics;
    private RpgHudLayout previousLayout;
    private RpgHudLayout previousCustomLayout;
    private Field options;
    private Object previousOptions;

    @BeforeEach
    void enableInputWithoutLoadingMapGraphics() throws Exception {
        installed = TouchInputRouter.class.getDeclaredField("installed");
        installed.setAccessible(true);
        previousRouter = installed.get(null);
        installed.set(null, new TouchInputRouter(TouchSettings.defaults(1f, ControlScheme.RPG), () -> 0L, false));
        previousGraphics = Gdx.graphics;
        // A minimized viewport leaves the manually supplied hit boxes in place; no GL/font setup is needed.
        Gdx.graphics = (Graphics) Proxy.newProxyInstance(Graphics.class.getClassLoader(),
                new Class<?>[] { Graphics.class }, (proxy, method, args) -> 0);
        previousLayout = RtsOverlayState.get().rpgLayout();
        previousCustomLayout = RtsOverlayState.get().customRpgLayout();
        RtsOverlayState.get().setRpgLayout(RpgHudLayout.defaultLayout().withCommands(List.of()));
        RtsOverlayState.get().setCustomRpgLayout(RpgHudLayout.lolDefaultLayout());
        options = GameOptions.class.getDeclaredField("current");
        options.setAccessible(true);
        previousOptions = options.get(null);
        var constructor = GameOptions.class.getDeclaredConstructor();
        constructor.setAccessible(true);
        options.set(null, constructor.newInstance());
    }

    @AfterEach
    void restoreGlobals() throws Exception {
        installed.set(null, previousRouter);
        Gdx.graphics = previousGraphics;
        RtsOverlayState.get().setRpgLayout(previousLayout);
        RtsOverlayState.get().setCustomRpgLayout(previousCustomLayout);
        options.set(null, previousOptions);
    }

    @Test
    void rowTapOnlyOrdersOnReleaseAndLateUpCannotDuplicateIt() {
        Fixture f = new Fixture();
        f.downRow();
        assertTrue(f.orders.isEmpty());
        f.release(ROW_X, ROW_Y, false);
        assertEquals(1, f.orders.size());
        assertArrayEquals(new Object[] { 101, 102, OrderIds.smart, 103, false }, f.orders.get(0));
        assertTrue((Boolean) TestObjects.get(f.rpg, "lootDrawerOpen"), "Keep the drawer available for consecutive pickups");
        assertFalse(f.rpg.pointerUp(POINTER, ROW_X, 720 - ROW_Y, false));
        assertEquals(1, f.orders.size());
    }

    @Test
    void lolPickupUsesTheSameTapHoldAndDrawerRules() {
        installedSetScheme(ControlScheme.CUSTOM);
        Fixture f = new Fixture(true);
        f.downRow();
        f.release(ROW_X, ROW_Y, false);
        assertEquals(1, f.orders.size());
        assertTrue((Boolean) TestObjects.get(f.rpg, "lootDrawerOpen"));
        f.downRow();
        f.age(HOLD);
        assertNotNull(f.rpg.activeInfo(System.nanoTime()));
        f.release(ROW_X, ROW_Y, false);
        assertEquals(1, f.orders.size());
    }

    private void installedSetScheme(ControlScheme scheme) {
        try { installed.set(null, new TouchInputRouter(TouchSettings.defaults(1f, scheme), () -> 0L, false)); }
        catch (IllegalAccessException e) { throw new AssertionError(e); }
    }

    @Test
    void toggleClosesAnOpenDrawerAndPickupKeepsItOpen() {
        Fixture f = new Fixture();
        ((MeleeUIRpg.Rect) TestObjects.get(f.rpg, "lootListBtn")).set(700, 100, 70, 40);
        assertTrue(f.rpg.pointerDown(POINTER, 730, 720 - 120));
        assertFalse((Boolean) TestObjects.get(f.rpg, "lootDrawerOpen"));
        assertTrue(f.rpg.pointerDown(POINTER, 730, 720 - 120));
        assertTrue((Boolean) TestObjects.get(f.rpg, "lootDrawerOpen"));
        assertTrue(f.rpg.pointerDown(POINTER, PICK_X, 720 - PICK_Y));
        f.release(PICK_X, PICK_Y, false);
        assertEquals(1, f.orders.size());
        assertTrue((Boolean) TestObjects.get(f.rpg, "lootDrawerOpen"));
    }

    @Test
    void itemNamesPreferInstanceNamesAndRemoveWarcraftColorCodes() {
        Fixture f = new Fixture();
        f.item.setNameOverride("|cff88d9ac地图专属手套|r");
        assertEquals("地图专属手套", TestObjects.call(f.rpg, "itemName", new Class<?>[] { CItem.class }, f.item));
        f.downRow(); f.release(ROW_X, ROW_Y, false);
        assertEquals("拾取：地图专属手套", TestObjects.get(f.rpg, "toastMessage"));
    }

    @Test
    void exactLongHoldShowsMapDescriptionAndReleaseNeverPicksUp() {
        Fixture f = new Fixture();
        f.downRow();
        long at = (Long) TestObjects.get(f.rpg, "lootDownAt");
        assertNull(f.rpg.activeInfo(at + HOLD - 1));
        MeleeUIRpg.SkillInfo info = f.rpg.activeInfo(at + HOLD);
        assertNotNull(info);
        assertEquals("治疗药水", info.title);
        assertEquals("恢复 250 点生命值\n冷却 10 秒", info.body);
        assertTrue(info.itemTint);
        f.age(HOLD);
        f.release(ROW_X, ROW_Y, false);
        assertTrue(f.orders.isEmpty());
        assertNull(f.rpg.activeInfo(System.nanoTime()));
        assertTrue((Boolean) TestObjects.get(f.rpg, "lootDrawerOpen"));
    }

    @Test
    void releaseAloneRecognizesLongHoldWithoutAnUpdateFrame() {
        Fixture f = new Fixture();
        f.downRow();
        f.age(HOLD);
        f.release(ROW_X, ROW_Y, false);
        assertTrue(f.orders.isEmpty());
    }

    @Test
    void pickupButtonSupportsTapAndLongHoldWithTheSameRules() {
        Fixture f = new Fixture();
        f.downPickup();
        assertTrue(f.orders.isEmpty());
        f.release(PICK_X, PICK_Y, false);
        assertEquals(1, f.orders.size());
        f.downPickup();
        assertNotNull(f.rpg.activeInfo((Long) TestObjects.get(f.rpg, "lootDownAt") + HOLD));
        f.age(HOLD);
        f.release(PICK_X, PICK_Y, false);
        assertEquals(1, f.orders.size());
    }

    @Test
    void dragAndReturningToStartCannotTurnBackIntoTap() {
        Fixture f = new Fixture();
        f.downRow();
        assertTrue(f.rpg.pointerMoved(POINTER, ROW_X + 30, 720 - ROW_Y));
        f.rpg.pointerMoved(POINTER, ROW_X, 720 - ROW_Y);
        assertNull(f.rpg.activeInfo((Long) TestObjects.get(f.rpg, "lootDownAt") + HOLD));
        f.release(ROW_X, ROW_Y, false);
        assertTrue(f.orders.isEmpty());
    }

    @Test
    void distantUpWithoutMoveEventAndUpOutsideRowCancelPickup() {
        for (float x : new float[] { ROW_X + 40, 351f }) {
            Fixture f = new Fixture();
            f.downRow();
            f.release(x, ROW_Y, false);
            assertTrue(f.orders.isEmpty());
        }
        Fixture edge = new Fixture();
        assertTrue(edge.rpg.pointerDown(POINTER, 349f, 720 - ROW_Y));
        edge.release(353f, ROW_Y, false);
        assertTrue(edge.orders.isEmpty(), "Even tiny jitter cannot activate a different area on UP");
    }

    @Test
    void cancelAndModalInputBlockBothSwallowReleaseWithoutOrdering() {
        Fixture f = new Fixture();
        f.downRow();
        f.release(ROW_X, ROW_Y, true);
        assertTrue(f.orders.isEmpty());
        f.downRow();
        f.ui.userControlEnabled = false;
        f.release(ROW_X, ROW_Y, false);
        assertTrue(f.orders.isEmpty());
    }

    @Test
    void secondFingerCannotReplaceOrCompleteFirstGesture() {
        Fixture f = new Fixture();
        f.downRow();
        assertTrue(f.rpg.pointerDown(8, ROW_X, 720 - ROW_Y));
        assertTrue(f.rpg.pointerMoved(8, ROW_X + 5, 720 - ROW_Y));
        assertTrue(f.rpg.pointerUp(8, ROW_X, 720 - ROW_Y, false));
        assertNull(f.rpg.activeInfo((Long) TestObjects.get(f.rpg, "lootDownAt") + HOLD));
        f.release(ROW_X, ROW_Y, false);
        assertTrue(f.orders.isEmpty());
    }

    @Test
    void additionalFingerReleaseStaysCapturedAfterPrimaryReleaseAndInputDisables() {
        Fixture f = new Fixture();
        f.downRow();
        assertTrue(f.rpg.pointerDown(8, ROW_X, 720 - ROW_Y));
        f.release(ROW_X, ROW_Y, false);
        f.ui.userControlEnabled = false;
        assertTrue(f.rpg.pointerMoved(8, ROW_X + 5, 720 - ROW_Y));
        assertTrue(f.rpg.pointerUp(8, ROW_X, 720 - ROW_Y, false));
        assertFalse(f.rpg.pointerUp(8, ROW_X, 720 - ROW_Y, false));
        assertTrue(f.orders.isEmpty());
    }

    @Test
    void disappearedHiddenHeldDeadOrDistantItemCannotBePickedOrDescribed() {
        for (int state = 0; state < 6; state++) {
            Fixture f = new Fixture();
            f.downRow();
            if (state == 0) f.items.clear();
            if (state == 1) TestObjects.set(f.item, "hidden", true);
            if (state == 2) TestObjects.set(f.item, "containedInventory", f.inventory);
            if (state == 3) TestObjects.set(f.item, "life", 0f);
            if (state == 4) TestObjects.set(f.item, "x", 951f);
            if (state == 5) TestObjects.set(f.item, "removed", true);
            assertNull(f.rpg.activeInfo((Long) TestObjects.get(f.rpg, "lootDownAt") + HOLD));
            f.release(ROW_X, ROW_Y, false);
            assertTrue(f.orders.isEmpty(), "Invalid item state " + state);
        }
    }

    @Test
    void changedControlledUnitCannotRedirectPickup() {
        Fixture f = new Fixture();
        f.downRow();
        CUnit other = TestObjects.allocate(CUnit.class);
        TestObjects.set(other, "life", 100f);
        f.heroes.set(0, other);
        assertNull(f.rpg.activeInfo((Long) TestObjects.get(f.rpg, "lootDownAt") + HOLD));
        f.heroes.set(0, f.hero);
        f.release(ROW_X, ROW_Y, false);
        assertTrue(f.orders.isEmpty(), "Returning to the hero must not revive a cancelled gesture");
    }

    @Test
    void closedDrawerChangedLayoutOrViewportCancelsGesture() {
        for (int state = 0; state < 4; state++) {
            Fixture f = new Fixture();
            f.downRow();
            if (state == 0) TestObjects.set(f.rpg, "lootDrawerOpen", false);
            if (state == 1) RtsOverlayState.get().setRpgLayout(RpgHudLayout.defaultLayout().withCommands(List.of()));
            if (state == 2) TestObjects.set(f.rpg, "layoutWidth", 1280);
            if (state == 3) RtsOverlayState.get().setRpgLayout(RtsOverlayState.get().rpgLayout().withModule(
                    RpgHudLayout.MOD_LOOT_DRAWER, new RpgHudLayout.ModuleConfig(0, 0, 1, 1, false)));
            f.release(ROW_X, ROW_Y, false);
            assertTrue(f.orders.isEmpty());
        }
    }

    @Test
    void resortedRowsCannotRetargetThePressedItem() {
        Fixture f = new Fixture();
        f.downRow();
        f.nearby.add(0, TestObjects.allocate(CItem.class));
        assertNull(f.rpg.activeInfo((Long) TestObjects.get(f.rpg, "lootDownAt") + HOLD));
        f.release(ROW_X, ROW_Y, false);
        assertTrue(f.orders.isEmpty());
    }

    @Test
    void emptyPickupAndMissingDescriptionHaveReadableFallbacks() {
        Fixture f = new Fixture();
        f.itemUis.clear();
        MeleeUIRpg.SkillInfo info = f.rpg.itemInfo(f.item);
        assertNotNull(info);
        assertEquals("物品", info.title);
        assertEquals("暂无物品描述", info.body);
        f.item.setNameOverride("|cffffcc00自定义物品|r");
        f.item.setDescriptionOverride("|cff00ff00攻击 +100|r");
        info = f.rpg.itemInfo(f.item);
        assertEquals("自定义物品", info.title);
        assertEquals("攻击 +100", info.body);
        f.items.clear();
        f.downPickup();
        f.release(PICK_X, PICK_Y, false);
        assertTrue(f.orders.isEmpty());
        assertEquals("周围没有可拾取的地面物品", TestObjects.get(f.rpg, "toastMessage"));
    }

    @Test
    void instanceDescriptionTakesPriorityOverStaticMapDescription() {
        Fixture f = new Fixture();
        f.item.setDescriptionOverride("动态属性 +50");
        assertEquals("动态属性 +50", f.rpg.itemInfo(f.item).body);
    }

    @Test
    void cancellingAllPointersClearsDetailsAndCannotRevivePickup() {
        Fixture f = new Fixture();
        f.downRow();
        f.age(HOLD);
        assertNotNull(f.rpg.activeInfo(System.nanoTime()));
        TestObjects.call(f.rpg, "cancelAllPointers", new Class<?>[0]);
        assertNull(f.rpg.activeInfo(System.nanoTime()));
        assertFalse(f.rpg.pointerUp(POINTER, ROW_X, 720 - ROW_Y, false));
        assertTrue(f.orders.isEmpty());
    }

    @Test
    void cardStaysInsideDifferentScreenSizesAndAvoidsTheList() {
        Fixture f = new Fixture();
        Enum<?> current = (Enum<?>) TestObjects.get(f.rpg, "actionKind");
        Object loot = List.of(current.getDeclaringClass().getEnumConstants()).stream()
                .filter(k -> ((Enum<?>) k).name().equals("LOOT")).findFirst().orElseThrow();
        for (int[] size : new int[][] { { 2400, 1080 }, { 1920, 1080 }, { 1024, 768 }, { 800, 480 } }) {
            TestObjects.set(f.rpg, "layoutWidth", size[0]);
            TestObjects.set(f.rpg, "layoutHeight", size[1]);
            TestObjects.set(f.rpg, "unit", (float) size[1]);
            MeleeUIRpg.Rect drawer = (MeleeUIRpg.Rect) TestObjects.get(f.rpg, "lootDrawerRect");
            drawer.set(30, 150, size[1] * .34f, size[1] * .36f);
            MeleeUIRpg.Rect row = ((MeleeUIRpg.Rect[]) TestObjects.get(f.rpg, "lootRowRects"))[0];
            row.set(35, 200, drawer.w - 10, 40);
            float w = size[1] * .54f, h = size[1] * .4f;
            float[] xy = new float[2];
            TestObjects.call(f.rpg, "computeInfoCardPosition", new Class<?>[] {
                    current.getDeclaringClass(), int.class, float.class, float.class, float[].class }, loot, 0, w, h, xy);
            assertTrue(xy[0] >= 0 && xy[1] >= 0 && xy[0] + w <= size[0] && xy[1] + h <= size[1]);
            assertTrue(xy[0] > drawer.x + drawer.w, "A screen with space beside the list must use it");
        }
    }

    private static final class Fixture {
        final MeleeUI ui = TestObjects.allocate(MeleeUI.class);
        final MeleeUIRpg rpg;
        final CUnit hero = TestObjects.allocate(CUnit.class);
        final CItem item = TestObjects.allocate(CItem.class);
        final CAbilityInventory inventory = new CAbilityInventory(102, War3ID.fromString("AInv"),
                War3ID.fromString("AInv"), true, true, true, false, 6, List.of());
        final List<CUnit> heroes = new ArrayList<>(List.of(hero));
        final List<CItem> items = new ArrayList<>(List.of(item));
        final List<CItem> nearby;
        final List<Object[]> orders = new ArrayList<>();
        final HashMap<War3ID, ItemUI> itemUis = new HashMap<>();

        Fixture() { this(false); }

        @SuppressWarnings("unchecked")
        Fixture(boolean lol) {
            rpg = new MeleeUIRpg(ui, lol ? ControlScheme.CUSTOM : ControlScheme.RPG);
            TestObjects.set(hero, "handleId", 101);
            TestObjects.set(hero, "life", 100f);
            TestObjects.set(hero, "abilities", List.<CAbility>of(inventory));
            TestObjects.set(item, "handleId", 103);
            TestObjects.set(item, "life", 100f);
            TestObjects.set(item, "typeId", War3ID.fromString("I001"));
            TestObjects.set(item, "itemType", TestObjects.allocate(CItemType.class));
            CPlayer player = TestObjects.allocate(CPlayer.class);
            TestObjects.set(player, "heroes", heroes);
            TestObjects.set(ui, "localPlayer", player);
            TestObjects.set(ui, "scriptDialogs", List.of());
            ui.userControlEnabled = ui.userUIEnabled = true;
            CSimulation simulation = TestObjects.allocate(CSimulation.class);
            TestObjects.set(simulation, "items", items);
            AbilityDataUI data = TestObjects.allocate(AbilityDataUI.class);
            TestObjects.set(data, "rawcodeToItemUI", itemUis);
            IconUI icon = new IconUI(null, null, 0, 0, "购买",
                    "|cff00ff00恢复 250 点生命值|r|n冷却 10 秒", '\0') {
                @Override public Texture getIcon() { return null; }
            };
            itemUis.put(item.getTypeId(), new ItemUI(icon, "治疗药水", "短描述", null));
            War3MapViewer viewer = TestObjects.allocate(War3MapViewer.class);
            TestObjects.set(viewer, "simulation", simulation);
            TestObjects.set(viewer, "abilityDataUI", data);
            TestObjects.set(ui, "war3MapViewer", viewer);
            TestObjects.set(ui, "unitOrderListener", Proxy.newProxyInstance(CPlayerUnitOrderListener.class.getClassLoader(),
                    new Class<?>[] { CPlayerUnitOrderListener.class }, (proxy, method, args) -> {
                        orders.add(args);
                        return null;
                    }));
            TestObjects.set(rpg, "unit", 720f);
            TestObjects.set(rpg, "layoutWidth", 1440);
            TestObjects.set(rpg, "layoutHeight", 720);
            ((MeleeUIRpg.Rect) TestObjects.get(rpg, "lootDrawerRect")).set(100, 180, 270, 200);
            ((MeleeUIRpg.Rect[]) TestObjects.get(rpg, "lootRowRects"))[0].set(150, 240, 200, 40);
            Object pickup = TestObjects.get(rpg, "pickupBtn");
            TestObjects.call(pickup, "set", new Class<?>[] { float.class, float.class, float.class }, PICK_X, PICK_Y, 40f);
            nearby = (List<CItem>) TestObjects.get(rpg, "nearbyLoot");
            nearby.add(item);
            TestObjects.set(rpg, "lootDrawerOpen", true);
        }

        void downRow() {
            TestObjects.set(rpg, "lootDrawerOpen", true);
            assertTrue(rpg.pointerDown(POINTER, ROW_X, 720 - ROW_Y));
        }

        void downPickup() {
            TestObjects.set(rpg, "lootDrawerOpen", false);
            assertTrue(rpg.pointerDown(POINTER, PICK_X, 720 - PICK_Y));
        }

        void age(long nanos) { TestObjects.set(rpg, "lootDownAt", System.nanoTime() - nanos); }

        void release(float x, float y, boolean cancel) {
            assertTrue(rpg.pointerUp(POINTER, x, 720 - y, cancel));
        }
    }
}
