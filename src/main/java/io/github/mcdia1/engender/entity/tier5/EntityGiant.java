package io.github.mcdia1.engender.entity.tier5;

import io.github.mcdia1.engender.entity.ai.FollowLeaderGoal;
import io.github.mcdia1.engender.entity.ai.FriendlyMeleeGoal;
import io.github.mcdia1.engender.entity.base.FriendlyGolem;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.ai.goal.FloatGoal;
import net.minecraft.world.entity.ai.goal.RandomLookAroundGoal;
import net.minecraft.world.entity.ai.goal.RandomStrollGoal;
import net.minecraft.world.level.Level;

public final class EntityGiant extends FriendlyGolem {
    public EntityGiant(EntityType<? extends EntityGiant> type, Level level) {
        super(type, level, 0, .6, 10, true);
        xpReward = 50;
    }

    @Override
    protected void registerGoals() {
        super.registerGoals();
        goalSelector.addGoal(0, new FloatGoal(this));
        goalSelector.addGoal(1, new FollowLeaderGoal(this, 1.2, 48.0F, 8.0F));
        goalSelector.addGoal(3, new FriendlyMeleeGoal(this, 1.2));
        goalSelector.addGoal(5, new RandomStrollGoal(this, 0.8, 80));
        goalSelector.addGoal(7, new RandomLookAroundGoal(this));
    }

    @Override public boolean fireImmune() { return true; }
    @Override public float modelScale() { return 6; }
}
