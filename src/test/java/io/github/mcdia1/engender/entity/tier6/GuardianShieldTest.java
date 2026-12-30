package io.github.mcdia1.engender.entity.tier6;

import net.minecraft.nbt.CompoundTag;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class GuardianShieldTest {
    @Test void nativeImmunityPreservesRecoveryProgress() {
        GuardianShield shield = new GuardianShield();
        shield.restore(2400, 0);
        for (int i = 0; i < 1200; i++) {
            shield.recover(true, 0);
            assertEquals(0, shield.apply(new GuardianBody.Hit(shield.power(), 0)));
        }
        assertEquals(1200, shield.power());
        for (int i = 0; i < 1200; i++) shield.recover(true, 0);
        assertEquals(2400, shield.power());
    }

    @Test void nativeShieldCanBreakWithNoAcceptedHealthHit() {
        GuardianShield shield = new GuardianShield();
        shield.restore(1000, 625);
        assertEquals(0, shield.apply(new GuardianBody.Hit(125, 0)));
        assertEquals(125, shield.power());
        assertEquals(0, shield.apply(new GuardianBody.Hit(0, 0)));
        assertEquals(0, shield.power());
        assertEquals(0, shield.apply(new GuardianBody.Hit(0, 0)));
    }

    @Test void nativeOverflowIsAlreadyReducedForThePart() {
        GuardianShield shield = new GuardianShield();
        shield.restore(1000, 400);
        assertEquals(26, shield.apply(new GuardianBody.Hit(0, 26)));
        assertEquals(0, shield.power());
        assertEquals(100, shield.apply(new GuardianBody.Hit(0, 100)));
    }

    @Test void onlyOverflowReachesHealth() {
        GuardianShield shield = new GuardianShield();
        shield.restore(100, 75);
        assertEquals(0, shield.absorb(20));
        assertEquals(55, shield.power());
        assertEquals(5, shield.absorb(60));
        assertEquals(0, shield.power());
        assertEquals(8, shield.absorb(8));
        shield.restore(100, 20);
        assertEquals(0, shield.absorb(20));
        assertEquals(0, shield.power());
    }

    @Test void breakPreservesBalanceAndRestoresEligibilityAfterSixtySeconds() {
        GuardianShield shield = new GuardianShield();
        shield.restore(16000, 8000);
        shield.breakCrystal(400);
        for (int t = 400; t < 1600; t++) {
            assertFalse(shield.respawn(t));
            assertTrue(shield.broken());
            assertEquals(0, shield.recover(true, 500));
        }
        assertEquals(8000, shield.power());
        assertTrue(shield.respawn(1600));
        assertFalse(shield.broken());
        assertFalse(shield.respawn(1601));
        assertTrue(shield.recover(true, 500) > 0);
        assertTrue(shield.power() < 16000);
    }

    @Test void damageRestartsRecoveryAndUnlinkedTimeGrantsNoPower() {
        GuardianShield shield = new GuardianShield();
        shield.restore(16000, 0);
        for (int t = 0; t < 2399; t++) shield.recover(true, 0);
        shield.absorb(16000);
        assertEquals(0, shield.recover(false, 500));
        assertEquals(0, shield.power());
        assertEquals(500F / 2400, shield.recover(true, 500));
        assertEquals(16000F / 2400, shield.power());
    }

    @Test void healthAndShieldFillAfterExactly120LinkedSecondsAcrossReload() {
        GuardianShield shield = new GuardianShield();
        shield.restore(16000, 6000);
        float health = 730;
        for (int t = 0; t < 2400; t++) {
            if (t == 1200) {
                CompoundTag tag = new CompoundTag();
                shield.save(tag);
                shield = new GuardianShield();
                shield.load(tag, 16000, 50000);
                for (int i = 0; i < 1200; i++) assertEquals(0, shield.recover(false, 1000 - health));
            }
            assertTrue(health < 1000);
            assertTrue(shield.power() < 16000);
            health += shield.recover(true, 1000 - health);
        }
        assertEquals(1000, health);
        assertEquals(16000, shield.power());
    }

    @Test void permanentLegacyBreakMigratesOnceAndDeadlineSurvivesUnload() {
        CompoundTag old = new CompoundTag();
        old.putBoolean("ChaosCrystalBroken", true);
        GuardianShield shield = new GuardianShield();
        shield.load(old, 500, 100);
        assertTrue(shield.broken());
        shield.save(old);
        assertEquals(1300, old.getLong("ChaosCrystalRespawnAt"));
        shield.load(old, 500, 1299);
        assertTrue(shield.broken());
        assertTrue(shield.respawn(1300));
        shield.load(old, 500, 2000);
        assertFalse(shield.broken());
        shield.save(old);
        assertFalse(old.contains("ChaosCrystalRespawnAt"));
    }

    @Test void fiftyBlockBoundary() {
        assertTrue(GuardianShield.inRange(2500));
        assertFalse(GuardianShield.inRange(2500.01));
        assertFalse(GuardianShield.inRange(Double.NaN));
    }

    @Test void ignitionRestoresLinkWithoutRefillingShield() {
        GuardianShield shield = new GuardianShield();
        shield.restore(1000, 123);
        shield.breakCrystal(5);
        shield.ignite();
        assertFalse(shield.broken());
        assertFalse(shield.respawn(2000));
        assertEquals(123, shield.power());
    }

    @Test void configChangesAndCorruptSavesCannotCreateExtraShield() {
        GuardianShield shield = new GuardianShield();
        shield.restore(40, 8000);
        assertEquals(40, shield.power());
        shield.restore(100, Float.NaN);
        assertEquals(0, shield.power());
        shield.restore(0, 16000);
        assertEquals(42, shield.absorb(42));
        assertEquals(1, shield.recover(true, 2400));
        assertEquals(0, shield.power());
    }
}
