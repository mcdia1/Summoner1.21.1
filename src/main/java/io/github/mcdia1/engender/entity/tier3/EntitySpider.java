package io.github.mcdia1.engender.entity.tier3;

import io.github.mcdia1.engender.entity.ai.FollowLeaderGoal;
import io.github.mcdia1.engender.entity.ai.FriendlyLeapGoal;
import io.github.mcdia1.engender.entity.ai.FriendlyMeleeGoal;
import io.github.mcdia1.engender.entity.base.EntityFriendlyCreature;
import io.github.mcdia1.engender.entity.base.FriendlyMount;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.goal.FloatGoal;
import net.minecraft.world.entity.ai.goal.RandomLookAroundGoal;
import net.minecraft.world.entity.ai.goal.RandomStrollGoal;
import net.minecraft.world.entity.ai.navigation.PathNavigation;
import net.minecraft.world.entity.ai.navigation.WallClimberNavigation;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

public class EntitySpider extends FriendlyMount {
    private static final EntityDataAccessor<Boolean> CLIMBING =
            SynchedEntityData.defineId(EntitySpider.class, EntityDataSerializers.BOOLEAN);

    @Override protected void defineSynchedData(SynchedEntityData.Builder builder) {
        super.defineSynchedData(builder);
        builder.define(CLIMBING, false);
    }

    public EntitySpider(EntityType<? extends EntitySpider> type, Level level) {
        super(type, level);
        xpReward = 3;
    }

    @Override
    protected void registerGoals() {
        super.registerGoals();
        goalSelector.addGoal(0, new FloatGoal(this));
        goalSelector.addGoal(1, new FollowLeaderGoal(this, 1.1, 32.0F, 6.0F));
        goalSelector.addGoal(2, new FriendlyLeapGoal(this, 0.6F, 0.6F, 0.8F, 0.5F, 4.0, 16.0));
        goalSelector.addGoal(3, new FriendlyMeleeGoal(this, 1.1));
        goalSelector.addGoal(5, new RandomStrollGoal(this, 0.8, 80));
        goalSelector.addGoal(8, new RandomLookAroundGoal(this));
    }

    @Override
    protected double jumpStrength() { return 0.6; }

    @Override protected PathNavigation createNavigation(Level level) { return new WallClimberNavigation(this, level); }
    @Override public boolean onClimbable() { return (level().isClientSide() ? entityData.get(CLIMBING) : horizontalCollision) || super.onClimbable(); }
    @Override public boolean canBeAffected(MobEffectInstance effect) {
        return !effect.is(MobEffects.POISON) && super.canBeAffected(effect);
    }

    @Override
    protected InteractionResult mobInteract(Player player, InteractionHand hand) {
        if (isOwner(player) && !isBaby() && !isPassenger() && player.isCrouching() && player.getItemInHand(hand).isEmpty() && !isVehicle()) {
            if (!level().isClientSide()) {
                for (EntityFriendlyCreature rider : level().getEntitiesOfClass(EntityFriendlyCreature.class,
                        getBoundingBox().inflate(16), e -> e.isAlive() && !e.isPassenger() && isAlliedTo(e)
                        && e instanceof EntitySkeleton)) {
                    if (rider.startRiding(this)) break;
                }
            }
            return InteractionResult.sidedSuccess(level().isClientSide());
        }
        return super.mobInteract(player, hand);
    }

    @Override public Vec3 getPassengerRidingPosition(Entity rider) {
        return groundSeat(rider, .2, .725);
    }

    protected boolean usesPounce() { return true; }

    protected void pounce(LivingEntity target) {
        Vec3 delta = target.position().subtract(position()).multiply(1, 0, 1);
        double h = delta.length() * 1.3 / 16;
        setDeltaMovement(delta.normalize().scale(h * h).add(getDeltaMovement().multiply(h, 0, h)).add(0, .9, 0));
        hasImpulse = true;
        playSound(SoundEvents.SPIDER_AMBIENT, 1, 1.5F);
        setSpecialAttackTimer(100);
    }

    @Override
    public void aiStep() {
        super.aiStep();
        if (!level().isClientSide()) entityData.set(CLIMBING, horizontalCollision);
        if (!(level() instanceof ServerLevel world) || !isAlive()) return;
        LivingEntity target = enemy();
        if (target == null || isVehicle()) return;
        if (!hasLineOfSight(target) || getY() < target.getY()) getMoveControl().setWantedPosition(target.getX(), target.getY(), target.getZ(), 1);
        double distance = distanceToSqr(target);
        if (usesPounce() && isHero() && getSpecialAttackTimer() == 0 && onGround() && distance > 64 && distance < 1024) pounce(target);
    }

    @Override
    public void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        tag.putBoolean("EasterEgg", variant() != 0);
    }

    @Override
    public void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        variant(tag.getBoolean("EasterEgg") ? 1 : 0);
    }
}
