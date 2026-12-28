package io.github.mcdia1.engender.entity.tier6;

import io.github.mcdia1.engender.compat.draconicevolution.DraconicCompat;
import io.github.mcdia1.engender.config.EngenderConfig;
import io.github.mcdia1.engender.entity.base.DragonCompanion;
import io.github.mcdia1.engender.entity.projectile.ChaosBolt;
import io.github.mcdia1.engender.music.BossTheme;
import java.util.Comparator;
import java.util.UUID;
import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.Mth;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

/** Summoned companion, never a member of a Draconic Evolution island fight. */
public final class EntityChaosGuardian extends DragonCompanion {
    private static final EntityDataAccessor<Float> SHIELD = SynchedEntityData.defineId(EntityChaosGuardian.class, EntityDataSerializers.FLOAT);
    private static final EntityDataAccessor<Float> CAPACITY = SynchedEntityData.defineId(EntityChaosGuardian.class, EntityDataSerializers.FLOAT);
    private static final EntityDataAccessor<Long> START = SynchedEntityData.defineId(EntityChaosGuardian.class, EntityDataSerializers.LONG);
    private final GuardianShield shield = new GuardianShield();
    private final GuardianFlight flight = new GuardianFlight();
    private final GuardianSalvo salvo = new GuardianSalvo();
    private BlockPos origin, lastGuard;
    private UUID lock;
    private GuardianPhase pending;
    private int hold, nextScan, alignedTicks;
    private double closest;
    private boolean aligned;
    private float damageTaken;
    private int cooldown, order;
    public int orderId() { return order; }
    private boolean initialized;

    public EntityChaosGuardian(EntityType<? extends EntityChaosGuardian> type, Level level) {
        super(type, level, 500);
        cooldown = patrolDelay();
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
        if (level() instanceof ServerLevel world && getOwner() != null) {
            refreshArena(world, getOwner());
            enter(GuardianPhase.START, 0);
        }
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
        if (phase() == GuardianPhase.START) {
            cooldown = Math.max(0, cooldown - (int) Math.ceil(5 * cooldown * amount / Math.max(1, shield.power() > 0 ? shield.capacity() : getMaxHealth())));
        } else if (lock != null) damageTaken += amount;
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

    @Override protected boolean rigidSpine() { return true; }
    @Override protected Vec3 afterFlightMove(Vec3 motion) { return motion; }

    public GuardianPhase phase() { return GuardianPhase.read(variant()); }
    public int phaseTicks() { return (int) Math.clamp(level().getGameTime() - entityData.get(START), 0, Integer.MAX_VALUE); }
    public int chargeTicks() { return action(); }

    void enter(GuardianPhase next, int charge) {
        variant(next.ordinal());
        action(charge);
        entityData.set(START, level().getGameTime());
    }

    private int patrolDelay() { return 200 + random.nextInt(400); }

    void finishAttack(int delay) {
        lock = null;
        pending = null;
        focus(null);
        cooldown = delay;
        salvo.clear();
        enter(GuardianPhase.START, 0);
        flight.reset();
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
        hold = 200; // Keep the 20-block healing link accessible on explicit recall.
        return true;
    }

    public void standGuard(Player player, @javax.annotation.Nullable BlockPos pos) {
        if (level().isClientSide() || !isOwner(player) || player.level() != level()) return;
        order++;
        guard(pos);
        setTarget(null);
        hold = 0;
        origin = null;
        finishAttack(30);
        setDeltaMovement(Vec3.ZERO);
        getNavigation().stop();
    }

    private int ceiling() { return level().getMaxBuildHeight() - 5; }

    private void refreshArena(ServerLevel world, Player owner) {
        lastGuard = guardPos();
        BlockPos next = lastGuard != null ? lastGuard : owner.blockPosition();
        if (origin == null || origin.distSqr(next) > 70 * 70) flight.reset();
        origin = next.immutable();
        flight.rebuild(origin, (x, z) -> world.hasChunkAt(new BlockPos(x, origin.getY(), z))
                ? world.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, x, z) : origin.getY(), ceiling());
    }

    private void steer(Vec3 destination, double speed, boolean aggressive, boolean agile, boolean approach) {
        GuardianFlight.Step step = flight.steer(destination.subtract(position()), getYRot(), getDeltaMovement(),
                speed, aggressive, agile, approach);
        moveAlong(step);
    }

    private void moveAlong(GuardianFlight.Step step) {
        face(step.yaw());
        setDeltaMovement(step.motion());
    }

