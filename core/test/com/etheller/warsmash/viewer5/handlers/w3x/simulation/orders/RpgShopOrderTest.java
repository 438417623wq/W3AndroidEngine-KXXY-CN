package com.etheller.warsmash.viewer5.handlers.w3x.simulation.orders;

import static org.junit.jupiter.api.Assertions.*;
import java.lang.reflect.Proxy;
import java.util.*;
import java.util.function.Consumer;
import com.badlogic.gdx.math.Rectangle;
import com.etheller.interpreter.ast.scope.TriggerExecutionScope;
import com.etheller.warsmash.parsers.jass.scope.CommonTriggerExecutionScope;
import com.etheller.warsmash.viewer5.handlers.w3x.simulation.abilities.inventory.CAbilityInventory;
import com.etheller.warsmash.viewer5.handlers.w3x.simulation.config.War3MapConfigPlayer;
import com.etheller.warsmash.viewer5.handlers.w3x.simulation.abilities.generic.CLevelingAbility;
import com.etheller.warsmash.viewer5.handlers.w3x.simulation.abilities.item.CAbilityItemBundleOfLumber;
import com.etheller.warsmash.viewer5.handlers.w3x.simulation.abilities.types.CAbilityType;
import com.etheller.warsmash.viewer5.handlers.w3x.simulation.abilities.types.CAbilityTypeLevelData;
import com.etheller.warsmash.viewer5.handlers.w3x.simulation.data.CAbilityData;
import com.etheller.warsmash.viewer5.handlers.w3x.simulation.data.CItemData;
import com.etheller.warsmash.viewer5.handlers.w3x.simulation.data.CUnitData;
import com.etheller.warsmash.viewer5.handlers.w3x.simulation.trigger.JassGameEventsWar3;
import com.etheller.warsmash.viewer5.handlers.w3x.simulation.unit.CWidgetEvent;
import com.etheller.warsmash.viewer5.handlers.w3x.ui.command.CommandErrorListener;
import org.junit.jupiter.api.Test;
import com.etheller.warsmash.testing.TestObjects;
import com.etheller.warsmash.testing.RpgAttackFixture;
import com.etheller.warsmash.util.War3ID;
import com.etheller.warsmash.util.ArgbImage;
import com.etheller.warsmash.lan.LanCommandValidator;
import com.etheller.warsmash.viewer5.handlers.w3x.simulation.*;
import com.etheller.warsmash.viewer5.handlers.w3x.simulation.abilities.*;
import com.etheller.warsmash.viewer5.handlers.w3x.simulation.abilities.item.shop.*;
import com.etheller.warsmash.viewer5.handlers.w3x.simulation.behaviors.CBehavior;
import com.etheller.warsmash.viewer5.handlers.w3x.simulation.campaign.CCommandEvents;
import com.etheller.warsmash.viewer5.handlers.w3x.simulation.players.*;
import com.etheller.warsmash.viewer5.handlers.w3x.simulation.util.*;

