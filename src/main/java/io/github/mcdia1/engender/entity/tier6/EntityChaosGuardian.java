package io.github.mcdia1.engender.entity.tier6;

import io.github.mcdia1.engender.compat.draconicevolution.DraconicCompat;
import io.github.mcdia1.engender.config.EngenderConfig;
import io.github.mcdia1.engender.entity.base.DragonCompanion;
import io.github.mcdia1.engender.entity.projectile.ChaosBolt;
import io.github.mcdia1.engender.music.BossTheme;
import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/** Summoned companion, never a member of a Draconic Evolution island fight. */
public final class EntityChaosGuardian extends DragonCompanion {
    public enum Phase { IDLE, FOLLOW, GUARD, APPROACH, CHARGE, DIVE, RECOVER }
    private static final EntityDataAccessor<Float> SHIELD = SynchedEntityData.defineId(EntityChaosGuardian.class, EntityDataSerializers.FLOAT);
    private static final EntityDataAccessor<Float> CAPACITY = SynchedEntityData.defineId(EntityChaosGuardian.class, EntityDataSerializers.FLOAT);
    private static final EntityDataAccessor<Long> START = SynchedEntityData.defineId(EntityChaosGuardian.class, EntityDataSerializers.LONG);
    private final GuardianShield shield = new GuardianShield();
    private UUID lock;
    private int cooldown;
    private boolean initialized;

    public EntityChaosGuardian(EntityType<? extends EntityChaosGuardian> type, Level level) {
        super(type, level, 500);
    }

    @Override protected void defineSynchedData(SynchedEntityData.Builder builder) {
        super.defineSynchedData(builder);
        builder.define(SHIELD, 0F);
        builder.define(CAPACITY, 0F);
        builder.define(START, 0L);
    }

    @Override protected BossTheme music(Player listener) { return BossTheme.DRAGON; }
    @Override protected SoundEvent getDeathSound() { return SoundEvents.ENDER_DRAGON_DEATH; }
    @Override protected int corpseDuration() { return 200; }
    @Override protected float partDamage(int slot, DamageSource source, float amount) { return amount; }
    @Override protected void afterPartHit(DamageSource source, float lost) {
        if (lost > 0 && source.getEntity() instanceof LivingEntity attacker && validTarget(attacker)) setTarget(attacker);
    }

    private int capacity() {
        int configured = EngenderConfig.CHAOS_SHIELD.get();
        return configured < 0 ? DraconicCompat.guardianShieldCapacity() : configured;
    }

    private void syncShield() {
        entityData.set(SHIELD, shield.power());
        entityData.set(CAPACITY, shield.capacity());
    }

    @Override public void onAddedToLevel() {
        super.onAddedToLevel();
        if (!level().isClientSide() && !initialized) {
            int max = capacity();
            shield.restore(max, max, 0);
            initialized = true;
            syncShield();
        }
    }

    public float shieldPower() { return entityData.get(SHIELD); }
    public float shieldCapacity() { return entityData.get(CAPACITY); }
    public float shieldRatio() { return shieldCapacity() <= 0 ? 0 : shieldPower() / shieldCapacity(); }

    public float absorbHit(float amount) {
        float remainder = shield.absorb(amount, EngenderConfig.CHAOS_RECOVERY_DELAY.get());
        syncShield();
        if (remainder < amount) playSound(SoundEvents.SHIELD_BLOCK, 1, .65F);
        return remainder;
    }

    private void updateShield() {
        int maximum = capacity();
        if (shield.capacity() != maximum) shield.restore(maximum, shield.power(), shield.delay());
        shield.tick(beamOwnerId() >= 0, EngenderConfig.CHAOS_RECHARGE.get());
        syncShield();
    }

    public Phase phase() { return Phase.values()[Math.clamp(variant(), 0, Phase.values().length - 1)]; }
    public long phaseTicks() { return Math.max(0, level().getGameTime() - entityData.get(START)); }

    private void enter(Phase next) {
        if (phase() == next) return;
        variant(next.ordinal());
        entityData.set(START, level().getGameTime());
    }

    private void resetAttack(int recovery) {
        lock = null;
        focus(null);
        cooldown = Math.max(cooldown, recovery);
        enter(Phase.RECOVER);
    }

    public boolean fits(ServerLevel world, Vec3 point) {
        AABB box = getBoundingBox().move(point.subtract(position()));
        return world == level() && box.minY >= world.getMinBuildHeight() && box.maxY <= world.getMaxBuildHeight()
                && world.getWorldBorder().isWithinBounds(box)
                && world.hasChunksAt(BlockPos.containing(box.minX, box.minY, box.minZ), BlockPos.containing(box.maxX, box.maxY, box.maxZ))
                && world.noCollision(this, box);
    }

    public boolean recall(Player player) {
        if (!(level() instanceof ServerLevel world) || !isOwner(player) || !isAlive() || player.level() != world) return false;
        Vec3 point = player.position().add(0, 8, 0);
        if (!fits(world, point) || !world.mayInteract(player, BlockPos.containing(point))) return false;
        standGuard(player, null);
        teleportTo(point.x, point.y, point.z);
        return true;
    }

