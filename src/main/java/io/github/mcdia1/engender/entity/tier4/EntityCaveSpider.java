package io.github.mcdia1.engender.entity.tier4;

import io.github.mcdia1.engender.entity.tier3.EntitySpider;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;

public final class EntityCaveSpider extends EntitySpider {
    public EntityCaveSpider(EntityType<? extends EntityCaveSpider> type, Level level) {
        super(type, level);
        xpReward = 2;
    }

    @Override
    public boolean doHurtTarget(Entity victim) {
        if (!super.doHurtTarget(victim)) return false;
        if (victim instanceof LivingEntity target && validTarget(target)) {
            int seconds = switch (level().getDifficulty()) {
                case NORMAL -> 15;
                case HARD -> 21;
                default -> 7;
            };
            target.addEffect(new MobEffectInstance(MobEffects.POISON, seconds * 20, 1));
        }
        return true;
    }
}
