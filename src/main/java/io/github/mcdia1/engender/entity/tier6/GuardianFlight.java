package io.github.mcdia1.engender.entity.tier6;

import java.util.function.IntBinaryOperator;
import net.minecraft.core.BlockPos;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.phys.Vec3;

/** Owner-relative patrol. No island path graph, chunk loading or player lookup here. */
final class GuardianFlight {
    static final int NODES = 24;
    private final Vec3[] ring = new Vec3[NODES];
    private int node = -1, remaining, direction = 1;
    private double speed = 1.5;
    private float turn;
    private Vec3 destination;

    void rebuild(BlockPos center, IntBinaryOperator terrain, int ceiling) {
        rebuild(center, terrain, ceiling, false);
    }

    void rebuild(BlockPos center, IntBinaryOperator terrain, int ceiling, boolean recovering) {
        // Normal cruise is outside beam range. Leave room for turn drift and small owner movements.
        int radius = recovering ? 28 : 70;
        int altitude = recovering ? 28 : 40;
        for (int i = 0; i < NODES; ++i) {
            double angle = 2 * Math.PI * i / NODES;
            int x = center.getX() + Mth.floor(radius * Math.cos(angle));
            int z = center.getZ() + Mth.floor(radius * Math.sin(angle));
            int y = Math.max(center.getY() + altitude, terrain.applyAsInt(x, z));
            ring[i] = new Vec3(x, Math.min(ceiling, y), z);
        }
        // Keep the current leg when the owner walks. Only a new leg chooses a new direction.
        if (node >= 0) destination = ring[node];
    }

    Vec3 point(int index) { return ring[index]; }

    int nearest(Vec3 position) {
        int index = 0;
        for (int i = 1; i < NODES; i++) {
            if (ring[i].distanceToSqr(position) < ring[index].distanceToSqr(position)) index = i;
        }
        return index;
    }

    void reset() {
        node = -1;
        remaining = 0;
        destination = null;
        turn = 0;
        speed = 1.5;
    }

    Vec3 patrol(Vec3 position, RandomSource random, boolean cover) {
        if (destination == null || destination.distanceToSqr(position) > 150 * 150) {
            node = nearest(position);
            destination = ring[node];
            remaining = 0;
        }
        if (position.distanceToSqr(destination) < 100) {
            if (remaining == 0) {
                if (random.nextInt(8) == 0) direction = -direction;
                remaining = cover ? 12 : 5 + random.nextInt(7);
            }
            node = Math.floorMod(node + direction, NODES);
            remaining--;
            destination = ring[node];
        }
        return destination;
    }

    record Step(float yaw, Vec3 motion) {}

    static float headingError(Vec3 delta, float yaw) {
        if (delta.horizontalDistanceSqr() < 1e-6) return 0;
        return Mth.wrapDegrees((float) Math.toDegrees(Math.atan2(-delta.x, delta.z)) - yaw);
    }

    Step orbit(Vec3 position, float yaw, Vec3 velocity, RandomSource random, boolean cover) {
        Vec3 delta = patrol(position, random, cover).subtract(position);
        double wanted = cover ? 3 : 1.5;
        Step step = steer(delta, yaw, velocity, wanted, false, false, false);
        // The 24 adjacent nodes are only ~18 blocks apart. Dampen lateral drift so a fast
        // guardian does not fly loops around a single node while its owner is stationary.
        Vec3 course = delta.normalize().scale(Math.min(speed, delta.length() * .18));
        return new Step(step.yaw(), step.motion().lerp(course, .15));
    }

    // Input and output are actual displacement per tick. Recover the pre-multiplier velocity
    // before applying DE's turning inertia, forward thrust and directional drag.
    Step steer(Vec3 delta, float yaw, Vec3 motion, double wanted, boolean aligned, boolean agile, boolean approach) {
        Vec3 velocity = motion.scale(1 / speed);
        speed += Mth.clamp(wanted - speed, -.1, .1);
        double horizontal = delta.horizontalDistance();
        double gain = Math.min(40, 1 + velocity.horizontalDistance());
        float error = Mth.clamp(headingError(delta, yaw), -50F, 50F);
        if (Math.abs(error) < 5) error *= speed * 5;
        turn = .8F * turn + (float) (error * (aligned ? 1.4 : .7) / (gain * gain));
        float next = Mth.wrapDegrees(yaw + turn * .1F);
        Vec3 heading = Vec3.directionFromRotation(0, yaw).add(0, velocity.y, 0).normalize();
        double weight = 2 / (delta.lengthSqr() + 1);
        double aim = Math.max(0, (heading.dot(delta.normalize()) + .5) / 1.5);
        double drag = .8 + .075 * (velocity.normalize().dot(heading) + 1);
        double rise = agile ? delta.y : delta.y / Math.max(1, horizontal);
        double limit = agile ? 3 : .6;
        Vec3 thrust = Vec3.directionFromRotation(0, next).scale(.06 * (1 + (aim - 1) * weight));
        Vec3 result = velocity.multiply(drag, .91, drag).add(thrust).add(0, Mth.clamp(rise, -limit, limit) * .01, 0).scale(speed);
        // The owner can be directly below us or running uphill. Keep vertical capture possible
        // even when the horizontal distance vanishes and forward thrust would overshoot.
        if (horizontal < 16 && (approach || Math.abs(delta.y) > 6 || agile)) {
            Vec3 desired = delta.normalize().scale(Math.min(speed, delta.length() * .2));
            result = result.lerp(desired, .28);
            turn *= .7F;
        }
        return new Step(next, result);
    }
}
