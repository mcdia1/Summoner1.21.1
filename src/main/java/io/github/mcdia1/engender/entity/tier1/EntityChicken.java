package io.github.mcdia1.engender.entity.tier1;

import io.github.mcdia1.engender.EngenderMod;
import io.github.mcdia1.engender.entity.ai.FollowLeaderGoal;
import io.github.mcdia1.engender.entity.base.EntityFriendlyCreature;
import io.github.mcdia1.engender.entity.base.FriendlyMount;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.Tag;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.FloatGoal;
import net.minecraft.world.entity.ai.goal.RandomLookAroundGoal;
import net.minecraft.world.entity.ai.goal.RandomStrollGoal;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.ThrownEgg;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.pathfinder.PathType;
import net.minecraft.world.level.storage.loot.LootTable;
import net.minecraft.world.phys.Vec3;

public final class EntityChicken extends FriendlyMount {
    private static final ResourceLocation JOCKEY_TYPE =
            ResourceLocation.fromNamespaceAndPath(EngenderMod.MOD_ID, "zombiehelpful");
    private static final EntityDataAccessor<Boolean> JOCKEY =
            SynchedEntityData.defineId(EntityChicken.class, EntityDataSerializers.BOOLEAN);
    private int eggTime = 600 + random.nextInt(600);
    private float flap, previousFlap, spread, previousSpread;
    private float flapSpeed = 1;

    public EntityChicken(EntityType<? extends EntityChicken> type, Level level) {
        super(type, level);
        setPathfindingMalus(PathType.WATER, 0);
        xpReward = 1;
    }

    public static AttributeSupplier.Builder attributes() {
        return friendlyAttributes().add(Attributes.MAX_HEALTH, 4).add(Attributes.MOVEMENT_SPEED, 0.25)
                .add(Attributes.ATTACK_DAMAGE, 1);
    }

    @Override
    protected void registerGoals() {
        super.registerGoals();
        goalSelector.addGoal(0, new FloatGoal(this));
        goalSelector.addGoal(1, new FollowLeaderGoal(this, 1.4, 24, 8));
        goalSelector.addGoal(5, new RandomStrollGoal(this, 1, 80));
        goalSelector.addGoal(7, new RandomLookAroundGoal(this));
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        super.defineSynchedData(builder);
        builder.define(JOCKEY, false);
    }

    public boolean isChickenJockey() {
        return entityData.get(JOCKEY);
    }

    public void setChickenJockey(boolean jockey) {
        if (!level().isClientSide()) entityData.set(JOCKEY, jockey);
    }

