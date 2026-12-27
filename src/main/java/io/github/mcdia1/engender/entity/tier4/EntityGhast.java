package io.github.mcdia1.engender.entity.tier4;

import io.github.mcdia1.engender.entity.ai.FollowLeaderGoal;
import io.github.mcdia1.engender.entity.base.EntityFriendlyCreature;
import io.github.mcdia1.engender.entity.base.FriendlyFlyer;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.RandomLookAroundGoal;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.LargeFireball;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.entity.projectile.SmallFireball;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

public final class EntityGhast extends FriendlyFlyer {
    public EntityGhast(EntityType<? extends EntityGhast> type, Level level) {
        super(type, level);
        xpReward = 20;
        getAttribute(Attributes.FOLLOW_RANGE).setBaseValue(100);
    }

    @Override
    protected void registerGoals() {
        super.registerGoals();
        goalSelector.addGoal(1, new FollowLeaderGoal(this, 1.0, 100F, 16.0F));
        goalSelector.addGoal(4, new RandomLookAroundGoal(this));
        pursueFromAir(8, 24);
    }

    @Override protected boolean canRide(Player rider) {
        return !isBaby() && getOwnerUUID() != null && isAlliedTo(rider);
    }
    @Override public boolean fireImmune() { return true; }

    private int power = 1;
    private int fire;
    private boolean eleanor;
    @Override protected BlockPos flightOrigin() {
        return getOwner() == null ? blockPosition() : getOwner().blockPosition().above(8);
    }

    @Override
    public void aiStep() {
        super.aiStep();
        if (!(level() instanceof ServerLevel world) || !isAlive()) return;
        LivingEntity target = enemy();
        if (isHero() && target != null && distanceToSqr(target) < 2048 && getSpecialAttackTimer() == 0) setSpecialAttackTimer(1200);
        if (getSpecialAttackTimer() > 1100 && combatReady()) {
            for (LivingEntity victim : enemies(64)) {
                if (getSpecialAttackTimer() > 1190 && victim instanceof PathfinderMob creature && !(victim instanceof EntityFriendlyCreature)) {
                    Vec3 away = creature.position().subtract(position()).normalize().scale(12).add(creature.position());
                    creature.getNavigation().moveTo(away.x, away.y, away.z, 1.5);
                }
                victim.hurt(damageSources().indirectMagic(this, this), .25F);
            }
        }
        if (target == null || !hasLineOfSight(target) || distanceToSqr(target) >= 10000) {
            fire = 0;
        } else {
            fire += moraleTicks() > 200 ? 2 : 1;
            if (fire >= 20) {
                Vec3 muzzle = getEyePosition().add(getViewVector(1).scale(isBaby() ? 2 : 4));
                Vec3 aim = target.getBoundingBox().getCenter().add(target.getDeltaMovement().multiply(10, 0, 10)).subtract(muzzle);
                Projectile shot = isBaby() ? new SmallFireball(world, this, aim)
                        : new LargeFireball(world, this, aim, power * (isHero() ? 2 : 1));
                shot.setPos(muzzle);
                shot.getPersistentData().putInt("ageofminecraft:power", power * (isHero() ? 2 : 1));
                world.addFreshEntity(shot);
                playSound(SoundEvents.GHAST_SHOOT, 1, 1);
                fire = -(isBaby() ? 30 : 40) / (moraleTicks() > 200 ? 2 : 1);
            }
        }
        variant(fire > 10 || getSpecialAttackTimer() > 1100 ? 1 : 0);
    }

    @Override
    public void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        tag.putInt("ExplosionPower", power);
        tag.putBoolean("Eleanor", eleanor);
    }

    @Override
    public void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        power = tag.contains("ExplosionPower") ? Math.clamp(tag.getInt("ExplosionPower"), 0, 127) : 1;
        eleanor = tag.getBoolean("Eleanor");
    }
}
