package io.github.mcdia1.engender.entity.tier2;

import io.github.mcdia1.engender.entity.ai.FollowLeaderGoal;
import io.github.mcdia1.engender.entity.ai.FriendlyRangedGoal;
import io.github.mcdia1.engender.entity.base.EntityFriendlyCreature;
import io.github.mcdia1.engender.entity.base.FriendlySpecies;
import io.github.mcdia1.engender.entity.projectile.HarmfulSnowball;
import io.github.mcdia1.engender.entity.tier4.EntityBlaze;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.goal.FloatGoal;
import net.minecraft.world.entity.ai.goal.RandomLookAroundGoal;
import net.minecraft.world.entity.ai.goal.RandomStrollGoal;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.GameRules;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;

public final class EntitySnowman extends FriendlySpecies {
    public EntitySnowman(EntityType<? extends EntitySnowman> type, Level level) {
        super(type, level);
        xpReward = 1;
    }

    @Override
    protected void registerGoals() {
        super.registerGoals();
        goalSelector.addGoal(0, new FloatGoal(this));
        goalSelector.addGoal(2, new FollowLeaderGoal(this, 1.0, 24.0F, 6.0F));
        goalSelector.addGoal(4, new RandomStrollGoal(this, 1.0, 80));
        goalSelector.addGoal(5, new RandomLookAroundGoal(this));
        goalSelector.addGoal(3, new FriendlyRangedGoal(this, 1.25, 30, 30, 16, this::throwSnow));
    }

    private void throwSnow(LivingEntity target, float power) {
        float damage = target.getType() == EntityType.BLAZE || target instanceof EntityBlaze ? 3
                : !(target instanceof EntityFriendlyCreature) || random.nextInt(3) == 0 ? 1 : 0;
        launch(new HarmfulSnowball(this, damage), target, target.getEyeY() - 1.15, .2, 1.6F, variant() == 1 ? 45 : 1);
        playSound(SoundEvents.SNOW_GOLEM_SHOOT, 1, 1);
        swing(InteractionHand.MAIN_HAND);
    }

    @Override
    protected InteractionResult mobInteract(Player player, InteractionHand hand) {
        ItemStack held = player.getItemInHand(hand);
        if (!isBaby() && isOwner(player) && held.is(Items.SHEARS)) {
            if (!level().isClientSide() && variant() == 0) {
                variant(1);
                level().levelEvent(2001, blockPosition().above(), Block.getId(Blocks.PUMPKIN.defaultBlockState()));
                held.hurtAndBreak(1, player, LivingEntity.getSlotForHand(hand));
            }
            return InteractionResult.sidedSuccess(level().isClientSide());
        }
        return super.mobInteract(player, hand);
    }

    @Override
    public void aiStep() {
        super.aiStep();
        if (!(level() instanceof ServerLevel world) || !isAlive()) return;
        if (isInWaterOrRain() || world.getBiome(blockPosition()).value().getBaseTemperature() > 1) hurt(damageSources().onFire(), 1);
        if (!world.getGameRules().getBoolean(GameRules.RULE_MOBGRIEFING)) return;
        for (int i = 0; i < 4; i++) {
            BlockPos pos = BlockPos.containing(getX() + (i % 2 * 2 - 1) * .25, getY(), getZ() + (i / 2 * 2 - 1) * .25);
            BlockState snow = Blocks.SNOW.defaultBlockState();
            if (world.isEmptyBlock(pos) && snow.canSurvive(world, pos) && world.getBiome(pos).value().getBaseTemperature() < .8F)
                world.setBlockAndUpdate(pos, snow);
        }
    }

    @Override
    public void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        tag.putBoolean("Pumpkin", variant() == 1);
    }

    @Override
    public void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        variant(tag.getBoolean("Pumpkin") ? 1 : 0);
    }
}