class RpgShopOrderTest {
    static class Shop extends CUnit {
        Runnable event;
        COrder received;
        Shop(){super(0,0,0,0,0,null,0,0,0,0,0,0,0,0,null);}
        @Override public boolean isHidden(){return false;}
        @Override public CBehavior pollNextOrderBehavior(CSimulation g){return null;}
        @Override public void fireOrderEvents(CSimulation g,COrderNoTarget o){if(event!=null)event.run();}
        @Override public void order(CSimulation g,COrder o,boolean queue){received=o;o.begin(g,this);}
    }
    static class Sale extends CAbilityGenericDoNothing {
        int gold=1000,stock=5,items;
        Sale(){super(War3ID.fromString("A001"),War3ID.fromString("A001"),500);}
        @Override public CAbilityCategory getAbilityCategory(){return CAbilityCategory.SPELL;}
        @Override protected void innerCheckCanUse(CSimulation g,CUnit u,int p,int o,AbilityActivationReceiver r){r.useOk();}
        @Override public void checkCanTargetNoTarget(CSimulation g,CUnit u,int p,int o,boolean a,AbilityTargetCheckReceiver<Void> r){r.targetOk(null);}
        @Override public CBehavior beginNoTarget(CSimulation g,CUnit u,int p,int o,boolean a){gold-=75;stock--;items++;return null;}
    }
    static class Fixture {
        CSimulation game=TestObjects.allocate(CSimulation.class);
        Shop shop=TestObjects.allocate(Shop.class);
        RpgAttackFixture.Unit buyer=RpgAttackFixture.makeUnit(1,0);
        Sale sale=new Sale();
        Fixture(){
            TestObjects.set(shop,"handleId",2);TestObjects.set(shop,"playerIndex",0);TestObjects.set(shop,"life",100f);
            TestObjects.set(shop,"abilities",new ArrayList<>(List.of(sale)));
            TestObjects.set(game,"handleIdToUnit",new HashMap<>(Map.of(1,buyer,2,shop)));
            TestObjects.set(game,"handleIdToAbility",new HashMap<>(Map.of(500,sale)));
            TestObjects.set(game,"commandEvents",new CCommandEvents());
        }
        COrderRpgShop order(){return new COrderRpgShop(0,500,900,1);}
        void unchanged(){assertEquals(1000,sale.gold);assertEquals(5,sale.stock);assertEquals(0,sale.items);}
        CAbilityNeutralBuilding neutral(float reach){
            CAbilityNeutralBuilding n=new CAbilityNeutralBuilding(600,War3ID.fromString("Aneu"),War3ID.fromString("Aneu"),reach,4,true,false,false);
            shop.getAbilities().add(n); return n;
        }
    }
    @Test void defaultAndHugeMapRadiusAreCappedAndSmallerMapRadiusWins(){
        Fixture f=new Fixture();assertEquals(350,COrderRpgShop.reach(f.shop));
        f.neutral(9000);f.buyer.px=351;assertFalse(f.order().isValid(f.game,f.shop));
        f.buyer.px=350;assertTrue(f.order().isValid(f.game,f.shop));
        f.shop.getAbilities().removeIf(a->a instanceof CAbilityNeutralBuilding); f.neutral(150);
        f.buyer.px=151;assertFalse(f.order().isValid(f.game,f.shop));
        f.buyer.px=150;assertTrue(f.order().isValid(f.game,f.shop));
    }
    @Test void hiddenDeadRemovedOrWrongOwnerBuyersCannotPurchase(){
        Fixture f=new Fixture();f.buyer.hidden=true;f.order().begin(f.game,f.shop);f.unchanged();
        f.buyer.hidden=false;TestObjects.set(f.buyer,"life",0f);f.order().begin(f.game,f.shop);f.unchanged();
        TestObjects.set(f.buyer,"life",100f);TestObjects.set(f.buyer,"removedFromGame",true);f.order().begin(f.game,f.shop);f.unchanged();
        TestObjects.set(f.buyer,"removedFromGame",false);TestObjects.set(f.buyer,"playerIndex",1);f.order().begin(f.game,f.shop);f.unchanged();
    }
    @Test void teleportInOrderEventPreventsAllTransactionEffects(){
        Fixture f=new Fixture();f.shop.event=()->f.buyer.px=5000;
        f.order().begin(f.game,f.shop);f.unchanged();
    }
    @Test void delayedNetworkOrderRechecksBuyerAtExecution(){
        Fixture f=new Fixture();CPlayerCommandCodec.Encoder encoder=new CPlayerCommandCodec.Encoder();
        encoder.issueTargetOrder(2,COrderRpgShop.encodeAbility(500),900,1,false);byte[] packet=encoder.take();
        assertTrue(new LanCommandValidator().accept(0,packet));
        CPlayerUnitOrderListenerDelaying delay=new CPlayerUnitOrderListenerDelaying(new CPlayerUnitOrderExecutor(f.game,0));
        CPlayerCommandCodec.decode(packet,delay);f.buyer.px=1000;delay.publishDelayedActions();
        f.unchanged();assertNull(f.shop.received);
        f.buyer.px=0;CPlayerCommandCodec.decode(packet,delay);delay.publishDelayedActions();
        assertInstanceOf(COrderRpgShop.class,f.shop.received);assertEquals(925,f.sale.gold);assertEquals(4,f.sale.stock);assertEquals(1,f.sale.items);
    }
    @Test void replayKeepsBuyerAndGuardInsteadOfConvertingToImmediateOrder(){
        Fixture f=new Fixture();CPlayerCommandCodec.Encoder applied=new CPlayerCommandCodec.Encoder();
        CPlayerCommandRecorder recorder=new CPlayerCommandRecorder(f.game,0,applied);
        recorder.issueTargetOrder(2,-500,900,1,false);
        CPlayerCommandCodec.Encoder replayed=new CPlayerCommandCodec.Encoder();
        f.game.getPlayerCommandLog().getEntries().get(0).applyTo(replayed);
        assertArrayEquals(applied.take(),replayed.take());
        f.buyer.px=1000;f.game.getPlayerCommandLog().getEntries().get(0).applyTo(new CPlayerUnitOrderExecutor(f.game,0));
        f.unchanged();
    }
    @Test void staleNativeRecipientIsRejectedEvenWithNearbyRequester(){
        Fixture f=new Fixture();CAbilityNeutralBuilding n=f.neutral(1000);
        CAbilitySellItems sell=new CAbilitySellItems(700,List.of(),false);f.shop.getAbilities().add(sell);
        RpgAttackFixture.Unit recipient=RpgAttackFixture.makeUnit(3,0);recipient.px=800;
        TestObjects.set(n,"selectedPlayerUnit",new CUnit[]{recipient});
        assertEquals("接收单位太远",COrderRpgShop.rejection(f.game,f.shop,f.buyer,0,sell,0));
        recipient.px=100;
        TestObjects.set(recipient,"abilities",List.of());
        assertEquals(CommandStringErrorKeys.SELECT_A_UNIT_WITH_AN_INVENTORY,COrderRpgShop.rejection(f.game,f.shop,f.buyer,0,sell,0));
        assertSame(recipient,n.getSelectedPlayerUnit(0));
    }
    @Test void queuedBeginRechecksAndOrdinaryOrdersKeepNativeBehavior(){
        Fixture f=new Fixture();COrderRpgShop order=f.order();assertTrue(order.isValid(f.game,f.shop));
        f.buyer.px=5000;order.begin(f.game,f.shop);f.unchanged();
        new COrderNoTarget(0,500,900,false).begin(f.game,f.shop);assertEquals(1,f.sale.items);
    }
    @Test void invalidOrderIsRejectedBeforeEnteringNormalUnitOrderMachinery(){
        Fixture f=new Fixture();RpgAttackFixture.Unit shop=RpgAttackFixture.makeUnit(2,0);
        shop.abilitiesForTest=List.of(f.sale);TestObjects.set(shop,"abilities",shop.abilitiesForTest);
        f.buyer.px=900;shop.order(f.game,f.order(),false);f.unchanged();
    }
    // These scenarios run the executor, CUnit.order, the native sale, both event dispatchers and giveItem.
    // Only object data and the map/renderer that creates widgets are replaced.
    private static final War3ID GOODS = War3ID.fromString("I001"), UNIT = War3ID.fromString("hfoo");

