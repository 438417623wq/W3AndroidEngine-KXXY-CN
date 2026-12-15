package com.etheller.warsmash.viewer5.handlers.w3x.ui;
import static org.junit.jupiter.api.Assertions.*;
import java.lang.reflect.*;
import java.util.*;
import org.junit.jupiter.api.Test;
import com.etheller.warsmash.testing.*;
import com.etheller.warsmash.input.touch.*;
import com.etheller.warsmash.viewer5.handlers.w3x.War3MapViewer;
import com.etheller.warsmash.viewer5.handlers.w3x.simulation.*;
import com.etheller.warsmash.viewer5.handlers.w3x.simulation.players.*;
import com.etheller.warsmash.viewer5.handlers.w3x.simulation.orders.OrderIds;

class RpgAttackInputTest {
 @Test void emptyTapSendsSynchronizedSwingInsteadOfAttackMove() {
  var f=new Fixture(); assertTrue(f.swing(0,false,0,0));
  assertEquals("issuePointOrder",f.methods.get(0)); assertEquals(OrderIds.rpgattack,f.orders.get(0)[2]);
  assertEquals(64f,f.orders.get(0)[3]); assertEquals(0f,f.orders.get(0)[4]);
 }
 @Test void explicitDirectionIsSentToSimulation() {
  var f=new Fixture(); assertTrue(f.swing(0,true,-40,90));
  assertEquals(-40f,f.orders.get(0)[3]); assertEquals(90f,f.orders.get(0)[4]);
 }
 @Test void onlyEnemiesWithinWeaponRangeAreSelected() {
  var f=new Fixture(); f.sim.enemy.px=300; f.sim.units.add(f.sim.enemy); f.swing(0,false,0,0);
  assertEquals("issuePointOrder",f.methods.get(0));
  var g=new Fixture(); g.sim.units.add(g.sim.enemy); g.swing(0,false,0,0);
  assertEquals("issueTargetOrder",g.methods.get(0)); assertEquals(102,g.orders.get(0)[3]);
 }
 @Test void hiddenInvulnerableAlliedAndUnhittableUnitsAreExcluded() {
  for(int state=0;state<4;state++) {
   var f=new Fixture(); f.sim.units.add(f.sim.enemy);
   if(state==0) f.sim.enemy.hidden=true;
   if(state==1) f.sim.enemy.invulnerable=true;
   if(state==2) TestObjects.set(f.sim.enemy,"playerIndex",0);
   if(state==3) f.sim.enemy.unhittable=true;
   f.swing(0,false,0,0); assertEquals("issuePointOrder",f.methods.get(0));
  }
 }
 @Test void minionAndBuildingButtonsKeepTheirTargetFilters() {
  var f=new Fixture(); f.sim.enemy.hero=true; f.sim.units.add(f.sim.enemy);
  f.swing(1,false,0,0); assertEquals("issuePointOrder",f.methods.get(0));
  var g=new Fixture(); g.sim.units.add(g.sim.enemy);
  g.swing(2,false,0,0); assertEquals("issuePointOrder",g.methods.get(0));
  var h=new Fixture(); h.sim.enemy.building=true; h.sim.units.add(h.sim.enemy);
  h.swing(2,false,0,0); assertEquals("issueTargetOrder",h.methods.get(0));
 }
 @Test void manualLockBeatsNearerEnemyButNeverExtendsRange() {
  var f=new Fixture(); f.sim.units.add(f.sim.enemy);
  var locked=RpgAttackFixture.makeUnit(110,1); locked.px=120; f.sim.units.add(locked);
  TestObjects.set(f.rpg,"manualLockedEnemy",locked); f.swing(0,false,0,0);
  assertEquals(110,f.orders.get(0)[3]);
  var g=new Fixture(); g.sim.units.add(g.sim.enemy); locked.px=900;
  TestObjects.set(g.rpg,"manualLockedEnemy",locked); g.swing(0,false,0,0);
  assertEquals(102,g.orders.get(0)[3]);
 }
 @Test void heldAttackStartsAtThresholdAndReleaseDoesNotAddAnExtraSwing() throws Exception {
  var f=new Fixture(); f.begin(); f.held(179_999_999L); assertTrue(f.orders.isEmpty());
  f.held(180_000_000L); assertEquals(1,f.orders.size()); f.release(false); assertEquals(1,f.orders.size());
 }
 @Test void shortTapFiresOnReleaseAndCancelDoesNothing() throws Exception {
  var f=new Fixture(); f.begin(); f.release(false); assertEquals(1,f.orders.size());
  var g=new Fixture(); g.begin(); g.release(true); assertTrue(g.orders.isEmpty());
 }
 @Test void dragSuppressesHoldAndUnitChangeCannotRedirectHeldAttack() {
  var f=new Fixture(); f.begin(); TestObjects.set(f.rpg,"actionDragged",true); f.held(500_000_000L);
  assertTrue(f.orders.isEmpty()); TestObjects.set(f.rpg,"actionDragged",false);
  TestObjects.call(f.rpg,"updateHeldAttack",new Class<?>[]{CUnit.class,long.class},f.sim.enemy,2_000_000_000L);
  assertTrue(f.orders.isEmpty());
 }
 @Test void cooldownAndPendingNetworkOrderBlockDuplicateInputs() {
  var f=new Fixture(); f.sim.unit.setCooldownEndTime(99); assertFalse(f.swing(0,false,0,0));
  f.sim.unit.setCooldownEndTime(0); assertTrue(f.swing(0,false,0,0)); assertFalse(f.swing(0,false,0,0));
  assertEquals(1,f.orders.size());
 }
 @Test void heldInputRepeatsAfterCooldownAndFindsNewEnemy() {
  var f=new Fixture(); f.begin(); f.held(200_000_000L); f.sim.empty(); f.sim.seconds(1.1f);
  f.sim.units.add(f.sim.enemy);
  TestObjects.call(f.rpg,"trackPendingOrders",new Class<?>[]{CUnit.class,long.class},f.sim.unit,System.nanoTime()+1_000_000_000L);
  f.held(1_400_000_000L); assertEquals(2,f.orders.size()); assertEquals("issueTargetOrder",f.methods.get(1));
 }
 @Test void movementProtectionEndsAtDamagePointEvenIfUiMissedWindupFrame() {
  var f=new Fixture(); f.swing(0,false,0,0); f.sim.empty(); f.sim.step();
  assertTrue(f.busy()); f.sim.seconds(0.25f);
  TestObjects.call(f.rpg,"trackPendingOrders",new Class<?>[]{CUnit.class,long.class},f.sim.unit,System.nanoTime());
  assertFalse(f.busy());
 }
 @Test void cancelledPointersCannotKeepAutoAttacking() {
  var f=new Fixture(); f.begin(); TestObjects.call(f.rpg,"cancelAllPointers",new Class<?>[0]);
  f.held(1_000_000_000L); assertTrue(f.orders.isEmpty());
 }
 @Test void currentTargetStaysSelectedAfterSingleSwingEnds() {
  var f=new Fixture(); f.sim.units.add(f.sim.enemy); f.swing(0,false,0,0);
  f.sim.targeted(); f.sim.seconds(1.1f);
  var nearer=RpgAttackFixture.makeUnit(111,1); nearer.px=20; f.sim.units.add(nearer);
  TestObjects.call(f.rpg,"trackPendingOrders",new Class<?>[]{CUnit.class,long.class},f.sim.unit,System.nanoTime()+1_000_000_000L);
  f.swing(0,false,0,0); assertEquals(102,f.orders.get(1)[3]);
 }
 @Test void joystickReleaseDoesNotReactivateAutomaticAttacks() {
  var f=new Fixture();
  TestObjects.call(f.rpg,"stopWalkingIfNotBusy",new Class<?>[0]); assertTrue(f.orders.isEmpty());
  f.sim.unit.current=null;
  TestObjects.call(f.rpg,"stopWalkingIfNotBusy",new Class<?>[0]);
  assertEquals(OrderIds.rpgstop,f.orders.get(0)[2]);
  var idle=f.sim.ability.beginNoTarget(f.sim.game,f.sim.unit,0,OrderIds.rpgstop,false);
  assertSame(idle,idle.update(f.sim.game)); assertEquals(0,f.sim.unit.autoAcquires);
 }
 static class Fixture {
  final RpgAttackFixture sim=new RpgAttackFixture();
  final MeleeUI ui=TestObjects.allocate(MeleeUI.class);
  final MeleeUIRpg rpg=new MeleeUIRpg(ui);
  final List<String> methods=new ArrayList<>(); final List<Object[]> orders=new ArrayList<>();
  Fixture(){
   var player=TestObjects.allocate(CPlayer.class);
   TestObjects.set(player,"heroes",List.of(sim.unit));
   TestObjects.set(player,"alliances",new EnumSet[]{EnumSet.allOf(CAllianceType.class),EnumSet.noneOf(CAllianceType.class)});
   TestObjects.set(sim.game,"players",List.of(player)); TestObjects.set(sim.game,"destructables",List.of());
   var viewer=TestObjects.allocate(War3MapViewer.class); TestObjects.set(viewer,"simulation",sim.game);
   TestObjects.set(ui,"war3MapViewer",viewer); TestObjects.set(ui,"localPlayer",player);
   TestObjects.set(ui,"scriptDialogs",List.of()); ui.userControlEnabled=true; ui.userUIEnabled=true;
   TestObjects.set(ui,"commands",new MeleeUICommands(ui));
   TestObjects.set(ui,"unitOrderListener",Proxy.newProxyInstance(CPlayerUnitOrderListener.class.getClassLoader(),
    new Class<?>[]{CPlayerUnitOrderListener.class},(p,m,a)->{methods.add(m.getName());orders.add(a);return null;}));
   TestObjects.set(rpg,"unit",720f); TestObjects.set(rpg,"layoutHeight",720);
  }
  boolean swing(int kind,boolean direction,float x,float y){return (Boolean)TestObjects.call(rpg,"issueRpgSwing",
   new Class<?>[]{int.class,CUnit.class,boolean.class,float.class,float.class},kind,null,direction,x,y);}
  boolean busy(){return (Boolean)TestObjects.call(rpg,"isBusyCastingOrSwinging",new Class<?>[]{CUnit.class},sim.unit);}
  void begin(){
   Enum<?> old=(Enum<?>)TestObjects.get(rpg,"actionKind"); Object attack=null;
   for(Object v:old.getDeclaringClass().getEnumConstants())if(((Enum<?>)v).name().equals("ATTACK"))attack=v;
   TestObjects.call(rpg,"beginAction",new Class<?>[]{int.class,old.getDeclaringClass(),int.class,float.class,float.class},7,attack,0,100f,100f);
   TestObjects.set(rpg,"actionDownAt",1_000_000_000L);
  }
  void held(long age){TestObjects.call(rpg,"updateHeldAttack",new Class<?>[]{CUnit.class,long.class},sim.unit,1_000_000_000L+age);}
  void release(boolean cancel)throws Exception {
   Field installed=TouchInputRouter.class.getDeclaredField("installed"); installed.setAccessible(true); Object old=installed.get(null);
   try {installed.set(null,new TouchInputRouter(TouchSettings.defaults(1f,ControlScheme.RPG),()->0L,false));
    assertTrue(rpg.pointerUp(7,100f,620f,cancel));}finally{installed.set(null,old);}
  }
 }
}
