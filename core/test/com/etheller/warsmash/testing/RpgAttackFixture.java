package com.etheller.warsmash.testing;

import java.lang.reflect.Proxy;
import java.util.*;
import com.etheller.warsmash.util.WarsmashConstants;
import com.etheller.warsmash.viewer5.handlers.w3x.AnimationTokens.*;
import com.etheller.warsmash.viewer5.handlers.w3x.simulation.*;
import com.etheller.warsmash.viewer5.handlers.w3x.simulation.abilities.*;
import com.etheller.warsmash.viewer5.handlers.w3x.simulation.abilities.targeting.*;
import com.etheller.warsmash.viewer5.handlers.w3x.simulation.behaviors.*;
import com.etheller.warsmash.viewer5.handlers.w3x.simulation.combat.*;
import com.etheller.warsmash.viewer5.handlers.w3x.simulation.combat.attacks.*;
import com.etheller.warsmash.viewer5.handlers.w3x.simulation.combat.attacks.replacement.*;
import com.etheller.warsmash.viewer5.handlers.w3x.simulation.orders.*;
import com.etheller.warsmash.viewer5.handlers.w3x.simulation.timers.CTimer;
import com.etheller.warsmash.viewer5.handlers.w3x.simulation.util.AbilityTargetCheckReceiver;

