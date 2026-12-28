package io.github.mcdia1.engender.entity.tier5;

import io.github.mcdia1.engender.compat.LegacyUuid;
import io.github.mcdia1.engender.entity.base.MultipartBoss;
import io.github.mcdia1.engender.entity.effect.EffectRay;
import io.github.mcdia1.engender.entity.effect.FriendlyCloud;
import io.github.mcdia1.engender.entity.projectile.GuidedShot;
import io.github.mcdia1.engender.music.BossTheme;
import io.github.mcdia1.engender.registry.EngenderProjectiles;
import java.util.Arrays;
import java.util.HashSet;
import java.util.Set;
import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageTypes;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.ExperienceOrb;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.MoverType;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.AbstractArrow;
import net.minecraft.world.entity.projectile.DragonFireball;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.GameRules;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/** This is a friendly mob. Its flight origin and death lifecycle never belong to a vanilla dragon fight. */
public final class EntityEnderDragon extends MultipartBoss {
    private static final EntityDataAccessor<Integer> DRAGON_ID =
            SynchedEntityData.defineId(EntityEnderDragon.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Boolean> CRYSTAL =
            SynchedEntityData.defineId(EntityEnderDragon.class, EntityDataSerializers.BOOLEAN);

    @Override protected void defineSynchedData(SynchedEntityData.Builder builder) {
        super.defineSynchedData(builder);
        builder.define(DRAGON_ID, 0);
        builder.define(CRYSTAL, false);
    }

    private final float[] yawTrail = new float[64];
    private final double[] heightTrail = new double[64];
    private int cursor = -1;
    public int dragonId() { return entityData.get(DRAGON_ID); }
    public boolean carriesCrystal() { return entityData.get(CRYSTAL); }
    private Vec3 roost;
    private Vec3 perch;
    private UUID breathCloud;
    private UUID resumeTarget;
    private int phaseTime, breaths, aimTicks, ramEnd, deathFlight;
    private float sittingDamage;
    private double orbit;
    private boolean clockwise, finale, supportOwner;
    private int paidWave;

    public boolean jawsOpen() {
        return phase() == DragonPhase.BREATH || phase() == DragonPhase.ROAR || phase() == DragonPhase.RAM;
    }

    private DragonPhase phase() { return DragonPhase.read(variant()); }

    private void enter(DragonPhase next) {
        if (phase() == next) return;
        if (breathCloud != null && level() instanceof ServerLevel world
                && world.getEntity(breathCloud) instanceof FriendlyCloud cloud && cloud.belongsTo(this)) cloud.discard();
        breathCloud = null;
        supportOwner = false;
        if (next != DragonPhase.HOVER) perch = null;
        if (!next.stationary()) sittingDamage = 0;
        phaseTime = aimTicks = ramEnd = 0;
        resumeTarget = null;
        variant(next.id);
        if (next == DragonPhase.BREATH) breaths++;
        if (next == DragonPhase.ROAR) playSound(SoundEvents.ENDER_DRAGON_GROWL, 2, 1);
        if (next == DragonPhase.DYING) {
            setDeltaMovement(Vec3.ZERO);
            setNoGravity(true);
        }
    }

    public void recall() {
        if (!level().isClientSide() && isAlive()) enter(DragonPhase.APPROACH);
    }

    private void updateFlight(ServerLevel world, LivingEntity target) {
        ++phaseTime;
        Vec3 anchor = home();
        Player owner = getOwner();
        if (owner != null && phase() == DragonPhase.CIRCLE) {
            if (owner.isCrouching() && random.nextInt(100) == 0) {
                recall();
                return;
            }
            if ((owner.getHealth() <= 6 || owner.getMainHandItem().is(Items.GLASS_BOTTLE)) && random.nextInt(20) == 0) {
                enter(DragonPhase.STRAFE);
                supportOwner = true;
                return;
            }
        }
        if (target != null && target.hasLineOfSight(this)) {
            Vec3 muzzle = parts[0].position();
            if (random.nextInt(120) == 0) {
                if (isPolymorphed() && random.nextBoolean()) {
                    for (int i = 0; i < (isHero() ? 36 : 18); i++)
                        GuidedShot.cast(world, this, target, false, muzzle.add(0, .25, 0));
                } else EffectRay.cast(EngenderProjectiles.LIGHTNING.get(), this, target, muzzle.add(0, .25, 0));
            }
            if (random.nextInt(120) == 0) {
                if (isPolymorphed() && random.nextBoolean()) GuidedShot.cast(world, this, target, true, muzzle.add(0, .5, 0));
                else fire(world, muzzle.add(0, .5, 0), target);
            }
        }
        if (target != null && isHero() && getSpecialAttackTimer() == 0) {
            setSpecialAttackTimer(2000);
            playSound(SoundEvents.ENDER_DRAGON_GROWL, 5, 1);
        }
        if (isHero() && getSpecialAttackTimer() > 1995) {
            for (LivingEntity victim : enemies(256)) {
                Vec3 launch = position().add(random.nextDouble() * 32 - 16, 48 + random.nextDouble() * 32, random.nextDouble() * 32 - 16);
                fire(world, launch, victim);
            }
        }
        switch (phase()) {
            case CIRCLE -> {
                if (phaseTime % 80 == 0 && random.nextInt(8) == 0) clockwise = !clockwise;
                orbit += clockwise ? .034 : -.034;
                Vec3 center = target == null ? anchor : target.position();
                steer(center.add(Math.cos(orbit) * 28, 14 + 4 * Math.sin(orbit * 2), Math.sin(orbit) * 28), 1.2);
                if (phaseTime % 60 == 0) {
                    if (distanceToSqr(anchor) > 25500 || random.nextInt(5) == 0) enter(DragonPhase.APPROACH);
                    else if (target != null && random.nextBoolean()) enter(DragonPhase.RAM);
                    else if (target != null && random.nextInt(3) == 0) enter(DragonPhase.STRAFE);
                }
            }
            case APPROACH -> {
                Vec3 waypoint = anchor.add(0, 10, 0);
                steer(waypoint, 1.5);
                if (distanceToSqr(waypoint) < 10) enter(DragonPhase.LAND);
            }
            case LAND -> {
                steer(anchor, .65);
                if (distanceToSqr(anchor) < 9) {
                    breaths = 0;
                    enter(DragonPhase.SCAN);
                }
            }
            case TAKEOFF -> {
                steer(anchor.add(Vec3.directionFromRotation(0, getYRot()).scale(16)).add(0, 14, 0), 1.2);
                if (distanceToSqr(anchor) > 100 || phaseTime > 80) enter(DragonPhase.CIRCLE);
            }
            case SCAN, ROAR, BREATH -> {
                flyTo(anchor, .8, .6);
                if (target != null) {
                    Vec3 d = target.position().subtract(position());
                    setYRot(Mth.approachDegrees(getYRot(), (float)Math.toDegrees(Math.atan2(-d.x, d.z)), 10));
                    yBodyRot = yHeadRot = getYRot();
                }
                if (phase() == DragonPhase.SCAN) {
                    if (target != null && phaseTime > 30 && (distanceToSqr(target) < 1024
                            || getOwner() != null && getOwner().getMainHandItem().is(Items.GLASS_BOTTLE))) enter(DragonPhase.ROAR);
                    else if (phaseTime >= 200) enter(target == null ? DragonPhase.TAKEOFF : DragonPhase.RAM);
                } else if (phase() == DragonPhase.ROAR) {
                    if (phaseTime >= 40) enter(DragonPhase.BREATH);
                } else {
                    if (phaseTime == 20 && breathCloud == null) breathe(world);
                    if (phaseTime >= 200) enter(breaths >= 4 ? DragonPhase.TAKEOFF : DragonPhase.SCAN);
                }
            }
            case RAM -> {
                if (target == null || phaseTime > 200) {
                    enter(DragonPhase.CIRCLE);
                    return;
                }
                if (ramEnd > 0) {
                    if (++ramEnd >= 10) enter(DragonPhase.CIRCLE);
                } else {
                    steer(target.getEyePosition(), 2.6);
                    double d = distanceToSqr(target);
                    if (d < 10 || d > 25500) ramEnd = 1;
                }
            }
            case STRAFE -> {
                if (supportOwner) target = owner;
                if (target == null || phaseTime > 200) {
                    enter(DragonPhase.CIRCLE);
                    return;
                }
                steer(target.getEyePosition().add(0, 5, 0), 1.3);
                Vec3 delta = target.position().subtract(position()).multiply(1, 0, 1).normalize();
                if (distanceToSqr(target) < 4096 && hasLineOfSight(target)) aimTicks++;
                else aimTicks = Math.max(0, aimTicks - 1);
                if (aimTicks >= 5 && delta.dot(Vec3.directionFromRotation(0, getYRot())) > Math.cos(Math.toRadians(10))) {
                    fire(world, parts[0].getBoundingBox().getCenter(), target);
                    enter(DragonPhase.CIRCLE);
                }
            }
            case HOVER -> {
                if (perch == null) perch = position();
                flyTo(perch, 1, .65);
            }
            // A revived or edited save must not re-enter death rewards.
            case DYING -> enter(DragonPhase.CIRCLE);
        }
    }

    private void breathe(ServerLevel world) {
        Vec3 end = parts[0].getBoundingBox().getCenter().add(Vec3.directionFromRotation(0, getYRot()).scale(2.5));
        BlockPos pos = BlockPos.containing(end);
        if (!world.hasChunkAt(pos)) return;
        while (pos.getY() > world.getMinBuildHeight() && world.isEmptyBlock(pos)) pos = pos.below();
        if (world.isEmptyBlock(pos)) return;
        FriendlyCloud cloud = FriendlyCloud.spawn(world, this, Vec3.atBottomCenterOf(pos.above()),
                FriendlyCloud.Kind.BREATH, 1, 80, 5F / 80, new MobEffectInstance(MobEffects.HARM, 1));
        breathCloud = cloud.getUUID();
    }

    private void fire(ServerLevel world, Vec3 start, LivingEntity target) {
        Vec3 aim = target.getBoundingBox().getCenter().subtract(start);
        boolean support = supportOwner && isOwner(target) && target.isAlive() && !target.isSpectator();
        if ((!support && !validTarget(target)) || aim.lengthSqr() < 1e-6 || !world.hasChunkAt(BlockPos.containing(start))) return;
        DragonFireball shot = new DragonFireball(world, this, aim.normalize());
        shot.setPos(start);
        shot.getPersistentData().putBoolean("ageofminecraft:dragon", true);
        world.levelEvent(1016, blockPosition(), 0);
        world.addFreshEntity(shot);
    }

    public void impact(ServerLevel world, DragonFireball ball, Vec3 point, LivingEntity hit) {
        if (validTarget(hit)) {
            ball.getPersistentData().putUUID("ageofminecraft:direct", hit.getUUID());
            hit.hurt(damageSources().mobAttack(this), (float)getAttributeBaseValue(Attributes.ATTACK_DAMAGE));
        } else if (hit != null && isAlliedTo(hit)) {
            hit.addEffect(new MobEffectInstance(MobEffects.REGENERATION, 400, 3));
            hit.addEffect(new MobEffectInstance(MobEffects.DAMAGE_RESISTANCE, 6000));
            hit.addEffect(new MobEffectInstance(MobEffects.FIRE_RESISTANCE, 6000));
            hit.addEffect(new MobEffectInstance(MobEffects.ABSORPTION, 2400, 3));
        }
        int duration = 100 + random.nextInt(100);
        FriendlyCloud.spawn(world, this, point, FriendlyCloud.Kind.BREATH, 1, duration, 2F / duration,
                new MobEffectInstance(MobEffects.HARM, 1, 3), new MobEffectInstance(MobEffects.WITHER, 100, 2),
                new MobEffectInstance(MobEffects.GLOWING, 400), new MobEffectInstance(MobEffects.HUNGER, 200),
                new MobEffectInstance(MobEffects.DIG_SLOWDOWN, 600), new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 600),
                new MobEffectInstance(MobEffects.HEAL, 1, 3), new MobEffectInstance(MobEffects.REGENERATION, 200, 9),
                new MobEffectInstance(MobEffects.MOVEMENT_SPEED, 2000, 1), new MobEffectInstance(MobEffects.DAMAGE_BOOST, 2000, 1),
                new MobEffectInstance(MobEffects.DIG_SPEED, 2000, 3), new MobEffectInstance(MobEffects.FIRE_RESISTANCE, 2000),
                new MobEffectInstance(MobEffects.REGENERATION, 600, 3), new MobEffectInstance(MobEffects.DAMAGE_RESISTANCE, 2000),
                new MobEffectInstance(MobEffects.ABSORPTION, 2000, 4));
        world.levelEvent(2006, BlockPos.containing(point), 0);
        world.explode(ball, point.x, point.y + 1, point.z, 7, Level.ExplosionInteraction.NONE);
    }

