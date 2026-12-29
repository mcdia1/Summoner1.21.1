package io.github.mcdia1.engender.entity.projectile;

import io.github.mcdia1.engender.compat.draconicevolution.DraconicCompat;
import io.github.mcdia1.engender.entity.tier6.EntityChaosGuardian;
import io.github.mcdia1.engender.entity.tier6.GuardianDamage;
import io.github.mcdia1.engender.registry.EngenderProjectiles;
import java.util.Comparator;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.MoverType;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.AbstractArrow;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.entity.projectile.ProjectileUtil;
import net.minecraft.world.level.Explosion;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.capabilities.Capabilities;

/** Non-persistent guardian shots. Only the server selects victims and applies effects. */
public final class ChaosBolt extends Projectile {
    public static final int FIREBOMB = 1, TELEPORT = 2, FIRE_CHASER = 3, ENERGY_CHASER = 4,
            CHAOS_CHASER = 5, MINI_CHAOS_CHASER = 6, IGNITION_CHARGE = 7;

    private static final EntityDataAccessor<Byte> SHOT_TYPE =
            SynchedEntityData.defineId(ChaosBolt.class, EntityDataSerializers.BYTE);

    private LivingEntity target;
    private Vec3 destination;
    private double previous = 100;
    private float health = 5, power;
    private int order;

    public ChaosBolt(EntityType<? extends ChaosBolt> type, Level level) {
        super(type, level);
        setNoGravity(true);
    }

    public static void fire(ServerLevel world, EntityChaosGuardian caster, Vec3 start, LivingEntity target,
                            int type, float power) {
        if (type < FIREBOMB || type > MINI_CHAOS_CHASER || !Float.isFinite(power) || power <= 0) return;
        launch(world, caster, start, target, null, type, power, null);
    }

    public static void ignite(ServerLevel world, EntityChaosGuardian caster, Vec3 start, Vec3 destination) {
        launch(world, caster, start, null, destination, IGNITION_CHARGE, 0, null);
    }

    private static void launch(ServerLevel world, EntityChaosGuardian caster, Vec3 start, LivingEntity target,
                               Vec3 destination, int type, float power, Vec3 initial) {
        if (caster.level() != world || !caster.combatReady() || !world.hasChunkAt(BlockPos.containing(start))) return;
        ChaosBolt bolt = new ChaosBolt(EngenderProjectiles.CHAOS_BOLT.get(), world);
        bolt.setOwner(caster);
        bolt.order = caster.orderId();
        bolt.entityData.set(SHOT_TYPE, (byte) type);
        bolt.power = power;
        bolt.target = target;
        bolt.destination = destination;
        bolt.setPos(start);
        if (initial == null) {
            float pitch = caster.getXRot(), yaw = caster.getYRot();
            if (type == FIREBOMB || type == TELEPORT) {
                pitch += (world.random.nextFloat() - .5F) * 20;
                yaw += (world.random.nextFloat() - .5F) * 20;
            }
            initial = Vec3.directionFromRotation(pitch, yaw).scale(5);
        }
        bolt.setDeltaMovement(initial);
        if (world.addFreshEntity(bolt) && caster.tickCount % 4 == 0)
            caster.playSound(SoundEvents.ENDER_DRAGON_SHOOT, 2, .8F + world.random.nextFloat() * .4F);
    }

    @Override protected void defineSynchedData(SynchedEntityData.Builder builder) {
        builder.define(SHOT_TYPE, (byte) FIREBOMB);
    }

    public int shotType() { return entityData.get(SHOT_TYPE); }

    @Override public boolean canUsePortal(boolean allowPassengers) { return false; }
    @Override public boolean isPickable() { return true; }
    @Override public float getPickRadius() { return 1; }

    private EntityChaosGuardian caster() {
        return getOwner() instanceof EntityChaosGuardian guardian && guardian.level() == level()
                && guardian.combatReady() && guardian.orderId() == order ? guardian : null;
    }

    @Override public void tick() {
        super.tick();
        if (!(level() instanceof ServerLevel world)) {
            level().addParticle(ParticleTypes.DRAGON_BREATH, getX(), getY(), getZ(), 0, .01, 0);
            setPos(position().add(getDeltaMovement()));
            return;
        }
        EntityChaosGuardian caster = caster();
        if (caster == null || isRemoved()) {
            discard();
            return;
        }
        int type = shotType();
        if (type != IGNITION_CHARGE) {
            if (target == null) {
                target = nearby(world, caster).stream().filter(e -> distanceToSqr(e) <= 3600)
                        .min(Comparator.comparingDouble(e -> distanceToSqr(e))).orElse(null);
            }
            if (target == null || target.level() != world || !caster.validTarget(target)) {
                discard();
                return;
            }
            destination = target.position();
        }
        if (destination == null || type == IGNITION_CHARGE && tickCount > 800) {
            discard();
            return;
        }
        Vec3 motion = GuardianProjectileRules.steer(type, getDeltaMovement(), destination.subtract(position()));
        if (!world.hasChunkAt(BlockPos.containing(position().add(motion)))) {
            discard();
            return;
        }
        noPhysics = GuardianProjectileRules.passesBlocks(type, tickCount);
        setDeltaMovement(motion);
        move(MoverType.SELF, motion);
        double distance = position().distanceTo(destination);
        // Legacy projectiles test the next segment after moving and expand candidates by one block.
        var hit = type == IGNITION_CHARGE ? null : ProjectileUtil.getEntityHitResult(world, this, position(),
                position().add(getDeltaMovement()), getBoundingBox().expandTowards(getDeltaMovement()).inflate(1),
                e -> e instanceof LivingEntity living && e.isPickable() && caster.validTarget(living), 1F);
        boolean ends = GuardianProjectileRules.ends(type, tickCount, previous, distance, power, hit != null,
                horizontalCollision || verticalCollision);
        previous = distance;
        if (!ends) return;
        discard();
        switch (type) {
            case IGNITION_CHARGE -> caster.igniteCrystal();
            case TELEPORT -> {
                if (hit != null || distance <= 1) teleport(world, caster, hit == null ? target : (LivingEntity) hit.getEntity());
            }
            case FIREBOMB, FIRE_CHASER -> {
                var source = GuardianDamage.ranged(caster, this, type);
                blast(world, caster, source);
                pulse(world, caster, source);
            }
            case ENERGY_CHASER, CHAOS_CHASER, MINI_CHAOS_CHASER -> {
                particles(world);
                pulse(world, caster, GuardianDamage.ranged(caster, this, type));
                if (type == CHAOS_CHASER) split(world, caster);
            }
        }
    }

