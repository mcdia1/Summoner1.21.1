package io.github.mcdia1.engender.entity.tier3;

import io.github.mcdia1.engender.EngenderMod;
import io.github.mcdia1.engender.compat.draconicevolution.DraconicCompat;
import io.github.mcdia1.engender.entity.ai.FollowLeaderGoal;
import io.github.mcdia1.engender.entity.ai.FriendlyMeleeGoal;
import io.github.mcdia1.engender.entity.base.EntityFriendlyCreature;
import io.github.mcdia1.engender.entity.base.FriendlyMount;
import io.github.mcdia1.engender.entity.tier1.EntityChicken;
import io.github.mcdia1.engender.entity.tier2.EntityVillager;
import io.github.mcdia1.engender.registry.EngenderSounds;
import io.github.mcdia1.engender.registry.FriendlyEntities;
import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.Difficulty;
import net.minecraft.world.DifficultyInstance;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.SpawnGroupData;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.FloatGoal;
import net.minecraft.world.entity.ai.goal.RandomLookAroundGoal;
import net.minecraft.world.entity.ai.goal.RandomStrollGoal;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.GameRules;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.ServerLevelAccessor;
import net.minecraft.world.level.biome.Biomes;
import net.minecraft.world.phys.Vec3;

public class EntityZombie extends FriendlyMount {
    private static final EntityDataAccessor<Boolean> CONVERTING =
            SynchedEntityData.defineId(EntityZombie.class, EntityDataSerializers.BOOLEAN);

    public EntityZombie(EntityType<? extends EntityZombie> type, Level level) {
        super(type, level);
        xpReward = 5;
    }

    @Override
    protected void registerGoals() {
        super.registerGoals();
        goalSelector.addGoal(0, new FloatGoal(this));
        goalSelector.addGoal(1, new FollowLeaderGoal(this, 1.1, 32.0F, 6.0F));
        goalSelector.addGoal(2, new FriendlyMeleeGoal(this, 1.0));
        goalSelector.addGoal(3, new RandomStrollGoal(this, 1.0, 80));
        goalSelector.addGoal(8, new RandomLookAroundGoal(this));
    }

    private static final ResourceLocation WOUNDED = ResourceLocation.fromNamespaceAndPath(EngenderMod.MOD_ID, "zombie_wounded");
    @Override protected double jumpStrength() { return .8; }
    @Override protected boolean canRide(Player player) { return false; }

    private static final EntityDataAccessor<Integer> PROFESSION =
            SynchedEntityData.defineId(EntityZombie.class, EntityDataSerializers.INT);

    @Override protected void defineSynchedData(SynchedEntityData.Builder builder) {
        super.defineSynchedData(builder);
        builder.define(CONVERTING, false);
        builder.define(PROFESSION, -1);
    }

    public void configureVariant(int kind) {
        variant(Math.clamp(kind, 0, 3));
        if (variant() != 0) {
            entityData.set(PROFESSION, -1);
            setConversion(-1);
        }
    }

    public int villagerProfession() { return entityData.get(PROFESSION); }
    private int conversion = -1;

    public boolean isConverting() { return entityData.get(CONVERTING); }

    private void setConversion(int ticks) {
        conversion = Math.max(-1, ticks);
        entityData.set(CONVERTING, conversion >= 0);
    }
    private int helmets = 1;
    private double reinforcement = random.nextDouble() * 0.1;

    @Override
    protected InteractionResult mobInteract(Player player, InteractionHand hand) {
        ItemStack item = player.getItemInHand(hand);
        if (isAlliedTo(player) && isBaby() && player.isCrouching() && item.isEmpty() && !isPassenger()) {
            if (!level().isClientSide()) {
                for (EntityChicken mount : level().getEntitiesOfClass(EntityChicken.class, getBoundingBox().inflate(16),
                        e -> e.isAlive() && isAlliedTo(e) && !e.isVehicle() && !e.isBaby())) {
                    if (startRiding(mount)) {
                        mount.setChickenJockey(true);
                        break;
                    }
                }
            }
            return InteractionResult.sidedSuccess(level().isClientSide());
        }
        if (isAlliedTo(player) && item.is(Items.GOLDEN_APPLE) && getOffhandItem().isEmpty()
                && !isUsingItem() && villagerProfession() >= 0 && !isConverting() && hasEffect(MobEffects.WEAKNESS)) {
            if (!level().isClientSide()) {
                setItemSlot(EquipmentSlot.OFFHAND, item.copyWithCount(1));
                item.consume(1, player);
                startUsingItem(InteractionHand.OFF_HAND);
            }
            return InteractionResult.sidedSuccess(level().isClientSide());
        }
        if (isAlliedTo(player) && item.is(Items.LEATHER_HELMET)) {
            if (!level().isClientSide()) {
                helmets++;
                item.consume(1, player);
            }
            return InteractionResult.sidedSuccess(level().isClientSide());
        }
        return super.mobInteract(player, hand);
    }