    private static CUnitType unitType() {
        CUnitType type = TestObjects.allocate(CUnitType.class);
        TestObjects.set(type, "defenseType", com.etheller.warsmash.viewer5.handlers.w3x.simulation.combat.CDefenseType.NORMAL);
        TestObjects.set(type, "classifications", EnumSet.noneOf(CUnitClassification.class));
        TestObjects.set(type, "targetedAs", EnumSet.noneOf(com.etheller.warsmash.viewer5.handlers.w3x.simulation.combat.CTargetType.class));
        TestObjects.set(type, "requirements", List.of());
        TestObjects.set(type, "dependencyOr", List.of());
        return type;
    }
    private static CUnit unit(int id, int player, float x, CUnitType type) {
        CUnit result = new CUnit(id, player, x, 0, 100, UNIT, 0, 0, 100, 0, 0, 0, 0, 0, type);
        result.setUnitAnimationListener(CUnitAnimationListener.NONE);
        return result;
    }
    private static CAbilityInventory bag(int slots, boolean canGet, boolean canUse, List<CUnitTypeRequirement> reqs) {
        War3ID alias = War3ID.fromString("AInv");
        return new CAbilityInventory(101, alias, alias, true, canGet, canUse, false, slots, reqs);
    }
    private static void on(CUnit unit, JassGameEventsWar3 type, Consumer<CommonTriggerExecutionScope> action) {
        unit.addEvent(new CWidgetEvent(null, unit, null, type, null) {
            @Override public void fire(CWidget source, TriggerExecutionScope scope) {
                action.accept((CommonTriggerExecutionScope) scope);
            }
        });
    }
    static class ShopGame extends CSimulation {
        Map<Integer,CItem> made;
        boolean failCreation;
        ShopGame(){super(null,0,0,null,null,null,null,null,null,null,null,null,null,null,null,null,null,null);}
        @Override public CItem createItem(War3ID id, float x, float y) {
            if (failCreation) return null;
            CItem item = new CItem(getHandleIdAllocator().createHandleId(), x, y, 100, id, getItemData().getItemType(id));
            made.put(item.getHandleId(), item);
            getItems().add(item);
            getWorldCollision().addItem(item);
            return item;
        }
        @Override public CUnit createUnit(War3ID id, int player, float x, float y, float facing) {
            if (failCreation) return null;
            return new CUnit(13, player, x, y, 100, id, facing, 0, 100, 0, 0, 0, 0, 0, getUnitData().getUnitType(id)) {
                @Override public void nudgeAround(CSimulation g, CUnit building) { } // no terrain renderer
            };
        }
    }
    static class NativeShop {
        final ShopGame game = TestObjects.allocate(ShopGame.class);
        final CUnitType units = unitType();
        final CUnit shop = unit(2,2,0,units), requester = unit(10,1,20,units), patron = unit(11,1,40,units), p1Unit = unit(12,0,60,units);
        final CPlayer p1 = player(0), p2 = player(1), owner = player(2);
        final CAbilityInventory inventory = bag(1,true,true,List.of());
        final CItemType item = new CItemType(GOODS,List.of(),null,true,0,false,false,false,10000,0,1,60,0,100,"",0,0,0,true,true,false,true,true,false,null,List.of());
        final CAbilitySellItems sale = new CAbilitySellItems(500,List.of(GOODS),false);
        final CAbilityNeutralBuilding neutral = new CAbilityNeutralBuilding(600,UNIT,UNIT,1000,4,true,false,false);
        final Map<Integer,CAbility> abilities = new HashMap<>();
        final List<String> trace = new ArrayList<>();
        static CPlayer player(int id) { return new CPlayer(null,new float[2],new War3MapConfigPlayer(id,3),null); }
        NativeShop() {
            TestObjects.set(game,"seededRandom",new Random(1));
            TestObjects.set(game,"players", List.of(p1,p2,owner));
            TestObjects.set(game,"handleIdToUnit", Map.of(2,shop,10,requester,11,patron,12,p1Unit));
            TestObjects.set(game,"handleIdToAbility",abilities);
            TestObjects.set(game,"commandEvents",new CCommandEvents());
            TestObjects.set(game,"worldCollision",new CWorldCollision(new Rectangle(-2048,-2048,4096,4096),32));
            TestObjects.set(game,"handleIdAllocator",new HandleIdAllocator());
            TestObjects.set(game,"items",new ArrayList<>());
            TestObjects.set(game,"handleIdToItem",game.made = new HashMap<>());
            TestObjects.set(game,"simulationRenderController", Proxy.newProxyInstance(getClass().getClassLoader(),new Class<?>[]{SimulationRenderController.class}, (p,m,a)->null));
            CItemData data = TestObjects.allocate(CItemData.class);
            TestObjects.set(data,"availableItemTypes",Map.of(GOODS,item));
            TestObjects.set(game,"itemData",data);
            TestObjects.set(game,"commandErrorListener",Proxy.newProxyInstance(getClass().getClassLoader(),new Class<?>[]{CommandErrorListener.class},(p,m,a)->{
                if (m.getName().equals("showCommandErrorWithoutSound")) trace.add(a[0]+":"+a[1]);
                return null;
            }));
            shop.getAbilities().add(neutral);
            shop.getAbilities().add(sale);
            abilities.put(500,sale);
            sale.onAdd(game,shop);
            TestObjects.set(neutral,"selectedPlayerUnit",new CUnit[]{p1Unit,patron,null});
            patron.getAbilities().add(inventory);
            p1Unit.getAbilities().add(bag(1,true,true,List.of()));
            p1.setGold(20000); p1.setLumber(6); p2.setGold(10000); p2.setLumber(4); owner.setGold(80); owner.setLumber(9);
            on(shop,JassGameEventsWar3.EVENT_UNIT_SELL_ITEM,s->{
                assertSame(shop,s.getSellingUnit()); assertNull(s.getSoldItem().getContainedInventory());
                trace.add("SELL:"+s.getBuyingUnit().getHandleId());
            });
            on(patron,JassGameEventsWar3.EVENT_UNIT_PICKUP_ITEM,s->trace.add("PICKUP:"+s.getManipulatingUnit().getHandleId()));
            on(p1Unit,JassGameEventsWar3.EVENT_UNIT_PICKUP_ITEM,s->trace.add("PICKUP:"+s.getManipulatingUnit().getHandleId()));
        }
        CPlayerUnitOrderExecutor executor(int player) { return new CPlayerUnitOrderExecutor(game,player); }
        void buy(CPlayerUnitOrderListener listener, CUnit buyer) { listener.issueTargetOrder(2,-500,GOODS.getValue(),buyer.getHandleId(),false); }
        void buy() { buy(executor(1),requester); }
        void noSale(String reason) {
            assertEquals(List.of("1:"+reason),trace);
            assertEquals(1,sale.getStock(GOODS)); assertTrue(game.getItems().isEmpty());
            assertEquals(10000,p2.getGold()); assertEquals(4,p2.getLumber());
            trace.clear();
        }
    }

