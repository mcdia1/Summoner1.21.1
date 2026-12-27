package io.github.mcdia1.engender.entity.tier4;

import io.github.mcdia1.engender.entity.ai.FollowLeaderGoal;
import io.github.mcdia1.engender.entity.ai.FriendlyMeleeGoal;
import io.github.mcdia1.engender.entity.base.FriendlyTeleporter;
import io.github.mcdia1.engender.entity.tier6.EntityWitherStorm;
import io.github.mcdia1.engender.registry.EngenderAttributes;
import java.util.Optional;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NbtUtils;
import net.minecraft.nbt.Tag;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.BlockTags;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageTypes;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.goal.FloatGoal;
import net.minecraft.world.entity.ai.goal.RandomLookAroundGoal;
import net.minecraft.world.entity.ai.goal.RandomStrollGoal;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.GameRules;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

public final class EntityEnderman extends FriendlyTeleporter {
    public EntityEnderman(EntityType<? extends EntityEnderman> type, Level level) {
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

    private static final EntityDataAccessor<Optional<BlockState>> CARRIED =
            SynchedEntityData.defineId(EntityEnderman.class, EntityDataSerializers.OPTIONAL_BLOCK_STATE);
    private Tag unresolvedBlock;
    private CompoundTag unresolvedState;
    private short legacyMeta;
    private static final EntityDataAccessor<Boolean> OMNI =
            SynchedEntityData.defineId(EntityEnderman.class, EntityDataSerializers.BOOLEAN);

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        super.defineSynchedData(builder);
        builder.define(CARRIED, Optional.empty());
        builder.define(OMNI, false);
    }

    @Override
    protected InteractionResult mobInteract(Player player, InteractionHand hand) {
        if (isOwner(player) && carrying() && player.getItemInHand(hand).isEmpty()) {
            if (!level().isClientSide() && spawnAtLocation(entityData.get(CARRIED).orElseThrow().getBlock()) != null) {
                entityData.set(CARRIED, Optional.empty());
            }
            return InteractionResult.sidedSuccess(level().isClientSide());
        }
        return super.mobInteract(player, hand);
    }

    public boolean takeStormObsidian() {
        if (level().isClientSide() || unresolvedBlock != null || carrying()) return false;
        entityData.set(CARRIED, Optional.of(Blocks.OBSIDIAN.defaultBlockState()));
        return true;
    }

    public Optional<BlockState> carriedBlock() { return entityData.get(CARRIED); }
    public boolean carrying() { return entityData.get(CARRIED).isPresent(); }
    @Override protected boolean andrea() { return variant() == 1; }

    @Override
    public boolean hurt(DamageSource source, float amount) {
        if (isAlive() && !level().isClientSide() && entityData.get(OMNI) && getEnergy() > 0 && !source.is(DamageTypeTags.BYPASSES_INVULNERABILITY)) {
            evade();
            setDeltaMovement(Vec3.ZERO);
            setEnergy(getEnergy() - 3);
            if (source.getEntity() instanceof LivingEntity attacker && validTarget(attacker) && !(attacker instanceof EntityEnderman)) {
                doHurtTarget(attacker);
            }
            return false;
        }
        if (andrea() && !source.is(DamageTypeTags.BYPASSES_INVULNERABILITY)) {
            if (amount < 50 || source.is(DamageTypeTags.IS_FIRE) || source.is(DamageTypeTags.IS_EXPLOSION)
                    || source.is(DamageTypeTags.IS_PROJECTILE) || source.is(DamageTypes.MAGIC) || source.is(DamageTypes.INDIRECT_MAGIC)) return false;
            amount *= .0001F;
        }
        return super.hurt(source, amount);
    }