    @Override
    protected void completeUsingItem() {
        boolean cure = !level().isClientSide() && villagerProfession() >= 0 && !isConverting() && hasEffect(MobEffects.WEAKNESS)
                && (getUseItem().is(Items.GOLDEN_APPLE) || getUseItem().is(Items.ENCHANTED_GOLDEN_APPLE));
        super.completeUsingItem();
        if (cure) {
            setConversion(200);
            removeEffect(MobEffects.WEAKNESS);
            addEffect(new MobEffectInstance(MobEffects.DAMAGE_BOOST, conversion));
            playSound(SoundEvents.ZOMBIE_VILLAGER_CURE, 1, 1);
        }
    }

    protected void rally(ServerLevel world, LivingEntity target) {
        if (!isHero()) return;
        if (target != null && getSpecialAttackTimer() == 0 && distanceToSqr(target) < 128) setSpecialAttackTimer(700);
        int timer = getSpecialAttackTimer();
        if (timer > 600 && combatReady()) {
            freezeHorizontal();
            for (LivingEntity victim : enemies(32)) {
                if (!DraconicCompat.isDraconicEntity(victim)) victim.invulnerableTime = 0;
                victim.hurt(damageSources().indirectMagic(this, this), .05F);
            }
            if (timer == 640) {
                playSound(EngenderSounds.ZOMBIE_SPECIAL.value(), 10, isBaby() ? 1.5F : 1);
                summonReinforcement(world);
            }
        } else if (timer == 600 && combatReady()) {
            for (EntityFriendlyCreature ally : world.getEntitiesOfClass(EntityFriendlyCreature.class,
                    getBoundingBox().inflate(32), this::isAlliedTo)) ally.setMorale(600);
        }
    }

    private void summonReinforcement(ServerLevel world) {
        if (random.nextDouble() >= reinforcement || !world.getGameRules().getBoolean(GameRules.RULE_DOMOBSPAWNING)) return;
        for (int i = 0; i < 50; i++) {
            BlockPos pos = blockPosition().offset(offset(), offset(), offset());
            if (!world.hasChunkAt(pos) || !world.getWorldBorder().isWithinBounds(pos)
                    || !world.getBlockState(pos.below()).isFaceSturdy(world, pos.below(), Direction.UP)
                    || world.getMaxLocalRawBrightness(pos) >= 10 || world.hasNearbyAlivePlayer(pos.getX(), pos.getY(), pos.getZ(), 7)) continue;
            EntityZombie ally = FriendlyEntities.ZOMBIE.get().create(world);
            if (ally == null) return;
            ally.moveTo(pos, getYRot(), 0);
            if (!world.noCollision(ally) || world.containsAnyLiquid(ally.getBoundingBox())) continue;
            ally.variant(variant());
            ally.setBaby(isBaby());
            ally.reinforcement = 0;
            if (addAlly(world, ally)) reinforcement = Math.max(0, reinforcement - .05);
            return;
        }
    }

    private int offset() { return random.nextInt(7, 41) * (random.nextInt(3) - 1); }

    @Override
    public boolean hurt(DamageSource source, float amount) {
        if (!super.hurt(source, amount)) return false;
        if (getClass() == EntityZombie.class && isAlive() && isHero() && level() instanceof ServerLevel world && source.getEntity() instanceof LivingEntity attacker
                && validTarget(attacker)) summonReinforcement(world);
        return true;
    }

    @Override
    public SpawnGroupData finalizeSpawn(ServerLevelAccessor world, DifficultyInstance difficulty,
            MobSpawnType reason, @Nullable SpawnGroupData group) {
        SpawnGroupData data = super.finalizeSpawn(world, difficulty, reason, group);
        if (getClass() == EntityZombie.class) {
            if (world.getBiome(blockPosition()).is(Biomes.DESERT) && random.nextInt(5) != 0) variant(1);
            else if (random.nextFloat() < .05F) entityData.set(PROFESSION, random.nextInt(5));
            if (isBaby()) setGrowingAge(-60000);
        }
        return data;
    }

