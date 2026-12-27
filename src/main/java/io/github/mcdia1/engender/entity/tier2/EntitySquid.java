package io.github.mcdia1.engender.entity.tier2;

import io.github.mcdia1.engender.entity.ai.FriendlyMeleeGoal;
import io.github.mcdia1.engender.entity.base.FriendlyAquatic;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.Mth;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

public final class EntitySquid extends FriendlyAquatic {
    public EntitySquid(EntityType<? extends EntitySquid> type, Level level) {
        super(type, level);
        xpReward = 2;
    }

    @Override
    protected void registerGoals() {
        super.registerGoals();
        goalSelector.addGoal(2, new FriendlyMeleeGoal(this, 1.0));
    }

    private Vec3 drift = Vec3.ZERO;

    @Override protected int increaseAirSupply(int supply) { return isInWater() ? 300 : supply; }

    @Override
    protected void customServerAiStep() {
        super.customServerAiStep();
        if (!isInWater()) return;
        if (getControllingPassenger() instanceof Player rider) {
            rider.addEffect(new MobEffectInstance(MobEffects.WATER_BREATHING, 200));
            rider.addEffect(new MobEffectInstance(MobEffects.NIGHT_VISION, 200));
            return;
        }
        LivingEntity target = enemy();
        LivingEntity leader = target != null ? target : getOwner();
        if (leader != null && (target != null || distanceToSqr(leader) > 128)) {
            Vec3 dir = leader.position().subtract(position()).normalize().scale(.2);
            if (!leader.isInWater()) dir = dir.multiply(1, 0, 1);
            if (getNavigation().isDone()) setDeltaMovement(dir);
        } else {
            if (drift == Vec3.ZERO || random.nextInt(50) == 0) {
                float angle = random.nextFloat() * Mth.TWO_PI;
                drift = new Vec3(.2 * Mth.cos(angle), random.nextFloat() * .2 - .1, .2 * Mth.sin(angle));
            }
            setDeltaMovement(drift);
        }
    }

    @Override
    public void aiStep() {
        super.aiStep();
        if (!(level() instanceof ServerLevel world) || !isAlive()) return;
        if (isInWater()) setAirSupply(300);
        else {
            setAirSupply(getAirSupply() - 1);
            if (getAirSupply() <= -10) {
                setAirSupply(0);
                hurt(damageSources().wither(), 3);
                if (onGround()) push((random.nextDouble() - .5) * .8, .42, (random.nextDouble() - .5) * .8);
            }
        }
    }
}