    @Test void p2Exchanges10000GoldForOneLumberOnNativePickupOnlyAfterDelivery() {
        NativeShop f = new NativeShop();
        War3ID lumber = War3ID.fromString("AIlu");
        TestObjects.set(f.item,"useAutomaticallyWhenAcquired",true);
        TestObjects.set(f.item,"activelyUsed",true);
        TestObjects.set(f.item,"abilityList",List.of(lumber));
        CAbilityData abilities = TestObjects.allocate(CAbilityData.class);
        CAbilityType<?> bundle = new CAbilityType<CAbilityTypeLevelData>(lumber,lumber,List.of()) {
            @Override public CAbility createAbility(int handle) {
                CAbilityItemBundleOfLumber result = new CAbilityItemBundleOfLumber(handle,lumber);
                result.setLumberToGain(1);
                return result;
            }
            @Override public void setLevel(CSimulation game,CUnit unit,CLevelingAbility ability,int level) { }
        };
        TestObjects.set(abilities,"aliasToAbilityType",Map.of(lumber,bundle));
        TestObjects.set(f.game,"abilityData",abilities);
        on(f.patron,JassGameEventsWar3.EVENT_UNIT_PICKUP_ITEM,s->{
            assertSame(f.patron,s.getManipulatingUnit());
            assertTrue(s.getManipulatedItem().isDead()); // native active powerup, not a slot insertion
            assertEquals(0,f.p2.getGold()); assertEquals(0,f.sale.getStock(GOODS));
            assertEquals(5,f.p2.getLumber()); // AIlu, not the test or UI, awarded the one lumber.
        });
        CPlayerUnitOrderListenerDelaying delayed = new CPlayerUnitOrderListenerDelaying(f.executor(1));
        f.buy(delayed,f.requester);
        assertTrue(f.trace.isEmpty()); assertEquals(10000,f.p2.getGold()); assertEquals(4,f.p2.getLumber());
        delayed.publishDelayedActions();
        assertEquals(List.of("SELL:11","PICKUP:11","1:购买成功"),f.trace);
        assertEquals(0,f.p2.getGold()); assertEquals(5,f.p2.getLumber()); assertEquals(0,f.sale.getStock(GOODS));
        assertEquals(20000,f.p1.getGold()); assertEquals(6,f.p1.getLumber());
        assertEquals(80,f.owner.getGold()); assertEquals(9,f.owner.getLumber());
        assertNull(f.inventory.getItemInSlot(0)); assertTrue(f.game.getItems().get(0).isDead());
    }