    public void standGuard(Player player, @javax.annotation.Nullable BlockPos pos) {
        if (level().isClientSide() || !isOwner(player) || player.level() != level()) return;
        guard(pos);
        setTarget(null);
        resetAttack(30);
        setDeltaMovement(Vec3.ZERO);
        getNavigation().stop();
    }

    private void fly(Vec3 destination, double speed) {
        Vec3 delta = destination.subtract(position());
        if (delta.horizontalDistanceSqr() > .01) {
            float goal = (float) Math.toDegrees(Math.atan2(-delta.x, delta.z));
            setYRot(net.minecraft.util.Mth.approachDegrees(getYRot(), goal, 12));
            yBodyRot = yHeadRot = getYRot();
        }
        flyTo(destination, speed, .24);
    }

    @Override public boolean validTarget(@javax.annotation.Nullable LivingEntity target) {
        if (!super.validTarget(target) || distanceToSqr(target) > 96 * 96) return false;
        Player owner = getOwner();
        return owner != null && owner.isAlive() && !owner.isSpectator()
                && (guardPos() == null ? owner.distanceToSqr(target) <= 112 * 112
                        : target.distanceToSqr(Vec3.atCenterOf(guardPos())) <= 48 * 48);
    }

    public boolean canEngage(LivingEntity target) {
        return combatReady() && validTarget(target) && hasLineOfSight(target);
    }

    @Override public void aiStep() {
        super.aiStep();
        if (!(level() instanceof ServerLevel world) || !isAlive()) return;
        updateShield();
        if (cooldown > 0) cooldown--;
        Player owner = getOwner();
        if (owner == null || !owner.isAlive() || owner.isSpectator() || !combatReady()) {
            if (lock != null) resetAttack(30);
            setTarget(null);
            enter(Phase.IDLE);
            setDeltaMovement(Vec3.ZERO);
            return;
        }
        Vec3 anchor = guardPos() == null ? owner.position() : Vec3.atCenterOf(guardPos());
        LivingEntity target = enemy();
        boolean attackable = target != null && canEngage(target);
        if (lock != null && (!attackable || !lock.equals(target.getUUID()))) resetAttack(30);
        if (phase() == Phase.RECOVER && phaseTicks() < 20) {
            setDeltaMovement(getDeltaMovement().scale(.78));
            return;
        }
        if (!attackable) {
            if (getTarget() != null) setTarget(null);
            Vec3 perch = anchor.add(0, 8, 0);
            enter(guardPos() != null ? Phase.GUARD : distanceToSqr(perch) > 16 ? Phase.FOLLOW : Phase.IDLE);
            fly(perch, distanceToSqr(perch) > 64 * 64 ? 2.4 : 1.2);
            return;
        }
        double distance = distanceToSqr(target);
        if (lock == null) {
            enter(Phase.APPROACH);
            fly(target.position().add(0, 9, 0), 1.25);
            if (cooldown > 0 || distance > 64 * 64) return;
            lock = target.getUUID();
            focus(target);
            enter(distance < 24 * 24 ? Phase.DIVE : Phase.CHARGE);
            playSound(SoundEvents.ENDER_DRAGON_GROWL, 2, .65F);
        }
        if (phase() == Phase.CHARGE) {
            setDeltaMovement(getDeltaMovement().scale(.75));
            getLookControl().setLookAt(target, 45, 45);
            if (phaseTicks() >= 30) {
                if (distance <= 64 * 64 && canEngage(target)) ChaosBolt.fire(world, this, target);
                resetAttack(60);
            }
        } else if (phase() == Phase.DIVE) {
            fly(target.getBoundingBox().getCenter(), 2.4);
            if (parts[0].getBoundingBox().inflate(2).intersects(target.getBoundingBox())
                    || parts[2].getBoundingBox().inflate(1).intersects(target.getBoundingBox())) {
                if (canEngage(target)) doHurtTarget(target);
                resetAttack(50);
            } else if (phaseTicks() >= 40) resetAttack(30);
        }
    }

    @Override public void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        tag.putInt("ChaosDataVersion", 1);
        tag.putFloat("ChaosShield", shield.power());
        tag.putInt("ChaosShieldDelay", shield.delay());
        tag.putInt("ChaosCooldown", lock == null ? cooldown : Math.max(30, cooldown));
    }

    @Override public void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        int max = capacity();
        shield.restore(max, tag.contains("ChaosShield") ? tag.getFloat("ChaosShield") : max, tag.getInt("ChaosShieldDelay"));
        initialized = true;
        syncShield();
        cooldown = Math.clamp(tag.getInt("ChaosCooldown"), 0, 72000);
        lock = null;
        focus(null);
        setTarget(null);
        variant(Phase.IDLE.ordinal());
        entityData.set(START, level().getGameTime());
        setDeltaMovement(Vec3.ZERO);
    }
}
