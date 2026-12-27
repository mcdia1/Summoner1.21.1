package io.github.mcdia1.engender.entity.tier4;

import io.github.mcdia1.engender.entity.tier3.EntitySpider;
import net.minecraft.world.Difficulty;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

public final class EntityPrisonSpider extends EntitySpider {
    public EntityPrisonSpider(EntityType<? extends EntityPrisonSpider> type, Level level) {
        super(type, level);
        xpReward = 3;
    }

    @Override
    public boolean doHurtTarget(Entity victim) {
        if (!super.doHurtTarget(victim)) return false;
        if (victim instanceof LivingEntity target && validTarget(target)) {
            target.setDeltaMovement(Vec3.ZERO);
            scaledEffect(target, MobEffects.MOVEMENT_SLOWDOWN, 5, 1);
            if (level().getDifficulty() == Difficulty.HARD && target instanceof Mob mob && random.nextInt(3) == 0) {
                mob.setTarget(null);
            }
        }
        return true;
    }
}
