package io.github.mcdia1.engender.entity.tier4;

import io.github.mcdia1.engender.entity.tier3.EntitySpider;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.level.Level;

public final class EntityIceSpider extends EntitySpider {
    public EntityIceSpider(EntityType<? extends EntityIceSpider> type, Level level) {
        super(type, level);
        xpReward = 3;
    }

    @Override
    public boolean doHurtTarget(Entity victim) {
        if (!super.doHurtTarget(victim)) return false;
        if (victim instanceof LivingEntity target && validTarget(target)) {
            int id = level().getDifficulty().getId();
            int duration = 160 * Math.max(1, id);
            target.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, duration, 1));
            if (id >= 2) target.addEffect(new MobEffectInstance(MobEffects.WEAKNESS, duration));
            if (id == 3) {
                target.addEffect(new MobEffectInstance(MobEffects.BLINDNESS, 40));
                if (target instanceof Mob mob && random.nextInt(3) == 0) mob.setTarget(null);
            }
        }
        return true;
    }
}
