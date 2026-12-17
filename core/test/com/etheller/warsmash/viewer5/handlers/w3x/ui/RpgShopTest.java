package com.etheller.warsmash.viewer5.handlers.w3x.ui;

import static org.junit.jupiter.api.Assertions.*;
import java.lang.reflect.Proxy;
import java.util.*;
import org.junit.jupiter.api.Test;
import com.etheller.warsmash.testing.TestObjects;
import com.etheller.warsmash.testing.RpgAttackFixture;
import com.etheller.warsmash.util.GameDataConstants;
import com.etheller.warsmash.util.War3ID;
import com.etheller.warsmash.parsers.fdf.GameUI;
import com.etheller.warsmash.viewer5.handlers.w3x.War3MapViewer;
import com.etheller.warsmash.viewer5.handlers.w3x.rendersim.RenderUnit;
import com.etheller.warsmash.viewer5.handlers.w3x.rendersim.ability.AbilityDataUI;
import com.etheller.warsmash.viewer5.handlers.w3x.rendersim.commandbuttons.CommandButtonListener;
import com.etheller.warsmash.viewer5.handlers.w3x.simulation.*;
import com.etheller.warsmash.viewer5.handlers.w3x.simulation.abilities.*;
import com.etheller.warsmash.viewer5.handlers.w3x.simulation.abilities.inventory.CAbilityInventory;
import com.etheller.warsmash.viewer5.handlers.w3x.simulation.abilities.item.shop.CAbilityNeutralBuilding;
import com.etheller.warsmash.viewer5.handlers.w3x.simulation.abilities.item.shop.CAbilitySellItems;
import com.etheller.warsmash.viewer5.handlers.w3x.simulation.abilities.item.shop.CAbilityShopPurhaseItem;
import com.etheller.warsmash.viewer5.handlers.w3x.simulation.data.CItemData;
import com.etheller.warsmash.viewer5.handlers.w3x.simulation.players.*;
import com.etheller.warsmash.viewer5.handlers.w3x.simulation.util.*;
import com.etheller.warsmash.viewer5.handlers.w3x.ui.MeleeUIRpg.Rect;