    public EntityEnderDragon(EntityType<? extends EntityEnderDragon> type, Level level) {
        super(type, level, 500, 1, 2.5F, 2.5F, 2.5F, 2.5F, 5, 3.5F, 2, 2, 2, 2, 2, 2, 4, 3, 4, 3);
        noPhysics = true;
        noCulling = true;
    }

    @Override protected BossTheme music(Player listener) { return BossTheme.DRAGON; }
    @Override public boolean fireImmune() { return true; }
    @Override protected int bodySlot() { return 2; }
    @Override protected boolean canRide(Player rider) { return getOwnerUUID() != null && isAlliedTo(rider) && !isBaby(); }
    @Override protected float getRiddenSpeed(Player player) { return 1.5F; }

    @Override protected boolean canAddPassenger(Entity rider) {
        return rider instanceof Player player && canRide(player) && getPassengers().size() < 5;
    }

    @Override public Vec3 getPassengerRidingPosition(Entity rider) {
        int seat = getPassengers().indexOf(rider);
        if (cursor < 0 || seat < 0 || seat >= 5) return super.getPassengerRidingPosition(rider);
        // Pilot on the neck, two seats along the spine, then one on each of the first two tail segments.
        boolean spine = seat == 1 || seat == 2;
        BossPart anchor = parts[spine ? 2 : seat == 0 ? 1 : seat];
        // FriendlyDragonRenderer centres each bone on its hit volume. The dorsal scales of
        // ModelLayers.ENDER_DRAGON reach 18px above the body centre and 9px above a neck/tail bone.
        Vec3 top = anchor.getBoundingBox().getCenter().add(0, (spine ? 18 : 9) * getFittness() / 16, 0);
        if (!spine) return top;
        return top.add(Vec3.directionFromRotation(0, getYRot()).scale((seat == 1 ? 1 : -1) * getFittness()));
    }

