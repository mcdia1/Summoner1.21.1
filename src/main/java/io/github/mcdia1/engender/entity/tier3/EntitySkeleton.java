package io.github.mcdia1.engender.entity.tier3;

import io.github.mcdia1.engender.entity.ai.FollowLeaderGoal;
import io.github.mcdia1.engender.compat.draconicevolution.DraconicCompat;
import io.github.mcdia1.engender.entity.ai.FriendlyBowGoal;
import io.github.mcdia1.engender.entity.ai.FriendlyRangedGoal;
import io.github.mcdia1.engender.entity.ai.FriendlyMeleeGoal;
import io.github.mcdia1.engender.entity.base.FriendlySpecies;
import io.github.mcdia1.engender.entity.projectile.FriendlyArrow;
import io.github.mcdia1.engender.registry.EngenderSounds;
import javax.annotation.Nullable;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.DifficultyInstance;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.SpawnGroupData;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.FloatGoal;
import net.minecraft.world.entity.ai.goal.RandomLookAroundGoal;
import net.minecraft.world.entity.ai.goal.RandomStrollGoal;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.ServerLevelAccessor;

public final class EntitySkeleton extends FriendlySpecies {
    public EntitySkeleton(EntityType<? extends EntitySkeleton> type, Level level) {
        super(type, level);
        xpReward = 4;
    }

    @Override
    protected void registerGoals() {
        super.registerGoals();
        goalSelector.addGoal(0, new FloatGoal(this));
        goalSelector.addGoal(1, new FollowLeaderGoal(this, 1.2, 32.0F, 6.0F));
        goalSelector.addGoal(5, new RandomStrollGoal(this, 1.0, 80));
        goalSelector.addGoal(8, new RandomLookAroundGoal(this));
        goalSelector.addGoal(4, new FriendlyBowGoal(this, 1, 5, 15, this::arrow));
        // Don't invoke the player-only bow release / auto-fire path for a mob.
        goalSelector.addGoal(4, new FriendlyRangedGoal(this, 1, 25, 25, 15, (target, ratio) -> arrow(target, 1)) {
            @Override public boolean canUse() { return super.canUse() && DraconicCompat.canShoot(EntitySkeleton.this); }
        });
        goalSelector.addGoal(4, new FriendlyMeleeGoal(this, 1.2) {
            @Override public boolean canUse() { return super.canUse() && !usesBow(); }
        });
    }

    private int helmets = 1;

    public void configureVariant(int kind) {
        variant(Math.clamp(kind, 0, 2));
        getAttribute(Attributes.ARMOR).setBaseValue(variant() == 1 ? 10 : 0);
        setItemSlot(EquipmentSlot.MAINHAND, new ItemStack(variant() == 1 ? Items.STONE_SWORD : Items.BOW));
    }

    @Override public boolean fireImmune() { return variant() == 1 || super.fireImmune(); }
    @Override public float modelScale() { return variant() == 1 ? 1.2F : 1; }

    private boolean usesBow() {
        return getMainHandItem().is(Items.BOW) || DraconicCompat.canShoot(this);
    }

    private void arrow(LivingEntity target, float power) {
        ItemStack ammo = getOffhandItem().is(Items.TIPPED_ARROW) ? getOffhandItem().copyWithCount(1) : new ItemStack(Items.ARROW);
        FriendlyArrow arrow = new FriendlyArrow(this, ammo);
        if (!getMainHandItem().is(Items.BOW)) {
            float damage = DraconicCompat.fireBow(this);
            if (damage <= 0) return;
            // FriendlyArrow multiplies its base damage by velocity on impact.
            arrow.setBaseDamage(power * damage / 1.4);
        } else {
            arrow.setBaseDamage(Math.max(0, power * (isPassenger() ? 3 : 1.5) + random.nextGaussian() * .25 + .5));
        }
        if (variant() == 2) arrow.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 600));
        launch(arrow, target, target.getEyeY(), distanceTo(target) * .013, 1.4F, isHero() ? 1 : 9);
        playSound(SoundEvents.SKELETON_SHOOT, 1, 1);
    }

    @Override
    public SpawnGroupData finalizeSpawn(ServerLevelAccessor world, DifficultyInstance difficulty,
            MobSpawnType reason, @Nullable SpawnGroupData group) {
        SpawnGroupData data = super.finalizeSpawn(world, difficulty, reason, group);
        if (world.getLevel().dimension() == Level.NETHER && random.nextInt(5) != 0) variant(1);
        else if (world.getBiome(blockPosition()).value().coldEnoughToSnow(blockPosition()) && random.nextInt(5) != 0) variant(2);
        if (variant() == 1) getAttribute(Attributes.ARMOR).setBaseValue(10);
        setItemSlot(EquipmentSlot.MAINHAND, new ItemStack(variant() == 1 ? Items.STONE_SWORD : Items.BOW));
        return data;
    }

    @Override
    public void aiStep() {
        super.aiStep();
        if (!(level() instanceof ServerLevel world) || !isAlive()) return;
        if (variant() != 1 && !isHero() && !isBaby() && !isAntiMob() && isSunBurnTick() && getItemBySlot(EquipmentSlot.HEAD).isEmpty()) {
            if (helmets > 0) {
                helmets--;
                setItemSlot(EquipmentSlot.HEAD, new ItemStack(Items.LEATHER_HELMET));
            } else igniteForSeconds(8);
        }
        LivingEntity target = enemy();
        if (!isHero() || target == null) return;
        boolean bow = usesBow();
        if (getSpecialAttackTimer() == 0 && distanceToSqr(target) < (bow ? 512 : 32)) {
            setSpecialAttackTimer(500);
            playSound(EngenderSounds.SKELETON_SPECIAL.value(), 1, 1);
            if (!bow) target.hurt(damageSources().mobAttack(this), (float)getAttributeValue(Attributes.ATTACK_DAMAGE) * 5);
        }
        if (bow && getSpecialAttackTimer() < 490 && getSpecialAttackTimer() > 470 && hasLineOfSight(target)) arrow(target, 2);
    }

    @Override
    public boolean doHurtTarget(Entity victim) {
        if (!super.doHurtTarget(victim)) return false;
        if (victim instanceof LivingEntity target && validTarget(target)) {
            if (variant() != 0) target.addEffect(new MobEffectInstance(variant() == 1 ? MobEffects.WITHER
                    : MobEffects.MOVEMENT_SLOWDOWN, 200, level().getDifficulty().getId()));
        }
        return true;
    }

    @Override
    public void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        tag.putByte("SkeletonType", (byte) variant());
        tag.putInt("Helmets", helmets);
    }

    @Override
    public void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        variant(Math.clamp(tag.getInt("SkeletonType"), 0, 2));
        helmets = Math.max(0, tag.getInt("Helmets"));
        if (variant() == 1) getAttribute(Attributes.ARMOR).setBaseValue(10);
    }
}