    @Test void nativeSellCanConsumeOrMoveTheItemWithoutSecondPickupOrRefund() {
        for (boolean consume : new boolean[]{true,false}) {
            NativeShop f = new NativeShop();
            on(f.shop,JassGameEventsWar3.EVENT_UNIT_SELL_ITEM,s->{
                assertSame(f.patron,s.getBuyingUnit());
                if (consume) { f.game.removeItem(s.getSoldItem()); f.p2.setLumber(f.p2.getLumber()+1); }
                else s.getSoldItem().setX(500,f.game.getWorldCollision());
            });
            f.buy();
            assertEquals(List.of("SELL:11","1:购买成功"),f.trace);
            assertEquals(0,f.p2.getGold()); assertEquals(consume ? 5 : 4,f.p2.getLumber());
            assertNull(f.inventory.getItemInSlot(0)); assertEquals(0,f.sale.getStock(GOODS));
            if (consume) assertTrue(f.game.getItems().isEmpty()); else assertEquals(500,f.game.getItems().get(0).getX());
        }
    }

    @Test void twoDelayedCustomersContendForOneItemAndOnlyWinnerPaysGoldAndLumber() {
        NativeShop f = new NativeShop(); TestObjects.set(f.item,"goldCost",75); TestObjects.set(f.item,"lumberCost",3);
        CPlayerUnitOrderListenerDelaying p1 = new CPlayerUnitOrderListenerDelaying(f.executor(0));
        CPlayerUnitOrderListenerDelaying p2 = new CPlayerUnitOrderListenerDelaying(f.executor(1));
        f.buy(p1,f.p1Unit); f.buy(p2,f.requester);
        p2.publishDelayedActions(); p1.publishDelayedActions();
        assertEquals(List.of("SELL:11","PICKUP:11","1:购买成功","0:"+CommandStringErrorKeys.OUT_OF_STOCK),f.trace);
        assertEquals(9925,f.p2.getGold()); assertEquals(1,f.p2.getLumber());
        assertEquals(20000,f.p1.getGold()); assertEquals(6,f.p1.getLumber());
        assertEquals(1,f.game.getItems().size()); assertSame(f.game.getItems().get(0),f.inventory.getItemInSlot(0));
        assertNull(f.p1Unit.getInventoryData().getItemInSlot(0)); assertEquals(0,f.sale.getStock(GOODS));
    }

