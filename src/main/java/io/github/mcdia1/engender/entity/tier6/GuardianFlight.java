package io.github.mcdia1.engender.entity.tier6;

import io.github.mcdia1.engender.entity.tier6.LegacyGuardianAttack.Behaviour;
import java.util.function.Predicate;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.phys.Vec3;

/** 1.7.10 flight integrator. The parent's travel() moves the scaled step once, including wall slowdown. */
final class GuardianFlight {
    record Step(float yaw, Vec3 motion) {}

    private Vec3 velocity = Vec3.ZERO;
    private float turn, angle;
    private int direction = 1;
    private Behaviour previous;
    private Vec3 waypoint;

    void reset() {
        velocity = Vec3.ZERO;
        waypoint = null;
        previous = null;
        turn = angle = 0;
        direction = 1;
    }

    void circle() { angle += .02F * direction; }
    void reverse() { direction = -direction; }
    Vec3 waypoint(Vec3 home) { return waypoint == null ? home : waypoint; }

    static Vec3 bombPoint(Vec3 home, int ceiling) {
        return new Vec3(home.x, Math.min(ceiling, home.y + 30), home.z);
    }

    void escape(RandomSource random, Vec3 home, boolean hit, Predicate<Vec3> safe) {
        double width = hit ? 260 : 220;
        for (int attempt = 0; attempt < 50; attempt++) {
            waypoint = home.add((random.nextDouble() - .5) * width,
                    20 + (hit ? (random.nextDouble() - .5) * 50 : random.nextDouble() * 20),
                    (random.nextDouble() - .5) * width);
            if (safe.test(waypoint)) break;
        }
    }

    private Vec3 patrol(RandomSource random, Vec3 home, Vec3 position, Behaviour mode) {
        Vec3 point;
        do {
            point = home.add(0, random.nextFloat() * 50, 0);
            if (mode != Behaviour.ROAMING) break;
            point = point.add(random.nextFloat() * 120 - 60, 0, random.nextFloat() * 120 - 60);
        } while (point.distanceToSqr(position) <= 100);
        return point;
    }

    Step fly(RandomSource random, Vec3 home, Vec3 position, float yaw, Behaviour mode, Vec3 target,
             boolean collided, int floor, int ceiling) {
        Vec3 old = waypoint(home).subtract(position);
        double speed = mode.speed;
        if (mode == Behaviour.FIREBOMB) {
            waypoint = bombPoint(home, ceiling);
            old = waypoint.subtract(position);
            if (old.lengthSqr() <= 9) {
                previous = mode;
                velocity = Vec3.ZERO;
                turn = 0;
                return new Step(yaw, Vec3.ZERO);
            }
        } else if (target != null) {
            boolean circle = mode == Behaviour.CIRCLE_PLAYER;
            if (circle) target = target.add((int) (Math.cos(angle) * 60), 0, (int) (Math.sin(angle) * 60));
            double horizontal = target.subtract(position).horizontalDistance();
            if (circle) speed = 1 + Math.min(horizontal / 50 * 3, 3);
            waypoint = target.add(0, Math.min(10, .4F + horizontal / 80 - 1) + (circle ? 25 : 0), 0);
        } else if (mode != Behaviour.LOW_HEALTH_STRATEGY && (previous != mode || collided
                || old.lengthSqr() < 100 || old.lengthSqr() > 22500)) {
            waypoint = patrol(random, home, position, mode);
        } else {
            waypoint = waypoint(home).add(random.nextGaussian() * 2, 0, random.nextGaussian() * 2);
        }
        waypoint = new Vec3(waypoint.x, Mth.clamp(waypoint.y, floor, ceiling), waypoint.z);
        Vec3 delta = waypoint.subtract(position);
        // In the original, yaw/pitch use the previous point while thrust uses the updated point.
        if (previous != mode) old = delta;
        previous = mode;
        return steer(old, delta, yaw, speed);
    }

    private Step steer(Vec3 old, Vec3 delta, float yaw, double speed) {
        double rise = Mth.clamp(old.y / Math.max(1e-6, old.horizontalDistance()), -.6, .6);
        velocity = velocity.add(0, rise * .1, 0);
        // The 1.7 dragon looked down -Z. This companion uses Minecraft's standard +Z forward.
        double error = Mth.wrapDegrees(-Math.toDegrees(Math.atan2(old.x, old.z)) - yaw);
        Vec3 forward = Vec3.directionFromRotation(0, yaw).add(0, velocity.y, 0).normalize();
        double alignment = Math.max(0, (forward.dot(delta.normalize()) + .5) / 1.5);
        double momentum = velocity.horizontalDistance() + 1;
        double limited = Math.min(40, momentum);
        turn = (float) (turn * .8 + Mth.clamp(error, -50, 50) * .7 / limited / momentum);
        yaw = Mth.wrapDegrees(yaw + turn * .1F);
        double factor = 2 / (limited + 1);
        velocity = velocity.add(Vec3.directionFromRotation(0, yaw).scale(.06 * (alignment * factor + 1 - factor)));
        Vec3 displacement = velocity.scale(speed);
        double drag = .8 + .15 * (velocity.normalize().dot(forward) + 1) / 2;
        velocity = velocity.multiply(drag, .91, drag);
        return new Step(yaw, displacement);
    }
}
