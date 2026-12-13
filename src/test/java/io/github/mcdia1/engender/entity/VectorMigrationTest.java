package io.github.mcdia1.engender.entity;

import net.minecraft.world.phys.Vec3;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class VectorMigrationTest {
    @Test
    void macDistanceSqWasLinearAndSpeedWasSquared() {
        Vec3 motion = new Vec3(3, 4, 0);
        assertEquals(25, motion.lengthSqr());
        assertEquals(5, Vec3.ZERO.distanceTo(motion));
        Vec3 chase = DarkProjectileMotion.chase(1, new Vec3(1, 0, 0), Vec3.ZERO, motion);
        assertEquals(0.27, chase.x, 1e-12);
        assertEquals(0.16, chase.y, 1e-12);
        assertEquals(0.9, DarkProjectileMotion.chase(2, new Vec3(1, 0, 0), motion, motion).x, 1e-12);
    }

    @Test
    void usesLineDistanceAndResetsEndpoints() {
        BeamHitbox beam = new BeamHitbox("beam", 2);
        assertEquals(-1, beam.distance(Vec3.ZERO));
        beam.setPosition(new Vec3(3, 1, 1), new Vec3(3, 1, 4));
        assertEquals(5, beam.distance(new Vec3(0, 5, -10)), 1e-12);
        assertEquals(0, beam.distance(new Vec3(3, 1, 20)), 1e-12);
        beam.setPosition(Vec3.ZERO, Vec3.ZERO);
        assertTrue(Double.isNaN(beam.distance(new Vec3(1, 2, 3))));
        beam.resetPosition();
        assertFalse(beam.hasPosition());
        assertNull(beam.getStartPos());
        assertNull(beam.getEndPos());
    }

    @Test
    void legacyPitchPointsUpAndPositiveYawTurnsTowardsNegativeX() {
        BeamHitbox beam = new BeamHitbox("beam", 2);
        beam.setPosition(Vec3.ZERO, 90, 30, 10);
        Vec3 end = beam.getEndPos();
        assertNotNull(end);
        assertEquals(-5 * Math.sqrt(3), end.x, 1e-12);
        assertEquals(5, end.y, 1e-12);
        assertEquals(0, end.z, 1e-12);
    }
}