    @Override protected InteractionResult mobInteract(Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        if (isAlive() && isAlliedTo(player)) {
            if (stack.is(Items.ENDER_EYE) && !isVehicle()) {
                if (!level().isClientSide()) {
                    if (phase() == DragonPhase.HOVER) enter(DragonPhase.CIRCLE);
                    else {
                        perch = position();
                        enter(DragonPhase.HOVER);
                    }
                }
                return InteractionResult.sidedSuccess(level().isClientSide());
            }
            if (stack.is(Items.END_CRYSTAL) && !carriesCrystal()) {
                if (!level().isClientSide()) {
                    entityData.set(CRYSTAL, true);
                    stack.consume(1, player);
                    level().levelEvent(3000, blockPosition(), 0);
                }
                return InteractionResult.sidedSuccess(level().isClientSide());
            }
        }
        return super.mobInteract(player, hand);
    }

    private void locateParts() {
        if (cursor < 0 || Math.abs(heightTrail[cursor] - getY()) > 32) {
            Arrays.fill(yawTrail, getYRot());
            Arrays.fill(heightTrail, getY());
        }
        cursor = (cursor + 1) & 63;
        yawTrail[cursor] = getYRot();
        heightTrail[cursor] = getY();
        double slope = Math.sin(Math.toRadians((heightTrail[(cursor - 5) & 63] - heightTrail[(cursor - 10) & 63]) * 10));
        double scale = getFittness(), beat = tickCount * .3;
        Vec3 forward = Vec3.directionFromRotation(0, getYRot());
        Vec3 across = new Vec3(forward.z, 0, -forward.x);
        Vec3 base = position();
        place(0, base.add(forward.scale(6 * scale)).add(0, (1 + 4 * slope - Math.sin(beat) * .1) * scale, 0));
        place(1, base.add(forward.scale(3.5 * scale)).add(0, (1 + 2 * slope - Math.sin(beat + 1) * .1) * scale, 0));
        place(2, base.add(0, -Math.sin(beat - .5) * .1 * scale, 0));
        for (int i = 0; i < 3; i++) {
            Vec3 trail = Vec3.directionFromRotation(0, yawTrail[(cursor - 12 - i * 2) & 63]);
            Vec3 offset = forward.scale(-1.5).add(trail.scale(-2 * (i + 1)));
            place(3 + i, base.add(offset.add(0, 1.5 - slope * (2 + i) - .2 * (i + 1) * Math.sin(beat + i), 0).scale(scale)));
        }
        for (int i = 0; i < 2; i++)
            place(6 + i, base.add(across.scale((i == 0 ? 4.5 : -4.5) * scale)).add(0, (1 + 3 * Math.sin(beat)) * scale, 0));
    }

