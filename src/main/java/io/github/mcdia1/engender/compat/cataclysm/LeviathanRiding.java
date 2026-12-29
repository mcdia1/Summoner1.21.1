package io.github.mcdia1.engender.compat.cataclysm;

import javax.annotation.Nullable;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;

public final class LeviathanRiding {
    private LeviathanRiding() {}

    // The native swim controller runs before LookControl. Pass only this tick's input to travel().
    public interface PilotControl {
        @Nullable Command engender$takeCommand();
    }

    public record Command(int tick, float yaw, float pitch, Vec3 local) {
        Vec3 direction() {
            // Same local-to-world rotation as Entity.moveRelative. Positive strafe is left.
            return local.yRot(-yaw * Mth.DEG_TO_RAD).normalize();
        }

        Vec3 carry(Vec3 velocity, float acceleration) {
            Vec3 direction = direction();
            // Keep forward momentum only. Cataclysm applies 0.9 drag after each movement.
            double carry = Mth.clamp(velocity.dot(direction), 0, 9 * acceleration);
            return direction.scale(carry);
        }
    }

    static Vec3 input(float strafe, float forward, float pitch) {
        Vec3 movement = Vec3.directionFromRotation(pitch, 0).scale(forward).add(strafe, 0, 0);
        return movement.lengthSqr() > 1 ? movement.normalize() : movement;
    }

    @Nullable public static Command command(Mob boss) {
        if (!boss.isVehicle() || !LeviathanCompat.bound(boss)) return null;
        for (var passenger : boss.getPassengers()) {
            if (!(passenger instanceof Player pilot) || !LeviathanCompat.isPilot(boss, pilot)
                    || pilot.isShiftKeyDown() || !pilot.isAlive() || pilot.isSpectator()) continue;
            if (pilot.xxa == 0 && pilot.zza == 0) return null;
            float pitch = Mth.clamp(pilot.getXRot(), -90, 90);
            return new Command(boss.tickCount, Mth.wrapDegrees(pilot.getYRot()), pitch, input(pilot.xxa, pilot.zza, pitch));
        }
        return null;
    }

    public static Vec3 steer(Mob boss, Vec3 nativeInput) {
        if (!boss.isVehicle() || boss.level().isClientSide() || !(boss.getMoveControl() instanceof PilotControl control))
            return nativeInput;
        Command command = control.engender$takeCommand();
        if (command == null || command.tick() != boss.tickCount) return nativeInput;

        // Apply after the AI has looked at its target. At the end of tick Cataclysm copies head yaw to yaw.
        boss.setYRot(command.yaw());
        boss.setYBodyRot(command.yaw());
        boss.setYHeadRot(command.yaw());
        boss.setXRot(command.pitch());
        float acceleration = (float) boss.getAttributeValue(Attributes.MOVEMENT_SPEED) * .6F;
        boss.setSpeed(acceleration);
        // setSpeed also sets zza. Do not leak steering input into the next animation.
        boss.setXxa(0);
        boss.setYya(0);
        boss.setZza(0);
        boss.setDeltaMovement(command.carry(boss.getDeltaMovement(), acceleration));
        return command.local();
    }
}
