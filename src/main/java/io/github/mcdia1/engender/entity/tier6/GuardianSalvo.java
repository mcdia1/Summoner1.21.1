package io.github.mcdia1.engender.entity.tier6;

import io.github.mcdia1.engender.entity.projectile.ChaosBolt;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/** The three charge-up phases share an approach, but have independent timing and release rules. */
final class GuardianSalvo {
    private final List<GuardianWither> summons = new ArrayList<>();
    private int volleys, fired, rounds, laserDuration, stage, duration, spawnCount, nextSpawn;
    private Vec3 lockedPoint;

    void clear() {
        for (GuardianWither wither : summons) if (!wither.isRemoved()) wither.discard();
        summons.clear();
    }

    void begin(EntityChaosGuardian guardian, GuardianPhase phase) {
        var random = guardian.getRandom();
        switch (phase) {
            case LASER_BEAM -> laserDuration = 120 + random.nextInt(120);
            case ARIAL_BOMBARD -> {
                volleys = 5 + random.nextInt(5);
                fired = 0;
                rounds = 0;
            }
            case GROUND_EFFECTS -> {
                stage = 0;
                spawnCount = 8 + random.nextInt(6);
                nextSpawn = 0;
            }
            default -> throw new IllegalArgumentException("Uncharged guardian phase " + phase);
        }
        guardian.enter(phase, phase == GuardianPhase.LASER_BEAM ? 120 : 100);
    }

    boolean tick(EntityChaosGuardian guardian, ServerLevel world, LivingEntity target, BlockPos origin) {
        int elapsed = guardian.phaseTicks() - guardian.chargeTicks();
        Vec3 delta = target.position().subtract(guardian.position());
        if (guardian.phase() != GuardianPhase.GROUND_EFFECTS || elapsed < 0) {
            float error = GuardianFlight.headingError(delta, guardian.getYRot());
            guardian.face(guardian.getYRot() + Mth.clamp(error, -6, 6));
        }
        if (guardian.phase() != GuardianPhase.LASER_BEAM) gravity(guardian, world, origin);
        if (elapsed < 0) return false;
        if (elapsed == 0) guardian.playSound(SoundEvents.ENDER_DRAGON_GROWL, 3, .7F);
        return switch (guardian.phase()) {
            case LASER_BEAM -> laser(guardian, world, target, elapsed + 60);
            case ARIAL_BOMBARD -> volley(guardian, world, target, elapsed);
            case GROUND_EFFECTS -> ground(guardian, world, origin, elapsed);
            default -> true;
        };
    }

    private void gravity(EntityChaosGuardian guardian, ServerLevel world, BlockPos origin) {
        Vec3 center = Vec3.atCenterOf(origin);
        for (LivingEntity victim : world.getEntitiesOfClass(LivingEntity.class, new AABB(origin).inflate(112), guardian::validTarget)) {
            if (victim.distanceToSqr(center) > 112 * 112) continue;
            if (victim instanceof ServerPlayer player && player.getAbilities().flying) {
                player.getAbilities().flying = false;
                player.onUpdateAbilities();
            }
            if (victim instanceof ServerPlayer player && player.isFallFlying()) player.stopFallFlying();
            if (victim.onGround()) continue;
            Vec3 velocity = victim.getDeltaMovement();
            Vec3 inward = center.subtract(victim.position()).multiply(1, 0, 1).normalize().scale(.04);
            victim.setDeltaMovement(velocity.x * .9 + inward.x, Math.min(-.32, velocity.y - .08), velocity.z * .9 + inward.z);
            victim.hurtMarked = true;
            if (guardian.tickCount % 5 == 0) world.sendParticles(ParticleTypes.REVERSE_PORTAL,
                    victim.getX(), victim.getY(.5), victim.getZ(), 3, .35, .5, .35, .05);
        }
    }

    private boolean laser(EntityChaosGuardian guardian, ServerLevel world, LivingEntity target, int elapsed) {
        float power = GuardianPhase.beamPower(elapsed);
        if (elapsed == 60 || elapsed == 130) guardian.playSound(SoundEvents.BEACON_ACTIVATE, 3, 1.2F);
        if (power > 0) GuardianLaser.fire(world, guardian, target, power, elapsed % 5 == 0);
        return elapsed >= 120 + laserDuration;
    }

    private boolean volley(EntityChaosGuardian guardian, ServerLevel world, LivingEntity target, int elapsed) {
        if (elapsed < 10) return false;
        var random = guardian.getRandom();
        if (rounds == 0) {
            rounds = 15 + random.nextInt(5);
            lockedPoint = target.getBoundingBox().getCenter();
            world.sendParticles(ParticleTypes.FLAME, lockedPoint.x, lockedPoint.y, lockedPoint.z, 20, 1, .1, 1, .01);
        }
        ChaosBolt.fire(world, guardian, lockedPoint.add(random.nextGaussian() * 1.5, 0, random.nextGaussian() * 1.5));
        if (--rounds > 0) return false;
        if (++fired == volleys) return true;
        guardian.enter(GuardianPhase.ARIAL_BOMBARD, GuardianPhase.volleyCharge(fired, volleys));
        return false;
    }

    private boolean ground(EntityChaosGuardian guardian, ServerLevel world, BlockPos origin, int elapsed) {
        var random = guardian.getRandom();
        summons.removeIf(Entity::isRemoved);
        if (stage == 0) {
            if (spawnCount > 0 && elapsed >= nextSpawn) {
                GuardianWither helper = GuardianWither.spawn(world, guardian);
                if (helper != null) {
                    summons.add(helper);
                    spawnCount--;
                }
                nextSpawn = elapsed + (helper == null ? 20 : 3 + random.nextInt(5));
            }
            // A timeout aborts the attack. Never advance through a live escort.
            if (elapsed >= 3600) return true;
            if (spawnCount > 0 || summons.stream().anyMatch(Entity::isAlive)) return false;
        } else if (elapsed < duration) {
            if (stage <= 3) {
                guardian.face(guardian.getYRot() + 1 + 10F * elapsed / duration);
                float angle = stage == 3 ? random.nextFloat() * 360 : guardian.getYRot();
                double radius = GuardianPhase.ringRadius(stage, random.nextDouble());
                Vec3 point = Vec3.atCenterOf(origin).add(Vec3.directionFromRotation(0, angle).scale(radius));
                ChaosBolt.fire(world, guardian, point);
            } else if (guardian.body() != null) {
                guardian.body().barrage(origin);
            } else {
                guardian.face(guardian.getYRot() + 1);
                for (int i = 0; i < 2; i++) {
                    ChaosBolt.fire(world, guardian, Vec3.atCenterOf(origin).add(random.nextInt(160) - 80,
                            random.nextInt(20), random.nextInt(160) - 80));
                }
            }
            return false;
        }
        if (++stage > 4) return true;
        duration = 120 + random.nextInt(120);
        guardian.enter(GuardianPhase.GROUND_EFFECTS, 100);
        return false;
    }
}
