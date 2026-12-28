package io.github.mcdia1.engender.entity.projectile;

import io.github.mcdia1.engender.entity.tier6.EntityChaosGuardian;
import io.github.mcdia1.engender.registry.EngenderProjectiles;
import java.util.UUID;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.projectile.ThrowableProjectile;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

/** Short-lived single-target projectile. It cannot survive a chunk reload or acquire a new victim. */
public final class ChaosBolt extends ThrowableProjectile {
    private UUID targetId;

    public ChaosBolt(EntityType<? extends ChaosBolt> type, Level level) {
        super(type, level);
        setNoGravity(true);
    }

    public static void fire(ServerLevel world, EntityChaosGuardian caster, LivingEntity target) {
        Vec3 muzzle = caster.getParts()[0].getBoundingBox().getCenter();
        if (!caster.canEngage(target) || caster.level() != world || !world.hasChunkAt(net.minecraft.core.BlockPos.containing(muzzle))) return;
        ChaosBolt bolt = new ChaosBolt(EngenderProjectiles.CHAOS_BOLT.get(), world);
        bolt.setOwner(caster);
        bolt.targetId = target.getUUID();
        bolt.setPos(muzzle);
        bolt.setDeltaMovement(target.getBoundingBox().getCenter().subtract(muzzle).normalize().scale(2));
        if (world.addFreshEntity(bolt)) caster.playSound(SoundEvents.ENDER_DRAGON_SHOOT, 3, .65F);
    }

    @Override protected void defineSynchedData(SynchedEntityData.Builder builder) {}
    @Override public boolean canUsePortal(boolean allowPassengers) { return false; }

    @Override public void tick() {
        if (level() instanceof ServerLevel world) {
            if (tickCount >= 80 || !(getOwner() instanceof EntityChaosGuardian guardian) || !guardian.isAlive()
                    || targetId == null || !(world.getEntity(targetId) instanceof LivingEntity target)
                    || !guardian.canEngage(target)) {
                discard();
                return;
            }
        } else level().addParticle(ParticleTypes.DRAGON_BREATH, getX(), getY(), getZ(), 0, .01, 0);
        super.tick();
    }

    @Override protected boolean canHitEntity(Entity hit) {
        LivingEntity root = ShotTargets.resolve(hit);
        return root != null && root.getUUID().equals(targetId) && super.canHitEntity(hit) && ShotTargets.eligible(this, hit);
    }

    @Override protected void onHit(HitResult result) {
        if (!(level() instanceof ServerLevel world) || isRemoved()) return;
        if (result instanceof EntityHitResult hit && canHitEntity(hit.getEntity())
                && getOwner() instanceof EntityChaosGuardian caster && caster.canEngage(ShotTargets.resolve(hit.getEntity()))) {
            // Keep the real part for DE's head/body rules. Use its parent only for ownership checks.
            hit.getEntity().hurt(damageSources().indirectMagic(this, caster), caster.isHero() ? 48 : 24);
        }
        world.sendParticles(ParticleTypes.DRAGON_BREATH, getX(), getY(), getZ(), 14, .35, .35, .35, .04);
        discard();
    }
}
