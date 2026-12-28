package io.github.mcdia1.engender.entity.tier4;

import io.github.mcdia1.engender.compat.draconicevolution.DraconicCompat;
import io.github.mcdia1.engender.entity.ai.FollowLeaderGoal;
import io.github.mcdia1.engender.entity.base.FriendlyAquatic;
import java.util.EnumSet;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.Difficulty;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageTypes;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.ai.goal.MoveTowardsRestrictionGoal;
import net.minecraft.world.entity.ai.goal.RandomLookAroundGoal;
import net.minecraft.world.entity.ai.goal.RandomStrollGoal;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

public class EntityGuardian extends FriendlyAquatic {
    public EntityGuardian(EntityType<? extends EntityGuardian> type, Level level) {
        super(type, level);
        xpReward = 10;
    }

    @Override
    protected void registerGoals() {
        super.registerGoals();
        goalSelector.addGoal(1, new FollowLeaderGoal(this, 1.1, 48, 8));
        goalSelector.addGoal(4, new Beam());
        goalSelector.addGoal(5, new MoveTowardsRestrictionGoal(this, 1));
        goalSelector.addGoal(7, new RandomStrollGoal(this, 1, elder() ? 400 : 80));
        goalSelector.addGoal(9, new RandomLookAroundGoal(this));
    }

    protected boolean elder() { return false; }

    @Override
    public boolean hurt(DamageSource source, float amount) {
        if (!super.hurt(source, amount)) return false;
        if (getNavigation().isDone() && !source.is(DamageTypeTags.IS_EXPLOSION)
                && !source.is(DamageTypes.THORNS) && !source.is(DamageTypes.MAGIC) && !source.is(DamageTypes.INDIRECT_MAGIC)
                && source.getEntity() instanceof LivingEntity attacker && validTarget(attacker)) {
            attacker.hurt(damageSources().thorns(this), 2);
        }
        return true;
    }

    @Override
    public void aiStep() {
        super.aiStep();
        if (!isAlive()) return;
        if (level().isClientSide()) {
            Entity focus = level().getEntity(focusId());
            if (focus == null || focusId() < 0) return;
            Vec3 start = getEyePosition();
            Vec3 end = focus.getBoundingBox().getCenter();
            for (int i = 0; i < 24; i++) {
                Vec3 p = start.lerp(end, (i + random.nextDouble()) / 24);
                level().addParticle(isInWater() ? ParticleTypes.BUBBLE : ParticleTypes.END_ROD, p.x, p.y, p.z, 0, 0, 0);
            }
        } else if (!elder() && !isInWater() && onGround() && !isVehicle() && !isCrouching()) {
            push((random.nextFloat() - .5) * .8, isBaby() ? .5 : .6, (random.nextFloat() - .5) * .8);
        }
    }

    private final class Beam extends Goal {
        private LivingEntity victim;
        private int charge;

        Beam() { setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK)); }
        @Override public boolean requiresUpdateEveryTick() { return true; }
        @Override public boolean canUse() { return !isBaby() && enemy() != null && hasLineOfSight(enemy()); }
        @Override public boolean canContinueToUse() { return canUse() && victim == enemy() && charge < (elder() ? 60 : 80); }

        @Override public void start() {
            victim = enemy();
            charge = -10;
            getNavigation().stop();
        }

        @Override public void stop() {
            focus(null);
            action(0);
            if (getTarget() == victim) setTarget(null);
            victim = null;
        }

        @Override public void tick() {
            if (!canContinueToUse()) return;
            getNavigation().stop();
            getLookControl().setLookAt(victim, 180, 90);
            charge += moraleTicks() > 200 ? 2 : 1;
            if (charge < 0) return;
            focus(victim);
            action(charge);
            if (charge < (elder() ? 60 : 80) || !elder() && victim.invulnerableTime > 0) return;
            float base = (float)getAttributeBaseValue(Attributes.ATTACK_DAMAGE);
            float bonus = 1 + (elder() ? 2 : 0) + (level().getDifficulty() == Difficulty.HARD ? 2 : 0);
            if (elder()) {
                Vec3 dir = victim.position().subtract(position());
                double scale = 4 / Math.max(1, dir.lengthSqr());
                victim.push(dir.x * scale, 1, dir.z * scale);
            }
            victim.hurt(damageSources().indirectMagic(EntityGuardian.this, EntityGuardian.this), base + bonus);
            if (isHero() && getSpecialAttackTimer() == 0 && validTarget(victim)) {
                setSpecialAttackTimer(600);
                level().explode(EntityGuardian.this, victim.getX(), victim.getY(.5), victim.getZ(), 7, Level.ExplosionInteraction.NONE);
                if (!DraconicCompat.isDraconicEntity(victim)) victim.invulnerableTime = 0;
                victim.hurt(damageSources().mobAttack(EntityGuardian.this), base * 3);
            }
        }
    }
}
