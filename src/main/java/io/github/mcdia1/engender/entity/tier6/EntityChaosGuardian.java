package io.github.mcdia1.engender.entity.tier6;

import io.github.mcdia1.engender.compat.draconicevolution.DraconicCompat;
import io.github.mcdia1.engender.config.EngenderConfig;
import io.github.mcdia1.engender.entity.base.DragonCompanion;
import io.github.mcdia1.engender.entity.projectile.ChaosBolt;
import io.github.mcdia1.engender.entity.tier6.LegacyGuardianAttack.Behaviour;
import io.github.mcdia1.engender.music.BossTheme;
import io.github.mcdia1.engender.registry.EngenderProjectiles;
import java.util.Comparator;
import java.util.List;
import java.util.UUID;
import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerBossEvent;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.Mth;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

/** Summoned companion, never a member of a Draconic Evolution island fight. */
public final class EntityChaosGuardian extends DragonCompanion {
    private static final EntityDataAccessor<Float> SHIELD = SynchedEntityData.defineId(EntityChaosGuardian.class, EntityDataSerializers.FLOAT);
    private static final EntityDataAccessor<Float> CAPACITY = SynchedEntityData.defineId(EntityChaosGuardian.class, EntityDataSerializers.FLOAT);
    private static final EntityDataAccessor<Long> START = SynchedEntityData.defineId(EntityChaosGuardian.class, EntityDataSerializers.LONG);
    private static final EntityDataAccessor<Boolean> BROKEN = SynchedEntityData.defineId(EntityChaosGuardian.class, EntityDataSerializers.BOOLEAN);
    private final GuardianBody body;
    private GuardianShieldCrystal crystal;
    private final GuardianShield shield = new GuardianShield();
    private final GuardianFlight flight = new GuardianFlight();
    private final LegacyGuardianAttack attack = new LegacyGuardianAttack();
    private List<LivingEntity> candidates = List.of();
    private UUID aggressorId;
    private int retaliationUntil, hold, nextScan, ignition, order;
    private boolean initialized;

    public int orderId() { return order; }

    public EntityChaosGuardian(EntityType<? extends EntityChaosGuardian> type, Level level) {
        super(type, level, 500);
        body = DraconicCompat.body(this);
    }

    @Override protected void defineSynchedData(SynchedEntityData.Builder builder) {
        super.defineSynchedData(builder);
        builder.define(SHIELD, 0F);
        builder.define(CAPACITY, 0F);
        builder.define(START, 0L);
        builder.define(BROKEN, false);
    }

    @Override protected ServerBossEvent createBossBar() { return DraconicCompat.bossBar(getDisplayName()); }
    @Override protected boolean usesNativeBody() { return body != null; }
    public GuardianBody body() { return body; }

    @Override protected void locateParts() {
        if (body == null) {
            super.locateParts();
            return;
        }
        body.step();
        for (int i = 0; i < parts.length; i++) {
            place(i, body.point(i));
            parts[i].setBoundingBox(body.bounds(i));
        }
    }

    public Vec3 crystalCenter(Player owner) {
        return owner.position().add(0, owner.getBbHeight() + 1.7, 0);
    }

    public boolean crystalBroken() { return entityData.get(BROKEN); }

    private boolean crystalActive() {
        return !crystalBroken() && (body == null || crystal != null && !crystal.isRemoved());
    }

    @Override protected boolean crystalInRange(double distanceSquared) {
        return crystalActive() && GuardianShield.inRange(distanceSquared);
    }

    @Override protected void updateCrystalRecovery(boolean linked) {
        // Health and shield advance together only on linked server ticks.
        float amount = shield.recover(linked, getMaxHealth() - getHealth());
        if (amount > 0) heal(amount);
    }

    public boolean isCharging() {
        if (!isAlive() || isRemoved() || !phase().charging(phaseTicks(), chargeTicks(), !crystalBroken())) return false;
        if (level().isClientSide()) return true;
        Player owner = getOwner();
        return owner != null && owner.level() == level() && owner.isAlive() && !owner.isSpectator()
                && crystalActive() && combatReady() && owner.distanceToSqr(this) <= 96 * 96;
    }

