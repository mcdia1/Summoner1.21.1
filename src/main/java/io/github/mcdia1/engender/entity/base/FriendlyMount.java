package io.github.mcdia1.engender.entity.base;

import io.github.mcdia1.engender.compat.LegacyStacks;
import io.github.mcdia1.engender.compat.LegacyUuid;
import io.github.mcdia1.engender.entity.ai.FollowLeaderGoal;
import io.github.mcdia1.engender.entity.ai.FriendlyMeleeGoal;
import io.github.mcdia1.engender.entity.tier5.EntityEvoker;
import io.github.mcdia1.engender.registry.EngenderSounds;
import io.github.mcdia1.engender.registry.FriendlyEntities;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.PlayerRideableJumping;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.FloatGoal;
import net.minecraft.world.entity.ai.goal.RandomStrollGoal;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;

import javax.annotation.Nullable;

public abstract class FriendlyMount extends FriendlySpecies implements PlayerRideableJumping {
    private float jumpPower;

    protected final boolean isPolymorphed() {
        return morphOrigin() != null && (getType() == FriendlyEntities.IRON_GOLEM.get()
                || getType() == FriendlyEntities.GIANT.get() || getType() == FriendlyEntities.WITHER.get()
                || getType() == FriendlyEntities.DRAGON.get());
    }

    public final void transformFrom(EntityEvoker caster) {
        setMorphOrigin(caster.saveWithoutId(new CompoundTag()));
        setPolymorphTime(2400);
        copyFormTraits(caster);
    }

    private boolean restoreCaster(int cooldown) {
        if (!(level() instanceof ServerLevel world) || !isPolymorphed() || !isWild() && getOwnerUUID() == null)
            return false;
        CompoundTag data = morphOrigin().copy();
        // Legacy serializeNBT includes an id. Modern saveWithoutId does not.
        if ((data.contains("id") && !"ageofminecraft:evokerhelpful".equalsIgnoreCase(data.getString("id")))
                || data.contains("Passengers") || data.contains("PolymorpherData")
                || !LegacyUuid.normalizeEntity(data) || !LegacyStacks.prepareEquipment(world.registryAccess(), data)) return false;
        for (ServerLevel level : world.getServer().getAllLevels()) {
            if (level.getEntity(data.getUUID("UUID")) != null) return false;
        }
        EntityEvoker caster = FriendlyEntities.EVOKER.get().create(world);
        if (caster == null) return false;
        try {
            caster.load(data);
        } catch (net.minecraft.ReportedException | IllegalArgumentException invalid) {
            return false;
        }
        if (!caster.isAlive()) return false;
        caster.moveTo(position(), getYRot(), getXRot());
        caster.copyFormTraits(this);
        caster.setMorphDelay(cooldown);
        if (!world.addFreshEntity(caster)) return false;
        caster.playSound(EngenderSounds.BUG_SPECIAL.value(), 10, .5F);
        caster.playSound(EngenderSounds.BLAST.value(), 10, 1);
        discard();
        return true;
    }

    @Override
    public void die(DamageSource source) {
        if (!isRemoved() && !restoreCaster(2000)) super.die(source);
    }

    @Override
    public void aiStep() {
        super.aiStep();
        if (level().isClientSide() || !isAlive()) return;
        if (isPolymorphed() && getPolymorphTime() == 0) {
            if (restoreCaster(600)) return;
            setPolymorphTime(20);
        }
    }

    protected FriendlyMount(EntityType<? extends FriendlyMount> type, Level level) {
        super(type, level);
    }

    protected abstract double jumpStrength();

    @Override
    protected boolean shouldDropLoot() {
        return !isBaby() && super.shouldDropLoot();
    }

    @Override
    public boolean causeFallDamage(float distance, float multiplier, DamageSource source) {
        return (!isVehicle() || getFakeHealth() > 0) && super.causeFallDamage(distance, multiplier, source);
    }

    protected void addHerdGoals(double speed, float start, double wander) {
        goalSelector.addGoal(0, new FloatGoal(this));
        goalSelector.addGoal(1, new FollowLeaderGoal(this, speed, start, 4));
        goalSelector.addGoal(2, new FriendlyMeleeGoal(this, speed));
        goalSelector.addGoal(5, new RandomStrollGoal(this, wander, 80));
    }