    @Override
    public void aiStep() {
        super.aiStep();
        if (level().isClientSide() && entityData.get(OMNI)) {
            level().addParticle(ParticleTypes.PORTAL, getRandomX(1), getRandomY(), getRandomZ(1), 0, .2, 0);
        }
        if (!(level() instanceof ServerLevel world) || !isAlive()) return;
        if (andrea()) setHero(true);
        if (enemy() instanceof EntityWitherStorm storm && !isVehicle() && random.nextInt(100) == 0
                && world.hasChunkAt(storm.blockPosition())) {
            teleportTo(storm.getX(), storm.getY(), storm.getZ());
            storm.dislodgeObsidian();
            takeStormObsidian();
            doHurtTarget(storm);
        }
        if (getLevelIndex() >= 300 && getAttributeValue(EngenderAttributes.STRENGTH) >= 100
                && getAttributeValue(EngenderAttributes.STAMINA) >= 100 && getAttributeValue(EngenderAttributes.INTELLIGENCE) >= 100
                && getAttributeValue(EngenderAttributes.DEXTERITY) >= 100 && getAttributeValue(EngenderAttributes.AGILITY) >= 100) entityData.set(OMNI, true);
        if (entityData.get(OMNI)) {
            removeAllEffects();
            clearFire();
            if (getEnergy() <= 0) {
                hurt(damageSources().genericKill(), Float.MAX_VALUE);
                return;
            }
        }
        if (!combatReady() || isVehicle() || unresolvedBlock != null || !world.getGameRules().getBoolean(GameRules.RULE_MOBGRIEFING)) return;
        BlockPos pos = blockPosition().offset(random.nextInt(4) - 2, random.nextInt(3), random.nextInt(4) - 2);
        if (!world.hasChunkAt(pos) || !world.getWorldBorder().isWithinBounds(pos)) return;
        BlockState block = world.getBlockState(pos);
        if (!carrying()) {
            if (block.is(BlockTags.ENDERMAN_HOLDABLE) && !block.hasBlockEntity() && world.removeBlock(pos, false)) {
                entityData.set(CARRIED, Optional.of(block));
            }
        } else if (block.isAir() && random.nextInt(2000) == 0) {
            BlockState held = entityData.get(CARRIED).orElseThrow();
            if (held.canSurvive(world, pos) && world.getBlockState(pos.below()).isFaceSturdy(world, pos.below(), Direction.UP)
                    && world.noCollision(new AABB(pos)) && world.getEntities(this, new AABB(pos)).isEmpty()
                    && world.setBlockAndUpdate(pos, held)) entityData.set(CARRIED, Optional.empty());
        }
    }

    @Override
    public void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        tag.putBoolean("Andrea", andrea());
        tag.putBoolean("OmniDodge", entityData.get(OMNI));
        if (unresolvedBlock != null) {
            tag.put("carried", unresolvedBlock.copy());
            if (unresolvedState != null) tag.put("CarriedState", unresolvedState.copy());
            tag.putShort("carriedData", legacyMeta);
        } else entityData.get(CARRIED).ifPresent(state -> {
            tag.putString("carried", BuiltInRegistries.BLOCK.getKey(state.getBlock()).toString());
            tag.put("CarriedState", NbtUtils.writeBlockState(state));
        });
    }

    @Override
    public void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        variant(tag.getBoolean("Andrea") ? 1 : 0);
        entityData.set(OMNI, tag.getBoolean("OmniDodge"));
        legacyMeta = tag.getShort("carriedData");
        unresolvedBlock = tag.get("carried");
        unresolvedState = null;
        Optional<BlockState> state = Optional.empty();
        if (tag.contains("CarriedState", Tag.TAG_COMPOUND)) {
            CompoundTag saved = tag.getCompound("CarriedState");
            state = Optional.of(NbtUtils.readBlockState(level().holderLookup(Registries.BLOCK), saved));
            if (state.get().isAir()) {
                unresolvedState = saved.copy();
                if (unresolvedBlock == null) unresolvedBlock = saved.get("Name");
            }
        } else if (unresolvedBlock != null && legacyMeta == 0 && tag.contains("carried", Tag.TAG_STRING)) {
            ResourceLocation id = ResourceLocation.tryParse(tag.getString("carried"));
            if (id != null) state = BuiltInRegistries.BLOCK.getOptional(id).map(Block::defaultBlockState);
        }
        state = state.filter(s -> !s.isAir());
        if (state.isPresent()) unresolvedBlock = null;
        entityData.set(CARRIED, state);
    }
}