    @Test void resourceCallbackCannotResellTheLastStockBeforeSellItemFires() {
        NativeShop f = new NativeShop();
        f.p2.addStateListener((CPlayerStateListener)Proxy.newProxyInstance(getClass().getClassLoader(), new Class<?>[]{CPlayerStateListener.class}, (proxy,method,args)->{
            if (method.getName().equals("hashCode")) return System.identityHashCode(proxy);
            if (method.getName().equals("equals")) return proxy == args[0];
            if (method.getName().equals("goldChanged")) f.buy(f.executor(0),f.p1Unit);
            return null;
        }));
        f.buy();
        assertEquals(List.of("0:"+CommandStringErrorKeys.OUT_OF_STOCK,"SELL:11","PICKUP:11","1:购买成功"),f.trace);
        assertEquals(1,f.game.getItems().size()); assertEquals(0,f.sale.getStock(GOODS));
        assertEquals(20000,f.p1.getGold()); assertEquals(0,f.p2.getGold());
    }

    @Test void recruitingWithoutAnInventoryOnlyReportsSuccessAfterUnitSell() {
        NativeShop f = new NativeShop(); f.patron.getAbilities().clear();
        CAbilitySellUnits recruit = new CAbilitySellUnits(700,List.of());
        f.shop.getAbilities().add(recruit); f.abilities.put(700,recruit);
        CUnitData data = TestObjects.allocate(CUnitData.class);
        TestObjects.set(data,"unitIdToUnitType",Map.of(UNIT,f.units)); TestObjects.set(f.game,"unitData",data);
        TestObjects.set(f.game,"gameplayConstants",TestObjects.allocate(CGameplayConstants.class));
        TestObjects.set(f.game,"queuedRequirementUpdates",new HashMap<>()); TestObjects.set(f.game,"postUpdateCallbacks",new ArrayList<>());
        TestObjects.set(f.units,"goldCost",75); TestObjects.set(f.units,"lumberCost",2); TestObjects.set(f.units,"foodUsed",1);
        f.p2.initFoodCapCeiling(10); f.p2.setFoodCap(3); recruit.addToStock(f.game,UNIT,1,1);
        on(f.shop,JassGameEventsWar3.EVENT_UNIT_SELL,s->{
            assertSame(f.patron,s.getBuyingUnit()); assertEquals(1,s.getSoldUnit().getPlayerIndex()); f.trace.add("SELL_UNIT");
        });
        f.game.failCreation=true;
        f.executor(1).issueTargetOrder(2,-700,UNIT.getValue(),10,false);
        assertEquals(List.of("1:招募未完成"),f.trace); assertEquals(1,recruit.getStock(UNIT));
        assertEquals(10000,f.p2.getGold()); assertEquals(4,f.p2.getLumber());
        f.trace.clear(); f.game.failCreation=false;
        f.executor(1).issueTargetOrder(2,-700,UNIT.getValue(),10,false);
        assertEquals(List.of("SELL_UNIT","1:招募成功"),f.trace); assertEquals(0,recruit.getStock(UNIT));
        assertEquals(9925,f.p2.getGold()); assertEquals(2,f.p2.getLumber()); assertEquals(1,f.p2.getFoodUsed());
    }