    private void collide(ServerLevel world) {
        Set<LivingEntity> moved = new HashSet<>(), bitten = new HashSet<>();
        for (int i = 0; i < parts.length; i++) {
            boolean wing = i >= 6;
            AABB box = parts[i].getBoundingBox();
            AABB reach = wing ? box.inflate(4).move(0, -2, 0) : box.inflate(1);
            for (LivingEntity hit : world.getEntitiesOfClass(LivingEntity.class, reach, this::validTarget)) {
                if (!moved.add(hit)) continue;
                Vec3 d = hit.position().subtract(box.getCenter());
                double k = (wing ? 32 : 4) / Math.max(1, d.horizontalDistanceSqr());
                hit.push(d.x * k, wing ? 1.5 : .75, d.z * k);
                if (wing) hit.hurt(damageSources().flyIntoWall(), 4);
            }
            if (i < 2 && tickCount % 10 == 0) {
                for (LivingEntity hit : world.getEntitiesOfClass(LivingEntity.class, box.inflate(3 - i), this::validTarget))
                    if (bitten.add(hit)) doHurtTarget(hit);
            }
        }
        if (!moved.isEmpty()) setDeltaMovement(getDeltaMovement().scale(.8));
    }

    private void steer(Vec3 goal, double speed) {
        Vec3 diff = goal.subtract(position());
        if (diff.horizontalDistanceSqr() > .01) {
            float yaw = (float)Math.toDegrees(Math.atan2(-diff.x, diff.z));
            setYRot(Mth.approachDegrees(getYRot(), yaw, 12));
            yBodyRot = yHeadRot = getYRot();
        }
        setXRot((float)-Math.toDegrees(Math.atan2(diff.y, Math.max(1, diff.horizontalDistance()))));
        if (!level().hasChunkAt(BlockPos.containing(position().add(diff.normalize().scale(speed * 2))))) {
            setDeltaMovement(Vec3.ZERO);
            return;
        }
        flyTo(goal, speed, .35);
    }

