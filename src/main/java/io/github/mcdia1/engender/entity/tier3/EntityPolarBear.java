package io.github.mcdia1.engender.entity.tier3;

import io.github.mcdia1.engender.entity.ai.FollowLeaderGoal;
import io.github.mcdia1.engender.entity.ai.FriendlyMeleeGoal;
import io.github.mcdia1.engender.entity.base.FriendlyMount;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.goal.FloatGoal;
import net.minecraft.world.entity.ai.goal.RandomLookAroundGoal;
import net.minecraft.world.entity.ai.goal.RandomStrollGoal;
import net.minecraft.world.level.Level;

public final class EntityPolarBear extends FriendlyMount {
    public EntityPolarBear(EntityType<? extends EntityPolarBear> type, Level level) {
        super(type, level);
        xpReward = 5;
    }

    @Override
    protected void registerGoals() {
        super.registerGoals();
        goalSelector.addGoal(0, new FloatGoal(this));
        goalSelector.addGoal(2, new FollowLeaderGoal(this, 1.2, 32.0F, 9.0F));
        goalSelector.addGoal(5, new RandomStrollGoal(this, 1.0, 80));
        goalSelector.addGoal(8, new RandomLookAroundGoal(this));
        goalSelector.addGoal(1, new FriendlyMeleeGoal(this, 1.25));
    }

    @Override public boolean canJump() { return false; }
    @Override protected double jumpStrength() { return getJumpPower(); }
    @Override public double meleeReachSquared(LivingEntity target) { return super.meleeReachSquared(target) + 5; }
    @Override protected int attackInterval() { return 20; }

    @Override
    public boolean tryMelee(LivingEntity target) {
        if (isBaby() || !super.tryMelee(target)) return false;
        action(0);
        playSound(SoundEvents.POLAR_BEAR_WARNING, 1, 1.25F);
        for (LivingEntity other : level().getEntitiesOfClass(LivingEntity.class, target.getBoundingBox().inflate(2),
                e -> e != target && validTarget(e))) doHurtTarget(other);
        return true;
    }

    @Override
    public void aiStep() {
        super.aiStep();
        if (!(level() instanceof ServerLevel world) || !isAlive()) return;
        LivingEntity target = enemy();
        boolean warn = target != null && !isBaby() && distanceToSqr(target) <= 2 * meleeReachSquared(target)
                && distanceToSqr(target) > meleeReachSquared(target);
        if (warn && action() == 0) playSound(SoundEvents.POLAR_BEAR_WARNING, 1, 1);
        action(Math.clamp(action() + (warn ? 1 : -1), 0, 6));
    }
}