    @Test void npcSkillIsNotAPurchaseAndFailedItemCreationHasNoReceipt() {
        NativeShop f = new NativeShop();
        f.game.failCreation=true; f.buy(); f.noSale("未能创建商品");
        CAbilityItemBundleOfLumber skill = new CAbilityItemBundleOfLumber(800,War3ID.fromString("AIlu"));
        skill.setLumberToGain(1); f.shop.getAbilities().add(skill); f.abilities.put(800,skill);
        f.executor(1).issueTargetOrder(2,-800,OrderIds.itemgivelumber,10,false);
        assertTrue(f.trace.isEmpty()); assertEquals(10,f.owner.getLumber()); // native skill affects caster, no shop receipt
        assertEquals(10000,f.p2.getGold()); assertEquals(4,f.p2.getLumber()); assertEquals(1,f.sale.getStock(GOODS));
    }

    @Test void lateFundsRangeAndOrderEventChangesRejectP2WithoutCreatingOrCharging() {
        NativeShop f = new NativeShop();
        CPlayerUnitOrderListenerDelaying delayed = new CPlayerUnitOrderListenerDelaying(f.executor(1));
        f.buy(delayed,f.requester); TestObjects.set(f.requester,"x",351f); delayed.publishDelayedActions(); f.noSale("请靠近商店");
        TestObjects.set(f.requester,"x",350f);
        f.buy(delayed,f.requester); TestObjects.set(f.patron,"x",351f); delayed.publishDelayedActions(); f.noSale("接收单位太远");
        TestObjects.set(f.patron,"x",350f);
        TestObjects.set(f.item,"lumberCost",5); f.buy(); f.noSale(CommandStringErrorKeys.NOT_ENOUGH_LUMBER);
        TestObjects.set(f.item,"lumberCost",0);
        on(f.shop,JassGameEventsWar3.EVENT_UNIT_ISSUED_ORDER,s->f.p2.setGold(9999));
        f.buy(); assertEquals(List.of("1:"+CommandStringErrorKeys.NOT_ENOUGH_GOLD),f.trace);
        assertEquals(9999,f.p2.getGold()); assertEquals(4,f.p2.getLumber());
        assertEquals(1,f.sale.getStock(GOODS)); assertTrue(f.game.getItems().isEmpty());
    }

    @Test void emptyStorageOnlyBagCannotBuyExchangePowerupButRtsStillDeliversIt() {
        NativeShop f = new NativeShop();
        TestObjects.set(f.item,"useAutomaticallyWhenAcquired",true);
        TestObjects.set(f.item,"activelyUsed",true);
        CAbilityInventory storage = bag(6,true,false,List.of());
        f.patron.getAbilities().clear(); f.patron.getAbilities().add(storage);
        f.buy(); f.noSale("请改用能使用物品的英雄购买"); assertNull(storage.getItemInSlot(0));
        f.executor(1).issueImmediateOrder(2,500,GOODS.getValue(),false);
        assertEquals(List.of("SELL:11","PICKUP:11"),f.trace); // no RPG receipt or extra wood in RTS
        assertSame(f.game.getItems().get(0),storage.getItemInSlot(0));
        assertEquals(0,f.p2.getGold()); assertEquals(4,f.p2.getLumber());
    }

