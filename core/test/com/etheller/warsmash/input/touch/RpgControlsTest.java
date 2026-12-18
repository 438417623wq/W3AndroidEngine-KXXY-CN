package com.etheller.warsmash.input.touch;

import static org.junit.jupiter.api.Assertions.*;
import org.junit.jupiter.api.Test;
import com.etheller.warsmash.input.touch.RpgHudLayout.ModuleConfig;

class RpgControlsTest {
	private RpgControls at(RpgHudLayout layout, int w, int h) {
		RpgControls controls = new RpgControls();
		controls.layout(layout, w, h, false, false);
		return controls;
	}

	@Test void movingAndResizingEachKeyLeavesEverySiblingUntouched() {
		for (int width : new int[] { 1280, 1920, 2608 }) {
			int height = width == 2608 ? 1200 : 720;
			RpgHudLayout initial = RpgHudLayout.defaultLayout();
			RpgControls base = at(initial, width, height);
			assertEquals(43, base.bounds.size());
			for (String id : base.bounds.keySet()) {
				assertNotNull(RpgControls.label(id));
				ModuleConfig edited = new ModuleConfig(-.11f, .07f, .7f, .35f, false).options(true, 1.4f, 1);
				RpgHudLayout saved = RpgHudLayout.read(initial.withModule(id, edited).toJson());
				RpgControls changed = at(saved, width, height);
				assertFalse(saved.module(id).visible);
				assertTrue(saved.module(id).locked);
				assertEquals(1.4f, saved.module(id).hitScale);
				assertEquals(1, saved.module(id).layer);
				assertEquals(.35f, saved.module(id).alpha);
				for (String other : base.bounds.keySet()) {
					RpgControls.Box a = base.bounds.get(other), b = changed.bounds.get(other);
					assertTrue(b.x >= 0 && b.y >= 0 && b.x+b.w <= width+.001 && b.y+b.h <= height+.001, other);
					if (id.equals(other)) {
						assertEquals(a.w * .7f, b.w, .01f, id);
						assertTrue(a.cx() != b.cx() || a.cy() != b.cy(), id);
					} else {
						assertEquals(a.x, b.x, other);
						assertEquals(a.y, b.y, other);
						assertEquals(a.w, b.w, other);
						assertEquals(a.h, b.h, other);
					}
				}
			}
		}

	}

	@Test void oldCombatAnchorIsAppliedOnceAndHiddenKeysCanBeRestoredIndividually() {
		RpgHudLayout old = RpgHudLayout.read("{\"v\":2,\"modules\":{\"combat\":{\"dx\":-0.08,\"dy\":0.06,\"s\":1.2,\"v\":false,\"a\":0.7}}}");
		assertEquals(.7f, old.module("attackCircle").alpha);
		assertFalse(old.module("attackCircle").visible);
		RpgControls a = at(old, 1920, 1080);
		assertEquals(1920*.92-1080*1.2*.195, a.attackCircle.cx(), .01);
		assertEquals(1080*(1.2*.182+.06), a.attackCircle.cy(), .01);
		RpgHudLayout restored = old.withModule("minionCircle", ModuleConfig.defaults());
		assertTrue(restored.module("combat").visible);
		assertTrue(restored.module("minionCircle").visible);
		assertFalse(restored.module("attackCircle").visible);
		assertFalse(restored.module("gateCircle").visible);
	}

	@Test void defaultCombatButtonsStayClearOfTheItemGridAndPageKey() {
		RpgHudLayout layout = RpgHudLayout.defaultLayout();
		for (int width : new int[] { 1280, 1600, 1920 }) {
			RpgControls keys = at(layout, width, 720);
			float[] orb = new float[3];
			for (int i = 0; i < 7; i++) {
				if (i < 4) layout.skillGeometry(i, width, 720, orb);
				else layout.extraSkillGeometry(i - 4, width, 720, orb);
				for (RpgControls.Box b : keys.itemSkillCircles)
					assertTrue(Math.hypot(orb[0]-b.cx(), orb[1]-b.cy()) > orb[2]+b.w/2);
				RpgControls.Box page = keys.skillPageCircle;
				assertTrue(Math.hypot(orb[0]-page.cx(), orb[1]-page.cy()) > orb[2]+page.w/2);
			}
		}
	}

	@Test void passiveBadgeEditsAreIndependentAndKeepSquareShape() {
		RpgHudLayout layout = RpgHudLayout.defaultLayout();
		RpgHudLayout other = layout.withModule("passive2", new ModuleConfig(.1f, .1f, 2f, .4f, true));
		float[] a = new float[4], b = new float[4];
		for (int i = 0; i < 7; ++i) {
			layout.passiveCellGeometry(i, 7, 1920, 1080, a);
			other.passiveCellGeometry(i, 7, 1920, 1080, b);
			if (i != 1) assertArrayEquals(a, b);
			else { assertEquals(a[2] * 2, b[2]); assertEquals(b[2], b[3]); }
		}
	}
}
