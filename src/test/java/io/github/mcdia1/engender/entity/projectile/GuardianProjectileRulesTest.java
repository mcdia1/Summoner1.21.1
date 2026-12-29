package io.github.mcdia1.engender.entity.projectile;

import net.minecraft.world.phys.Vec3;
import org.junit.jupiter.api.Test;
import static io.github.mcdia1.engender.entity.projectile.ChaosBolt.*;
import static io.github.mcdia1.engender.entity.projectile.GuardianProjectileRules.*;
import static org.junit.jupiter.api.Assertions.*;

class GuardianProjectileRulesTest {
    @Test void homingAddsVerticalOffsetAfterDistanceAndOnlyLargeChaosAcceleratesFaster() {
        var velocity = new Vec3(1.1, 0, 0);
        var delta = new Vec3(0, 0, 5);
        for (int type : new int[]{FIREBOMB, TELEPORT}) assertEquals(velocity, steer(type, velocity, delta));
        for (int type : new int[]{FIRE_CHASER, ENERGY_CHASER, CHAOS_CHASER, MINI_CHAOS_CHASER, IGNITION_CHARGE}) {
            var result = steer(type, velocity, delta);
            assertEquals(1, result.x, 1e-6);
            assertEquals(type == CHAOS_CHASER ? .15 : .1, result.z, 1e-6);
            assertEquals(type == IGNITION_CHARGE ? 0 : result.z / 5, result.y, 1e-6);
        }
    }

    @Test void ignitionConvergesOnStationaryCrystalEvenWhenLaunchedAwayFromIt() {
        for (int x : new int[]{0, 1, 10, 50, 100}) {
            for (int y : new int[]{-60, -10, -1, 0, 1, 15}) {
                for (int degrees = 0; degrees < 360; degrees += 10) {
                    var delta = new Vec3(x, y, 0);
                    double angle = Math.toRadians(degrees);
                    var velocity = new Vec3(5 * Math.sin(angle), 5 * Math.cos(angle), 0);
                    for (int tick = 1; tick <= 800; tick++) {
                        velocity = steer(IGNITION_CHARGE, velocity, delta);
                        delta = delta.subtract(velocity);
                        if (ends(IGNITION_CHARGE, tick, 0, delta.length(), 0, false, false)) break;
                    }
                    assertTrue(delta.length() < 1, "Launch " + x + "," + y + " at " + degrees);
                }
            }
        }
    }

    @Test void collidingPassingAndRecedingObeyPerShotThresholds() {
        assertFalse(passesBlocks(FIREBOMB, 1));
        assertTrue(passesBlocks(FIRE_CHASER, 60));
        assertFalse(passesBlocks(FIRE_CHASER, 61));
        assertTrue(passesBlocks(ENERGY_CHASER, 700));
        assertTrue(ends(FIREBOMB, 7, 3, 4, 6, false, false));
        assertFalse(ends(FIRE_CHASER, 7, 3, 4, 6, false, false));
        assertTrue(ends(FIRE_CHASER, 7, 2, 2.9, 6, false, false));
        assertFalse(ends(MINI_CHAOS_CHASER, 5, 3, 1, 6, true, false));
        assertTrue(ends(MINI_CHAOS_CHASER, 6, 3, 1, 6, true, false));
        assertFalse(ends(IGNITION_CHARGE, 7, 3, 1, 0, true, false));
        assertTrue(ends(IGNITION_CHARGE, 7, 3, .99, 0, false, false));
        for (int type : new int[]{TELEPORT, FIRE_CHASER, FIREBOMB, ENERGY_CHASER, CHAOS_CHASER, MINI_CHAOS_CHASER}) {
            int limit = type == FIREBOMB ? 600 : type >= ENERGY_CHASER ? 800 : 400;
            assertFalse(ends(type, limit, 30, 20, 10, false, false));
            assertTrue(ends(type, limit + 1, 30, 20, 10, false, false));
        }
    }

    @Test void pulseUsesInverseDistanceEvenInCubeCorners() {
        assertEquals(33, blastDamage(1));
        assertEquals(20, damage(FIREBOMB, 10, 10));
        assertEquals(40, damage(FIRE_CHASER, 10, 5));
        assertEquals(15, damage(ENERGY_CHASER, 5, 5));
        assertEquals(300, damage(CHAOS_CHASER, 10, 1));
        assertEquals(75, damage(MINI_CHAOS_CHASER, 5, 1));
        assertEquals(20, damage(ENERGY_CHASER, 10, 15));
        assertTrue(Float.isFinite(damage(CHAOS_CHASER, 10, 0)));
    }
}