    boolean ownsCrystal(GuardianShieldCrystal candidate) {
        Player owner = getOwner();
        return candidate == crystal && crystalActive() && isAlive() && !isRemoved() && candidate.level() == level()
                && owner != null && owner.level() == level() && owner.isAlive() && !owner.isSpectator();
    }

    private void removeCrystal() {
        if (crystal != null && !crystal.isRemoved()) crystal.discard();
        crystal = null;
    }

    private void followCrystal(ServerLevel world) {
        Player owner = getOwner();
        if (body == null || crystalBroken() || !isAlive() || owner == null || owner.level() != world
                || !owner.isAlive() || owner.isSpectator()) {
            removeCrystal();
        } else if (crystal == null || crystal.isRemoved()) {
            var next = EngenderProjectiles.GUARDIAN_CRYSTAL.get().create(world);
            if (next == null) return;
            next.follow(this, owner);
            if (world.addFreshEntity(next)) crystal = next;
        } else crystal.follow(this, owner);
    }

    @Nullable private LivingEntity aggressor(@Nullable Entity source) {
        if (!(source instanceof LivingEntity attacker) || isAlliedTo(attacker)) return null;
        aggressorId = attacker.getUUID();
        retaliationUntil = tickCount + 200;
        return validTarget(attacker) ? attacker : null;
    }

    void onCrystalTargeted(@Nullable Entity source, boolean destroyed) {
        if (combatReady() && hold == 0) {
            LivingEntity attacker = aggressor(source);
            if (attacker != null) {
                setTarget(attacker);
                attack.onCrystalTargeted(destroyed);
                playSound(SoundEvents.ENDER_DRAGON_GROWL, 3, .85F);
            }
        }
        if (!destroyed) return;
        shield.breakCrystal(level().getGameTime());
        entityData.set(BROKEN, true);
        removeCrystal();
        unlinkCrystal();
        DraconicCompat.syncBar(bar, this, false);
    }

    public void igniteCrystal() {
        if (!(level() instanceof ServerLevel world) || !combatReady() || !crystalBroken()) return;
        Player owner = getOwner();
        if (owner == null || !owner.isAlive() || owner.isSpectator() || owner.level() != world) return;
        shield.ignite();
        entityData.set(BROKEN, false);
        followCrystal(world);
        DraconicCompat.syncBar(bar, this, crystalActive());
    }

    @Override public void onRemovedFromLevel() {
        if (!level().isClientSide()) {
            removeCrystal();
            bar.removeAllPlayers();
        }
        super.onRemovedFromLevel();
    }