    private Vec3 home() {
        Player owner = getOwner();
        if (owner != null && owner.level() == level()) return owner.position().add(0, 4, 0);
        return roost == null ? position() : roost;
    }

    @Override public void aiStep() {
        super.aiStep();
        locateParts();
        if (level().isClientSide() && phase() == DragonPhase.BREATH && isAlive()) {
            Vec3 start = parts[0].getBoundingBox().getCenter();
            Vec3 d = Vec3.directionFromRotation(0, getYRot());
            level().addParticle(ParticleTypes.DRAGON_BREATH, start.x, start.y, start.z, d.x * .2, -.3, d.z * .2);
        }
        if (!(level() instanceof ServerLevel world) || !isAlive()) return;
        getNavigation().stop();
        if (roost == null) roost = position();
        if (dragonId() == 0 && tickCount % 20 == 0) heal(1);
        if (carriesCrystal() && tickCount % 5 == 0) heal(1);
        for (Entity passenger : getPassengers()) {
            if (passenger instanceof Player player && !canRide(player)) player.stopRiding();
        }
        if (getControllingPassenger() instanceof Player) {
            if (phase() != DragonPhase.CIRCLE) enter(DragonPhase.CIRCLE);
        } else if (combatReady()) {
            if (resumeTarget != null) {
                if (world.getEntity(resumeTarget) instanceof LivingEntity saved && validTarget(saved)) setTarget(saved);
                else if (phase() == DragonPhase.RAM || phase() == DragonPhase.STRAFE) enter(DragonPhase.CIRCLE);
                resumeTarget = null;
            }
            LivingEntity target = enemy();
            focus(target);
            updateFlight(world, target);
        } else {
            focus(null);
            setDeltaMovement(Vec3.ZERO);
        }
        if (combatReady()) collide(world);
    }

