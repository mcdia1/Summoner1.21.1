package io.github.mcdia1.engender.entity.tier2;

import io.github.mcdia1.engender.entity.ai.FollowLeaderGoal;
import io.github.mcdia1.engender.entity.ai.FriendlyMeleeGoal;
import io.github.mcdia1.engender.entity.base.FriendlySwarm;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageTypes;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.ai.goal.FloatGoal;
import net.minecraft.world.entity.ai.goal.RandomLookAroundGoal;
import net.minecraft.world.entity.ai.goal.RandomStrollGoal;
import net.minecraft.world.level.GameRules;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.InfestedBlock;
import net.minecraft.world.level.block.state.BlockState;

public final class EntitySilverfish extends FriendlySwarm {
    public EntitySilverfish(EntityType<? extends EntitySilverfish> type, Level level) {
        super(type, level);
        xpReward = 1;
    }

    @Override
    protected void registerGoals() {
        super.registerGoals();
        goalSelector.addGoal(0, new FloatGoal(this));
        goalSelector.addGoal(2, new FollowLeaderGoal(this, 1.2, 24.0F, 6.0F));
        goalSelector.addGoal(3, new FriendlyMeleeGoal(this, 1.2));
        goalSelector.addGoal(5, new RandomStrollGoal(this, 1.0, 80));
        goalSelector.addGoal(8, new RandomLookAroundGoal(this));
    }

    private int alert;

    @Override
    public boolean hurt(DamageSource source, float amount) {
        if (!super.hurt(source, amount)) return false;
        if (alert == 0 && (source.getEntity() != null || source.is(DamageTypes.MAGIC))) alert = 20;
        return true;
    }

    @Override
    public void aiStep() {
        super.aiStep();
        if (!(level() instanceof ServerLevel world) || !isAlive()) return;
        if (alert <= 0 || --alert > 0) return;
        for (BlockPos pos : BlockPos.withinManhattan(blockPosition(), 10, 5, 10)) {
            if (!world.hasChunkAt(pos)) continue;
            BlockState state = world.getBlockState(pos);
            if (!(state.getBlock() instanceof InfestedBlock block)) continue;
            if (world.getGameRules().getBoolean(GameRules.RULE_MOBGRIEFING)) world.destroyBlock(pos, true, this);
            else world.setBlock(pos, block.hostStateByInfested(state), 3);
            if (random.nextBoolean()) return;
        }
    }
}
