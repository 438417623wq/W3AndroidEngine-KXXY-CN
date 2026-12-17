package com.etheller.warsmash.viewer5.handlers.w3x.simulation.orders;

import static org.junit.jupiter.api.Assertions.*;
import java.lang.reflect.Proxy;
import java.util.*;
import java.util.function.Consumer;
import org.junit.jupiter.api.Test;
import com.badlogic.gdx.math.Rectangle;
import com.etheller.interpreter.ast.scope.TriggerExecutionScope;
import com.etheller.warsmash.parsers.jass.scope.CommonTriggerExecutionScope;
import com.etheller.warsmash.testing.TestObjects;
import com.etheller.warsmash.util.War3ID;
import com.etheller.warsmash.lan.LanCommandValidator;
import com.etheller.warsmash.viewer5.handlers.w3x.simulation.*;
import com.etheller.warsmash.viewer5.handlers.w3x.simulation.abilities.*;
import com.etheller.warsmash.viewer5.handlers.w3x.simulation.abilities.inventory.CAbilityInventory;
import com.etheller.warsmash.viewer5.handlers.w3x.simulation.abilities.item.shop.*;
import com.etheller.warsmash.viewer5.handlers.w3x.simulation.config.War3MapConfigPlayer;
import com.etheller.warsmash.viewer5.handlers.w3x.simulation.item.CItemPawn;
import com.etheller.warsmash.viewer5.handlers.w3x.simulation.players.*;
import com.etheller.warsmash.viewer5.handlers.w3x.simulation.trigger.JassGameEventsWar3;
import com.etheller.warsmash.viewer5.handlers.w3x.simulation.unit.CWidgetEvent;
import com.etheller.warsmash.viewer5.handlers.w3x.simulation.util.*;

