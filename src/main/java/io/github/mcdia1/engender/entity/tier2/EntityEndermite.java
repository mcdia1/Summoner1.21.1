package io.github.mcdia1.engender.entity.tier2;

import io.github.mcdia1.engender.entity.ai.FollowLeaderGoal;
import io.github.mcdia1.engender.entity.ai.FriendlyMeleeGoal;
import io.github.mcdia1.engender.entity.base.FriendlySwarm;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.ai.goal.FloatGoal;
import net.minecraft.world.entity.ai.goal.RandomLookAroundGoal;
import net.minecraft.world.entity.ai.goal.RandomStrollGoal;
import net.minecraft.world.level.Level;

public final class EntityEndermite extends FriendlySwarm {
    public EntityEndermite(EntityType<? extends EntityEndermite> type, Level level) {
        super(type, level);
        xpReward = 1;
    }

    @Override
    protected void registerGoals() {
        super.registerGoals();
        goalSelector.addGoal(0, new FloatGoal(this));
        goalSelector.addGoal(1, new FollowLeaderGoal(this, 1.2, 24.0F, 6.0F));
        goalSelector.addGoal(2, new FriendlyMeleeGoal(this, 1.2));
        goalSelector.addGoal(3, new RandomStrollGoal(this, 1.0, 80));
        goalSelector.addGoal(7, new RandomLookAroundGoal(this));
    }

    @Override
    public void aiStep() {
        super.aiStep();
        if (level().isClientSide() && isAlive()) {
            level().addParticle(ParticleTypes.PORTAL, getRandomX(1), getRandomY(), getRandomZ(1), 0, -0.2, 0);
        }
    }
}