    @Override protected float partDamage(int slot, DamageSource source, float damage) {
        if (dragonId() == 3 || source.is(DamageTypes.WITHER) || source.is(DamageTypes.IN_WALL)
                || source.is(DamageTypes.DROWN) || source.is(DamageTypes.CACTUS)) return 0;
        if (phase() == DragonPhase.LAND && source.getDirectEntity() instanceof AbstractArrow arrow) {
            arrow.igniteForSeconds(1);
            return 0;
        }
        if (slot != 0) damage = damage / 5 + Math.min(damage, 1);
        return damage < .01F ? 0 : Math.min(damage, 50);
    }

    @Override protected void afterPartHit(DamageSource source, float lost) {
        if (phase().stationary()) sittingDamage += lost;
        if (source.getEntity() instanceof LivingEntity attacker && validTarget(attacker)) {
            setTarget(attacker);
            if (sittingDamage > 50) enter(random.nextBoolean() ? DragonPhase.RAM : DragonPhase.STRAFE);
            else if (!phase().stationary() && random.nextBoolean()) enter(DragonPhase.RAM);
        }
    }

    @Override public void die(DamageSource source) {
        super.die(source);
        if (dead && !isRemoved()) enter(DragonPhase.DYING);
    }

    @Override protected int experienceTick() { return 200; }
    @Override protected int corpseDuration() { return 200; }
    @Override protected int getBaseExperienceReward() { return 2000; }

