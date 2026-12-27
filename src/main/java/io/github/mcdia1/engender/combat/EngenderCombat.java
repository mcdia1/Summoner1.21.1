package io.github.mcdia1.engender.combat;

import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;

/** Field-level combat rules shared by friendly creatures and special attacks. */
public final class EngenderCombat {
    private EngenderCombat() {}

    /** Refresh before damage, preserving the existing player identity and invulnerability time. */
    public static void markRecentlyHit(Entity target) {
        if (target instanceof LivingEntity living && !living.level().isClientSide()) {
            living.lastHurtByPlayerTime = 100;
        }
    }

    /** Shared kill-message gate. Direct health changes can precede the vanilla death flag. */
    public static boolean isInactiveBeforeDeathFlag(Entity target) {
        return target instanceof LivingEntity living && !living.isAlive() && !living.dead;
    }
}
