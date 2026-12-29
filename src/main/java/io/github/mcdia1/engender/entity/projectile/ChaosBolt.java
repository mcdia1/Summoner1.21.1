package io.github.mcdia1.engender.entity.projectile;

import io.github.mcdia1.engender.compat.draconicevolution.DraconicCompat;
import io.github.mcdia1.engender.entity.tier6.EntityChaosGuardian;
import io.github.mcdia1.engender.entity.tier6.GuardianDamage;
import io.github.mcdia1.engender.entity.tier6.GuardianPhase;
import io.github.mcdia1.engender.registry.EngenderProjectiles;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.projectile.ThrowableProjectile;
import net.minecraft.world.level.Explosion;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

/** Non-persistent DE-style airburst. Damage is resolved once per living body, never by a raw explosion. */
public final class ChaosBolt extends ThrowableProjectile {
    private Vec3 destination;
    private double closest;
    private int order;
    private boolean charged;

    public ChaosBolt(EntityType<? extends ChaosBolt> type, Level level) {
        super(type, level);
        setNoGravity(true);
    }

    public static void fire(ServerLevel world, EntityChaosGuardian caster, Vec3 point) {
        fire(world, caster, caster.muzzle(), point);
    }

    public static void fire(ServerLevel world, EntityChaosGuardian caster, Vec3 start, Vec3 point) {
        if (caster.level() != world || !caster.combatReady() || !world.hasChunkAt(BlockPos.containing(start))) return;
        Vec3 delta = point.subtract(start);
        if (delta.lengthSqr() < 1e-6) return;
        ChaosBolt bolt = new ChaosBolt(EngenderProjectiles.CHAOS_BOLT.get(), world);
        bolt.setOwner(caster);
        bolt.order = caster.orderId();
        // A salvo may finish before its last projectile arrives.
        bolt.charged = caster.phase().needsApproach();
        bolt.destination = point;
        bolt.closest = delta.lengthSqr();
        bolt.setPos(start);
        bolt.setDeltaMovement(delta.normalize().scale(2));
        if (world.addFreshEntity(bolt) && caster.tickCount % 4 == 0)
            caster.playSound(SoundEvents.ENDER_DRAGON_SHOOT, 2, .8F + world.random.nextFloat() * .4F);
    }

    @Override protected void defineSynchedData(SynchedEntityData.Builder builder) {}
    @Override public boolean canUsePortal(boolean allowPassengers) { return false; }

    @Override public void tick() {
        if (level() instanceof ServerLevel world) {
            if (tickCount >= 120 || destination == null || !(getOwner() instanceof EntityChaosGuardian guardian)
                    || guardian.level() != world || !guardian.combatReady() || guardian.orderId() != order
                    || !world.hasChunkAt(BlockPos.containing(position().add(getDeltaMovement())))) {
                discard();
                return;
            }
            double distance = distanceToSqr(destination);
            if (distance < 1 || tickCount > 5 && distance >= closest) {
                detonate(world, guardian, null);
                return;
            }
            closest = Math.min(distance, closest);
        } else level().addParticle(ParticleTypes.DRAGON_BREATH, getX(), getY(), getZ(), 0, .01, 0);
        super.tick();
    }

    @Override protected boolean canHitEntity(Entity hit) {
        return super.canHitEntity(hit) && getOwner() instanceof EntityChaosGuardian guardian
                && guardian.validTarget(ShotTargets.resolve(hit));
    }

    @Override protected void onHit(HitResult result) {
        if (!(level() instanceof ServerLevel world) || isRemoved()) return;
        if (!(getOwner() instanceof EntityChaosGuardian caster) || caster.orderId() != order) {
            discard();
            return;
        }
        setPos(result.getLocation());
        detonate(world, caster, result instanceof EntityHitResult hit ? hit.getEntity() : null);
    }

    public static float damage(double distance, double exposure) {
        double fraction = Math.clamp(1 - distance / 15, 0, 1) * Math.clamp(exposure, 0, 1);
        return fraction <= 0 ? 0 : (int) ((fraction * fraction + fraction) * 45 + 1);
    }

    private float impact(LivingEntity victim, DamageSource source, float amount) {
        return charged ? GuardianPhase.voidDamage(amount / 91F, DraconicCompat.chaoticArmor(victim))
                : DraconicCompat.fireballImpact(victim, source, amount);
    }

    private void detonate(ServerLevel world, EntityChaosGuardian caster, Entity direct) {
        LivingEntity directBody = direct == null ? null : ShotTargets.resolve(direct);
        var source = GuardianDamage.ranged(caster, this, charged);
        if (directBody != null && caster.validTarget(directBody)) direct.hurt(source, impact(directBody, source, damage(0, 1)));
        for (LivingEntity victim : world.getEntitiesOfClass(LivingEntity.class, getBoundingBox().inflate(15))) {
            if (victim == directBody || distanceToSqr(victim) >= 225 || !caster.validTarget(victim)) continue;
            float amount = damage(distanceTo(victim), Explosion.getSeenPercent(position(), victim));
            if (amount > 0) victim.hurt(source, impact(victim, source, amount));
        }
        world.sendParticles(ParticleTypes.EXPLOSION, getX(), getY(), getZ(), 1, 0, 0, 0, 0);
        world.sendParticles(ParticleTypes.DRAGON_BREATH, getX(), getY(), getZ(), 12, .65, .65, .65, .08);
        discard();
    }
}
