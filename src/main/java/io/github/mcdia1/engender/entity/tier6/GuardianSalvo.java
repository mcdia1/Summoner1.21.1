package io.github.mcdia1.engender.entity.tier6;

import io.github.mcdia1.engender.entity.projectile.ChaosBolt;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;

/** The three charge-up phases share an approach, but have independent timing and release rules. */
final class GuardianSalvo {
    private final List<GuardianWither> summons = new ArrayList<>();
    private int volleys, fired, rounds, laserDuration, stage, duration, spawnCount, nextSpawn;
    private Vec3 predicted;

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
        guardian.enter(phase, phase == GuardianPhase.LASER_BEAM ? 60 : 100);
    }

    boolean tick(EntityChaosGuardian guardian, ServerLevel world, LivingEntity target, BlockPos origin) {
        int elapsed = guardian.phaseTicks() - guardian.chargeTicks();
        Vec3 delta = target.position().subtract(guardian.position());
        if (guardian.phase() != GuardianPhase.GROUND_EFFECTS || elapsed < 0) {
            float error = GuardianFlight.headingError(delta, guardian.getYRot());
            guardian.face(guardian.getYRot() + Mth.clamp(error, -6, 6));
        }
        if (elapsed < 0) return false;
        if (elapsed == 0) guardian.playSound(SoundEvents.ENDER_DRAGON_GROWL, 3, .7F);
        return switch (guardian.phase()) {
            case LASER_BEAM -> laser(guardian, target, elapsed);
            case ARIAL_BOMBARD -> volley(guardian, world, target, elapsed);
            case GROUND_EFFECTS -> ground(guardian, world, origin, elapsed);
            default -> true;
        };
    }

    private boolean laser(EntityChaosGuardian guardian, LivingEntity target, int elapsed) {
        float power = GuardianPhase.beamPower(elapsed);
        if (elapsed == 60 || elapsed == 130) guardian.playSound(SoundEvents.BEACON_ACTIVATE, 3, 1.2F);
        // Respect shields, hurt cooldown, death protection and DE's island damage restrictions.
        if (power > 0 && elapsed % 5 == 0) target.hurt(guardian.damageSources().indirectMagic(guardian, guardian), power);
        return elapsed >= 120 + laserDuration;
    }

    private boolean volley(EntityChaosGuardian guardian, ServerLevel world, LivingEntity target, int elapsed) {
        if (elapsed < 10) return false;
        var random = guardian.getRandom();
        if (rounds == 0) {
            rounds = 15 + random.nextInt(5);
            predicted = target.getBoundingBox().getCenter().add(target.getDeltaMovement().scale(5));
        }
        double spread = Math.max(1, guardian.distanceTo(target) * .08);
        ChaosBolt.fire(world, guardian, predicted.add(random.nextGaussian() * spread, random.nextGaussian() * spread,
                random.nextGaussian() * spread));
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
                if (helper != null) summons.add(helper);
                spawnCount--;
                nextSpawn = elapsed + 3 + random.nextInt(5);
            }
            if ((spawnCount > 0 || summons.stream().anyMatch(Entity::isAlive)) && elapsed < 3600) return false;
        } else if (elapsed < duration) {
            guardian.face(guardian.getYRot() + (stage == 3 ? 1 : 6));
            if (stage < 3) {
                int range = stage == 1 ? 30 + random.nextInt(40) : random.nextInt(60);
                Vec3 point = Vec3.atCenterOf(origin.above(15)).add(guardian.getForward().multiply(range, 0, range));
                ChaosBolt.fire(world, guardian, point);
            } else {
                for (int i = 0; i < 2; i++) {
                    ChaosBolt.fire(world, guardian, Vec3.atCenterOf(origin).add(random.nextInt(160) - 80,
                            random.nextInt(20), random.nextInt(160) - 80));
                }
            }
            return false;
        }
        if (++stage > 3) return true;
        duration = 120 + random.nextInt(120);
        guardian.enter(GuardianPhase.GROUND_EFFECTS, 100);
        return false;
    }
}