    @Test void nativeFallbackPatronNeedsRoomForAllChargesNotJustPartOfTheStack() {
        NativeShop f = new NativeShop();
        f.shop.getAbilities().remove(f.neutral); f.owner.setAlliance(1,CAllianceType.SHARED_CONTROL,true);
        f.game.getWorldCollision().addUnit(f.patron);
        TestObjects.set(f.item,"numberOfCharges",3); f.item.setStackMax(4);
        CItem held = new CItem(99,40,0,100,GOODS,f.item);
        assertEquals(0,f.inventory.giveItem(f.game,f.patron,held,false)); f.trace.clear();
        f.buy(); f.noSale(CommandStringErrorKeys.INVENTORY_IS_FULL); assertEquals(3,held.getCharges());
        held.setCharges(1); f.buy();
        assertEquals(List.of("SELL:11","PICKUP:11","1:购买成功"),f.trace);
        assertEquals(4,held.getCharges()); assertSame(held,f.inventory.getItemInSlot(0));
        assertTrue(f.game.getItems().isEmpty()); assertEquals(0,f.p2.getGold()); assertEquals(0,f.sale.getStock(GOODS));
    }

    @Test void checksActualRecipientNotRequestersBagEvenForPowerups() {
        NativeShop f = new NativeShop(); f.requester.getAbilities().add(bag(6,true,true,List.of()));
        TestObjects.set(f.item,"useAutomaticallyWhenAcquired",true);
        List<CAbility> abilities = f.patron.getAbilities(); abilities.clear();
        f.buy(); f.noSale(CommandStringErrorKeys.SELECT_A_UNIT_WITH_AN_INVENTORY);
        abilities.add(bag(0,true,true,List.of())); f.buy(); f.noSale(CommandStringErrorKeys.SELECT_A_UNIT_WITH_AN_INVENTORY);
        abilities.clear(); abilities.add(bag(1,false,true,List.of())); f.buy(); f.noSale(CommandStringErrorKeys.UNABLE_TO_PICK_UP_THIS_ITEM);
        abilities.clear(); abilities.add(bag(1,true,true,List.of(new CUnitTypeRequirement(UNIT,1))));
        f.buy(); f.noSale(CommandStringErrorKeys.THIS_UNIT_HAS_A_DISABLED_INVENTORY);
        abilities.clear(); abilities.add(f.inventory); f.inventory.setDisabled(true,CAbilityDisableType.PLAYER);
        f.buy(); f.noSale(CommandStringErrorKeys.THIS_UNIT_HAS_A_DISABLED_INVENTORY);
        f.inventory.setDisabled(false,CAbilityDisableType.PLAYER);
        TestObjects.set(f.item,"useAutomaticallyWhenAcquired",false);
        ((CItem[])TestObjects.get(f.inventory,"itemsHeld"))[0] = new CItem(100,0,0,100,UNIT,f.item);
        f.buy(); f.noSale(CommandStringErrorKeys.INVENTORY_IS_FULL);
    }

    @Test void buildingFootprintIsMeasuredFromBuyerToShop() throws Exception {
        Fixture f=new Fixture();CUnit buyer=TestObjects.allocate(CUnit.class);
        TestObjects.set(buyer,"life",100f);TestObjects.set(buyer,"x",450f);
        TestObjects.set(buyer,"visibility",TestObjects.allocate(Class.forName("com.etheller.warsmash.viewer5.handlers.w3x.simulation.CUnitVisibilityState")));
        CUnitType buyerType=TestObjects.allocate(CUnitType.class);TestObjects.set(buyer,"unitType",buyerType);
        TestObjects.set(buyer,"placement",TestObjects.allocate(Class.forName("com.etheller.warsmash.viewer5.handlers.w3x.simulation.CUnitPlacementState")));
        CUnitType shopType=TestObjects.allocate(CUnitType.class);TestObjects.set(f.shop,"unitType",shopType);TestObjects.set(f.shop,"structure",true);
        int[] pixels=new int[256];Arrays.fill(pixels,0xffff0000);
        TestObjects.set(shopType,"buildingPathingPixelMap",new ArgbImage(16,16,pixels));
        assertTrue(COrderRpgShop.inRange(f.shop,buyer,0));
        TestObjects.set(buyer,"x",900f);assertFalse(COrderRpgShop.inRange(f.shop,buyer,0));
    }
}
