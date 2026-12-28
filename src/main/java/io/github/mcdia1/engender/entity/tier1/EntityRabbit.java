package io.github.mcdia1.engender.entity.tier1;

import io.github.mcdia1.engender.compat.draconicevolution.DraconicCompat;
import io.github.mcdia1.engender.entity.ai.FarmGoal;
import io.github.mcdia1.engender.entity.ai.FollowLeaderGoal;
import io.github.mcdia1.engender.entity.ai.FriendlyMeleeGoal;
import io.github.mcdia1.engender.entity.base.FriendlySpecies;
import javax.annotation.Nullable;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.DifficultyInstance;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageTypes;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.SpawnGroupData;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.RandomStrollGoal;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.ServerLevelAccessor;

public final class EntityRabbit extends FriendlySpecies {
    public EntityRabbit(EntityType<? extends EntityRabbit> type, Level level) {
        super(type, level);
        xpReward = 1;
    }

    @Override
    protected void registerGoals() {
        super.registerGoals();
        goalSelector.addGoal(5, new RandomStrollGoal(this, 0.6, 80));
        goalSelector.addGoal(1, new FollowLeaderGoal(this, 1.25, 32F, 8F));
        goalSelector.addGoal(5, new FarmGoal(this));
        goalSelector.addGoal(4, new FriendlyMeleeGoal(this, 3) {
            @Override
            public boolean canUse() { return variant() == 99 && super.canUse(); }
        });
    }

    private int carrots;
    private int jumpDelay;

    public void makeKiller() { setType(99); }

    private void setType(int type) {
        boolean killer = type == 99;
        variant(killer ? 99 : Math.clamp(type, 0, 5));
        getAttribute(Attributes.ARMOR).setBaseValue(killer ? 20 : 0);
        getAttribute(Attributes.MOVEMENT_SPEED).setBaseValue(killer ? 0.5 : 0.3);
        getAttribute(Attributes.ATTACK_DAMAGE).setBaseValue(killer ? 8 : 1);
        xpReward = killer ? 50 : 1;
        if (killer && !hasCustomName()) setCustomName(Component.translatable("entity.minecraft.killer_bunny"));
    }

    @Override
    public SpawnGroupData finalizeSpawn(ServerLevelAccessor world, DifficultyInstance difficulty,
            MobSpawnType reason, @Nullable SpawnGroupData group) {
        SpawnGroupData result = super.finalizeSpawn(world, difficulty, reason, group);
        setType(random.nextInt(2500) == 0 ? 99 : random.nextInt(6));
        return result;
    }

    public boolean hungryForCarrot() { return carrots == 0; }

    public void ateCarrot() { carrots = 40; }

    @Override
    protected void customServerAiStep() {
        super.customServerAiStep();
        if (carrots > 0) carrots = Math.max(0, carrots - random.nextInt(3));
        if (jumpDelay > 0) jumpDelay--;
        if (onGround() && jumpDelay == 0 && !getNavigation().isDone()) {
            jumpFromGround();
            jumpDelay = getMoveControl().getSpeedModifier() < 2.2 ? 10 : 1;
            playSound(SoundEvents.RABBIT_JUMP, 1, 1);
        }
        LivingEntity target = enemy();
        if (variant() == 99 && !isBaby() && target != null && (tickCount + getId()) % 10 == 0
                && distanceToSqr(target) < meleeReachSquared(target)) doHurtTarget(target);
    }

    @Override
    protected float getJumpPower() {
        if (horizontalCollision || getMoveControl().getWantedY() > getY() + 0.5) return 0.5F;
        return getMoveControl().getSpeedModifier() <= 0.6 ? 0.2F : 0.3F;
    }

    @Override
    public boolean doHurtTarget(Entity target) {
        if (variant() == 99 && target instanceof LivingEntity victim && validTarget(victim)) {
            if (!DraconicCompat.isDraconicEntity(victim)) victim.invulnerableTime = 0;
            playSound(SoundEvents.RABBIT_ATTACK, 1, 1);
        }
        return super.doHurtTarget(target);
    }

    @Override
    public boolean hurt(DamageSource source, float amount) {
        if (variant() == 99 && (source.is(DamageTypes.MAGIC) || source.is(DamageTypes.INDIRECT_MAGIC))) return false;
        return super.hurt(source, amount);
    }

    @Override
    public void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        tag.putInt("RabbitType", variant());
        tag.putInt("MoreCarrotTicks", carrots);
    }

    @Override
    public void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        setType(tag.getInt("RabbitType"));
        carrots = Math.clamp(tag.getInt("MoreCarrotTicks"), 0, 40);
    }
}