    void face(float yaw) {
        setYRot(Mth.wrapDegrees(yaw));
        yBodyRot = yHeadRot = getYRot();
    }

    public Vec3 muzzle() { return parts[0].getBoundingBox().getCenter(); }

    @Override public boolean validTarget(@Nullable LivingEntity target) {
        if (!super.validTarget(target) || distanceToSqr(target) > 200 * 200) return false;
        Player owner = getOwner();
        if (owner == null || !owner.isAlive() || owner.isSpectator() || target == owner) return false;
        // Bystanders are not enemies. PvP also requires a real attack, team permission and server PvP.
        if (target instanceof Player player && (player.isCreative() || !owner.canHarmPlayer(player)
                || level() instanceof ServerLevel world && !world.getServer().isPvpAllowed())) return false;
        if (!(target instanceof Enemy) && owner.getLastHurtMob() != target && owner.getLastHurtByMob() != target
                && getLastHurtByMob() != target) return false;
        return guardPos() == null ? owner.distanceToSqr(target) <= 112 * 112
                : target.distanceToSqr(Vec3.atCenterOf(guardPos())) <= 48 * 48;
    }

    @Nullable public LivingEntity nearestHostile() {
        if (origin == null || hold > 0 || tickCount < nextScan) return null;
        nextScan = tickCount + 10;
        Vec3 center = Vec3.atCenterOf(origin);
        double range = guardPos() == null ? 112 : 48;
        return level().getEntitiesOfClass(LivingEntity.class, new AABB(origin).inflate(range),
                        target -> !target.isInvisible() && validTarget(target))
                .stream().sorted(Comparator.comparingDouble(target -> target.distanceToSqr(center)))
                .filter(this::visible).findFirst().orElse(null);
    }

    private boolean visible(LivingEntity target) {
        Vec3 start = muzzle(), end = target.getBoundingBox().getCenter();
        AABB area = new AABB(start, end);
        return level().hasChunksAt(BlockPos.containing(area.minX, area.minY, area.minZ),
                BlockPos.containing(area.maxX, area.maxY, area.maxZ))
                && level().clip(new ClipContext(start, end, ClipContext.Block.COLLIDER,
                ClipContext.Fluid.NONE, this)).getType() == HitResult.Type.MISS;
    }

    public boolean canEngage(LivingEntity target) {
        return combatReady() && validTarget(target) && visible(target);
    }

    private void startAttack(LivingEntity target) {
        lock = target.getUUID();
        focus(target);
        closest = Double.MAX_VALUE;
        aligned = false;
        alignedTicks = 0;
        damageTaken = 0;
        GuardianPhase choice = GuardianPhase.cover(distanceToSqr(target), random.nextFloat())
                ? GuardianPhase.COVER_FIRE : DraconicCompat.normalAttack(random);
        if (choice.needsApproach()) {
            pending = choice;
            enter(GuardianPhase.APPROACH_POSITION, 0);
        } else {
            enter(choice, 0);
            if (choice == GuardianPhase.COVER_FIRE) flight.reset();
        }
        playSound(SoundEvents.ENDER_DRAGON_GROWL, 3, .85F);
    }

    private void approach() {
        Vec3 top = Vec3.atCenterOf(origin.above(48));
        if (top.y > ceiling()) top = new Vec3(top.x, ceiling(), top.z);
        double distance = position().distanceTo(top);
        if (pending == null || phaseTicks() > 260 || distance > 240) {
            finishAttack(40);
        } else if (distance < 5) {
            setDeltaMovement(Vec3.ZERO);
            salvo.begin(this, pending);
            pending = null;
        } else {
            steer(top, .2 + 2 * Math.min(1, distance / 32), false, true, true);
        }
    }

