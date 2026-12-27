package io.github.mcdia1.engender.entity.tier1;

import io.github.mcdia1.engender.entity.base.FriendlyMount;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.DifficultyInstance;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.SpawnGroupData;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.EatBlockGoal;
import net.minecraft.world.entity.ai.goal.RandomLookAroundGoal;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.item.DyeItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.ServerLevelAccessor;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.loot.LootTable;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.common.IShearable;

import javax.annotation.Nullable;
import java.util.List;

public final class EntitySheep extends FriendlyMount implements IShearable {
    private static final EntityDataAccessor<Byte> FLEECE =
            SynchedEntityData.defineId(EntitySheep.class, EntityDataSerializers.BYTE);
    private static final EntityDataAccessor<Integer> BEAM_TARGET =
            SynchedEntityData.defineId(EntitySheep.class, EntityDataSerializers.INT);
    private int shootTimer;
    private int grazing;

    public EntitySheep(EntityType<? extends EntitySheep> type, Level level) {
        super(type, level);
        xpReward = 1;
    }

    public static AttributeSupplier.Builder attributes() {
        return friendlyAttributes().add(Attributes.MAX_HEALTH, 8).add(Attributes.MOVEMENT_SPEED, 0.23F)
                .add(Attributes.ATTACK_DAMAGE, 1);
    }

    @Override
    protected void registerGoals() {
        super.registerGoals();
        addHerdGoals(1.2, 16, 1);
        goalSelector.addGoal(4, new EatBlockGoal(this));
        goalSelector.addGoal(8, new RandomLookAroundGoal(this));
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        super.defineSynchedData(builder);
        builder.define(FLEECE, (byte) 0);
        builder.define(BEAM_TARGET, -1);
    }

    @Override
    @Nullable
    public SpawnGroupData finalizeSpawn(ServerLevelAccessor level, DifficultyInstance difficulty,
                                        MobSpawnType reason, @Nullable SpawnGroupData group) {
        SpawnGroupData result = super.finalizeSpawn(level, difficulty, reason, group);
        int roll = random.nextInt(100);
        // The original brown branch precedes and masks the grey and black branches.
        setFleece(random.nextInt(500) == 0 ? DyeColor.PINK : roll < 18 ? DyeColor.BROWN : DyeColor.WHITE, false);
        return result;
    }

    public boolean isSheared() { return (entityData.get(FLEECE) & 16) != 0; }

    public DyeColor color() { return DyeColor.byId(entityData.get(FLEECE) & 15); }

    private void setFleece(DyeColor color, boolean sheared) {
        entityData.set(FLEECE, (byte) (color.getId() | (sheared ? 16 : 0)));
    }