class RpgShopTest {
    static class PawnFixture {
        final Fixture f=new Fixture();
        final CAbilityInventory bag=new CAbilityInventory(701,War3ID.fromString("AInv"),War3ID.fromString("AInv"),true,true,false,false,6,List.of());
        final CItemType type=new CItemType(War3ID.fromString("I001"),List.of(),null,true,0,false,false,false,101,21,1,60,0,100,"",0,0,0,true,true,false,true,true,false,null,List.of());
        final CItem item=new CItem(702,0,0,100,War3ID.fromString("I001"),type);
        final List<Object[]> sent=new ArrayList<>();
        PawnFixture(){
            CGameplayConstants constants=TestObjects.allocate(CGameplayConstants.class);
            TestObjects.set(constants,"pawnItemRate",0.7f);TestObjects.set(constants,"pawnItemRange",500f);TestObjects.set(f.game,"gameplayConstants",constants);
            f.hero.abilitiesForTest=List.of(bag);TestObjects.set(f.hero,"abilities",f.hero.abilitiesForTest);
            TestObjects.set(f.hero,"illusionState",TestObjects.allocate(stateClass()));
            ((CItem[])TestObjects.get(bag,"itemsHeld"))[0]=item;item.setContainedInventory(bag,f.hero);
            CPlayer neutral=new CPlayer(null,new float[2],new com.etheller.warsmash.viewer5.handlers.w3x.simulation.config.War3MapConfigPlayer(1,2),null);
            neutral.setAlliance(0,CAllianceType.PASSIVE,true);
            TestObjects.set(f.game,"players",List.of(f.ui.localPlayer,neutral));
            TestObjects.set(f.ui.localPlayer,"alliances",TestObjects.get(neutral,"alliances"));
            f.npc.abilitiesForTest=List.of(new CAbilityShopPurhaseItem(703,War3ID.fromString("Apit"),War3ID.fromString("Apit")));
            TestObjects.set(f.npc,"abilities",f.npc.abilitiesForTest);
            TestObjects.set(f.ui,"unitOrderListener",Proxy.newProxyInstance(getClass().getClassLoader(),new Class[]{CPlayerUnitOrderListener.class},
                (p,m,a)->{if(m.getName().equals("issueDropItemAtTargetOrder"))sent.add(a);return null;}));
            f.shop.switchTab(true);
        }
        Class<?> stateClass(){try{return Class.forName("com.etheller.warsmash.viewer5.handlers.w3x.simulation.CUnitIllusionState");}catch(Exception e){throw new RuntimeException(e);}}
        void select(){tap(f.shop,item(f.shop,0));}
        void sell(){tap(f.shop,rect(f.shop,"pawnButton"));}
    }
    @Test void pawnPageSelectsWithoutSellingAndExplicitButtonOnlyDispatches(){
        PawnFixture p=new PawnFixture();assertEquals(70,p.f.shop.selected().gold);assertEquals(14,p.f.shop.selected().lumber);
        p.sell();assertTrue(p.sent.isEmpty(),"A selection tap is required");
        p.select();assertTrue(p.sent.isEmpty());p.sell();
        assertEquals(1,p.sent.size());assertArrayEquals(new Object[]{1,-701,com.etheller.warsmash.viewer5.handlers.w3x.simulation.orders.OrderIds.dropitem,702,2,false},p.sent.get(0));
        assertSame(p.item,p.bag.getItemInSlot(0));assertEquals(1000,p.f.ui.localPlayer.getGold());p.sell();assertEquals(1,p.sent.size());
    }
    @Test void pawnPageRefusesNonPawnableFarAndReplacedItems(){
        PawnFixture p=new PawnFixture();p.item.setPawnable(false);p.select();p.sell();assertTrue(p.sent.isEmpty());
        p.item.setPawnable(true);p.f.npc.px=900;p.select();p.sell();assertTrue(p.sent.isEmpty());
        p.f.npc.px=100;p.select();Rect button=rect(p.f.shop,"pawnButton");
        p.f.shop.pointerDown(7,button.cx(),button.cy());
        ((CItem[])TestObjects.get(p.bag,"itemsHeld"))[0]=new CItem(704,0,0,100,War3ID.fromString("I001"),p.type);
        p.f.shop.pointerUp(7,button.cx(),button.cy(),false);assertTrue(p.sent.isEmpty());
    }
    @Test void pawnPageHoldCancelAndDragNeverSell(){
        PawnFixture p=new PawnFixture();Rect r=item(p.f.shop,0);
        p.f.shop.pointerDown(7,r.cx(),r.cy());p.f.shop.update(p.f.hero,0.5f);assertNotNull(p.f.shop.holdInfo());
        p.f.shop.pointerUp(7,r.cx(),r.cy(),false);p.sell();assertTrue(p.sent.isEmpty());
        p.select();Rect b=rect(p.f.shop,"pawnButton");p.f.shop.pointerDown(7,b.cx(),b.cy());p.f.shop.pointerUp(7,b.cx(),b.cy(),true);
        assertTrue(p.sent.isEmpty());p.f.shop.pointerDown(7,b.cx(),b.cy());p.f.shop.pointerUp(7,b.cx()+30,b.cy(),false);assertTrue(p.sent.isEmpty());
    }
    @Test void switchingToWarehouseDuringPressCancelsAndWarehouseNeedsItsOwnRange(){
        PawnFixture p=new PawnFixture();p.select();Rect b=rect(p.f.shop,"pawnButton");
        p.f.shop.pointerDown(7,b.cx(),b.cy());
        RpgAttackFixture.Unit warehouse=RpgAttackFixture.makeUnit(8,0);
        CAbilityInventory bag=new CAbilityInventory(801,War3ID.fromString("AInv"),War3ID.fromString("AInv"),true,true,false,false,6,List.of());
        warehouse.abilitiesForTest=List.of(bag);TestObjects.set(warehouse,"abilities",warehouse.abilitiesForTest);
        TestObjects.set(warehouse,"illusionState",TestObjects.allocate(p.stateClass()));
        CItem item=new CItem(802,0,0,100,War3ID.fromString("I001"),p.type);
        ((CItem[])TestObjects.get(bag,"itemsHeld"))[0]=item;item.setContainedInventory(bag,warehouse);
        ((List<CUnit>)TestObjects.get(p.f.game,"units")).add(warehouse);
        MeleeUIRpg hud=(MeleeUIRpg)TestObjects.get(p.f.shop,"hud");TestObjects.set(hud,"viewingWarehouseBag",true);
        p.f.shop.pointerUp(7,b.cx(),b.cy(),false);assertTrue(p.sent.isEmpty());
        warehouse.px=900;p.f.shop.update(p.f.hero,0.2f);p.select();p.sell();assertTrue(p.sent.isEmpty());
        warehouse.px=80;p.select();p.sell();assertEquals(1,p.sent.size());assertEquals(8,p.sent.get(0)[0]);assertEquals(802,p.sent.get(0)[3]);
    }
    @Test void purchaseOnlyNpcIsNeverAWorldPawnTargetAndPawnOnlyNpcIsDiscovered(){
        PawnFixture p=new PawnFixture();assertTrue(MeleeUIRpgShop.supported(p.f.npc,p.f.game));
        MeleeUIRpg hud=(MeleeUIRpg)TestObjects.get(p.f.shop,"hud");
        assertSame(p.f.npc,TestObjects.call(hud,"findCarryReceiverNear",new Class[]{CUnit.class,float.class,float.class},p.f.hero,100f,0f));
        p.f.npc.abilitiesForTest=List.of(new CAbilitySellItems(600,List.of(),false));TestObjects.set(p.f.npc,"abilities",p.f.npc.abilitiesForTest);
        assertNull(TestObjects.call(hud,"findCarryReceiverNear",new Class[]{CUnit.class,float.class,float.class},p.f.hero,100f,0f));
    }
    private static void entry(CommandButtonListener shop, int slot, int order, String name) {
        shop.commandButton(slot % 4, slot / 4, null, 500, order, 0, false, false, false,
                name, "|cffffcc00介绍|r|n第二行", '\0', 75, 10, 0, 0, 0, 0, 3);
    }
    private static Rect rect(MeleeUIRpgShop shop, String name) { return (Rect) TestObjects.get(shop, name); }
    private static Rect item(MeleeUIRpgShop shop, int i) { return ((Rect[]) TestObjects.get(shop,"itemRects"))[i]; }
    private static Rect npcRow(MeleeUIRpgShop shop, int i) { return ((Rect[]) TestObjects.get(shop,"npcRects"))[i]; }
    private static void tap(MeleeUIRpgShop shop, Rect r) {
        assertTrue(shop.pointerDown(7,r.cx(),r.cy()));
        assertTrue(shop.pointerUp(7,r.cx(),r.cy(),false));
    }
    private static MeleeUIRpgShop collector(int count) {
        MeleeUIRpgShop shop=new MeleeUIRpgShop(null,null);
        shop.layout(1200,600);
        for(int i=0;i<count;i++)entry(shop,i,100+i,"商品"+i);
        shop.finishRefresh(null);
        TestObjects.set(shop,"open",true);
        return shop;
    }

