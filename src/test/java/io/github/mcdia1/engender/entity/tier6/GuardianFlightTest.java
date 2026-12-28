package io.github.mcdia1.engender.entity.tier6;

import net.minecraft.core.BlockPos;
import net.minecraft.util.RandomSource;
import net.minecraft.world.phys.Vec3;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class GuardianFlightTest {
    @Test void twentyFourPointsUseOwnerGroundAndWorldCeiling() {
        var flight = new GuardianFlight();
        flight.rebuild(new BlockPos(10, 64, -7), (x, z) -> x == 80 ? 133 : 5, 315);
        assertEquals(new Vec3(80, 133, -7), flight.point(0));
        for (int i = 0; i < 24; ++i) {
            Vec3 point = flight.point(i);
            assertEquals(i, flight.nearest(point));
            assertEquals(70, point.subtract(10, 0, -7).horizontalDistance(), 1.5);
            if (i > 0) assertEquals(104, point.y);
        }
        flight.rebuild(new BlockPos(-58, 280, 71), (x, z) -> 310, 315);
        assertEquals(new Vec3(12, 315, 71), flight.point(0));
    }

    @Test void updatingTheCenterKeepsTheCurrentLeg() {
        var flight = new GuardianFlight();
        var random = RandomSource.create(2);
        flight.rebuild(BlockPos.ZERO, (x, z) -> 0, 315);
        Vec3 point = flight.point(0);
        Vec3 destination = flight.patrol(point, random, false);
        flight.rebuild(new BlockPos(7, 1, 8), (x, z) -> 0, 315);
        assertEquals(destination.add(7, 1, 8), flight.patrol(point, random, false));
    }

    @Test void patrolStaysOnRingAndReturnsAboveThePlayerForChargedAttacks() {
        for (int angle = 0; angle < 360; angle += 30) {
            var flight = new GuardianFlight();
            flight.rebuild(BlockPos.ZERO, (x, z) -> 0, 315);
            var random = RandomSource.create(angle);
            Vec3 pos = new Vec3(0, 8, 0), motion = Vec3.ZERO;
            float yaw = angle;
            double deviation = 0;
            for (int tick = 0; tick < 1400; tick++) {
                var step = flight.orbit(pos, yaw, motion, random, false);
                yaw = step.yaw();
                motion = step.motion();
                pos = pos.add(motion);
                assertTrue(motion.length() < 2);
                if (tick >= 500) deviation += Math.abs(pos.horizontalDistance() - 70);
            }
            assertTrue(deviation / 900 < 2, "patrol drift at yaw " + angle);
            Vec3 top = Vec3.atCenterOf(BlockPos.ZERO.above(48));
            for (int tick = 0; tick < 260 && pos.distanceToSqr(top) >= 25; tick++) {
                var step = flight.steer(top.subtract(pos), yaw, motion, .2 + 2 * Math.min(1, pos.distanceTo(top) / 32),
                        false, true, true);
                yaw = step.yaw();
                motion = step.motion();
                pos = pos.add(motion);
            }
            assertTrue(pos.distanceToSqr(top) < 25, "missed approach at yaw " + angle);
        }
    }

    @Test void stationaryEnemyCanBeReachedFromPatrolHeight() {
        for (int angle = 0; angle < 360; angle += 30) {
            var flight = new GuardianFlight();
            Vec3 pos = new Vec3(70, 40, 0), motion = Vec3.ZERO;
            float yaw = angle;
            boolean charging = false;
            for (int tick = 0; tick < 200 && pos.length() > 5; tick++) {
                Vec3 delta = pos.scale(-1);
                charging |= Math.abs(GuardianFlight.headingError(delta, yaw)) < 1;
                var step = flight.steer(delta, yaw, motion, charging ? 3 : .5, charging, true, false);
                yaw = step.yaw();
                motion = step.motion();
                pos = pos.add(motion);
            }
            assertTrue(pos.length() <= 5, "charge missed at yaw " + angle);
        }
    }
}