    @Override protected void tickDeath() {
        setNoGravity(true);
        setDeltaMovement(Vec3.ZERO);
        locateParts();
        if (level() instanceof ServerLevel world) {
            enter(DragonPhase.DYING);
            Vec3 delta = home().subtract(position());
            if (deathTime == 0 && delta.horizontalDistanceSqr() > 1 && delta.lengthSqr() <= 25500
                    && deathFlight++ < 220 && world.hasChunkAt(BlockPos.containing(position().add(delta.normalize())))) {
                move(MoverType.SELF, delta.normalize().scale(.75));
                return;
            }
            if (deathTime == 0) world.levelEvent(1028, blockPosition(), 0);
            move(MoverType.SELF, new Vec3(0, .1, 0));
            setYRot(getYRot() + 10);
            if (deathTime >= 180) world.sendParticles(ParticleTypes.EXPLOSION_EMITTER, getX(), getY() + 2, getZ(), 1, 3, 2, 3, 0);
            boolean loot = shouldDropLoot() && world.getGameRules().getBoolean(GameRules.RULE_DOMOBLOOT);
            if (deathTime > 150 && deathTime % 5 == 0 && deathTime > paidWave) {
                paidWave = deathTime;
                if (loot) ExperienceOrb.award(world, position().add(0, 8, 0), 1000);
            }
            if (deathTime == 199 && !finale) {
                finale = true;
                if (loot) {
                    spawnAtLocation(Items.DRAGON_HEAD, 4);
                    spawnAtLocation(Items.ELYTRA, 4);
                }
            }
        }
        super.tickDeath();
    }

    @Override public void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        tag.putBoolean("CarryingCrystal", carriesCrystal());
        tag.putInt("ID", dragonId());
        tag.putInt("DragonPhase", phase().id);
        tag.putInt("PhaseTime", phaseTime);
        tag.putInt("Breaths", breaths);
        tag.putInt("Aim", aimTicks);
        tag.putInt("RamExit", ramEnd);
        tag.putFloat("SittingDamage", sittingDamage);
        tag.putDouble("Orbit", orbit);
        tag.putBoolean("Clockwise", clockwise);
        tag.putBoolean("SupportOwner", supportOwner);
        tag.putInt("DeathFlight", deathFlight);
        tag.putBoolean("DragonFinale", finale);
        tag.putInt("PaidWave", paidWave);
        if (roost != null) tag.putLong("Roost", BlockPos.containing(roost).asLong());
        if (perch != null) tag.putLong("Perch", BlockPos.containing(perch).asLong());
        if (breathCloud != null) tag.putUUID("BreathCloud", breathCloud);
        LivingEntity active = enemy();
        UUID target = supportOwner || active == null ? resumeTarget : active.getUUID();
        if (target != null) tag.putUUID("FlightTarget", target);
    }

    @Override public void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        entityData.set(CRYSTAL, tag.getBoolean("CarryingCrystal"));
        entityData.set(DRAGON_ID, tag.getInt("ID"));
        cursor = -1;
        DragonPhase saved = DragonPhase.read(tag.getInt("DragonPhase"));
        variant(dead ? DragonPhase.DYING.id : saved == DragonPhase.DYING ? 0 : saved.id);
        phaseTime = Math.max(0, tag.getInt("PhaseTime"));
        breaths = Math.clamp(tag.getInt("Breaths"), 0, 4);
        aimTicks = Math.clamp(tag.getInt("Aim"), 0, 200);
        ramEnd = Math.clamp(tag.getInt("RamExit"), 0, 10);
        sittingDamage = tag.getFloat("SittingDamage");
        orbit = tag.getDouble("Orbit");
        clockwise = tag.getBoolean("Clockwise");
        supportOwner = phase() == DragonPhase.STRAFE && tag.getBoolean("SupportOwner");
        deathFlight = tag.getInt("DeathFlight");
        boolean legacyCorpse = dead && tag.getInt("EngenderDataVersion") < 1;
        finale = legacyCorpse || tag.getBoolean("DragonFinale");
        paidWave = legacyCorpse ? 200 : tag.getInt("PaidWave");
        roost = tag.contains("Roost") ? Vec3.atBottomCenterOf(BlockPos.of(tag.getLong("Roost"))) : null;
        perch = tag.contains("Perch") ? Vec3.atBottomCenterOf(BlockPos.of(tag.getLong("Perch"))) : null;
        breathCloud = LegacyUuid.read(tag, "BreathCloud");
        resumeTarget = LegacyUuid.read(tag, "FlightTarget");
    }
}