    private void teleport(ServerLevel world, EntityChaosGuardian caster, LivingEntity hit) {
        if (!(hit instanceof ServerPlayer player) || !caster.validTarget(player)) return;
        int angle = random.nextInt();
        double x = caster.getX() + 600 * Math.cos(angle), z = caster.getZ() + 600 * Math.sin(angle);
        int y = Math.clamp(random.nextInt(255), world.getMinBuildHeight(), world.getMaxBuildHeight() - 2);
        if (!world.getWorldBorder().isWithinBounds(BlockPos.containing(x, y, z))) return;
        player.teleportTo(x, y, z);
        player.hurt(damageSources().fall(), 10);
    }

    private List<LivingEntity> nearby(ServerLevel world, EntityChaosGuardian caster) {
        return world.getEntitiesOfClass(LivingEntity.class, getBoundingBox().inflate(60), caster::validTarget);
    }

    private void split(ServerLevel world, EntityChaosGuardian caster) {
        var targets = nearby(world, caster);
        if (targets.isEmpty()) return;
        for (int count = 3 + random.nextInt(3); count > 0; count--) {
            LivingEntity victim = targets.get(random.nextInt(targets.size()));
            int angle = random.nextInt();
            double speed = 1 + random.nextDouble() * 5;
            Vec3 motion = new Vec3(Math.sin(angle) * speed, 0, Math.cos(angle) * speed);
            launch(world, caster, position(), victim, null, MINI_CHAOS_CHASER, power / 2, motion);
        }
    }

    private void particles(ServerLevel world) {
        world.sendParticles(ParticleTypes.EXPLOSION, getX(), getY(), getZ(), 1, 0, 0, 0, 0);
        world.sendParticles(ParticleTypes.DRAGON_BREATH, getX(), getY(), getZ(), 12, .65, .65, .65, .08);
    }

    // Strength-two blast, restricted to enemies. A world explosion would affect buildings and allies.
    private void blast(ServerLevel world, EntityChaosGuardian caster, DamageSource source) {
        particles(world);
        for (LivingEntity victim : world.getEntitiesOfClass(LivingEntity.class, new AABB(position(), position()).inflate(4))) {
            double distance = distanceTo(victim);
            if (distance > 4 || !caster.validTarget(victim)) continue;
            double exposure = (1 - distance / 4) * Explosion.getSeenPercent(position(), victim);
            victim.hurt(source, GuardianProjectileRules.blastDamage(exposure));
            if (!caster.validTarget(victim)) continue;
            Vec3 impulse = victim.getEyePosition().subtract(position()).normalize().scale(exposure);
            victim.push(impulse.x, impulse.y, impulse.z);
            victim.hurtMarked = true;
        }
    }

    private void pulse(ServerLevel world, EntityChaosGuardian caster, DamageSource source) {
        int type = shotType();
        boolean chaos = type == CHAOS_CHASER || type == MINI_CHAOS_CHASER;
        // The radial pulse uses the entire cube, without line-of-sight or spherical clipping.
        AABB area = new AABB(position(), position()).inflate(power);
        for (LivingEntity victim : world.getEntitiesOfClass(LivingEntity.class, area)) {
            boolean applied = GuardianProjectileRules.applyPulse(type, power, position().distanceTo(victim.position()),
                    () -> caster.validTarget(victim), amount -> victim.hurt(source, (float) amount));
            if (applied && chaos && victim instanceof Player player) {
                for (var stack : player.getArmorSlots()) {
                    if (stack.isEmpty()) continue;
                    int amount = 30000 + random.nextInt(10000);
                    if (DraconicCompat.drainArmor(stack, amount)) continue;
                    var storage = stack.getCapability(Capabilities.EnergyStorage.ITEM);
                    if (storage != null) storage.extractEnergy(amount, false);
                }
            }
        }
    }

    @Override public boolean hurt(DamageSource source, float amount) {
        if (!(level() instanceof ServerLevel world) || isRemoved() || health <= 0) return false;
        boolean arrow = source.getDirectEntity() instanceof AbstractArrow;
        if (!arrow && !(source.getEntity() instanceof Player)) return false;
        if (arrow) source.getDirectEntity().discard();
        if (tickCount > 5 && amount > 0 && (health -= amount) <= 0) {
            EntityChaosGuardian caster = caster();
            discard();
            if (caster != null) blast(world, caster, damageSources().explosion(this, caster));
        }
        return true;
    }
}