/** Runs the real attack behavior and timer queue without loading map graphics. */
public final class RpgAttackFixture {
 public final CSimulation game = TestObjects.allocate(CSimulation.class);
 public final Unit unit = makeUnit(101, 0);
 public final Unit enemy = makeUnit(102, 1);
 public final Weapon weapon = new Weapon();
 public final CAbilityAttack ability = new CAbilityAttack(103);
 public final CBehaviorAttack attack = new CBehaviorAttack(unit);
 public final List<CUnit> units = new ArrayList<>();
 public int animations;
 public int swingSounds;
 public final List<Integer> swingSoundTicks = new ArrayList<>();
 public RpgAttackFixture() {
  TestObjects.set(game,"simulationRenderController", Proxy.newProxyInstance(
   getClass().getClassLoader(), new Class<?>[]{com.etheller.warsmash.viewer5.handlers.w3x.simulation.util.SimulationRenderController.class},
   (proxy,method,args)-> { if(method.getName().equals("spawnAttackSwingSound")){swingSounds++;swingSoundTicks.add(game.getGameTurnTick());}return null; }));
  TestObjects.set(game,"activeTimers",new LinkedList<CTimer>());
  TestObjects.set(game,"addedTimers",new ArrayList<CTimer>());
  TestObjects.set(game,"timerFiringExactTime",Double.NaN);
  TestObjects.set(game,"combatRandom",new Random(1));
  TestObjects.set(game,"units",units);
  unit.attacks = new ArrayList<>(List.of(weapon));
  unit.abilitiesForTest = List.of(ability);
  unit.attackForTest = attack;
  unit.idle = new CBehaviorRpgIdle(unit);
  unit.current = unit.idle;
  units.add(unit);
  enemy.px = 80;
  unit.setUnitAnimationListener((CUnitAnimationListener) Proxy.newProxyInstance(
   CUnitAnimationListener.class.getClassLoader(), new Class<?>[]{CUnitAnimationListener.class},
   (proxy,method,args)-> { if(method.getName().equals("playAnimationWithDuration")) animations++;
    return method.getReturnType()==boolean.class ? false : null; }));
 }
 public static Unit makeUnit(int handle, int owner) {
  Unit result=TestObjects.allocate(Unit.class);
  TestObjects.set(result,"handleId",handle);
  TestObjects.set(result,"playerIndex",owner);
  TestObjects.set(result,"life",100f);
  TestObjects.set(result,"unitType",TestObjects.allocate(CUnitType.class));
  result.queue=new LinkedList<>(); result.attacks=new ArrayList<>(); result.abilitiesForTest=List.of();
  return result;
 }
 public void empty() { unit.current=ability.begin(game,unit,0,OrderIds.rpgattack,false,new AbilityPointTarget(64,0)); }
 public void targeted() { unit.current=ability.begin(game,unit,0,OrderIds.rpgattack,false,enemy); }
 public void step() {
  if(unit.current instanceof CBehaviorAttack) unit.current=((CBehaviorAttack)unit.current).update(game,true);
  else unit.current=unit.current.update(game);
  TestObjects.set(game,"gameTurnTick",game.getGameTurnTick()+1);
  TestObjects.call(game,"fireDueTimers",new Class<?>[0]);
 }
 public void seconds(float seconds) { for(int i=0;i<(int)Math.ceil(seconds/WarsmashConstants.SIMULATION_STEP_TIME);i++) step(); }
 public static class Weapon extends CUnitAttackNormal {
  public int launches;
  public Weapon() { super(0.3f,0.2f,CAttackType.NORMAL,1f,10,1,2,0,128,0,true,
    EnumSet.of(CTargetType.GROUND),"",CWeaponType.NORMAL,EnumSet.noneOf(SecondaryTag.class)); }
  @Override public void launch(CSimulation game,CUnit source,AbilityTarget target,float damage,CUnitAttackListener listener) { launches++; }
 }
 public static class Unit extends CUnit {
  public float px,py;
  public boolean stunned,paused,hidden,invulnerable,building,hero,unhittable,movable;
  public CBehavior current,idle;
  public COrder currentOrder;
  public Runnable orderEvent;
  @Override public COrder getCurrentOrder(){return currentOrder;}
  @Override public void fireOrderEvents(CSimulation game,COrderTargetWidget order){if(orderEvent!=null)orderEvent.run();}
  @Override public void fireOrderEvents(CSimulation game,COrderNoTarget order){if(orderEvent!=null)orderEvent.run();}
  public CBehaviorAttack attackForTest;
  public Queue<COrder> queue;
  public List<CUnitAttack> attacks;
  public List<CAbility> abilitiesForTest;
  public int preModifiers,modifiers,attacked,autoAcquires;
  private Unit() { super(0,0,0f,0f,0f,null,0f,0f,0,0f,0,0,0,0,null); }
  @Override public float getX(){return px;}
  @Override public float getY(){return py;}
  @Override public boolean isPaused(){return paused;}
  @Override public boolean isStunnedBySpell(){return stunned;}
  @Override public boolean isMovementDisabled(){return !movable;}
  @Override public boolean isWhirlingAttackSuppressed(){return false;}
  @Override public boolean isHidden(){return hidden;}
  @Override public boolean isVisible(CSimulation game,int player){return !hidden;}
  @Override public boolean isInvulnerable(){return invulnerable;}
  @Override public boolean isBuilding(){return building;}
  @Override public boolean isHero(){return hero;}
  @Override public boolean isUnitType(com.etheller.warsmash.viewer5.handlers.w3x.simulation.unit.CUnitTypeJass type){return false;}
  @Override public boolean canBeTargetedBy(CSimulation game,CUnit source,Set<CTargetType> allowed,AbilityTargetCheckReceiver<CWidget> receiver){if(!unhittable)receiver.targetOk(this);return !unhittable;}
  @Override public double distance(AbilityTarget target){return Math.hypot(target.getX()-px,target.getY()-py);}
  @Override public boolean canReach(AbilityTarget target,float range){return distance(target)<=range;}
  @Override public CBehavior getCurrentBehavior(){return current;}
  @Override public CBehaviorAttack getAttackBehavior(){return attackForTest;}
  @Override public CBehavior pollNextOrderBehavior(CSimulation game){return idle;}
  @Override public void beginBehavior(CSimulation game,CBehavior next){current=next;}
  @Override public Queue<COrder> getOrderQueue(){return queue;}
  @Override public List<CUnitAttack> getCurrentAttacks(){return attacks;}
  @Override public List<CAbility> getAbilities(){return abilitiesForTest;}
  @Override public <T extends CAbility>T getFirstAbilityOfType(Class<T> type){for(CAbility a:abilitiesForTest)if(type.isInstance(a))return type.cast(a);return null;}
  @Override public boolean autoAcquireIdleTargets(CSimulation game,boolean disableMove){autoAcquires++;return false;}
  @Override public void fireBehaviorChangeEvent(CSimulation game,CBehavior b,boolean ongoing){}
  @Override public void fireAttackedEvents(CSimulation game,CUnit attacker){attacked++;}
  @Override public CUnitAttackSettings checkForAttackPreLaunchModification(CSimulation game,AbilityTarget t,CUnitAttack a,CUnitAttackSettings s){preModifiers++;return s;}
  @Override public CUnitAttackSettings checkForAttackModification(CSimulation game,AbilityTarget t,CUnitAttack a,CUnitAttackSettings s){modifiers++;return s;}
 }
}
