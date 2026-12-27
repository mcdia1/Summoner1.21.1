package io.github.mcdia1.engender.entity.tier4;

import io.github.mcdia1.engender.entity.ai.FollowLeaderGoal;
import io.github.mcdia1.engender.entity.ai.FriendlyMeleeGoal;
import io.github.mcdia1.engender.entity.base.FriendlyTeleporter;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.ai.goal.FloatGoal;
import net.minecraft.world.entity.ai.goal.RandomLookAroundGoal;
import net.minecraft.world.entity.ai.goal.RandomStrollGoal;
import net.minecraft.world.level.Level;

public final class EntityIcyEnderCreeper extends FriendlyTeleporter {
    public EntityIcyEnderCreeper(EntityType<? extends EntityIcyEnderCreeper> type, Level level) {
        super(type, level);
        xpReward = 10;
    }

    @Override
    protected void registerGoals() {
        super.registerGoals();
        goalSelector.addGoal(0, new FloatGoal(this));
        goalSelector.addGoal(2, new FollowLeaderGoal(this, 1.5, 48.0F, 12.0F));
        goalSelector.addGoal(3, new FriendlyMeleeGoal(this, 1.5));
        goalSelector.addGoal(5, new RandomStrollGoal(this, 0.8, 80));
        goalSelector.addGoal(8, new RandomLookAroundGoal(this));
    }
}
