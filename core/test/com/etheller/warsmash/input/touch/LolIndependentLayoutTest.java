package com.etheller.warsmash.input.touch;

import static org.junit.jupiter.api.Assertions.*;
import org.junit.jupiter.api.Test;

class LolIndependentLayoutTest {
    @Test
    void oldUtilityButtonsKeepTheirCombatOffsetsAndScaleAfterMigrationAndReload() {
        RpgHudLayout old = RpgHudLayout.read("{\"v\":2,\"modules\":{\"combat\":{\"dx\":-0.15,\"dy\":0.08,\"s\":1.2,\"a\":0.6}}}");
        assertNotNull(old);
        for (RpgHudLayout layout : new RpgHudLayout[] { old, RpgHudLayout.read(old.toJson()) }) {
            for (int slot = 4; slot < 8; slot++) {
                float[] xy = new float[3];
                layout.lolSkillGeometry(slot, 1920, 1080, xy);
                assertEquals(1920 - 1080 * 1.2f * (.10f + (7 - slot) * .115f) - .15f * 1920, xy[0], .002f);
                assertEquals(1080 * 1.2f * .62f + .08f * 1080, xy[1], .002f);
                assertEquals(1080 * 1.2f * .043f, xy[2], .002f);
                assertEquals(.6f, layout.module(RpgHudLayout.lolSkillModuleId(slot)).alpha, .001f);
            }
        }
    }

    @Test
    void eachOfEightSkillsChangesAloneAndCombatCannotMoveThemAfterSave() {
        RpgHudLayout base = RpgHudLayout.lolDefaultLayout();
        for (int target = 0; target < 8; target++) {
            String id = RpgHudLayout.lolSkillModuleId(target);
            RpgHudLayout edited = RpgHudLayout.read(base.withModule(id,
                    new RpgHudLayout.ModuleConfig(-.1f, .05f, .8f, .4f, true)).toJson());
            RpgHudLayout movedCombat = edited.withModule(RpgHudLayout.MOD_COMBAT,
                    new RpgHudLayout.ModuleConfig(-.2f, .1f, 1.3f, .25f, true));
            for (int slot = 0; slot < 8; slot++) {
                float[] before = new float[3], after = new float[3], attackMoved = new float[3];
                base.lolSkillGeometry(slot, 2400, 1080, before);
                edited.lolSkillGeometry(slot, 2400, 1080, after);
                movedCombat.lolSkillGeometry(slot, 2400, 1080, attackMoved);
                if (slot != target) assertArrayEquals(before, after, .001f);
                else { assertNotEquals(before[0], after[0]); assertEquals(.4f, edited.module(id).alpha, .001f); }
                assertArrayEquals(after, attackMoved, .001f);
            }
        }
    }

    @Test
    void utilityButtonsStayVisibleAndInsideEverySupportedScreenAtExtremeOffsets() {
        for (int[] screen : new int[][] { { 800, 480 }, { 1920, 1080 }, { 2400, 1080 }, { 720, 1280 } }) {
            for (int slot = 4; slot < 8; slot++) for (float offset : new float[] { -.85f, .85f }) {
                RpgHudLayout l = RpgHudLayout.lolDefaultLayout().withModule(RpgHudLayout.lolSkillModuleId(slot),
                        new RpgHudLayout.ModuleConfig(offset, offset, 1.45f, .5f, false)).forLol();
                float[] xy = new float[3]; l.lolSkillGeometry(slot, screen[0], screen[1], xy);
                assertTrue(l.module(RpgHudLayout.lolSkillModuleId(slot)).visible);
                assertTrue(xy[0] >= xy[2] && xy[0] + xy[2] <= screen[0]);
                assertTrue(xy[1] >= xy[2] && xy[1] + xy[2] <= screen[1]);
            }
        }
    }

