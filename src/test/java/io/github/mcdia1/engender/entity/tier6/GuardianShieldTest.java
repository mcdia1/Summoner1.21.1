package io.github.mcdia1.engender.entity.tier6;

import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class GuardianShieldTest {
    @Test void onlyOverflowReachesHealth() {
        GuardianShield shield = new GuardianShield();
        shield.restore(100, 75, 0);
        assertEquals(0, shield.absorb(20, 100));
        assertEquals(55, shield.power());
        assertEquals(5, shield.absorb(60, 100));
        assertEquals(0, shield.power());
        assertEquals(8, shield.absorb(8, 100));
        shield.restore(100, 20, 0);
        assertEquals(0, shield.absorb(20, 100));
        assertEquals(0, shield.power());
    }

    @Test void damageRestartsDelayAndOfflineTimeCannotGrantPower() {
        GuardianShield shield = new GuardianShield();
        shield.restore(16000, 80, 0);
        shield.absorb(80, 2);
        assertFalse(shield.tick(true, 200));
        shield.absorb(1, 2);
        assertEquals(2, shield.delay());
        GuardianShield loaded = new GuardianShield();
        loaded.restore(16000, shield.power(), shield.delay());
        assertFalse(loaded.tick(true, 200));
        assertFalse(loaded.tick(true, 200));
        assertFalse(loaded.tick(false, 200));
        assertEquals(0, loaded.power());
        assertTrue(loaded.tick(true, 200));
        assertEquals(80, loaded.power());
        for (int i = 1; i < 200; ++i) assertTrue(loaded.tick(true, 200));
        assertEquals(16000, loaded.power());
        assertFalse(loaded.tick(true, 200));
    }

    @Test void configChangesAndCorruptSavesCannotCreateExtraShield() {
        GuardianShield shield = new GuardianShield();
        shield.restore(40, 8000, -1);
        assertEquals(40, shield.power());
        assertEquals(0, shield.delay());
        shield.restore(100, Float.NaN, Integer.MAX_VALUE);
        assertEquals(0, shield.power());
        assertEquals(72000, shield.delay());
        shield.restore(0, 16000, 0);
        assertEquals(42, shield.absorb(42, 100));
        assertFalse(shield.tick(true, 200));
    }
}
