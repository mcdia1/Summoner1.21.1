package io.github.mcdia1.engender.compat.cataclysm;

import net.minecraft.util.Mth;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;

public final class LeviathanRiding {
    private LeviathanRiding() {}

    // Local axes for Entity.moveRelative. Forward follows the pitch of the rider's view.
    static Vec3 input(float strafe, float forward, float pitch) {
        Vec3 movement = Vec3.directionFromRotation(pitch, 0).scale(forward).add(strafe, 0, 0);
        return movement.lengthSqr() > 1 ? movement.normalize() : movement;
    }

    public static boolean steer(Mob boss, Player pilot) {
        if (pilot.isShiftKeyDown() || !pilot.isAlive() || pilot.isSpectator()) return false;
        if (pilot.xxa == 0 && pilot.zza == 0) return false;
        float yaw = Mth.approachDegrees(boss.getYRot(), pilot.getYRot(), 6);
        float pitch = Mth.approachDegrees(boss.getXRot(), pilot.getXRot(), 5);
        boss.setYRot(yaw);
        boss.setYBodyRot(yaw);
        boss.setYHeadRot(yaw);
        boss.setXRot(pitch);
        Vec3 move = input(pilot.xxa, pilot.zza, pilot.getXRot());
        boss.setSpeed((float) boss.getAttributeValue(Attributes.MOVEMENT_SPEED) * .6F);
        boss.setXxa((float) move.x);
        boss.setYya((float) move.y);
        boss.setZza((float) move.z);
        return true;
    }
}
