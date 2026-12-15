package com.etheller.warsmash.viewer5.handlers.w3x.simulation.behaviors;

import static org.junit.jupiter.api.Assertions.*;
import org.junit.jupiter.api.Test;
import com.etheller.warsmash.testing.RpgAttackFixture;

class RpgAttackSoundTest {
    @Test void emptySwingSoundsOnlyOnceAtRelease() {
        var f = new RpgAttackFixture();
        f.empty();
        assertEquals(0, f.swingSounds);
        f.seconds(0.1f);
        assertEquals(0, f.swingSounds);
        f.seconds(0.15f);
        assertEquals(1, f.swingSounds);
        f.seconds(2f);
        assertEquals(1, f.swingSounds);
        assertEquals(0, f.weapon.launches);
    }

    @Test void interruptedWindupMakesNoSound() {
        var f = new RpgAttackFixture();
        f.empty(); f.step();
        f.attack.end(f.game, true);
        f.unit.current = f.unit.idle;
        f.seconds(2f);
        assertEquals(1, f.animations);
        assertEquals(0, f.swingSounds);
    }

    @Test void targetedAttackKeepsItsExistingSoundPath() {
        var f = new RpgAttackFixture();
        f.targeted(); f.seconds(2f);
        assertEquals(1, f.weapon.launches);
        assertEquals(0, f.swingSounds);
    }

    @Test void repeatedFastSwingsEachSoundOnce() {
        var f = new RpgAttackFixture();
        f.weapon.setAttackSpeedBonus(1f);
        for (int i = 0; i < 4; i++) {
            f.empty(); f.seconds(0.55f);
            assertEquals(i + 1, f.swingSounds);
        }
        f.seconds(2f);
        assertEquals(4, f.animations);
        assertEquals(4, f.swingSounds);
        for (int i = 1; i < f.swingSoundTicks.size(); i++) {
            assertTrue(f.swingSoundTicks.get(i) > f.swingSoundTicks.get(i - 1));
        }
    }
}
