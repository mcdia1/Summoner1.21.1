package io.github.mcdia1.engender.entity.tier1;

import io.github.mcdia1.engender.entity.ai.FollowLeaderGoal;
import io.github.mcdia1.engender.entity.ai.FriendlyMeleeGoal;
import io.github.mcdia1.engender.entity.base.FriendlyFlyer;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

public final class EntityBat extends FriendlyFlyer {
    public EntityBat(EntityType<? extends EntityBat> type, Level level) {
        super(type, level);
        xpReward = 1;
        variant(1);
    }

    @Override
    protected void registerGoals() {
        super.registerGoals();
        goalSelector.addGoal(2, new FriendlyMeleeGoal(this, 1.0));
        goalSelector.addGoal(1, new FollowLeaderGoal(this, 2, 16F, 8F));
    }

    @Override
    protected InteractionResult mobInteract(Player player, InteractionHand hand) {
        if (isOwner(player) && player.getItemInHand(hand).isEmpty() && !isBaby()) {
            if (!level().isClientSide()) {
                MobEffectInstance old = player.getEffect(MobEffects.NIGHT_VISION);
                player.addEffect(new MobEffectInstance(MobEffects.NIGHT_VISION, 200 + (old == null ? 0 : old.getDuration())));
                addEffect(new MobEffectInstance(MobEffects.LUCK, 100));
                playSound(SoundEvents.BAT_HURT, 1, 1);
            }
            return InteractionResult.sidedSuccess(level().isClientSide());
        }
        return super.mobInteract(player, hand);
    }

    @Override
    public void aiStep() {
        super.aiStep();
        if (!(level() instanceof ServerLevel world) || !isAlive()) return;
        BlockPos above = blockPosition().above();
        boolean ceiling = world.getBlockState(above).isFaceSturdy(world, above, Direction.DOWN);
        if (!ceiling || enemy() != null || hurtTime > 0 || world.hasNearbyAlivePlayer(getX(), getY(), getZ(), 4)) variant(0);
        else if (random.nextInt(100) == 0) variant(1);
        if (variant() == 1) {
            getNavigation().stop();
            setDeltaMovement(Vec3.ZERO);
            setPos(getX(), above.getY() - getBbHeight(), getZ());
        }
    }

    @Override
    public void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        tag.putByte("BatFlags", (byte) variant());
    }

    @Override
    public void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        variant(tag.getByte("BatFlags") & 1);
    }
}