    @Override
    public void aiStep() {
        super.aiStep();
        if (!(level() instanceof ServerLevel world) || !isAlive()) return;
        float fraction = getHealth() / getMaxHealth();
        int boost = fraction < .25F ? 3 : fraction < .5F ? 2 : fraction < .75F ? 1 : 0;
        var damage = getAttribute(Attributes.ATTACK_DAMAGE);
        var modifier = damage.getModifier(WOUNDED);
        if (boost == 0) damage.removeModifier(WOUNDED);
        else if (modifier == null || modifier.amount() != boost) damage.addOrUpdateTransientModifier(
                new AttributeModifier(WOUNDED, boost, AttributeModifier.Operation.ADD_VALUE));
        rally(world, enemy());
        if (getClass() != EntityZombie.class) return;
        if (!isBaby() && !isHero() && variant() != 1 && !isAntiMob() && isSunBurnTick() && getItemBySlot(EquipmentSlot.HEAD).isEmpty()) {
            if (helmets > 0) {
                helmets--;
                setItemSlot(EquipmentSlot.HEAD, new ItemStack(Items.LEATHER_HELMET));
            } else igniteForSeconds(8);
        }
        if (isConverting() && villagerProfession() >= 0 && --conversion <= 0) {
            EntityVillager cured = FriendlyEntities.VILLAGER.get().create(world);
            if (cured == null) {
                setConversion(20);
                return;
            }
            cured.moveTo(getX(), getY(), getZ(), getYRot(), getXRot());
            cured.setCustomName(getCustomName());
            cured.setProfession(villagerProfession());
            cured.setNoAi(isNoAi());
            cured.addEffect(new MobEffectInstance(MobEffects.CONFUSION, 200));
            if (addAlly(world, cured)) {
                // Conversion removes the zombie without running vanilla death drops.
                for (EquipmentSlot slot : EquipmentSlot.values()) {
                    if (DraconicCompat.equipped(this, slot)) {
                        spawnAtLocation(getItemBySlot(slot));
                        setItemSlot(slot, ItemStack.EMPTY);
                    }
                }
                discard();
            } else setConversion(20);
        }
    }

    @Override
    public boolean doHurtTarget(Entity victim) {
        if (!super.doHurtTarget(victim)) return false;
        if (victim instanceof LivingEntity target && validTarget(target)) {
            float local = level().getCurrentDifficultyAt(blockPosition()).getEffectiveDifficulty();
            if (getMainHandItem().is(Items.FLINT_AND_STEEL) || getMainHandItem().is(Items.FIRE_CHARGE)) target.igniteForSeconds(12);
            if (isOnFire() && random.nextFloat() < local * .5F) target.igniteForSeconds(5 * (int)local);
            if (variant() == 1) {
                target.push(0, .2, 0);
                if (local >= 1) target.addEffect(new MobEffectInstance(MobEffects.HUNGER, 4000 * (int)local));
                if (level().getDifficulty() == Difficulty.HARD) target.addEffect(new MobEffectInstance(MobEffects.WEAKNESS, 4000));
            } else if (variant() == 2) {
                target.setDeltaMovement(Vec3.ZERO);
                scaledEffect(target, MobEffects.MOVEMENT_SLOWDOWN, 5, 1);
                if (target instanceof Mob mob && level().getDifficulty() == Difficulty.HARD && random.nextInt(3) == 0) {
                    mob.setTarget(null);
                }
            }
        }
        return true;
    }

    @Override
    public void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        tag.putInt("ZombieType", variant());
        tag.putBoolean("IsVillager", villagerProfession() >= 0);
        tag.putInt("VillagerProfession", villagerProfession());
        tag.putInt("ConversionTime", conversion);
        tag.putInt("Helmets", helmets);
        tag.putDouble("ReinforcementChance", reinforcement);
    }

    @Override
    public void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        variant(tag.getInt("ZombieType"));
        entityData.set(PROFESSION, tag.getBoolean("IsVillager") ? tag.getInt("VillagerProfession") : -1);
        setConversion(villagerProfession() >= 0 && tag.contains("ConversionTime") ? tag.getInt("ConversionTime") : -1);
        helmets = Math.max(0, tag.getInt("Helmets"));
        if (tag.contains("ReinforcementChance")) reinforcement = Math.clamp(tag.getDouble("ReinforcementChance"), 0, 1);
    }
}
