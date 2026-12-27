package io.github.mcdia1.engender.entity.tier4;

import io.github.mcdia1.engender.entity.ai.FollowLeaderGoal;
import io.github.mcdia1.engender.entity.base.FriendlyFlyer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.MoveTowardsRestrictionGoal;
import net.minecraft.world.entity.ai.goal.RandomLookAroundGoal;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.SmallFireball;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

public final class EntityBlaze extends FriendlyFlyer {
    public EntityBlaze(EntityType<? extends EntityBlaze> type, Level level) {
        super(type, level);
        getAttribute(Attributes.FOLLOW_RANGE).setBaseValue(48);
        xpReward = 10;
    }

    @Override
    protected void registerGoals() {
        super.registerGoals();
        goalSelector.addGoal(1, new FollowLeaderGoal(this, 1.0, 48.0F, 8.0F));
        goalSelector.addGoal(5, new MoveTowardsRestrictionGoal(this, 1.0));
        goalSelector.addGoal(7, new RandomLookAroundGoal(this));
        pursueFromAir(3, 12);
    }

    @Override protected boolean canRide(Player rider) {
        return !isBaby() && getOwnerUUID() != null && isAlliedTo(rider);
    }
    @Override public boolean fireImmune() { return true; }

    private int volley, delay;

    @Override
    public void aiStep() {
        super.aiStep();
        if (!(level() instanceof ServerLevel world) || !isAlive()) return;
        if (isInWaterOrRain()) hurt(damageSources().drown(), 4);
        if (combatReady() && getControllingPassenger() instanceof Player rider && canRide(rider)
                && rider.xxa != 0 && tickCount % 40 == 0) {
            SmallFireball shot = new SmallFireball(world, this, rider.getLookAngle());
            shot.setPos(getX(), getY(.5) + .5, getZ());
            shot.getPersistentData().putBoolean("ageofminecraft:ridden", true);
            if (world.addFreshEntity(shot)) playSound(SoundEvents.BLAZE_SHOOT, 1, 1);
        }
        LivingEntity target = enemy();
        if (target == null) {
            volley = delay = 0;
            action(0);
            return;
        }
        if (isHero() && distanceToSqr(target) < 256 && getSpecialAttackTimer() == 0) setSpecialAttackTimer(800);
        if (getSpecialAttackTimer() > 790) {
            freezeHorizontal();
            for (LivingEntity victim : enemies(16)) {
                victim.igniteForSeconds(60);
                victim.hurt(damageSources().indirectMagic(this, this), 1);
            }
        }
        if (distanceToSqr(target) < 9) {
            tryMelee(target);
            return;
        }
        if (!hasLineOfSight(target) || --delay > 0) return;
        int factor = moraleTicks() > 0 ? 2 : 1;
        if (++volley == 1) {
            action(1);
            delay = 60 / factor;
        } else if (volley <= 4) {
            Vec3 aim = target.getEyePosition().subtract(getEyePosition());
            double spread = isHero() ? 0 : Math.sqrt(distanceTo(target)) * .5;
            SmallFireball shot = new SmallFireball(world, this, aim.add(random.nextGaussian() * spread, 0, random.nextGaussian() * spread));
            shot.setPos(getEyePosition());
            world.addFreshEntity(shot);
            playSound(SoundEvents.BLAZE_SHOOT, 1, 1);
            delay = 6 / factor;
        } else {
            delay = 100 / factor;
            volley = 0;
            action(0);
        }
    }
}