    private void pursue(ServerLevel world, LivingEntity target, boolean bite) {
        Vec3 delta = target.getBoundingBox().getCenter().subtract(position());
        double distance = delta.length();
        if (!aligned && Math.abs(GuardianFlight.headingError(delta, getYRot())) < 1) aligned = true;
        if (aligned) alignedTicks++;
        if (phaseTicks() > (bite ? 200 : 100) || bite && (alignedTicks > 100
                || alignedTicks > 10 && distance > closest + 16
                || damageTaken > .1F * (shieldPower() > 0 ? shieldCapacity() : getMaxHealth()))
                || !bite && (distance < 20 || !aligned && phaseTicks() > 80 && damageTaken > (shieldPower() > 0 ? 512 : 128))) {
            finishAttack(40);
            return;
        }
        closest = Math.min(closest, distance);
        double speed = !aligned ? .5 : bite ? 3 : Mth.clamp((distance - 55) / 10, .5, 3);
        steer(target.getBoundingBox().getCenter(), speed, aligned, bite, false);
        if (bite && (distance <= 5 || parts[0].getBoundingBox().inflate(1).intersects(target.getBoundingBox()))) {
            if (canEngage(target)) {
                target.hurt(damageSources().mobAttack(this), 150);
                playSound(SoundEvents.GENERIC_EAT, 3, 1);
                world.sendParticles(ParticleTypes.EXPLOSION, target.getX(), target.getY(.5), target.getZ(), 1, 0, 0, 0, 0);
            }
            finishAttack(patrolDelay());
        } else if (!bite && aligned && distance <= 90 && alignedTicks % 2 == 0) {
            Vec3 aim = target.getBoundingBox().getCenter().add(target.getDeltaMovement().scale(5));
            ChaosBolt.fire(world, this, aim.add(random.nextGaussian() * 10, random.nextGaussian() * 10, random.nextGaussian() * 10));
        }
    }

    @Override public void aiStep() {
        super.aiStep();
        if (!(level() instanceof ServerLevel world) || !isAlive()) return;
        updateShield();
        Player owner = getOwner();
        if (owner == null || !owner.isAlive() || owner.isSpectator() || !combatReady()) {
            if (phase() != GuardianPhase.IDLE) order++;
            if (lock != null) finishAttack(30);
            setTarget(null);
            if (phase() != GuardianPhase.IDLE) enter(GuardianPhase.IDLE, 0);
            if (owner == null || !owner.isAlive() || owner.isSpectator()) origin = null;
            obstructed(false);
            setDeltaMovement(Vec3.ZERO);
            return;
        }
        if (origin == null || tickCount % 20 == 0 || !java.util.Objects.equals(lastGuard, guardPos())) {
            refreshArena(world, owner);
        }
        if (phase() == GuardianPhase.IDLE) enter(GuardianPhase.START, 0);
        if (hold > 0) {
            hold--;
            setDeltaMovement(Vec3.ZERO);
            return;
        }
        checkDragonWalls(world, true);
        LivingEntity target = enemy();
        if (lock != null && (target == null || !lock.equals(target.getUUID()) || !canEngage(target))) {
            finishAttack(30);
            setTarget(null);
            return;
        }
        if (cooldown > 0) cooldown--;
        if (phase() == GuardianPhase.START && target != null && cooldown == 0) {
            if (canEngage(target)) startAttack(target);
            else setTarget(null);
        }
        switch (phase()) {
            case START -> moveAlong(flight.orbit(position(), getYRot(), getDeltaMovement(), random, false));
            case COVER_FIRE -> {
                moveAlong(flight.orbit(position(), getYRot(), getDeltaMovement(), random, true));
                ChaosBolt.fire(world, this, position().add(random.nextDouble() * 50 - 25,
                        random.nextDouble() * 50 - 25, random.nextDouble() * 50 - 25));
                if (phaseTicks() >= 60) finishAttack(0);
            }
            case CHARGE_PLAYER, BOMBARD_PLAYER -> pursue(world, target, phase() == GuardianPhase.CHARGE_PLAYER);
            case APPROACH_POSITION -> approach();
            case LASER_BEAM, GROUND_EFFECTS, ARIAL_BOMBARD -> {
                setDeltaMovement(Vec3.ZERO);
                if (salvo.tick(this, world, target, origin)) finishAttack(patrolDelay());
            }
            case IDLE -> setDeltaMovement(Vec3.ZERO);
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
        if (getAttributeBaseValue(Attributes.FOLLOW_RANGE) == 96) getAttribute(Attributes.FOLLOW_RANGE).setBaseValue(200);
        int max = capacity();
        shield.restore(max, tag.contains("ChaosShield") ? tag.getFloat("ChaosShield") : max, tag.getInt("ChaosShieldDelay"));
        initialized = true;
        syncShield();
        cooldown = Math.clamp(tag.getInt("ChaosCooldown"), 0, 72000);
        lock = null;
        focus(null);
        setTarget(null);
        salvo.clear();
        pending = null;
        origin = null;
        hold = 0;
        flight.reset();
        action(0);
        variant(GuardianPhase.IDLE.ordinal());
        entityData.set(START, level().getGameTime());
        setDeltaMovement(Vec3.ZERO);
    }
}