    @Test void collectionPreservesNativeOrderingAndFormattingAndExcessEntries() {
        MeleeUIRpgShop shop=collector(19);
        assertEquals(19,shop.entries().size());
        assertEquals(1,MeleeUIRpgShop.lastPage(19,MeleeUIRpgShop.PAGE_SIZE));
        assertEquals("介绍\n第二行",shop.selected().body);
        assertEquals(75,shop.selected().gold);
        assertEquals(10,shop.selected().lumber);
        assertEquals(19,shop.entries().stream().map(e->e.title).distinct().count());
    }
    @Test void tappingSelectsAndPagesRemainStableAcrossRefresh() {
        MeleeUIRpgShop shop=collector(20);
        tap(shop,rect(shop,"next"));
        assertEquals("商品16",shop.selected().title);
        tap(shop,item(shop,2));
        assertEquals("商品18",shop.selected().title);
        shop.finishRefresh(shop.selected().key);
        assertEquals("商品18",shop.selected().title);
        assertEquals(1,TestObjects.get(shop,"page"));
    }
    @Test void disabledStockRefreshKeepsSelectionButUpdatesCommand() {
        MeleeUIRpgShop shop=collector(20);
        tap(shop,rect(shop,"next"));
        String key=shop.selected().key;
        ((Map<?,?>)TestObjects.get(shop,"slots")).clear();
        for(int i=0;i<20;i++)entry(shop,i,0,"商品"+i);
        shop.finishRefresh(key);
        assertEquals(key,shop.selected().key);
        assertEquals(0,shop.selected().order);
        assertEquals(1,TestObjects.get(shop,"page"));
    }
    @Test void cancelledDragAndSecondaryFingersCannotSelectItems() {
        MeleeUIRpgShop shop=collector(12);
        Rect r=item(shop,2);
        shop.pointerDown(1,r.cx(),r.cy());
        shop.pointerDown(2,r.cx(),r.cy());
        assertTrue(shop.pointerUp(2,r.cx(),r.cy(),false));
        assertEquals("商品0",shop.selected().title);
        shop.pointerUp(1,r.cx(),r.cy(),true);
        assertEquals("商品0",shop.selected().title);
        shop.pointerDown(3,r.cx(),r.cy());
        shop.pointerMoved(3,r.cx(),r.cy()+20);
        shop.pointerUp(3,r.cx(),r.cy(),false);
        assertEquals("商品0",shop.selected().title);
    }
    @Test void closedPanelStillSwallowsCapturedReleaseButOutsideControlsRemainAvailable() {
        MeleeUIRpgShop shop=collector(3);
        Rect r=item(shop,0);
        assertFalse(shop.pointerDown(9,0,0));
        assertTrue(shop.pointerDown(7,r.cx(),r.cy()));
        shop.close();
        assertTrue(shop.pointerMoved(7,0,0));
        assertTrue(shop.pointerUp(7,0,0,false));
        assertFalse(shop.pointerUp(7,0,0,false));
    }
    @Test void sixteenGoodsPerPageAndTheFourthRowFillsTheOldDescriptionSpace() {
        MeleeUIRpgShop shop=collector(17);
        assertEquals(16,MeleeUIRpgShop.PAGE_SIZE);
        assertEquals(1,MeleeUIRpgShop.lastPage(17,MeleeUIRpgShop.PAGE_SIZE));
        Rect grid=rect(shop,"grid"), status=rect(shop,"status");
        Rect last=item(shop,15);
        assertTrue(last.h>0 && last.w>0,"The sixteenth cell has a real box");
        assertTrue(last.y>=grid.y-0.01f && last.y+last.h<=grid.y+grid.h+0.01f,"The fourth row sits inside the grid");
        assertEquals(4,Math.round((grid.h+1f)/(last.h+1f)),"Four rows share the grid");
        Rect first=item(shop,0), second=item(shop,1);
        assertTrue(Math.abs(first.h-last.h)<0.01f && Math.abs(first.w-second.w)<0.01f,"Cells are evenly sized");
        assertEquals(4,Math.round((grid.w+1f)/(second.w+1f)),"Four columns share the grid");
        assertTrue(grid.y>=status.y+status.h-0.01f,"The grid rests on the status strip");
        // The space the action button used is gone: rows now use it and the strip only carries text.
        assertTrue(status.y>=shop.panel.y-0.01f && status.y+status.h<=shop.panel.y+shop.panel.h);
        assertTrue(grid.h/(last.h)>4.0f,"Rows own the whole grid height");
    }
    @Test void restingFingerOnGoodsShowsDetailsAndLiftingHidesThem() {
        Fixture f=new Fixture(); Rect r=item(f.shop,0);
        f.shop.pointerDown(7,r.cx(),r.cy());
        f.shop.update(f.hero,0.30f);
        assertFalse(f.shop.holding(),"Half of the hold time is not enough");
        f.shop.update(f.hero,0.20f);
        assertTrue(f.shop.holding());
        MeleeUIRpg.SkillInfo info=f.shop.holdInfo();
        assertNotNull(info);
        assertEquals("商品",info.title);
        assertTrue(info.body.contains("介绍"),"Goods details come from the native uberTip");
        assertTrue(info.body.contains("金 75"),"Details carry the price line");
        assertTrue(Float.isFinite(info.anchorX)&&Float.isFinite(info.anchorY),"Card anchors to the pressed cell");
        f.shop.pointerUp(7,r.cx(),r.cy(),false);
        assertFalse(f.shop.holding());
        assertNull(f.shop.holdInfo(),"Lifting the finger closes the card");
    }
    @Test void movingTheFingerCancelsTheDetailsButStillPages() {
        Fixture f=new Fixture(); Rect r=item(f.shop,0);
        f.shop.pointerDown(7,r.cx(),r.cy());
        f.shop.update(f.hero,0.30f);
        f.shop.pointerMoved(7,r.cx()+120,r.cy());
        f.shop.update(f.hero,0.40f);
        assertFalse(f.shop.holding());
        assertNull(f.shop.holdInfo());
        f.shop.pointerUp(7,r.cx()+120,r.cy(),false);
    }
    @Test void refreshingIntoDifferentGoodsDropsTheOpenCard() {
        Fixture f=new Fixture(); Rect r=item(f.shop,0);
        f.shop.pointerDown(7,r.cx(),r.cy());
        f.shop.update(f.hero,0.30f); f.shop.update(f.hero,0.20f);
        assertNotNull(f.shop.holdInfo());
        f.render.name="替换商品";
        f.shop.update(f.hero,0.20f);
        assertNull(f.shop.holdInfo(),"A rebuilt row must not keep a stale card");
    }
    @Test void restingFingerOnNpcRowDescribesThatShop() {
        Fixture f=new Fixture(); Rect row=npcRow(f.shop,0);
        f.shop.pointerDown(7,row.cx(),row.cy());
        f.shop.update(f.hero,0.30f); f.shop.update(f.hero,0.20f);
        MeleeUIRpg.SkillInfo info=f.shop.holdInfo();
        assertNotNull(info);
        assertTrue(info.body.contains("商店"),"The NPC card names what the NPC does");
        f.shop.pointerUp(7,row.cx(),row.cy(),false);
        assertNull(f.shop.holdInfo());
    }
    @Test void compactGridPreservesOrderingAndRejectsHeldFingerOnResize() {
        MeleeUIRpgShop shop=collector(21);
        Rect first=item(shop,0);
        assertTrue(shop.pointerDown(6,first.cx(),first.cy()));
        shop.layout(800,480);
        assertTrue(shop.pointerUp(6,item(shop,1).cx(),item(shop,1).cy(),false));
        assertEquals("商品0",shop.selected().title);
        assertEquals(9,shop.pageSize());
        for(int i=0;i<21;i++) {
            if(i>0 && i%9==0) tap(shop,rect(shop,"next"));
            tap(shop,item(shop,i%9));
            assertEquals("商品"+i,shop.selected().title);
        }
        shop.layout(1920,1080);
        assertEquals(16,shop.pageSize());
        assertEquals(1,TestObjects.get(shop,"page"));
        assertEquals("商品20",shop.selected().title);
        assertEquals("龙魂宝石…",MeleeUIRpgShop.compact("龙魂宝石进阶版",5));
    }
    @Test void landscapeLayoutsKeepAllInteractiveAreasWithinPanel() {
        for(float[] size:List.of(new float[]{2400,1080},new float[]{1920,1080},new float[]{1024,768},new float[]{800,480})) {
            MeleeUIRpgShop shop=collector(12); shop.layout(size[0],size[1]);
            Rect p=shop.panel;
            assertTrue(p.x>=0 && p.y>=0 && p.x+p.w<=size[0] && p.y+p.h<=size[1]);
            for(String name:List.of("close","status","previous","next","npcPrevious","npcNext","buyTab","sellTab","pawnButton")) {
                Rect r=rect(shop,name);
                assertTrue(r.w>0 && r.h>0 && p.contains(r.x,r.y) && p.contains(r.x+r.w-0.01f,r.y+r.h-0.01f),name);
            }
            Rect grid=rect(shop,"grid");
            assertTrue(grid.y>=rect(shop,"status").y+rect(shop,"status").h-0.01f,"Grid never covers the status strip");
            assertTrue(grid.y+grid.h<=p.y+p.h+0.01f,"Grid stays inside the panel");
            assertEquals(size[1] < 560 ? 9 : 16, shop.pageSize());
            for(int i=0;i<shop.pageSize();i++) {
                Rect cell=item(shop,i);
                assertTrue(cell.w>0 && cell.h>0 && cell.y>=grid.y-0.01f && cell.y+cell.h<=grid.y+grid.h+0.01f,
                        "cell "+i+" stays inside the grid");
            }
        }
    }
    @Test void purchaseOnlyOnReleaseAndRepeatedTapIsDebounced() {
        Fixture f=new Fixture(); Rect b=item(f.shop,0);
        f.shop.pointerDown(7,b.cx(),b.cy()); assertTrue(f.orders.isEmpty());
        f.shop.pointerUp(7,b.cx(),b.cy(),false);
        assertEquals(List.of(900),f.orders);
        assertFalse(f.shop.pointerUp(7,b.cx(),b.cy(),false));
        assertEquals("指令已提交",TestObjects.get(TestObjects.get(f.shop,"hud"),"toastMessage"),"An NPC ability is not a purchase");
        tap(f.shop,b); assertEquals(1,f.orders.size());
        assertEquals(1,f.ability.checks);
        assertSame(f.heroRender,f.ui.selectedUnit,"Shop never borrows hero selection");
    }
    @Test void restingThenLiftingOnlyReadsAndNeverOrders() {
        Fixture f=new Fixture(); Rect r=item(f.shop,0);
        f.shop.pointerDown(7,r.cx(),r.cy());
        f.shop.update(f.hero,0.30f); f.shop.update(f.hero,0.20f);
        assertNotNull(f.shop.holdInfo(),"The card is up");
        f.shop.pointerUp(7,r.cx(),r.cy(),false);
        assertTrue(f.orders.isEmpty(),"Reading the details must not buy the goods");
        assertEquals(1000,f.ui.localPlayer.getGold());
    }
    @Test void tappingAnEmptyCellOrdersNothing() {
        Fixture f=new Fixture();
        tap(f.shop,item(f.shop,5));
        assertTrue(f.orders.isEmpty());
        assertEquals("商品",f.shop.selected().title);
    }
    @Test void itemButtonOnlyDispatchesAndCannotAnnounceOrChargeBeforeSimulation() throws Exception {
        Fixture f = new Fixture();
        War3ID id = new War3ID(f.render.order), alias = War3ID.fromString("AInv");
        CAbilitySellItems sale = new CAbilitySellItems(500,List.of(id),false);
        CAbilityNeutralBuilding neutral = new CAbilityNeutralBuilding(600,alias,alias,350,4,true,false,false);
        TestObjects.set(neutral,"selectedPlayerUnit",new CUnit[]{f.hero});
        f.npc.abilitiesForTest = List.of(neutral,sale); TestObjects.set(f.npc,"abilities",f.npc.abilitiesForTest);
        f.hero.abilitiesForTest = List.of(new CAbilityInventory(700,alias,alias,true,true,true,false,1,List.of()));
        TestObjects.set(f.hero,"abilities",f.hero.abilitiesForTest);
        TestObjects.set(f.hero,"illusionState",TestObjects.allocate(Class.forName("com.etheller.warsmash.viewer5.handlers.w3x.simulation.CUnitIllusionState")));
        TestObjects.set(f.game,"players",List.of(f.ui.localPlayer,TestObjects.allocate(CPlayer.class)));
        TestObjects.set(f.ui.localPlayer,"lumber",10);
        CItemType type = TestObjects.allocate(CItemType.class); TestObjects.set(type,"typeId",id);
        TestObjects.set(type,"goldCost",75); TestObjects.set(type,"lumberCost",10);
        CItemData data = TestObjects.allocate(CItemData.class); TestObjects.set(data,"availableItemTypes",Map.of(id,type));
        TestObjects.set(f.game,"itemData",data); sale.addToStock(f.game,id,1,1);
        MeleeUIRpg hud = (MeleeUIRpg)TestObjects.get(f.shop,"hud");
        tap(f.shop,item(f.shop,0)); assertEquals(List.of(900),f.orders);
        tap(f.shop,item(f.shop,0));
        assertEquals(List.of(900),f.orders,"A second tap inside the debounce window is ignored");
        assertNull(TestObjects.get(hud,"toastMessage"));
        assertEquals(1000,f.ui.localPlayer.getGold()); assertEquals(10,f.ui.localPlayer.getLumber()); assertEquals(1,sale.getStock(id));
    }
    @Test void purchaseRevalidatesNativeRequirementsAndDoesNotDeductLocally() {
        Fixture f=new Fixture(); f.ability.allowed=false;
        tap(f.shop,item(f.shop,0));
        assertEquals(1,f.ability.checks); assertTrue(f.orders.isEmpty());
        assertEquals(1000,f.ui.localPlayer.getGold());
    }
    @Test void changedOrderOrRemovedProductDuringPressCannotBuyReplacement() {
        Fixture f=new Fixture(); Rect b=item(f.shop,0);
        f.shop.pointerDown(7,b.cx(),b.cy()); f.render.order=901;
        f.shop.pointerUp(7,b.cx(),b.cy(),false); assertTrue(f.orders.isEmpty());
        f.shop.pointerDown(7,b.cx(),b.cy()); f.render.name="替换商品";
        f.shop.pointerUp(7,b.cx(),b.cy(),false); assertTrue(f.orders.isEmpty());
    }
    @Test void leavingRangeRetainsSelectedNpcButBlocksPurchaseAndHiddenNpcCloses() {
        Fixture f=new Fixture(); f.npc.px=99999;
        f.shop.update(f.hero,0.3f);
        assertTrue(f.shop.isOpen()); assertFalse(f.shop.inRange(f.npc));
        assertEquals("请靠近商店",f.shop.actionLabel(f.shop.selected()));
        assertEquals(0,f.shop.nearbyCount()); assertNull(f.shop.nearest());
        tap(f.shop,item(f.shop,0)); assertTrue(f.orders.isEmpty());
        f.npc.hidden=true; f.shop.update(f.hero,0.3f); assertFalse(f.shop.isOpen());
    }
    @Test void nearestShopsAreSortedAndSelectedShopDoesNotJumpAfterMovement() {
        Fixture f=new Fixture(); RpgAttackFixture.Unit other=RpgAttackFixture.makeUnit(3,1);
        other.abilitiesForTest=List.of(new CAbilitySellItems(700,List.of(),false)); other.px=20;
        TestObjects.set(other,"abilities",other.abilitiesForTest);
        ((List<CUnit>)TestObjects.get(f.game,"units")).add(other);
        f.shop.close(); f.shop.update(f.hero,0.3f); assertSame(other,f.shop.nearest());
        f.shop.open(f.npc,f.hero); other.px=0; f.shop.update(f.hero,0.3f);
        assertSame(f.npc,TestObjects.get(f.shop,"npc")); assertEquals(2,f.shop.nearbyCount());
    }
    @Test void displayDescriptionsRespectScriptVisibilityAndPlayerRequirements() {
        Action a=new Action(); assertTrue(MeleeUIRpgShop.displayable(a));
        a.setDisabled(true,CAbilityDisableType.PLAYER); assertFalse(MeleeUIRpgShop.displayable(a));
        a.setDisabled(false,CAbilityDisableType.PLAYER); a.setIconShowing(false);
        assertFalse(MeleeUIRpgShop.displayable(a));
    }

