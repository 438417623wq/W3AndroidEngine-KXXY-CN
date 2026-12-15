package com.etheller.warsmash.viewer5.handlers.w3x.simulation.behaviors;
import static org.junit.jupiter.api.Assertions.*;
import org.junit.jupiter.api.Test;
import com.etheller.warsmash.testing.*;
import com.etheller.warsmash.viewer5.handlers.w3x.simulation.orders.OrderIds;
import com.etheller.warsmash.viewer5.handlers.w3x.simulation.abilities.targeting.AbilityPointTarget;
import com.etheller.warsmash.viewer5.handlers.w3x.simulation.util.BooleanAbilityActivationReceiver;

class RpgAttackBehaviorTest {
 @Test void emptySwingAnimatesOnceWithoutDamageOrHitEffects() {
  var f=new RpgAttackFixture(); f.empty(); f.seconds(2f);
  assertEquals(1,f.animations); assertEquals(0,f.weapon.launches);
  assertEquals(0,f.unit.preModifiers); assertEquals(0,f.unit.modifiers);
  assertInstanceOf(CBehaviorRpgIdle.class,f.unit.current);
  assertEquals(0,f.unit.autoAcquires);
 }
 @Test void targetSwingHitsOnceAndDoesNotAutoRepeatAfterRelease() {
  var f=new RpgAttackFixture(); f.targeted(); f.seconds(3f);
  assertEquals(1,f.animations); assertEquals(1,f.weapon.launches);
  assertEquals(1,f.enemy.attacked); assertEquals(1,f.unit.preModifiers);
  assertEquals(1,f.unit.modifiers); assertEquals(0,f.unit.autoAcquires);
 }
 @Test void emptyToTargetAndTargetToEmptyShareTheSameCooldown() {
  var f=new RpgAttackFixture(); f.empty(); f.seconds(0.6f);
  f.targeted(); f.seconds(0.15f); assertEquals(1,f.animations);
  f.seconds(0.5f); assertEquals(2,f.animations); assertEquals(1,f.weapon.launches);
  f.empty(); f.seconds(0.15f); assertEquals(2,f.animations);
  f.seconds(1f); assertEquals(3,f.animations); assertEquals(1,f.weapon.launches);
 }
 @Test void rapidNewOrdersCannotBypassCooldown() {
  var f=new RpgAttackFixture(); f.empty(); f.step();
  for(int i=0;i<10;i++){f.empty();f.step();}
  assertEquals(1,f.animations);
 }
 @Test void attackSpeedChangesTheEmptySwingCadence() {
  var f=new RpgAttackFixture(); f.weapon.setAttackSpeedBonus(1f);
  f.empty(); f.seconds(0.3f); f.empty(); f.seconds(0.3f);
  assertEquals(2,f.animations);
 }
 @Test void attackSpeedBuffRescalesRemainingCooldownWhileIdle() {
  var f=new RpgAttackFixture(); f.empty(); f.seconds(0.6f);
  int before=f.unit.getCooldownEndTime(); f.weapon.setAttackSpeedBonus(1f); f.step();
  assertTrue(f.unit.getCooldownEndTime()<before);
  f.weapon.setAttackSpeedBonus(0f); int fast=f.unit.getCooldownEndTime(); f.step();
  assertTrue(f.unit.getCooldownEndTime()>fast);
 }
 @Test void shortCooldownCannotTurnSingleSwingIntoContinuousAttack() {
  var f=new RpgAttackFixture(); f.weapon.setCooldownTime(0.1f);
  f.empty(); f.seconds(2f); assertEquals(1,f.animations);
 }
 @Test void outOfRangeTargetDoesNotStartAttackOrMove() {
  var f=new RpgAttackFixture(); f.enemy.px=1000;
  f.targeted(); f.seconds(1f); assertEquals(0,f.animations);
  assertInstanceOf(CBehaviorRpgIdle.class,f.unit.current);
 }
 @Test void targetLeavingRangeCancelsWindupWithoutChasing() {
  var f=new RpgAttackFixture(); f.targeted(); f.step(); f.enemy.px=1000;
  f.unit.current=f.attack.update(f.game); f.seconds(1f);
  assertEquals(0,f.weapon.launches); assertInstanceOf(CBehaviorRpgIdle.class,f.unit.current);
 }
 @Test void disabledDeadAndStunnedUnitsCannotIssueRpgAttack() {
  var f=new RpgAttackFixture(); var receiver=new BooleanAbilityActivationReceiver();
  f.unit.stunned=true;
  f.ability.checkCanUse(f.game,f.unit,0,OrderIds.rpgattack,false,receiver); assertFalse(receiver.isOk());
  f.unit.stunned=false; TestObjects.set(f.unit,"life",0f);
  f.ability.checkCanUse(f.game,f.unit,0,OrderIds.rpgattack,false,receiver); assertFalse(receiver.isOk());
  TestObjects.set(f.unit,"life",100f); TestObjects.set(f.unit,"disableAttacks",true);
  f.ability.checkCanUse(f.game,f.unit,0,OrderIds.rpgattack,false,receiver); assertFalse(receiver.isOk());
 }
 @Test void ordinaryAttackResetClearsRpgSingleSwingMode() {
  var f=new RpgAttackFixture(); f.empty(); f.seconds(1.1f);
  f.unit.current=f.attack.reset(f.game,OrderIds.attack,f.weapon,f.enemy,true,CBehaviorAttackListener.DO_NOTHING);
  f.seconds(2.5f); assertFalse(f.attack.isRpgSingleSwing()); assertTrue(f.weapon.launches>=2);
 }
 @Test void emptyDirectionUsesPointTargetWithoutWalkingToIt() {
  var f=new RpgAttackFixture(); var point=new AbilityPointTarget(-500,400);
  f.unit.current=f.ability.begin(f.game,f.unit,0,OrderIds.rpgattack,false,point);
  assertSame(point,f.attack.getTarget()); assertTrue(f.attack.isWithinRange(f.game));
  f.seconds(1f); assertEquals(0,f.unit.getX()); assertEquals(0,f.unit.getY());
 }
}
