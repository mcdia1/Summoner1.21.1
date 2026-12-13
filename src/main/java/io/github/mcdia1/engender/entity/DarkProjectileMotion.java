package io.github.mcdia1.engender.entity;

import net.minecraft.world.phys.Vec3;

/** Movement component of the original EntityDarkProjectile's chase branch. */
public final class DarkProjectileMotion {
    private DarkProjectileMotion() {}

    public static Vec3 chase(int type, Vec3 velocity, Vec3 position, Vec3 target) {
        Vec3 damped = velocity.scale(type > 1 ? 0.9 : 0.15);
        double distance = position.distanceTo(target);
        if (distance == 0) {
            return damped;
        }
        return damped.add(target.subtract(position).scale(0.2 / distance));
    }
}