    @Test
    void drawerShrinksWithoutShiftingRemainingRowsAndDoesNotFollowPickupEdits() {
        RpgHudLayout l = RpgHudLayout.defaultLayout();
        float[] six = new float[4], two = new float[4], rowSix = new float[4], rowTwo = new float[4];
        l.lootDrawerGeometry(6, 1920, 1080, six); l.lootDrawerGeometry(2, 1920, 1080, two);
        assertTrue(two[3] < six[3]); assertEquals(six[1] + six[3], two[1] + two[3], .001f);
        l.lootRowGeometry(0, 6, 1920, 1080, rowSix); l.lootRowGeometry(0, 2, 1920, 1080, rowTwo);
        assertArrayEquals(rowSix, rowTwo, .001f);
        RpgHudLayout changed = l.withModule(RpgHudLayout.MOD_PICKUP,
                new RpgHudLayout.ModuleConfig(-.3f, .3f, 1.45f, .5f, true));
        changed.lootDrawerGeometry(2, 1920, 1080, rowTwo); assertArrayEquals(two, rowTwo, .001f);
        changed = RpgHudLayout.read(changed.withModule(RpgHudLayout.MOD_LOOT_DRAWER,
                new RpgHudLayout.ModuleConfig(.1f, .1f, 1.2f, .5f, true)).toJson());
        changed.lootDrawerGeometry(2, 1920, 1080, rowTwo); assertNotEquals(two[0], rowTwo[0]);
        assertEquals(.5f, changed.module(RpgHudLayout.MOD_LOOT_DRAWER).alpha, .001f);
    }

    @Test
    void drawerAndItsActualRowsRemainInsideScreenAtExtremeSizesAndOffsets() {
        for (int[] size : new int[][] { { 800, 480 }, { 1920, 1080 }, { 2400, 1080 }, { 720, 1280 } }) {
            for (int count = 0; count <= 6; count++) for (float offset : new float[] { -.85f, 0f, .85f }) {
                RpgHudLayout l = RpgHudLayout.defaultLayout().withModule(RpgHudLayout.MOD_LOOT_DRAWER,
                        new RpgHudLayout.ModuleConfig(offset, offset, 1.45f, 1f, true));
                float[] box = new float[4]; l.lootDrawerGeometry(count, size[0], size[1], box);
                assertTrue(box[0] >= 0 && box[1] >= 0 && box[0] + box[2] <= size[0] && box[1] + box[3] <= size[1]);
                for (int row = 0; row < count; row++) {
                    float[] xy = new float[4]; l.lootRowGeometry(row, count, size[0], size[1], xy);
                    assertTrue(xy[0] >= box[0] && xy[1] >= box[1] - .001f);
                    assertTrue(xy[0] + xy[2] <= box[0] + box[2] + .001f);
                    assertTrue(xy[1] + xy[3] <= box[1] + box[3] + .001f);
                }
            }
        }
    }

    @Test
    void pickupAndListEntryRemainOnScreenAndDoNotOverlapAtAnyScale() {
        for (int[] size : new int[][] { { 800, 480 }, { 1920, 1080 }, { 2400, 1080 }, { 720, 1280 } }) {
            for (float offset : new float[] { -.85f, 0f, .85f }) for (float scale : new float[] { .65f, 1.45f }) {
                RpgHudLayout l = RpgHudLayout.defaultLayout().withModule(RpgHudLayout.MOD_PICKUP,
                        new RpgHudLayout.ModuleConfig(offset, offset, scale, 1f, true));
                float[] circle = new float[3], entry = new float[4];
                l.pickupGeometry(size[0], size[1], circle); l.lootToggleGeometry(size[0], size[1], entry);
                assertTrue(circle[0] >= circle[2] && circle[0] + circle[2] <= size[0]);
                assertTrue(circle[1] >= circle[2] && circle[1] + circle[2] <= size[1]);
                assertTrue(entry[0] >= 0 && entry[1] >= 0 && entry[0] + entry[2] <= size[0]);
                assertTrue(entry[1] + entry[3] < circle[1] - circle[2] + .001f);
            }
        }
    }

    @Test
    void modeSpecificStateDoesNotOverwriteTheOtherLayout() {
        RtsOverlayState state = RtsOverlayState.get();
        RpgHudLayout oldRpg = state.rpgLayout(), oldLol = state.customRpgLayout();
        try {
            RpgHudLayout rpg = RpgHudLayout.defaultLayout().withModule(RpgHudLayout.MOD_PICKUP,
                    new RpgHudLayout.ModuleConfig(-.2f, .1f, .8f, .7f, true));
            state.setRpgLayout(rpg);
            state.setCustomRpgLayout(RpgHudLayout.lolDefaultLayout().withModule(RpgHudLayout.MOD_SKILL_G,
                    new RpgHudLayout.ModuleConfig(-.1f, .2f, 1.3f, .6f, true)));
            assertSame(rpg, state.rpgLayout());
            assertEquals(-.1f, state.customRpgLayout().module(RpgHudLayout.MOD_SKILL_G).dx, .001f);
            assertEquals(0f, state.rpgLayout().module(RpgHudLayout.MOD_SKILL_G).dx, .001f);
        } finally { state.setRpgLayout(oldRpg); state.setCustomRpgLayout(oldLol); }
    }
}
