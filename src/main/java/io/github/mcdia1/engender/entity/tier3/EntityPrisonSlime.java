package io.github.mcdia1.engender.entity.tier3;

import net.minecraft.world.Difficulty;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

public final class EntityPrisonSlime extends EntitySlime {
    public EntityPrisonSlime(EntityType<? extends EntityPrisonSlime> type, Level level) {
        super(type, level);
        xpReward = 1;
    }

    @Override protected int extraDamage() { return 1; }
    @Override protected int shell() { return 1; }
    @Override public boolean fireImmune() { return true; }

    @Override
    public boolean doHurtTarget(Entity victim) {
        if (!super.doHurtTarget(victim)) return false;
        if (victim instanceof LivingEntity target && validTarget(target)) {
            target.setDeltaMovement(Vec3.ZERO);
            scaledEffect(target, MobEffects.MOVEMENT_SLOWDOWN, 5, 1);
            if (target instanceof Mob mob && level().getDifficulty() == Difficulty.HARD && random.nextInt(3) == 0)
                mob.setTarget(null);
        }
        return true;
    }
}
