package io.github.mcdia1.engender.entity.base;

import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;

/** Vanilla dragon steering expressed in the friendly model's +Z forward convention. */
public final class DragonFlight {
    private float turn;
    private double drag = .91;

    public void reset() {
        turn = 0;
        drag = .91;
    }

    public float yaw(float yaw, Vec3 delta, Vec3 velocity, boolean landing) {
        if (delta.horizontalDistanceSqr() < 1E-10) return yaw;
        float speed = 1 + (float) velocity.horizontalDistance();
        float limited = Math.min(speed, 40);
        float gain = landing ? limited / speed : .7F / limited / speed;
        float desired = (float) Math.toDegrees(Math.atan2(-delta.x, delta.z));
        turn = .8F * turn + Mth.clamp(Mth.wrapDegrees(desired - yaw), -50, 50) * gain;
        return Mth.wrapDegrees(yaw + turn * .1F);
    }

    public Vec3 accelerate(Vec3 velocity, Vec3 delta, float oldYaw, float yaw, double climbLimit) {
        double rise = Mth.clamp(delta.y / Math.max(1E-5, delta.horizontalDistance()), -climbLimit, climbLimit);
        Vec3 motion = velocity.add(0, rise * .01, 0);
        Vec3 heading = Vec3.directionFromRotation(0, oldYaw).add(0, motion.y, 0).normalize();
        double alignment = Math.max(0, (heading.dot(delta.normalize()) + .5) / 1.5);
        double weight = 2 / (delta.lengthSqr() + 1);
        Vec3 next = motion.add(Vec3.directionFromRotation(0, yaw).scale(.06 * (1 + (alignment - 1) * weight)));
        drag = .8 + .075 * (next.normalize().dot(heading) + 1);
        return next;
    }

    // A player may be directly below a summon or moving underneath it. Brake on the final
    // approach instead of orbiting a zero-radius waypoint with a permanent forward thrust.
    public Vec3 approach(Vec3 velocity, Vec3 delta, float oldYaw, float yaw, boolean landing) {
        if (delta.horizontalDistanceSqr() > 16 * 16)
            return accelerate(velocity, delta, oldYaw, yaw, landing ? 1.5 : .6);
        drag = .91;
        double speed = Math.min(landing ? .8 : 1.2, delta.length() * .2);
        return velocity.lerp(delta.normalize().scale(speed), .28);
    }

    public Vec3 afterMove(Vec3 motion) { return motion.multiply(drag, .91, drag); }

    public static boolean inCrystalRange(double distanceSquared) {
        return distanceSquared >= 0 && distanceSquared <= 20 * 20;
    }

    static double guardianPitch(double heightChange) {
        return Mth.clamp(Math.atan(-heightChange / 5), -Math.PI / 4, Math.PI / 4);
    }

    public static float wingStep(Vec3 motion, boolean sitting, boolean obstructed) {
        if (sitting) return .1F;
        return (float) ((obstructed ? .1 : .2) * Math.pow(2, motion.y) / (motion.horizontalDistance() * 10 + 1));
    }
}
