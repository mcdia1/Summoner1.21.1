package io.github.mcdia1.engender.entity.tier1;

import io.github.mcdia1.engender.EngenderMod;
import io.github.mcdia1.engender.entity.base.EntityFriendlyCreature;
import io.github.mcdia1.engender.entity.base.FriendlyMount;
import io.github.mcdia1.engender.registry.EngenderSounds;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LightningBolt;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.LookAtPlayerGoal;
import net.minecraft.world.entity.ai.goal.RandomLookAroundGoal;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.loot.LootTable;

public final class EntityPig extends FriendlyMount {
    private static final ResourceLocation TRANSFORMATION =
            ResourceLocation.fromNamespaceAndPath(EngenderMod.MOD_ID, "pigzombiehelpful");
    private static final EntityDataAccessor<Boolean> SADDLE =
            SynchedEntityData.defineId(EntityPig.class, EntityDataSerializers.BOOLEAN);

    public EntityPig(EntityType<? extends EntityPig> type, Level level) {
        super(type, level);
        xpReward = 1;
    }

    public static AttributeSupplier.Builder attributes() {
        return friendlyAttributes().add(Attributes.MAX_HEALTH, 10).add(Attributes.MOVEMENT_SPEED, 0.25)
                .add(Attributes.ATTACK_DAMAGE, 1);
    }

    @Override
    protected void registerGoals() {
        super.registerGoals();
        addHerdGoals(1.2, 16, 0.8);
        goalSelector.addGoal(7, new LookAtPlayerGoal(this, Player.class, 6));
        goalSelector.addGoal(8, new RandomLookAroundGoal(this));
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        super.defineSynchedData(builder);
        builder.define(SADDLE, false);
    }

    public boolean isSaddled() { return entityData.get(SADDLE); }

    @Override
    public void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        tag.putBoolean("Saddle", isSaddled());
    }

    @Override
    public void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        entityData.set(SADDLE, tag.getBoolean("Saddle"));
    }

    @Override
    protected InteractionResult mobInteract(Player player, InteractionHand hand) {
        ItemStack held = player.getItemInHand(hand);
        if (!isBaby() && isOwner(player) && held.is(Items.SADDLE) && !isSaddled()) {
            if (!level().isClientSide()) {
                entityData.set(SADDLE, true);
                held.consume(1, player);
                playSound(SoundEvents.PIG_SADDLE, 0.5F, 1);
            }
            return InteractionResult.sidedSuccess(level().isClientSide());
        }
        return super.mobInteract(player, hand);
    }

    @Override
    protected void dropEquipment() {
        super.dropEquipment();
        if (isSaddled() && !level().isClientSide()) {
            entityData.set(SADDLE, false);
            spawnAtLocation(Items.SADDLE);
        }
    }

    @Override
    public void aiStep() {
        super.aiStep();
        LivingEntity target = getTarget();
        if (!level().isClientSide() && isHero() && combatReady() && validTarget(target)
                && distanceToSqr(target) < 128 && getSpecialAttackTimer() == 0) {
            setSpecialAttackTimer(400);
            playSound(EngenderSounds.PIG_SPECIAL.value(), 5, getVoicePitch());
            for (LivingEntity enemy : level().getEntitiesOfClass(LivingEntity.class, getBoundingBox().inflate(32),
                    this::validTarget)) {
                enemy.addEffect(new MobEffectInstance(MobEffects.CONFUSION, 200));
                enemy.addEffect(new MobEffectInstance(MobEffects.DIG_SLOWDOWN, 200));
                enemy.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 200));
            }
        }
    }

    @Override
    public void thunderHit(ServerLevel level, LightningBolt bolt) {
        if (!isAlive() || (!isWild() && getOwnerUUID() == null)) return;
        // Keep the original pig until the tier 4 type is available and the replacement was accepted.
        EntityType<?> type = BuiltInRegistries.ENTITY_TYPE.getOptional(TRANSFORMATION).orElse(null);
        if (type == null || !(type.create(level) instanceof EntityFriendlyCreature replacement)) return;
        replacement.moveTo(getX(), getY(), getZ(), getYRot(), getXRot());
        replacement.setNoAi(isNoAi());
        replacement.setCustomName(getCustomName());
        replacement.setOwnerId(getOwnerUUID());
        replacement.setItemSlot(EquipmentSlot.MAINHAND, new ItemStack(Items.GOLDEN_SWORD));
        if (level.addFreshEntity(replacement)) {
            Entity rider = getControllingPassenger();
            if (rider != null) rider.startRiding(replacement, true);
            discard();
        }
    }

    @Override
    protected float getRiddenSpeed(Player rider) { return super.getRiddenSpeed(rider) * (isSaddled() ? 1.5F : 1); }

    @Override
    protected double jumpStrength() { return 0.7 * getFittness(); }

    @Override
    protected ResourceKey<LootTable> getDefaultLootTable() { return EntityType.PIG.getDefaultLootTable(); }

    @Override
    protected SoundEvent getAmbientSound() { return SoundEvents.PIG_AMBIENT; }

    @Override
    protected SoundEvent getHurtSound(DamageSource source) { return SoundEvents.PIG_HURT; }

    @Override
    protected SoundEvent getDeathSound() { return SoundEvents.PIG_DEATH; }

    @Override
    protected void playStepSound(BlockPos pos, BlockState state) {
        playSound(SoundEvents.PIG_STEP, 0.15F, 1 / getFittness());
    }
}
