package io.github.mcdia1.engender.entity.base;

import net.minecraft.world.phys.Vec3;

final class RidingMotion {
    private RidingMotion() {}

    static Vec3 flight(Vec3 look, float yaw, float forward, float strafe, float speed) {
        Vec3 sideways = Vec3.directionFromRotation(0, yaw - 90).scale(strafe);
        Vec3 velocity = look.scale(forward).add(sideways);
        if (velocity.lengthSqr() > 1) velocity = velocity.normalize();
        return velocity.scale(speed);
    }

    static Vec3 groundSeat(float yaw, double back, double height, double riderAttachment) {
        return Vec3.directionFromRotation(0, yaw).scale(-back).add(0, Math.max(height, riderAttachment), 0);
    }
}
