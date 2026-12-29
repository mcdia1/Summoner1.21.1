package io.github.mcdia1.engender.entity.tier6;

import static io.github.mcdia1.engender.entity.tier6.LegacyGuardianAttack.Behaviour.*;
import static org.junit.jupiter.api.Assertions.*;
import net.minecraft.util.RandomSource;
import net.minecraft.world.phys.Vec3;
import org.junit.jupiter.api.Test;

class GuardianFlightTest {
    private static final Vec3 HOME = new Vec3(0, 70, 0);
    private final GuardianFlight flight = new GuardianFlight();
    private final RandomSource random = RandomSource.create(124);

    @Test void chargeScalesDisplacementButNotAccumulatedVelocity() {
        Vec3 target = HOME.add(0, 0, 48);
        var first = flight.fly(random, HOME, HOME, 0, CHARGING, target, false, -64, 310);
        assertEquals(.12, first.motion().z, .00001);
        assertEquals(0, first.motion().x, .00001);
        assertEquals(0, first.yaw(), .00001);
        var second = flight.fly(random, HOME, HOME, 0, CHARGING, target, false, -64, 310);
        assertEquals(.234, second.motion().z, .00001);
        flight.reset();
        assertEquals(first, flight.fly(random, HOME, HOME, 0, CHARGING, target, false, -64, 310));
    }

    @Test void circleUsesIntegerOffsetsAndReverses() {
        flight.circle();
        flight.fly(random, HOME, HOME, 0, CIRCLE_PLAYER, HOME, false, -64, 310);
        var point = flight.waypoint(HOME);
        assertEquals(59, point.x);
        assertEquals(1, point.z);
        assertEquals(95 - .6 + Math.hypot(59, 1) / 80, point.y, 1e-5);
        flight.reverse();
        flight.circle();
        flight.fly(random, HOME, HOME, 0, CIRCLE_PLAYER, HOME, false, -64, 310);
        assertEquals(60, flight.waypoint(HOME).x);
        assertEquals(0, flight.waypoint(HOME).z);
    }

    @Test void overheadTargetHasFiniteSteeringAndStopsWithinThreeBlocks() {
        var initial = flight.fly(random, HOME, HOME, 0, FIREBOMB, null, false, -64, 310);
        assertEquals(.09, initial.motion().y, 1e-6);
        assertTrue(Double.isFinite(initial.motion().length()));
        Vec3 top = GuardianFlight.bombPoint(HOME, 310);
        assertEquals(Vec3.ZERO, flight.fly(random, HOME, top.add(0, 3, 0), 0, FIREBOMB, null, false, -64, 310).motion());
        assertEquals(310, GuardianFlight.bombPoint(HOME.add(0, 230, 0), 310).y);
    }

    @Test void bombardmentCanActuallyReachHoverFromDifferentApproaches() {
        for (int start = 0; start < 8; start++) {
            flight.reset();
            Vec3 position = HOME.add(start * 15, 0, 0);
            float yaw = start * 45;
            for (int i = 0; i < 600; i++) {
                var step = flight.fly(random, HOME, position, yaw, FIREBOMB, null, false, -64, 310);
                position = position.add(step.motion());
                yaw = step.yaw();
                if (step.motion().lengthSqr() == 0) break;
            }
            assertTrue(position.distanceTo(GuardianFlight.bombPoint(HOME, 310)) <= 3, "start=" + start + " end=" + position);
        }
    }

    @Test void escapeUsesBoundedSearchAndDifferentHitAltitude() {
        int[] attempts = {0};
        flight.escape(random, HOME, false, point -> ++attempts[0] == 51);
        assertEquals(50, attempts[0]);
        Vec3 offset = flight.waypoint(HOME).subtract(HOME);
        assertTrue(Math.abs(offset.x) <= 110 && Math.abs(offset.z) <= 110 && offset.y >= 20 && offset.y <= 40);
        flight.escape(random, HOME, true, point -> ++attempts[0] == 51);
        assertEquals(51, attempts[0]);
        offset = flight.waypoint(HOME).subtract(HOME);
        assertTrue(Math.abs(offset.x) <= 130 && Math.abs(offset.z) <= 130 && offset.y >= -5 && offset.y <= 45);
    }
}
