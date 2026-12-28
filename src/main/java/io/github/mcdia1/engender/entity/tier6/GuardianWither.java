package io.github.mcdia1.engender.entity.tier6;

import io.github.mcdia1.engender.entity.base.FriendlyFlyer;
import io.github.mcdia1.engender.entity.projectile.ChaosBolt;
import io.github.mcdia1.engender.registry.FriendlyEntities;
import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

/** Temporary ground-phase escort. No island manager, autonomous targets, capture, saves or rewards. */
public final class GuardianWither extends FriendlyFlyer {
    private EntityChaosGuardian guardian;

    public GuardianWither(EntityType<? extends GuardianWither> type, Level level) {
        super(type, level);
    }

    static @Nullable GuardianWither spawn(ServerLevel world, EntityChaosGuardian guardian) {
        GuardianWither helper = FriendlyEntities.GUARDIAN_WITHER.get().create(world);
        if (helper == null) return null;
        for (int attempt = 0; attempt < 10; ++attempt) {
            Vec3 point = guardian.position().add(guardian.getRandom().nextInt(80) - 40,
                    guardian.getRandom().nextInt(20) - 20, guardian.getRandom().nextInt(80) - 40);
            if (point.distanceToSqr(guardian.position()) >= 40 * 40 || !world.hasChunkAt(BlockPos.containing(point))) continue;
            helper.setPos(point);
            if (!world.getWorldBorder().isWithinBounds(helper.getBoundingBox()) || !world.noCollision(helper)) continue;
            helper.guardian = guardian;
            helper.setOwnerId(guardian.getOwnerUUID());
            helper.limitLife(3600);
            return world.addFreshEntity(helper) ? helper : null;
        }
        return null;
    }

    @Override public boolean fireImmune() { return true; }
    @Override protected boolean randomFlightAllowed() { return false; }
    @Override protected int getBaseExperienceReward() { return 0; }

    @Override public boolean validTarget(@Nullable LivingEntity victim) {
        return guardian != null && victim != null && guardian.getTarget() == victim && guardian.validTarget(victim);
    }

    @Override public void aiStep() {
        super.aiStep();
        if (!(level() instanceof ServerLevel world) || !isAlive()) return;
        if (guardian == null || !guardian.isAlive() || guardian.level() != world || guardian.isRemoved()
                || guardian.phase() != GuardianPhase.GROUND_EFFECTS || getOwner() == null
                || !guardian.isOwner(getOwner()) || tickCount >= 3600) {
            discard();
            return;
        }
        LivingEntity target = guardian.getTarget();
        if (!validTarget(target)) {
            discard();
            return;
        }
        focus(target);
        getLookControl().setLookAt(target, 30, 30);
        Vec3 orbit = Vec3.directionFromRotation(0, (tickCount * 2F + getId() * 53F) % 360).scale(13);
        Vec3 delta = target.position().add(orbit).add(0, 6, 0).subtract(position());
        setDeltaMovement(getDeltaMovement().lerp(delta.normalize().scale(Math.min(.85, delta.length())), .25));
        if (tickCount % 40 == 0 && distanceToSqr(target) < 64 * 64 && hasLineOfSight(target))
            ChaosBolt.fire(world, guardian, getEyePosition(), target.getBoundingBox().getCenter());
    }
}
