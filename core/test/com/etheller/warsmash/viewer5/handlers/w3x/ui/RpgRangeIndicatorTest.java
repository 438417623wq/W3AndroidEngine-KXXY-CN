package com.etheller.warsmash.viewer5.handlers.w3x.ui;

import static org.junit.jupiter.api.Assertions.*;
import java.util.List;
import org.junit.jupiter.api.Test;
import com.etheller.warsmash.testing.*;
import com.etheller.warsmash.viewer5.handlers.w3x.simulation.abilities.targeting.AbilityPointTarget;

class RpgRangeIndicatorTest {
	@Test void weaponCircleReadsCurrentWeaponAndNeverUsesSearchDistance() {
		final var f = new RpgAttackFixture();
		assertEquals(128f, RpgRangeIndicator.attackRange(f.unit));
		f.weapon.setRange(600);
		assertEquals(600f, RpgRangeIndicator.attackRange(f.unit));
		final var alternate = new RpgAttackFixture.Weapon();
		alternate.setRange(900);
		f.unit.attacks = List.of(f.weapon, alternate);
		f.unit.current = f.attack.resetRpg(f.game, alternate, new AbilityPointTarget(900, 0), true);
		assertEquals(900f, RpgRangeIndicator.attackRange(f.unit));
		f.unit.attacks = List.of();
		assertEquals(0f, RpgRangeIndicator.attackRange(f.unit));
	}

	@Test void skillCircleUsesFullCurrentRangeAndClampsLandingPoint() {
		final var f = new RpgAttackFixture();
		final var data = new MobileAimShape();
		data.shape = MobileAimShape.Shape.AREA;
		data.range = 2400;
		data.area = 300;
		final var geometry = new RpgRangeIndicator();
		geometry.skill(f.unit, data, true, 5000, 0);
		assertEquals(2400f, geometry.range);
		assertEquals(2400f, geometry.x);
		assertEquals(300f, geometry.area);
		data.range = 700;
		data.area = 175;
		geometry.skill(f.unit, data, true, 5000, 0);
		assertEquals(700f, geometry.x);
		assertEquals(175f, geometry.area);
	}

	@Test void selfCenteredSpellStaysAtCasterAndUnknownRangeIsNotInvented() {
		final var f = new RpgAttackFixture();
		f.unit.px = 100; f.unit.py = 200;
		final var data = new MobileAimShape();
		data.shape = MobileAimShape.Shape.AROUND; data.area = 250;
		final var geometry = new RpgRangeIndicator();
		geometry.skill(f.unit, data, true, 5000, 0);
		assertEquals(100f, geometry.x);
		assertEquals(200f, geometry.y);
		assertEquals(250f, geometry.area);
		data.shape = MobileAimShape.Shape.POINT; data.area = Float.NaN; data.range = Float.POSITIVE_INFINITY;
		geometry.skill(f.unit, data, false, 0, 0);
		assertEquals(0f, geometry.range);
		assertEquals(0f, geometry.area);
	}

	@Test void previewIsAvailableOnPressBeforeAnyDrag() {
		final var f = new RpgAttackFixture();
		final var data = new MobileAimShape();
		data.shape = MobileAimShape.Shape.LINE; data.range = 800; data.area = 100;
		final var geometry = new RpgRangeIndicator();
		geometry.skill(f.unit, data, false, 0, 0);
		assertEquals(400f, geometry.x);
		assertEquals(800f, geometry.range);
		assertEquals(MobileAimShape.Shape.LINE, geometry.shape);
	}
}