    @Override
    public void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        tag.putBoolean("IsChickenJockey", isChickenJockey());
        tag.putInt("EggLayTime", eggTime);
    }

    @Override
    public void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        setChickenJockey(tag.getBoolean("IsChickenJockey"));
        if (tag.contains("EggLayTime", Tag.TAG_ANY_NUMERIC)) eggTime = Math.max(0, tag.getInt("EggLayTime"));
    }

    public float wingBob(float partial) {
        return (Mth.sin(Mth.lerp(partial, previousFlap, flap)) + 1) * Mth.lerp(partial, previousSpread, spread);
    }

    @Override
    public void aiStep() {
        super.aiStep();
        if (!isAlive()) return;
        previousFlap = flap;
        previousSpread = spread;
        spread = Mth.clamp(spread + (onGround() ? -0.3F : 1.2F), 0, 1);
        if (!onGround()) flapSpeed = Math.max(1, flapSpeed);
        flapSpeed *= 0.9F;
        flap += flapSpeed * 2;
        if (!onGround() && getDeltaMovement().y < 0) setDeltaMovement(getDeltaMovement().multiply(1, 0.6, 1));
        if (level().isClientSide()) return;
        LivingEntity rider = getControllingPassenger();
        if (rider != null && random.nextInt(100) == 0 && rider.getBbHeight() > getFittness() + 0.5F) {
            hurt(damageSources().inWall(), 1);
        }
        if (rider instanceof Mob zombie && JOCKEY_TYPE.equals(BuiltInRegistries.ENTITY_TYPE.getKey(zombie.getType()))) {
            setYRot(zombie.getYHeadRot());
            yBodyRot = getYRot();
            setYHeadRot(getYRot());
            setXRot(zombie.getXRot());
            if (validTarget(zombie.getTarget())) getNavigation().moveTo(zombie.getTarget(), 1);
        }
        LivingEntity target = getTarget();
        if (isHero() && combatReady() && validTarget(target)) {
            target.invulnerableTime = 0;
            getLookControl().setLookAt(target, 180, 40);
            ThrownEgg egg = new ThrownEgg(level(), this);
            double dx = target.getX() - getX();
            double dz = target.getZ() - getZ();
            egg.shoot(dx, target.getEyeY() - 1.1 - egg.getY() + Math.hypot(dx, dz) * 0.2, dz, 1.6F, 4);
            playSound(SoundEvents.EGG_THROW, 1, 1.5F / (random.nextFloat() * 0.4F + 0.8F));
            level().addFreshEntity(egg);
        }
        if (!isBaby() && !isChickenJockey() && --eggTime <= 0) {
            playSound(SoundEvents.CHICKEN_EGG, 1, 1 + (random.nextFloat() - random.nextFloat()) * 0.2F);
            spawnAtLocation(Items.EGG);
            eggTime = 600 + random.nextInt(600);
        }
    }

    @Override
    public boolean hurt(DamageSource source, float amount) {
        if (!level().isClientSide() && source.getEntity() instanceof Player player && isOwner(player)) {
            eggTime = Math.max(0, eggTime - 40);
        }
        return super.hurt(source, amount);
    }

    @Override
    protected InteractionResult mobInteract(Player player, InteractionHand hand) {
        if (player.getItemInHand(hand).isEmpty() && player.isCrouching() && !isVehicle() && !isPassenger()
                && !isBaby() && isOwner(player)) {
            if (!level().isClientSide()) {
                for (EntityFriendlyCreature zombie : level().getEntitiesOfClass(EntityFriendlyCreature.class,
                        getBoundingBox().inflate(16), other -> other.isBaby() && other.isAlive() && !other.isPassenger()
                        && JOCKEY_TYPE.equals(BuiltInRegistries.ENTITY_TYPE.getKey(other.getType())) && isAlliedTo(other))) {
                    if (zombie.startRiding(this)) {
                        setChickenJockey(true);
                        playSound(SoundEvents.CHICKEN_AMBIENT, 1, 1.5F);
                        break;
                    }
                }
            }
            return InteractionResult.sidedSuccess(level().isClientSide());
        }
        return super.mobInteract(player, hand);
    }

    @Override
    public Vec3 getPassengerRidingPosition(Entity rider) {
        double angle = Math.toRadians(yBodyRot);
        return position().add(Math.sin(angle) * 0.1, getBbHeight() * 0.65, -Math.cos(angle) * 0.1);
    }

    @Override
    protected double jumpStrength() {
        return 0.6 * getFittness();
    }

    @Override
    public boolean causeFallDamage(float distance, float multiplier, DamageSource source) {
        return false;
    }

    @Override
    protected boolean shouldDropLoot() {
        return isChickenJockey() || super.shouldDropLoot();
    }

    @Override
    protected int getBaseExperienceReward() {
        return isChickenJockey() ? 10 : super.getBaseExperienceReward();
    }

    @Override
    protected ResourceKey<LootTable> getDefaultLootTable() {
        return EntityType.CHICKEN.getDefaultLootTable();
    }

    @Override
    protected SoundEvent getAmbientSound() { return SoundEvents.CHICKEN_AMBIENT; }

    @Override
    protected SoundEvent getHurtSound(DamageSource source) { return SoundEvents.CHICKEN_HURT; }

    @Override
    protected SoundEvent getDeathSound() { return SoundEvents.CHICKEN_DEATH; }

    @Override
    protected void playStepSound(BlockPos pos, BlockState state) {
        playSound(SoundEvents.CHICKEN_STEP, 0.15F, 1 / getFittness());
    }
}