    @Test void walkingAwayDuringPressCannotPurchase() {
        Fixture f=new Fixture(); Rect b=item(f.shop,0);
        f.shop.pointerDown(7,b.cx(),b.cy()); f.hero.px=1000;
        f.shop.pointerUp(7,b.cx(),b.cy(),false);
        assertTrue(f.orders.isEmpty()); assertEquals(1000,f.ui.localPlayer.getGold());
    }
    @Test void changingBuyerDuringPressCancelsPurchase() {
        Fixture f=new Fixture(); Rect b=item(f.shop,0);
        f.shop.pointerDown(7,b.cx(),b.cy());
        f.shop.update(RpgAttackFixture.makeUnit(9,0),0.3f);
        f.shop.pointerUp(7,b.cx(),b.cy(),false); assertTrue(f.orders.isEmpty());
    }
    @Test void nearbyShopDoesNotAuthorizeTheFarSelectedShop() {
        Fixture f=new Fixture(); RpgAttackFixture.Unit other=RpgAttackFixture.makeUnit(3,1);
        other.abilitiesForTest=List.of(new CAbilitySellItems(700,List.of(),false)); other.px=20;
        TestObjects.set(other,"abilities",other.abilitiesForTest);
        ((List<CUnit>)TestObjects.get(f.game,"units")).add(other);
        f.npc.px=500; f.shop.update(f.hero,0.3f);
        assertEquals(1,f.shop.nearbyCount()); assertSame(other,f.shop.nearest());
        tap(f.shop,item(f.shop,0)); assertTrue(f.orders.isEmpty());
    }