class RpgPawnOrderTest {
    static final War3ID ID=War3ID.fromString("I001"), UNIT=War3ID.fromString("hfoo");
    static class Holder extends CUnit {
        Runnable issued;
        Holder(){super(0,0,0,0,0,null,0,0,0,0,0,0,0,0,null);}
        @Override public boolean isVisible(CSimulation g,int p){return !isHidden();}
        @Override public com.etheller.warsmash.viewer5.handlers.w3x.simulation.behaviors.CBehavior pollNextOrderBehavior(CSimulation g){return null;}
        @Override public void fireOrderEvents(CSimulation g,COrderTargetWidget o){if(issued!=null)issued.run();}
    }
    static CUnitType type(){
        CUnitType t=TestObjects.allocate(CUnitType.class);
        TestObjects.set(t, "defenseType", com.etheller.warsmash.viewer5.handlers.w3x.simulation.combat.CDefenseType.NORMAL);
        TestObjects.set(t,"classifications",EnumSet.noneOf(CUnitClassification.class));
        TestObjects.set(t,"targetedAs",EnumSet.noneOf(com.etheller.warsmash.viewer5.handlers.w3x.simulation.combat.CTargetType.class));
        TestObjects.set(t,"requirements",List.of());TestObjects.set(t,"dependencyOr",List.of());return t;
    }
    static class F {
        final CSimulation g=TestObjects.allocate(CSimulation.class);
        final Holder hero=TestObjects.allocate(Holder.class);
        final Holder shop=TestObjects.allocate(Holder.class);
        final CPlayer player=new CPlayer(null,new float[2],new War3MapConfigPlayer(0,1),null);
        final CAbilityInventory bag=new CAbilityInventory(101,UNIT,UNIT,true,true,false,false,6,List.of());
        final CAbilityShopPurhaseItem purchase=new CAbilityShopPurhaseItem(102,UNIT,UNIT);
        final CItemType itemType=new CItemType(ID,List.of(),null,true,0,false,false,false,101,21,1,60,0,100,"",0,0,0,true,true,false,true,true,false,null,List.of());
        final CItem item=new CItem(103,0,0,100,ID,itemType);
        final List<String> events=new ArrayList<>();
        F(){
            // Construct the native units first, then copy their initialized state into the visible test subclass.
            copy(new CUnit(1,0,20,0,100,UNIT,0,0,100,0,0,0,0,0,type()),hero);
            copy(new CUnit(2,0,0,0,100,UNIT,0,0,100,0,0,0,0,0,type()),shop);
            hero.setUnitAnimationListener(CUnitAnimationListener.NONE);shop.setUnitAnimationListener(CUnitAnimationListener.NONE);
            hero.getAbilities().add(bag);shop.getAbilities().add(purchase);
            TestObjects.set(g,"players",List.of(player));
            TestObjects.set(g,"gameData",TestObjects.allocate(com.etheller.warsmash.util.GameDataConstants.class));
            TestObjects.set(g,"handleIdToUnit",new HashMap<>(Map.of(1,hero,2,shop)));
            TestObjects.set(g,"handleIdToAbility",new HashMap<>(Map.of(101,bag,102,purchase)));
            TestObjects.set(g,"handleIdToItem",new HashMap<>(Map.of(103,item)));
            TestObjects.set(g,"handleIdToDestructable",new HashMap<>());
            TestObjects.set(g,"handleIdAllocator",new HandleIdAllocator());
            TestObjects.set(g,"items",new ArrayList<>(List.of(item)));
            TestObjects.set(g,"worldCollision",new CWorldCollision(new Rectangle(-2048,-2048,4096,4096),32));
            try {
                var wpm=new com.etheller.warsmash.parsers.w3x.wpm.War3MapWpm(null);
                wpm.getSize()[0]=128;wpm.getSize()[1]=128;wpm.setPathing(new short[128*128]);
                TestObjects.set(g,"pathingGrid",new com.etheller.warsmash.viewer5.handlers.w3x.environment.PathingGrid(wpm,new float[]{-2048,-2048}));
            } catch(java.io.IOException e){throw new RuntimeException(e);}
            TestObjects.set(g,"commandEvents",new com.etheller.warsmash.viewer5.handlers.w3x.simulation.campaign.CCommandEvents());
            TestObjects.set(g,"simulationRenderController",Proxy.newProxyInstance(getClass().getClassLoader(),new Class[]{SimulationRenderController.class},(p,m,a)->null));
            TestObjects.set(g,"commandErrorListener",Proxy.newProxyInstance(getClass().getClassLoader(),new Class[]{com.etheller.warsmash.viewer5.handlers.w3x.ui.command.CommandErrorListener.class},(p,m,a)->null));
            CGameplayConstants constants=TestObjects.allocate(CGameplayConstants.class);
            TestObjects.set(constants,"pawnItemRange",500f);TestObjects.set(constants,"pawnItemRate",0.7f);TestObjects.set(g,"gameplayConstants",constants);
            assertEquals(0,bag.giveItem(g,hero,item,false));
            on(hero,JassGameEventsWar3.EVENT_UNIT_DROP_ITEM,s->events.add("drop"));
            on(hero,JassGameEventsWar3.EVENT_UNIT_PAWN_ITEM,s->{
                assertSame(hero,s.getSellingUnit());assertSame(shop,s.getBuyingUnit());assertSame(item,s.getSoldItem());
                assertNull(item.getContainedInventory());events.add("pawn");
            });
        }
        void copy(CUnit from,CUnit to){
            try {for(Class<?> c=CUnit.class;c!=Object.class;c=c.getSuperclass())for(var f:c.getDeclaredFields())
                if(!java.lang.reflect.Modifier.isStatic(f.getModifiers())){f.setAccessible(true);f.set(to,f.get(from));}}
            catch(Exception e){throw new RuntimeException(e);}
        }
        void sell(){new CPlayerUnitOrderExecutor(g,0).issueDropItemAtTargetOrder(1,-101,OrderIds.dropitem,103,2,false);}
        void intact(){assertSame(item,bag.getItemInSlot(0));assertEquals(0,player.getGold());assertTrue(events.isEmpty());}
    }
    static void on(CUnit u,JassGameEventsWar3 type,Consumer<CommonTriggerExecutionScope> action){
        u.addEvent(new CWidgetEvent(null,u,null,type,null){@Override public void fire(CWidget w,TriggerExecutionScope s){action.accept((CommonTriggerExecutionScope)s);}});
    }
    @Test void sellsDroppedLootAtMapRateWithNativeEventsAndNoSecondPayment(){
        F f=new F();f.sell();assertEquals(70,f.player.getGold());assertEquals(14,f.player.getLumber());
        assertEquals(List.of("drop","pawn"),f.events);assertTrue(f.item.isRemoved());assertNull(f.bag.getItemInSlot(0));
        f.sell();assertEquals(70,f.player.getGold());assertEquals(2,f.events.size());
    }
    @Test void nonPawnableAndBuyOnlyShopsDoNotConsumeItems(){
        F f=new F();f.item.setPawnable(false);f.sell();f.intact();
        f.item.setPawnable(true);f.shop.getAbilities().clear();f.shop.getAbilities().add(new CAbilitySellItems(104,List.of(ID),false));
        f.sell();f.intact();
    }
    @Test void disabledShopInventoryAndWrongOwnerFailClosed(){
        F f=new F();f.purchase.setDisabled(true,CAbilityDisableType.PLAYER);f.sell();f.intact();
        f.purchase.setDisabled(false,CAbilityDisableType.PLAYER);f.bag.setDisabled(true,CAbilityDisableType.PLAYER);f.sell();f.intact();
        f.bag.setDisabled(false,CAbilityDisableType.PLAYER);TestObjects.set(f.hero,"playerIndex",1);
        assertFalse(new COrderRpgPawn(0,101,103,2).isValid(f.g,f.hero));
    }
    @Test void smallerNativePawnRangeAndRpgCapBothApply(){
        F f=new F();TestObjects.set(f.hero,"x",351f);f.sell();f.intact();
        TestObjects.set(f.hero,"x",201f);TestObjects.set(f.g.getGameplayConstants(),"pawnItemRange",200f);f.sell();f.intact();
        TestObjects.set(f.hero,"x",200f);f.sell();assertTrue(f.item.isRemoved());
    }
    @Test void issuedOrderTeleportAndItemRemovalCannotPay(){
        F f=new F();f.hero.issued=()->TestObjects.set(f.hero,"x",999f);f.sell();f.intact();
        F removed=new F();removed.hero.issued=()->removed.g.removeItem(removed.item);removed.sell();assertEquals(0,removed.player.getGold());
    }
    @Test void dropTriggerConsumptionAndReentrantSaleCannotDoublePay(){
        F f=new F();on(f.hero,JassGameEventsWar3.EVENT_UNIT_DROP_ITEM,s->{f.sell();f.g.removeItem(f.item);});
        f.sell();assertEquals(0,f.player.getGold());assertFalse(f.events.contains("pawn"));
        F valid=new F();on(valid.hero,JassGameEventsWar3.EVENT_UNIT_DROP_ITEM,s->valid.sell());valid.sell();
        assertEquals(70,valid.player.getGold());assertEquals(List.of("drop","pawn"),valid.events);
    }
    @Test void pawnTriggerCanRemoveItemAndAwardMapReward(){
        F f=new F();on(f.hero,JassGameEventsWar3.EVENT_UNIT_PAWN_ITEM,s->{f.g.removeItem(f.item);f.player.addGold(3);});
        f.sell();assertEquals(73,f.player.getGold());assertTrue(f.item.isRemoved());
    }
    @Test void stackAndChargeCountsKeepNativeWholeItemPricing(){
        for(int charges:new int[]{1,3,20}){F f=new F();f.item.setCharges(charges);f.sell();assertEquals(70,f.player.getGold());assertTrue(f.item.isRemoved());}
    }
    @Test void delayedPacketAndReplayPreserveRangeGuardAndIdentity(){
        F f=new F();CPlayerCommandCodec.Encoder packet=new CPlayerCommandCodec.Encoder();
        packet.issueDropItemAtTargetOrder(1,-101,OrderIds.dropitem,103,2,false);byte[] bytes=packet.take();
        assertTrue(new LanCommandValidator().accept(0,bytes));
        CPlayerUnitOrderListenerDelaying delay=new CPlayerUnitOrderListenerDelaying(new CPlayerUnitOrderExecutor(f.g,0));
        CPlayerCommandCodec.decode(bytes,delay);TestObjects.set(f.hero,"x",900f);delay.publishDelayedActions();f.intact();
        TestObjects.set(f.hero,"x",20f);
        CPlayerCommandCodec.Encoder applied=new CPlayerCommandCodec.Encoder();CPlayerCommandRecorder recorder=new CPlayerCommandRecorder(f.g,0,applied);
        CPlayerCommandCodec.decode(bytes,recorder);assertArrayEquals(bytes,applied.take());
        f.g.getPlayerCommandLog().getEntries().get(0).applyTo(new CPlayerUnitOrderExecutor(f.g,0));assertEquals(70,f.player.getGold());
    }
    @Test void receivingInventoryTakesPrecedenceOverPawn(){
        F f=new F();f.shop.getAbilities().add(new CAbilityInventory(110,UNIT,UNIT,true,true,false,false,1,List.of()));
        assertFalse(CItemPawn.accepts(f.g,f.shop));f.sell();f.intact();
    }
    @Test void mapOrderCannotReplaceItemWithReusedHandle(){
        F f=new F();f.hero.issued=()->{
            f.g.removeItem(f.item);
            CItem replacement=new CItem(103,0,0,100,ID,f.itemType);
            ((Map<Integer,CItem>)TestObjects.get(f.g,"handleIdToItem")).put(103,replacement);
            assertEquals(0,f.bag.giveItem(f.g,f.hero,replacement,false));
        };
        f.sell();assertEquals(0,f.player.getGold());assertNotNull(f.bag.getItemInSlot(0));assertFalse(f.events.contains("pawn"));
    }
    @Test void nativeWorldHandOverUsesSamePawnAndStopsIfItemLeavesInventory(){
        F f=new F();var behavior=new com.etheller.warsmash.viewer5.handlers.w3x.simulation.behaviors.inventory.CBehaviorGiveItemToHero(f.hero,f.bag);
        assertSame(behavior,behavior.reset(f.g,f.item,f.shop));
        TestObjects.call(behavior,"update",new Class[]{CSimulation.class,boolean.class},f.g,true);
        assertEquals(70,f.player.getGold());assertTrue(f.item.isRemoved());
        assertEquals(false,TestObjects.call(behavior,"checkTargetStillValid",new Class[]{CSimulation.class},f.g));
    }
}
