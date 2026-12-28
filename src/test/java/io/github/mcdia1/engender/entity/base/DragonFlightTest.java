package io.github.mcdia1.engender.entity.base;

import net.minecraft.world.phys.Vec3;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class DragonFlightTest {
    @Test void guardianDiveKeepsTheHeadAheadOfTheTorso() {
        for (int dy = -100; dy <= 100; dy++) {
            double pitch = DragonFlight.guardianPitch(dy);
            assertTrue(Math.cos(pitch) * 5.5 > 3.8);
            assertTrue(Math.abs(Math.sin(pitch) * 7.5) < 5.31);
        }
        assertTrue(DragonFlight.guardianPitch(15) < 0);
        assertTrue(DragonFlight.guardianPitch(-15) > 0);
    }

    @Test void crystalUsesInclusiveThreeDimensionalDistance() {
        assertTrue(DragonFlight.inCrystalRange(0));
        assertTrue(DragonFlight.inCrystalRange(new Vec3(12, 16, 0).lengthSqr()));
        assertFalse(DragonFlight.inCrystalRange(new Vec3(12, 16, .01).lengthSqr()));
        assertFalse(DragonFlight.inCrystalRange(Math.nextUp(400D)));
        assertFalse(DragonFlight.inCrystalRange(Double.NaN));
        assertFalse(DragonFlight.inCrystalRange(-1));
    }

    @Test void steeringUsesShortestTurnAndAirDrag() {
        DragonFlight flight = new DragonFlight();
        float yaw = flight.yaw(179, Vec3.directionFromRotation(0, -175), Vec3.ZERO, false);
        assertTrue(yaw > 179 && yaw < 180);
        flight.reset();
        Vec3 next = flight.accelerate(Vec3.ZERO, new Vec3(0, 0, 48), 0, 0, .6);
        assertEquals(.06, next.z, 1e-6);
        assertEquals(.95 * next.z, flight.afterMove(next).z, 1e-6);
        assertEquals(.006, flight.accelerate(Vec3.ZERO, new Vec3(0, 64, 1), 0, 0, .6).y, 1e-6);
    }

    @Test void summonAndLongRecallReachTheOwnerInsteadOfCirclingForever() {
        for (Vec3 start : new Vec3[]{new Vec3(0, 60, 0), new Vec3(4, 61, -3), new Vec3(100, 36, -55)}) {
            DragonFlight flight = new DragonFlight();
            Vec3 point = start, velocity = Vec3.ZERO;
            float yaw = 45;
            boolean landing = false;
            for (int i = 0; i < 320; ++i) {
                Vec3 delta = new Vec3(0, landing ? 4 : 14, 0).subtract(point);
                float facing = flight.yaw(yaw, delta, velocity, landing);
                Vec3 step = flight.approach(velocity, delta, yaw, facing, landing);
                if (landing && delta.lengthSqr() < 9) break;
                if (delta.lengthSqr() < 10) landing = true;
                point = point.add(step);
                velocity = flight.afterMove(step);
                yaw = facing;
            }
            assertTrue(landing && point.distanceToSqr(new Vec3(0, 4, 0)) < 9, start + " ended at " + point);
            assertTrue(DragonFlight.inCrystalRange(point.lengthSqr()));
        }
    }

    @Test void soundAndAnimationShareWingPhase() {
        Vec3 motion = new Vec3(0, 0, .7);
        assertEquals(.1F, DragonFlight.wingStep(motion, true, false));
        assertEquals(.025F, DragonFlight.wingStep(motion, false, false), 1e-6);
        assertEquals(.0125F, DragonFlight.wingStep(motion, false, true), 1e-6);
    }
}