    protected Block preferredGround() {
        return Blocks.GRASS_BLOCK;
    }

    @Override
    public float getWalkTargetValue(BlockPos pos, LevelReader level) {
        return level.getBlockState(pos.below()).is(preferredGround()) ? 10 : level.getPathfindingCostFromLightLevels(pos);
    }

    protected boolean canRide(Player player) {
        return !isBaby() && getOwnerUUID() != null && isAlliedTo(player);
    }

    // These mounts also accept a saddle as a reusable interaction tool. Pigs keep their own saddle state.
    private boolean acceptsSaddle() {
        return getType() == FriendlyEntities.WITHER.get() || getType() == FriendlyEntities.DRAGON.get()
                || getType() == FriendlyEntities.CHICKEN.get() || getType() == FriendlyEntities.SPIDER.get();
    }

    @Override
    protected InteractionResult mobInteract(Player player, InteractionHand hand) {
        var held = player.getItemInHand(hand);
        if ((held.isEmpty() || held.is(Items.SADDLE) && acceptsSaddle()) && isAlive() && !isPassenger()
                && !player.isCrouching() && canRide(player) && canAddPassenger(player)) {
            if (!level().isClientSide() && !player.startRiding(this)) return InteractionResult.PASS;
            return InteractionResult.sidedSuccess(level().isClientSide());
        }
        return super.mobInteract(player, hand);
    }

    @Override
    @Nullable
    public LivingEntity getControllingPassenger() {
        return getFirstPassenger() instanceof LivingEntity living ? living : null;
    }

    protected final Vec3 groundSeat(Entity rider, double back, double height) {
        // Entity.positionRider subtracts the rider's VEHICLE attachment (0.6 blocks for players).
        double minimum = rider instanceof Player ? rider.getVehicleAttachmentPoint(this).y : 0;
        return position().add(RidingMotion.groundSeat(yBodyRot, back * getFittness(), height * getBbHeight(), minimum));
    }

    @Override
    public float maxUpStep() {
        return isVehicle() ? 1 : super.maxUpStep();
    }

    @Override
    public boolean canJump() {
        return isAlive() && isVehicle();
    }

    @Override
    public void onPlayerJump(int charge) {
        if (canJump()) jumpPower = charge >= 90 ? 1 : 0.4F + 0.4F * Math.max(0, charge) / 90;
    }

    @Override
    public void handleStartJump(int charge) {
        if (canJump()) {
            onPlayerJump(charge);
            playAmbientSound();
        }
    }

    @Override
    public void handleStopJump() {
        jumpPower = 0;
    }

    @Override
    protected void removePassenger(Entity passenger) {
        super.removePassenger(passenger);
        jumpPower = 0;
    }

    @Override
    protected Vec3 getRiddenInput(Player rider, Vec3 input) {
        return new Vec3(rider.xxa, 0, rider.zza);
    }

    @Override
    protected float getRiddenSpeed(Player rider) {
        return (float) getAttributeValue(Attributes.MOVEMENT_SPEED);
    }

    @Override
    protected void tickRidden(Player rider, Vec3 input) {
        super.tickRidden(rider, input);
        if (!level().isClientSide() && !canRide(rider)) {
            rider.stopRiding();
            return;
        }
        setXRot(rider.getXRot());
        setYHeadRot(rider.getYHeadRot());
        boolean steer = acceptsSaddle();
        if (steer && !level().isClientSide()) getNavigation().stop();
        if (steer || rider.zza != 0) {
            setYRot(rider.getYRot());
            yBodyRot = getYRot();
        }
        if (jumpPower > 0 && onGround() && isControlledByLocalInstance()) {
            double angle = Math.toRadians(getYRot());
            double forward = rider.zza > 0 ? 0.4 * jumpPower : 0;
            Vec3 movement = getDeltaMovement();
            setDeltaMovement(movement.x - Math.sin(angle) * forward, jumpStrength() * jumpPower + getJumpBoostPower(),
                    movement.z + Math.cos(angle) * forward);
            hasImpulse = true;
            jumpPower = 0;
        }
    }
}
