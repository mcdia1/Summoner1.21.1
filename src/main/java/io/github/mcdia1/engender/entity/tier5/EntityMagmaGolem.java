package io.github.mcdia1.engender.entity.tier5;

import io.github.mcdia1.engender.entity.ai.FollowLeaderGoal;
import io.github.mcdia1.engender.entity.ai.FriendlyMeleeGoal;
import io.github.mcdia1.engender.entity.base.FriendlyGolem;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageTypes;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.goal.FloatGoal;
import net.minecraft.world.entity.ai.goal.RandomLookAroundGoal;
import net.minecraft.world.entity.ai.goal.RandomStrollGoal;
import net.minecraft.world.level.Level;

public final class EntityMagmaGolem extends FriendlyGolem {
    public EntityMagmaGolem(EntityType<? extends EntityMagmaGolem> type, Level level) {
        super(type, level, .5, .5, 10, false);
        xpReward = 20;
    }

    @Override
    protected void registerGoals() {
        super.registerGoals();
        goalSelector.addGoal(0, new FloatGoal(this));
        goalSelector.addGoal(2, new FollowLeaderGoal(this, 1.0, 48.0F, 8.0F));
        goalSelector.addGoal(3, new FriendlyMeleeGoal(this, 1.0));
        goalSelector.addGoal(5, new RandomStrollGoal(this, 0.67, 80));
        goalSelector.addGoal(8, new RandomLookAroundGoal(this));
    }

    @Override public boolean fireImmune() { return true; }

    @Override
    public boolean hurt(DamageSource source, float amount) {
        if (!super.hurt(source, amount)) return false;
        if (source.getEntity() instanceof LivingEntity enemy && !enemy.fireImmune() && validTarget(enemy)
                && !source.is(DamageTypeTags.IS_EXPLOSION) && !source.is(DamageTypes.MAGIC)
                && !source.is(DamageTypes.INDIRECT_MAGIC) && !source.is(DamageTypes.THORNS)) {
            enemy.hurt(damageSources().thorns(this), 2);
            if (random.nextInt(3) == 0) enemy.igniteForSeconds(5 + random.nextInt(5));
        }
        return true;
    }

    @Override
    public boolean doHurtTarget(Entity victim) {
        if (!super.doHurtTarget(victim)) return false;
        if (victim instanceof LivingEntity target && validTarget(target)) {
            target.igniteForSeconds(15);
        }
        return true;
    }

    @Override
    public void aiStep() {
        super.aiStep();
        if (!(level() instanceof ServerLevel world) || !isAlive()) return;
        if (isInWaterRainOrBubble()) hurt(damageSources().drown(), 8);
    }
}