    static class Action extends CAbilityGenericDoNothing {
        boolean allowed=true; int checks;
        Action(){super(War3ID.fromString("A001"),War3ID.fromString("A001"),500);}
        @Override public CAbilityCategory getAbilityCategory(){return CAbilityCategory.SPELL;}
        @Override protected void innerCheckCanUse(CSimulation g,CUnit u,int player,int order,AbilityActivationReceiver r){
            checks++; if(allowed)r.useOk(); else r.notAnActiveAbility();
        }
        @Override public void checkCanTargetNoTarget(CSimulation g,CUnit u,int p,int o,boolean auto,AbilityTargetCheckReceiver<Void> r){r.targetOk(null);}
    }
    static class Card extends RenderUnit {
        int order=900; String name="商品";
        private Card(){super(null,0,0,0,0,0,false,0,null,null,null,0,0,0,0);}
        @Override public void populateCommandCard(CSimulation g,GameUI ui,CommandButtonListener listener,AbilityDataUI data,int menu,boolean multi,int player){entry(listener,0,order,name);}
    }
    static class Fixture {
        final MeleeUI ui=TestObjects.allocate(MeleeUI.class);
        final CSimulation game=TestObjects.allocate(CSimulation.class);
        final RpgAttackFixture.Unit hero=RpgAttackFixture.makeUnit(1,0),npc=RpgAttackFixture.makeUnit(2,1);
        final Action ability=new Action(); final Card render=TestObjects.allocate(Card.class);
        final RenderUnit heroRender=TestObjects.allocate(RenderUnit.class);
        final List<Integer> orders=new ArrayList<>(); final MeleeUIRpgShop shop;
        Fixture(){
            War3MapViewer viewer=TestObjects.allocate(War3MapViewer.class);
            TestObjects.set(ui,"war3MapViewer",viewer); TestObjects.set(viewer,"simulation",game);
            TestObjects.set(viewer,"unitToRenderPeer",new HashMap<>(Map.of(npc,render,hero,heroRender)));
            GameDataConstants data=TestObjects.allocate(GameDataConstants.class);TestObjects.set(data,"maxPlayers",16);
            TestObjects.set(game,"gameData",data);TestObjects.set(game,"units",new ArrayList<>(List.of(hero,npc)));
            TestObjects.set(ui,"localPlayer",TestObjects.allocate(CPlayer.class));TestObjects.set(ui.localPlayer,"gold",1000);
            TestObjects.set(ui.localPlayer,"heroes",new ArrayList<>(List.of(hero)));
            hero.hero=true;npc.px=100;npc.abilitiesForTest=List.of(new CAbilitySellItems(600,List.of(),false),ability);
            TestObjects.set(hero,"abilities",hero.abilitiesForTest);TestObjects.set(npc,"abilities",npc.abilitiesForTest);
            TestObjects.set(heroRender,"simulationUnit",hero);ui.selectedUnit=heroRender;
            render.order=900;render.name="商品";
            TestObjects.set(ui,"unitOrderListener",Proxy.newProxyInstance(getClass().getClassLoader(),new Class[]{CPlayerUnitOrderListener.class},
                    (proxy,method,args)->{if(method.getName().equals("issueTargetOrder")) {
                        assertEquals(-500,args[1]); assertEquals(hero.getHandleId(),args[3]);
                        orders.add((Integer)args[2]);
                    } return null;}));
            MeleeUIRpg hud=new MeleeUIRpg(ui);shop=(MeleeUIRpgShop)TestObjects.get(hud,"shop");
            shop.layout(1200,600);assertTrue(shop.open(npc,hero));
        }
    }
}
