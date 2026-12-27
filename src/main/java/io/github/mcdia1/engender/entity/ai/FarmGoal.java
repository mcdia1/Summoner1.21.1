package io.github.mcdia1.engender.entity.ai;

import io.github.mcdia1.engender.entity.tier1.EntityRabbit;
import io.github.mcdia1.engender.entity.tier2.EntityVillager;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.ai.goal.MoveToBlockGoal;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.GameRules;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.CropBlock;
import net.minecraft.world.level.block.state.BlockState;

public final class FarmGoal extends MoveToBlockGoal {
    private final EntityRabbit rabbit;
    private final EntityVillager villager;
    private boolean done;

    public FarmGoal(EntityRabbit rabbit) {
        super(rabbit, 0.75, 16);
        this.rabbit = rabbit;
        villager = null;
    }

    public FarmGoal(EntityVillager villager) {
        super(villager, 1, 16);
        this.villager = villager;
        rabbit = null;
    }

    private boolean allowed() {
        return mob.getTarget() == null && mob.level().getGameRules().getBoolean(GameRules.RULE_MOBGRIEFING)
                && (rabbit == null || rabbit.hungryForCarrot())
                && (villager == null || villager.getTradingPlayer() == null);
    }

    @Override
    public boolean canUse() {
        done = false;
        return allowed() && super.canUse();
    }

    @Override
    public boolean canContinueToUse() {
        return !done && allowed() && super.canContinueToUse();
    }

    @Override
    protected boolean isValidTarget(LevelReader level, BlockPos pos) {
        if (!level.getBlockState(pos).is(Blocks.FARMLAND)) return false;
        BlockState state = level.getBlockState(pos.above());
        if (state.getBlock() instanceof CropBlock crop && crop.isMaxAge(state)) {
            return rabbit != null ? state.is(Blocks.CARROTS) : villager.needsFood();
        }
        return villager != null && state.isAir() && !villager.seed().isEmpty();
    }

    @Override
    public void tick() {
        super.tick();
        if (done || !isReachedTarget()) return;
        done = true;
        nextStartTick = 10;
        Level world = mob.level();
        if (!allowed() || !isValidTarget(world, blockPos)) return;
        BlockPos pos = blockPos.above();
        BlockState crop = world.getBlockState(pos);
        if (rabbit != null) {
            if (world.setBlock(pos, crop.setValue(CropBlock.AGE, crop.getValue(CropBlock.AGE) - 1), 2)) {
                rabbit.ateCarrot();
                world.levelEvent(2001, pos, Block.getId(crop));
            }
        } else if (!crop.isAir()) {
            world.destroyBlock(pos, true, mob);
        } else {
            ItemStack seed = villager.seed();
            Block plant = seed.is(Items.WHEAT_SEEDS) ? Blocks.WHEAT : seed.is(Items.POTATO) ? Blocks.POTATOES
                    : seed.is(Items.CARROT) ? Blocks.CARROTS : Blocks.BEETROOTS;
            if (!seed.isEmpty() && world.setBlock(pos, plant.defaultBlockState(), 3)) seed.shrink(1);
        }
    }

    @Override
    public void stop() {
        super.stop();
        mob.getNavigation().stop();
    }
}