    @Override
    public void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        tag.putBoolean("Sheared", isSheared());
        tag.putByte("Color", (byte) color().getId());
    }

    @Override
    public void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        setFleece(DyeColor.byId(tag.getByte("Color") & 15), tag.getBoolean("Sheared"));
    }

    @Override
    public boolean isShearable(@Nullable Player player, ItemStack item, Level level, BlockPos pos) {
        return isAlive() && !isBaby() && !isSheared();
    }

    @Override
    public List<ItemStack> onSheared(@Nullable Player player, ItemStack item, Level level, BlockPos pos) {
        if (level.isClientSide() || !isShearable(player, item, level, pos)) return List.of();
        setFleece(color(), true);
        playSound(SoundEvents.SHEEP_SHEAR, 1, 1);
        Block wool = BuiltInRegistries.BLOCK.get(ResourceLocation.withDefaultNamespace(color().getName() + "_wool"));
        return List.of(new ItemStack(wool, 1 + random.nextInt(3)));
    }

    @Override
    public void ate() {
        super.ate();
        if (!level().isClientSide()) {
            setFleece(color(), false);
            heal(2);
            spawnAtLocation(new ItemStack(Items.WHEAT_SEEDS, 2 + random.nextInt(3)));
        }
    }

    @Override
    protected InteractionResult mobInteract(Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        if (!isBaby() && isOwner(player) && stack.getItem() instanceof DyeItem dye) {
            if (!level().isClientSide() && !isSheared() && dye.getDyeColor() != color()) {
                setFleece(dye.getDyeColor(), false);
                stack.consume(1, player);
                playSound(SoundEvents.SHEEP_AMBIENT, 1, getVoicePitch() - 0.2F);
                scatterCarpet();
            }
            return InteractionResult.sidedSuccess(level().isClientSide());
        }
        InteractionResult result = super.mobInteract(player, hand);
        if (!level().isClientSide() && stack.isEmpty() && getControllingPassenger() == player) {
            playSound(SoundEvents.SHEEP_AMBIENT, getSoundVolume(), getVoicePitch());
            scatterCarpet();
        }
        return result;
    }

    private void scatterCarpet() {
        Block carpet = BuiltInRegistries.BLOCK.get(ResourceLocation.withDefaultNamespace(color().getName() + "_carpet"));
        level().levelEvent(2001, blockPosition(), Block.getId(carpet.defaultBlockState()));
    }

    @Override
    public void handleEntityEvent(byte action) {
        if (action == 10) grazing = 40;
        else super.handleEntityEvent(action);
    }

    public int grazingTicks() { return grazing; }

    public boolean rainbow() {
        return hasCustomName() && "jeb_".equals(getName().getString());
    }

    @Override
    public void aiStep() {
        super.aiStep();
        if (level().isClientSide()) {
            if (grazing > 0) --grazing;
            return;
        }
        if (entityData.get(BEAM_TARGET) != -1) entityData.set(BEAM_TARGET, -1);
        LivingEntity target = getTarget();
        if (!combatReady() || !validTarget(target)) {
            if (shootTimer > 0) --shootTimer;
            return;
        }
        if (shootTimer < Integer.MAX_VALUE) ++shootTimer;
        if (!rainbow() || shootTimer <= 0) return;
        getNavigation().stop();
        playSound(SoundEvents.LAVA_EXTINGUISH, 1, 0.5F + shootTimer / 20);
        if (shootTimer >= 60) {
            entityData.set(BEAM_TARGET, target.getId());
            playSound(SoundEvents.ZOMBIE_VILLAGER_CURE, 1, random.nextFloat() - random.nextFloat() * 0.4F + 1);
            target.hurt(damageSources().explosion(this, this), 12);
            shootTimer = -200;
        }
    }

    @Override
    public void onSyncedDataUpdated(EntityDataAccessor<?> key) {
        super.onSyncedDataUpdated(key);
        if (!BEAM_TARGET.equals(key) || !level().isClientSide() || entityData.get(BEAM_TARGET) < 0) return;
        Entity target = level().getEntity(entityData.get(BEAM_TARGET));
        if (target == null) return;
        Vec3 end = target.position().add(0, getEyeHeight(), 0);
        for (int i = 0; i < 256; ++i) {
            Vec3 point = getEyePosition().lerp(end, i / 255.0);
            level().addParticle(ParticleTypes.END_ROD, point.x, point.y, point.z, 0, 0.01, 0);
        }
    }

    @Override
    protected ResourceKey<LootTable> getDefaultLootTable() {
        if (isSheared()) return EntityType.SHEEP.getDefaultLootTable();
        return ResourceKey.create(Registries.LOOT_TABLE,
                ResourceLocation.withDefaultNamespace("entities/sheep/" + color().getName()));
    }

    @Override
    public Vec3 getPassengerRidingPosition(Entity rider) {
        return position().add(0, getBbHeight() * 0.775, 0);
    }

    @Override
    protected double jumpStrength() { return 0.7; }

    @Override
    protected SoundEvent getAmbientSound() { return SoundEvents.SHEEP_AMBIENT; }

    @Override
    protected SoundEvent getHurtSound(DamageSource source) { return SoundEvents.SHEEP_HURT; }

    @Override
    protected SoundEvent getDeathSound() { return SoundEvents.SHEEP_DEATH; }

    @Override
    protected void playStepSound(BlockPos pos, BlockState state) {
        playSound(SoundEvents.SHEEP_STEP, 0.15F, 1 / getFittness());
    }
}
