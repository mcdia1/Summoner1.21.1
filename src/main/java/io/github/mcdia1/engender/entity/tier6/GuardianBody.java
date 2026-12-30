package io.github.mcdia1.engender.entity.tier6;

import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/** An optional, untracked DE body. Only the friendly parent may move in the world. */
public interface GuardianBody {
    record Hit(float remainingShield, float healthDamage) {}

    Hit defend(int slot, DamageSource source, float amount, float shield, boolean crystalAlive);
    void step();
    Vec3 point(int slot);
    AABB bounds(int slot);
}