    @Override protected BossTheme music(Player listener) { return BossTheme.CHAOS_GUARDIAN; }
    @Override protected SoundEvent getDeathSound() { return SoundEvents.ENDER_DRAGON_DEATH; }
    @Override protected int corpseDuration() { return 200; }
    @Override protected float partDamage(int slot, DamageSource source, float amount) { return amount; }
    @Override protected void afterPartHit(DamageSource source, float lost) {
        if (lost > 0) shield.restartRecovery();
        reactToHit(source);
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
            shield.restore(max, max);
            initialized = true;
            syncShield();
        }
        if (level() instanceof ServerLevel world) followCrystal(world);
    }

    public float shieldPower() { return entityData.get(SHIELD); }
    public float shieldCapacity() { return entityData.get(CAPACITY); }
    public float shieldRatio() { return shieldCapacity() <= 0 ? 0 : shieldPower() / shieldCapacity(); }

    public float absorbHit(DamageSource source, float amount) {
        if (body != null) {
            if (source.getEntity() == this || isDeadOrDying() || !Float.isFinite(amount) || amount <= 0) return 0;
            float before = shield.power();
            boolean protectedByCrystal = crystal != null && ownsCrystal(crystal);
            float overflow = shield.apply(body.defend(hitSlot(), source, amount, before, protectedByCrystal));
            if (before != shield.power()) {
                playSound(SoundEvents.SHIELD_BLOCK, 1, .65F);
                syncShield();
                DraconicCompat.syncBar(bar, this, protectedByCrystal);
                if (overflow <= 0) reactToHit(source);
            }
            return overflow;
        }
        // A save loaded without DE has no breakable crystal and keeps the standalone shield.
        float remainder = shield.absorb(amount);
        syncShield();
        if (remainder < amount) playSound(SoundEvents.SHIELD_BLOCK, 1, .65F);
        // A fully absorbed hit is cancelled by the shield event and never reaches afterPartHit.
        if (remainder <= 0 && amount > 0) reactToHit(source);
        return remainder;
    }

    private void updateShield() {
        int maximum = capacity();
        if (shield.capacity() != maximum) shield.restore(maximum, shield.power());
        syncShield();
    }

    @Override protected boolean rigidSpine() { return true; }
    @Override protected Vec3 afterFlightMove(Vec3 motion) { return motion; }

    public GuardianPhase phase() { return GuardianPhase.read(variant()); }
    public int phaseTicks() { return (int) Math.clamp(level().getGameTime() - entityData.get(START), 0, Integer.MAX_VALUE); }
    public int chargeTicks() { return action(); }

    private void enter(GuardianPhase next) {
        variant(next.ordinal());
        action(0);
        entityData.set(START, level().getGameTime());
    }

    private void resetFlight() {
        focus(null);
        setTarget(null);
        candidates = List.of();
        nextScan = 0;
        aggressorId = null;
        attack.reset();
        flight.reset();
        setXRot(0);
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
        followCrystal(world);
        hold = 200; // Recalling never bypasses the crystal's respawn deadline.
        return true;
    }

    public void standGuard(Player player, @javax.annotation.Nullable BlockPos pos) {
        if (level().isClientSide() || !isOwner(player) || player.level() != level()) return;
        order++;
        guard(pos);
        resetFlight();
        hold = 0;
        enter(GuardianPhase.START);
        setDeltaMovement(Vec3.ZERO);
        getNavigation().stop();
    }

    private int ceiling() { return level().getMaxBuildHeight() - Mth.ceil(getBbHeight()); }

    private Vec3 home(Player owner) {
        BlockPos guard = guardPos();
        return guard == null ? owner.position() : Vec3.atBottomCenterOf(guard);
    }

    private void face(float yaw) {
        setYRot(Mth.wrapDegrees(yaw));
        yBodyRot = yHeadRot = getYRot();
    }

    private Vec3 muzzle() { return parts[0].getBoundingBox().getCenter(); }

    private Vec3 launchPoint(boolean offset) {
        Vec3 head = parts[0].position();
        return offset ? head.add(Vec3.directionFromRotation(0, getYRot()).scale(2)).add(0, 1.5, 0) : head;
    }

    @Override public boolean validTarget(@Nullable LivingEntity target) {
        if (!super.validTarget(target) || distanceToSqr(target) > 200 * 200) return false;
        Player owner = getOwner();
        if (owner == null || !owner.isAlive() || owner.isSpectator() || target == owner) return false;
        // Bystanders are not enemies. PvP also requires an actual attack and both team and server permission.
        if (target instanceof Player player && (player.isCreative() || !owner.canHarmPlayer(player)
                || level() instanceof ServerLevel world && !world.getServer().isPvpAllowed())) return false;
        if (!(target instanceof Enemy) && owner.getLastHurtMob() != target && owner.getLastHurtByMob() != target
                && getLastHurtByMob() != target && !(tickCount < retaliationUntil && target.getUUID().equals(aggressorId))) return false;
        double range = guardPos() == null ? 200 : 48;
        return target.distanceToSqr(home(owner)) <= range * range;
    }

    // Reuse the loaded-entity query between the friendly target goal, flight and attack AI.
    // Recheck the live alliance even for cached candidates.
    private List<LivingEntity> candidates() {
        if (tickCount >= nextScan) {
            nextScan = tickCount + 10;
            candidates = level().getEntitiesOfClass(LivingEntity.class, getBoundingBox().inflate(200),
                    e -> !e.isInvisible() && validTarget(e));
        }
        return candidates;
    }

    @Nullable public LivingEntity nearestHostile() {
        Player owner = getOwner();
        if (owner == null || hold > 0 || !combatReady()) return null;
        Vec3 center = home(owner);
        return candidates().stream().filter(this::validTarget)
                .min(Comparator.comparingDouble(target -> target.distanceToSqr(center))).orElse(null);
    }

    @Nullable private LivingEntity randomTarget(AABB area, boolean sight) {
        var options = candidates().stream().filter(e -> area.intersects(e.getBoundingBox()) && validTarget(e)
                && (!sight || visible(e))).toList();
        return options.isEmpty() ? null : options.get(random.nextInt(options.size()));
    }

    private boolean visible(LivingEntity target) {
        Vec3 start = muzzle(), end = target.getBoundingBox().getCenter();
        AABB area = new AABB(start, end);
        return level().hasChunksAt(BlockPos.containing(area.minX, area.minY, area.minZ),
                BlockPos.containing(area.maxX, area.maxY, area.maxZ))
                && level().clip(new ClipContext(start, end, ClipContext.Block.COLLIDER,
                ClipContext.Fluid.NONE, this)).getType() == HitResult.Type.MISS;
    }

    private boolean atBombPoint(Vec3 home) {
        return position().distanceToSqr(GuardianFlight.bombPoint(home, ceiling())) <= 9;
    }

    private boolean safePoint(Vec3 position) {
        return candidates().stream().noneMatch(e -> e.distanceToSqr(position) < 3600 && validTarget(e));
    }

    private void updateBehaviour(Vec3 home, @Nullable LivingEntity target) {
        attack.updateBehaviour(random, getHealth(), getMaxHealth(), target != null,
                home.subtract(position()).horizontalDistance(), getY(), flight);
        if (attack.behaviour == Behaviour.LOW_HEALTH_STRATEGY
                && attack.attackInProgress != LegacyGuardianAttack.ATTACK_TELEPORT
                && !safePoint(flight.waypoint(home))) flight.escape(random, home, false, this::safePoint);
        if (tickCount % 1000 == 0 && random.nextBoolean()) attack.selectNewBehaviour(random);
    }

    private void reactToHit(DamageSource source) {
        Player owner = getOwner();
        if (owner == null || !combatReady() || hold > 0) return;
        LivingEntity enemy = aggressor(source.getEntity());
        Vec3 home = home(owner);
        switch (attack.behaviour) {
            case GUARDING -> {
                if (random.nextInt(5) == 0) attack.selectNewBehaviour(random);
            }
            case CHARGING, CIRCLE_PLAYER -> {
                if (random.nextInt(6) == 0) attack.selectNewBehaviour(random);
                else if (attack.behaviour == Behaviour.CIRCLE_PLAYER && random.nextInt(4) == 0) flight.reverse();
            }
            case LOW_HEALTH_STRATEGY -> {
                if (random.nextInt(6) == 0 && getHealth() >= getMaxHealth() * .2F) attack.selectNewBehaviour(random);
                if (enemy != null && attack.attackInProgress != LegacyGuardianAttack.ATTACK_TELEPORT) {
                    // The reference tests the attacker against the dragon, not each candidate.
                    boolean far = distanceToSqr(enemy) >= 70 * 70;
                    flight.escape(random, home, true, point -> far);
                }
            }
            case FIREBOMB -> {
                if (getTarget() == null && atBombPoint(home) || random.nextInt(5) == 0) attack.selectNewBehaviour(random);
                if (enemy != null && visible(enemy)) setTarget(enemy);
                return;
            }
        }
        if (enemy != null && getTarget() == null) setTarget(enemy);
    }

    private void aim(LivingEntity target, boolean stationary) {
        Vec3 delta = target.position().subtract(parts[0].position());
        double horizontal = delta.horizontalDistance();
        if (stationary) {
            double distance = target.position().subtract(position()).horizontalDistance();
            if (distance < 5) horizontal *= -1;
            if (distance > 8) face((float) -Math.toDegrees(Math.atan2(delta.x, target.getZ() - getZ())));
        }
        setXRot((float) -Math.toDegrees(Math.atan2(delta.y, horizontal)));
    }

    private void updateAttack(ServerLevel world, Vec3 home, @Nullable LivingEntity target) {
        boolean stationary = attack.behaviour == Behaviour.FIREBOMB && atBombPoint(home);
        boolean pursuing = attack.behaviour == Behaviour.CHARGING || attack.behaviour == Behaviour.CIRCLE_PLAYER;
        if (stationary) {
            if (target == null || tickCount % 100 == 0 || !visible(target)) {
                target = randomTarget(getBoundingBox().inflate(150), true);
                setTarget(target);
            }
            if (target != null) aim(target, true);
        } else if (attack.nextAttackTimer == 0 && !pursuing && attack.behaviour != Behaviour.FIREBOMB) {
            // The legacy attack selected a temporary target even when flight had no tracked entity.
            if (attack.attackInProgress != LegacyGuardianAttack.ATTACK_TELEPORT)
                target = randomTarget(new AABB(home, home).inflate(100), false);
        }
        double distance = target == null ? Double.POSITIVE_INFINITY : distanceTo(target);
        boolean aiming = false;
        if (!stationary && target != null && attack.nextAttackTimer == 0) {
            boolean starting = attack.attackInProgress == -1;
            if (starting) attack.begin(random);
            if (attack.attackInProgress == LegacyGuardianAttack.ATTACK_TELEPORT) {
                if (starting || enemy() == null) {
                    LivingEntity nearest = candidates().stream().filter(e -> validTarget(e) && distanceToSqr(e) <= 10000)
                            .min(Comparator.comparingDouble(e -> distanceToSqr(e))).orElse(null);
                    if (nearest == null) {
                        attack.attackInProgress = -1;
                        return;
                    }
                    setTarget(nearest);
                }
                aiming = distance > 15;
            } else if (attack.attackInProgress == LegacyGuardianAttack.ATTACK_FIREBALL_CHARGE) {
                if (attack.behaviour == Behaviour.CHARGING && getTarget() != target) setTarget(target);
                aiming = distance > 10;
            }
            if (starting) playSound(SoundEvents.ENDER_DRAGON_GROWL, 3, .85F);
        }
        var shot = attack.tick(random, tickCount, stationary, target != null, distance);
        if (shot != null && target != null) {
            ChaosBolt.fire(world, this, launchPoint(shot.offset()), target, shot.type(), shot.power());
        }
        // Direct charge/teleport volleys set pitch for the next shot. Fixed bombardment aims before firing.
        if (aiming) aim(target, false);
    }

    private void chargeContact(ServerLevel world) {
        if (attack.behaviour != Behaviour.CHARGING || hurtTime != 0) return;
        boolean hit = false;
        for (LivingEntity victim : world.getEntitiesOfClass(LivingEntity.class, parts[0].getBoundingBox().inflate(1), this::validTarget)) {
            float amount = GuardianDamage.chargeAmount(DraconicCompat.chaoticArmor(victim));
            victim.hurt(GuardianDamage.charge(this), amount);
            playSound(SoundEvents.GENERIC_EAT, 3, 1);
            world.sendParticles(ParticleTypes.EXPLOSION, victim.getX(), victim.getY(.5), victim.getZ(), 1, 0, 0, 0, 0);
            hit = true;
        }
        if (hit && random.nextInt(2) == 0) attack.behaviour = Behaviour.GUARDING;
    }

    private void updateIgnition(ServerLevel world, Player owner) {
        if (ignition > 1 || ignition == 1 && tickCount % 20 == 0) ignition--;
        if (ignition > 0) return;
        if (tickCount % 20 == 19) {
            ignition = (attack.behaviour == Behaviour.LOW_HEALTH_STRATEGY ? 1000 : 2000) + random.nextInt(600);
        }
        if (crystalBroken() && tickCount % 10 == 0) {
            ChaosBolt.ignite(world, this, launchPoint(true), crystalCenter(owner));
        }
    }

    private void syncPose(@Nullable LivingEntity target) {
        GuardianPhase pose = switch (attack.behaviour) {
            case CHARGING -> GuardianPhase.CHARGE_PLAYER;
            case CIRCLE_PLAYER -> GuardianPhase.BOMBARD_PLAYER;
            case FIREBOMB -> GuardianPhase.ARIAL_BOMBARD;
            case LOW_HEALTH_STRATEGY -> GuardianPhase.COVER_FIRE;
            default -> GuardianPhase.START;
        };
        if (phase() != pose) enter(pose);
        focus(target);
    }

    @Override public void aiStep() {
        super.aiStep();
        if (level() instanceof ServerLevel world) {
            if (isAlive() && shield.respawn(world.getGameTime())) entityData.set(BROKEN, false);
            followCrystal(world);
            if (isAlive()) serverFlight(world);
            DraconicCompat.syncBar(bar, this, crystalActive());
        }
        if (body != null) locateParts();
    }

    private void serverFlight(ServerLevel world) {
        updateShield();
        Player owner = getOwner();
        if (owner == null || !owner.isAlive() || owner.isSpectator() || !combatReady()) {
            if (phase() != GuardianPhase.IDLE) {
                order++;
                resetFlight();
                enter(GuardianPhase.IDLE);
            }
            obstructed(false);
            setDeltaMovement(Vec3.ZERO);
            return;
        }
        if (hold > 0) {
            hold--;
            setDeltaMovement(Vec3.ZERO);
            return;
        }
        checkDragonWalls(world, true);
        Vec3 home = home(owner);
        LivingEntity target = enemy();
        if (target == null) {
            target = nearestHostile();
            setTarget(target);
        }
        updateBehaviour(home, target);
        updateIgnition(world, owner);
        updateAttack(world, home, target);
        target = enemy();
        boolean chase = attack.behaviour == Behaviour.CHARGING || attack.behaviour == Behaviour.CIRCLE_PLAYER
                || attack.attackInProgress == LegacyGuardianAttack.ATTACK_TELEPORT;
        GuardianFlight.Step step = flight.fly(random, home, position(), getYRot(), attack.behaviour,
                chase && target != null ? target.position() : null, horizontalCollision || verticalCollision,
                world.getMinBuildHeight(), ceiling());
        face(step.yaw());
        setDeltaMovement(step.motion());
        chargeContact(world);
        syncPose(target);
    }

    @Override public void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        tag.putInt("ChaosDataVersion", 4);
        shield.save(tag);
        tag.putInt("ChaosCooldown", Math.max(0, attack.nextAttackTimer));
        tag.putInt("ChaosIgnition", ignition);
    }

    @Override public void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        shield.load(tag, capacity(), level().getGameTime());
        entityData.set(BROKEN, shield.broken());
        removeCrystal();
        unlinkCrystal();
        if (getAttributeBaseValue(Attributes.FOLLOW_RANGE) == 96) getAttribute(Attributes.FOLLOW_RANGE).setBaseValue(200);
        initialized = true;
        syncShield();
        resetFlight();
        if (tag.getInt("ChaosDataVersion") >= 4) {
            attack.nextAttackTimer = Math.clamp(tag.getInt("ChaosCooldown"), 0, 259);
            ignition = Math.clamp(tag.getInt("ChaosIgnition"), 0, 2599);
        }
        hold = 0;
        action(0);
        variant(GuardianPhase.IDLE.ordinal());
        entityData.set(START, level().getGameTime());
        setDeltaMovement(Vec3.ZERO);
    }
}
