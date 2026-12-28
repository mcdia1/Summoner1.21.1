package io.github.mcdia1.engender.entity.tier5;

import io.github.mcdia1.engender.entity.ai.FollowLeaderGoal;
import io.github.mcdia1.engender.entity.base.EntityFriendlyCreature;
import io.github.mcdia1.engender.compat.draconicevolution.DraconicCompat;
import io.github.mcdia1.engender.entity.base.MultipartBoss;
import io.github.mcdia1.engender.entity.effect.FriendlyCloud;
import io.github.mcdia1.engender.entity.projectile.GuidedShot;
import io.github.mcdia1.engender.music.BossTheme;
import io.github.mcdia1.engender.registry.EngenderAttributes;
import io.github.mcdia1.engender.registry.EngenderSounds;
import io.github.mcdia1.engender.registry.FriendlyEntities;
import java.util.Arrays;
import java.util.List;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.util.Mth;
import net.minecraft.world.Difficulty;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageTypes;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntityDimensions;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.Pose;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.WitherSkull;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.common.Tags;

public final class EntityWither extends MultipartBoss {
    private static final EntityDataAccessor<Integer> HOVER =
            SynchedEntityData.defineId(EntityWither.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Boolean> SPAWNED_SKELETONS =
            SynchedEntityData.defineId(EntityWither.class, EntityDataSerializers.BOOLEAN);

    private static final EntityDataAccessor<Integer> RIGHT = SynchedEntityData.defineId(EntityWither.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Integer> LEFT = SynchedEntityData.defineId(EntityWither.class, EntityDataSerializers.INT);
    private final int[] delay = new int[3], idle = new int[3];
    public int hoverTicks() { return entityData.get(HOVER); }
    private double hoverX, hoverZ;
    public boolean hasSpawnedSkeletons() { return entityData.get(SPAWNED_SKELETONS); }
    private boolean compact;

    public EntityWither(EntityType<? extends EntityWither> type, Level world) {
        super(type, world, 500, 3, 1, 1, .75F, .75F, .75F, .75F, .4F, 1.6F,
                .4F, .6F, .5F, .8F, .5F, .8F, .4F, .4F, .4F, .4F);
    }

    @Override protected void registerGoals() {
        super.registerGoals();
        goalSelector.addGoal(1, new FollowLeaderGoal(this, 4, 100, 16));
    }

    @Override protected boolean canRide(Player player) {
        return variant() == 0 && !isBaby() && getOwnerUUID() != null && isAlliedTo(player);
    }

    @Override protected float getRiddenSpeed(Player player) { return .9F; }

    @Override public Vec3 getPassengerRidingPosition(Entity rider) {
        return modelPoint(0, -4, 0);
    }

    @Override protected BossTheme music(Player listener) { return BossTheme.wither(isAlliedTo(listener)); }
    @Override public boolean fireImmune() { return true; }
    @Override protected void defineSynchedData(SynchedEntityData.Builder builder) {
        super.defineSynchedData(builder);
        builder.define(HOVER, 0);
        builder.define(SPAWNED_SKELETONS, false);
        builder.define(RIGHT, -1);
        builder.define(LEFT, -1);
    }

    public void charge() {
        variant(220);
        setHealth(getMaxHealth() / 3);
        clearHeads();
    }

    @Override protected EntityDimensions getDefaultDimensions(Pose pose) {
        EntityDimensions normal = super.getDefaultDimensions(pose);
        return compact ? normal.scale(1, 2.3F / 3.3F) : normal;
    }

    public boolean armored() {
        return getHealth() <= getMaxHealth() / 2 || getFakeHealth() > 0 && getFakeHealth() <= getMaxHealth();
    }
    public int headTarget(int head) { return head == 0 ? focusId() : entityData.get(head == 1 ? RIGHT : LEFT); }

    private void clearHeads() {
        focus(null);
        entityData.set(RIGHT, -1);
        entityData.set(LEFT, -1);
    }

    @Override public AABB getBoundingBoxForCulling() {
        return getBoundingBox().inflate(2 * getFittness());
    }

    public float skullScale() { return 2 - Math.clamp(variant(), 0, 220) / 440F; }

    public float modelScale() {
        return skullScale() * getFittness() * (isHero() ? 1.05F : 1);
    }

    public boolean compactPose() {
        return isShiftKeyDown() || action() < 180 && action() > 100;
    }

    public float ribPitch(float age) {
        return compactPose() ? (.35F + .025F * Mth.cos(age * .25F)) * Mth.PI
                : (.065F + .05F * Mth.cos(age * .1F)) * Mth.PI;
    }

    public float tailPitch(float age) {
        return compactPose() ? (.7F + .1F * Mth.cos(age * .25F)) * Mth.PI
                : (.265F + .1F * Mth.cos(age * .1F)) * Mth.PI;
    }

    // Convert ModelLayers.WITHER pixels to world space around the same pivot as the renderer.
    private Vec3 modelPoint(double x, double y, double z) {
        return position().add(new Vec3(x, 24 - y, -z).scale(modelScale() / 16).yRot(-yBodyRot * Mth.DEG_TO_RAD));
    }

    private Vec3 skullCenter(int slot) {
        return slot == 0 ? modelPoint(0, 0, 0) : modelPoint(slot == 1 ? -9 : 9, 3, -1);
    }

    private void positionParts() {
        for (int i = 0; i < 3; i++) placeCentered(i, skullCenter(i));
        // The 10px spine and 6px tail rotate around their top edges. Include the
        // half-depth of each bone when converting its local centre to a hit volume.
        float rib = ribPitch(tickCount), tail = tailPitch(tickCount);
        double y = 6.9 + 5 * Mth.cos(rib) - 1.5 * Mth.sin(rib);
        double z = -.5 + 5 * Mth.sin(rib) + 1.5 * Mth.cos(rib);
        placeCentered(3, modelPoint(-.5, y, z));
        placeCentered(4, modelPoint(-.5, 6.9 + 10 * Mth.cos(rib) + 3 * Mth.cos(tail) - 1.5 * Mth.sin(tail),
                -.5 + 10 * Mth.sin(rib) + 3 * Mth.sin(tail) + 1.5 * Mth.cos(tail)));
        for (int i = 0; i < 2; i++) {
            int side = i == 0 ? -1 : 1;
            placeCentered(5 + i, modelPoint(-.5 + 3.5 * side, y, z));
            placeCentered(7 + i, modelPoint(4 * side, 5.4, 1));
        }
    }

    @Override public void onAddedToLevel() {
        super.onAddedToLevel();
        positionParts();
    }

    @Override public void tick() {
        super.tick();
        if (isRemoved()) return;
        // LivingEntity finishes turning the torso after aiStep.
        positionParts();
        if (isAlive() && level().isClientSide()) {
            for (int i = 0; i < 3; i++) {
                Vec3 p = parts[i].getBoundingBox().getCenter();
                level().addParticle(variant() > 0 || armored() ? ParticleTypes.SOUL_FIRE_FLAME
                        : ParticleTypes.SMOKE, p.x, p.y, p.z, 0, .04, 0);
            }
        }
    }

    private boolean visible(LivingEntity target) {
        return validTarget(target) && distanceToSqr(target) <= 2000 && hasLineOfSight(target);
    }

    private void sideHead(ServerLevel world, int slot, EntityDataAccessor<Integer> key) {
        LivingEntity target = world.getEntity(headTarget(slot)) instanceof LivingEntity living && visible(living) ? living : null;
        if (target == null) entityData.set(key, -1);
        if (delay[slot] > 0) return;
        if (target != null) {
            shoot(world, slot, target);
            idle[slot] = 0;
            boolean fast = moraleTicks() > 200;
            int dex = (int)(getAttributeBaseValue(EngenderAttributes.DEXTERITY) * (fast ? .1 : .2));
            delay[slot] = Math.max(1, (fast ? 20 + random.nextInt(10) : 40 + random.nextInt(20)) - dex);
            return;
        }
        delay[slot] = 20 + random.nextInt(20);
        List<LivingEntity> options = enemies(32);
        options.removeIf(e -> !visible(e));
        if (!options.isEmpty()) entityData.set(key, options.get(random.nextInt(options.size())).getId());
        else if (world.getDifficulty() == Difficulty.HARD && idle[slot]++ > 15) {
            idle[slot] = 0;
            skull(world, slot, position().add(random.nextDouble() * 20 - 10, random.nextDouble() * 10 - 5,
                    random.nextDouble() * 20 - 10), true);
        }
    }

    private void shoot(ServerLevel world, int slot, LivingEntity victim) {
        if (!visible(victim)) return;
        if (isPolymorphed() && random.nextBoolean()) GuidedShot.cast(world, this, victim, true, skullCenter(slot));
        else skull(world, slot, victim.getBoundingBox().getCenter(), slot == 0 && !victim.hasLineOfSight(this));
    }

    private void skull(ServerLevel world, int slot, Vec3 point, boolean dangerous) {
        Vec3 start = skullCenter(slot);
        Vec3 direction = point.subtract(start);
        if (direction.lengthSqr() < 1e-6) return;
        WitherSkull skull = new WitherSkull(world, this, direction.normalize());
        skull.setDangerous(dangerous);
        skull.getPersistentData().putBoolean("ageofminecraft:wither", true);
        skull.setPos(start);
        world.levelEvent(1024, blockPosition(), 0);
        world.addFreshEntity(skull);
    }

    public void skullImpact(ServerLevel world, WitherSkull skull, Vec3 point, LivingEntity victim) {
        float power = (float)getAttributeValue(Attributes.ATTACK_DAMAGE);
        for (LivingEntity hit : world.getEntitiesOfClass(LivingEntity.class, new AABB(point, point).inflate(4), this::validTarget))
            hit.hurt(damageSources().mobAttack(this), power);
        if (validTarget(victim)) scaledEffect(victim, MobEffects.WITHER, 10, 1);
        int duration = 40 + random.nextInt(60);
        int seconds = switch (world.getDifficulty()) { case HARD -> 60; case NORMAL -> 20; default -> 10; };
        FriendlyCloud.spawn(world, this, point, FriendlyCloud.Kind.SMOKE, 3, duration, -3F / duration,
                new MobEffectInstance(MobEffects.WITHER, seconds * 20, 1 + world.getDifficulty().getId()));
        world.explode(skull, point.x, point.y, point.z, 2,
                skull.isDangerous() ? Level.ExplosionInteraction.MOB : Level.ExplosionInteraction.NONE);
    }

    @Override public void aiStep() {
        super.aiStep();
        boolean crouch = compactPose();
        if (crouch != compact) {
            compact = crouch;
            refreshDimensions();
        }
        if (!isAlive() || !(level() instanceof ServerLevel world)) return;
        if (variant() > 0) {
            clearHeads();
            getNavigation().stop();
            setDeltaMovement(Vec3.ZERO);
            heal(1);
            variant(variant() - 1);
            if (variant() == 0) {
                blast(isHero() ? 35 : 7, true);
                world.levelEvent(1023, blockPosition(), 0);
            }
            return;
        }
        if (tickCount % 20 == 0) heal(1);
        if (!combatReady() || isShiftKeyDown()) {
            clearHeads();
            return;
        }
        for (int i = 0; i < 3; i++) if (delay[i] > 0) delay[i]--;
        LivingEntity target = enemy();
        focus(visible(target) ? target : null);
        sideHead(world, 1, RIGHT);
        sideHead(world, 2, LEFT);
        if (action() > 0) action(action() - 1);
        if (isHero() && getSpecialAttackTimer() == 1400) {
            blast(7, false);
            for (LivingEntity hit : enemies(128)) {
                if (!(hit instanceof EntityFriendlyCreature) && !hit.getType().is(Tags.EntityTypes.BOSSES)
                        && !DraconicCompat.isDraconicEntity(hit))
                    hit.hurt(damageSources().mobAttack(this), Float.MAX_VALUE);
            }
        }
        // Keep head attacks active, but don't override the pilot with a dive, ram or hover target.
        if (getControllingPassenger() instanceof Player) {
            action(0);
            entityData.set(HOVER, 0);
            if (visible(target) && distanceToSqr(target) <= 400 && delay[0] == 0) {
                shoot(world, 0, target);
                delay[0] = 50;
            }
            return;
        }
        if (armored() && !hasSpawnedSkeletons() && getFakeHealth() <= 0) {
            if (!onGround()) setDeltaMovement(0, -.7, 0);
            else summonGuard(world);
            return;
        }
        if (target == null) {
            entityData.set(HOVER, 0);
            if (armored() && random.nextInt(400) == 0) variant(220);
            return;
        }
        getLookControl().setLookAt(target, 45, 45);
        if (isHero() && getSpecialAttackTimer() == 0 && distanceToSqr(target) < 512) {
            setSpecialAttackTimer(1600);
            playSound(EngenderSounds.WITHER_SPECIAL.value(), 5, 1);
        }
        if (tickCount % 10 == 0) tryMelee(target);
        boolean centerFired = visible(target) && distanceToSqr(target) <= 400 && delay[0] == 0;
        if (centerFired) {
            shoot(world, 0, target);
            delay[0] = 50;
        }
        if (armored()) {
            if (action() == 0) action(200);
            boolean ram = action() < 140 && action() > 100;
            flyTo(target.getEyePosition().add(0, ram ? 0 : 4, 0), ram ? 2.5 : .65, ram ? .6 : .2);
            if (ram && tickCount % 5 == 0) for (LivingEntity hit : enemies(5)) doHurtTarget(hit);
        } else {
            if (hoverTicks() > 0) entityData.set(HOVER, hoverTicks() - 1);
            if (hoverTicks() <= 0) {
                entityData.set(HOVER, 120);
                hoverX = target.getX() + random.nextGaussian() * 10;
                hoverZ = target.getZ() + random.nextGaussian() * 10;
            }
            if (!centerFired && hoverTicks() >= 60 && tickCount % 20 == 0) shoot(world, 0, target);
            flyTo(hoverTicks() > 40 ? new Vec3(hoverX, target.getEyeY() + 4, hoverZ) : target.getEyePosition(), .9, .25);
        }
    }

    private void summonGuard(ServerLevel world) {
        entityData.set(SPAWNED_SKELETONS, true);
        blast(isHero() ? 35 : 7, true);
        for (int i = 0; i < 4; i++) {
            var guard = FriendlyEntities.SKELETON.get().create(world);
            if (guard == null) continue;
            guard.moveTo(position(), getYRot(), 0);
            guard.finalizeSpawn(world, world.getCurrentDifficultyAt(blockPosition()), MobSpawnType.MOB_SUMMONED, null);
            guard.configureVariant(1);
            guard.setItemSlot(EquipmentSlot.MAINHAND, new ItemStack(Items.STONE_SWORD));
            if (random.nextBoolean()) guard.setItemSlot(EquipmentSlot.OFFHAND, new ItemStack(Items.STONE_SWORD));
            addAlly(world, guard);
        }
    }

    @Override protected float partDamage(int slot, DamageSource source, float amount) {
        if (variant() > 0 || source.is(DamageTypes.WITHER) || source.is(DamageTypes.IN_WALL)
                || source.is(DamageTypes.DROWN) || source.is(DamageTypes.CACTUS)
                || armored() && source.is(DamageTypeTags.IS_PROJECTILE)) return 0;
        if (source.getEntity() == getOwner() && getOwner() != null) clearHeads();
        if (source.getEntity() instanceof LivingEntity ally && isAlliedTo(ally)) return amount;
        if ((slot == 1 || slot == 2) && !source.is(DamageTypeTags.IS_EXPLOSION)) delay[slot] += 200;
        if (armored()) amount = amount / 2 + Math.min(amount, 1);
        if (slot >= 3) amount = amount / (slot == 3 || slot == 5 || slot == 6 ? 10 : 2) + Math.min(amount, 1);
        return Math.min(50, amount);
    }

    @Override protected void afterPartHit(DamageSource source, float lost) {
        for (int slot = 1; slot <= 2; slot++) {
            idle[slot] += 3;
            if (delay[slot] <= 80 && !source.is(DamageTypes.MAGIC) && !source.is(DamageTypes.INDIRECT_MAGIC))
                delay[slot] = Math.max(0, delay[slot] - 20);
        }
    }

    @Override public void die(DamageSource source) {
        super.die(source);
        if (dead || isRemoved()) {
            clearHeads();
            Arrays.fill(delay, 0);
            Arrays.fill(idle, 0);
            action(0);
            entityData.set(HOVER, 0);
        }
    }

    @Override protected int corpseDuration() { return 120; }
    @Override protected int experienceTick() { return 120; }
    @Override protected void tickDeath() {
        if (level() instanceof ServerLevel world && deathTime == 119) {
            blast(14, true);
            world.levelEvent(3000, blockPosition(), 0);
            for (LivingEntity hit : enemies(128)) {
                if (distanceTo(hit) <= 16) hit.hurt(damageSources().explosion(this, this), 96);
                Vec3 push = hit.position().subtract(position()).normalize().scale(2.5 * Math.max(0, 1 - distanceTo(hit) / 128));
                hit.push(push.x, 1.5 + random.nextDouble(), push.z);
            }
        }
        super.tickDeath();
    }

    @Override public void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        tag.putBoolean("SpawnSkeletons", hasSpawnedSkeletons());
        tag.putInt("Invul", variant());
        tag.putInt("Hover", hoverTicks());
        tag.putDouble("HoverX", hoverX);
        tag.putDouble("HoverZ", hoverZ);
        tag.putInt("Ram", action());
        tag.putIntArray("HeadDelay", delay);
        tag.putIntArray("IdleHeads", idle);
    }

    @Override public void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        clearHeads();
        entityData.set(SPAWNED_SKELETONS, tag.getBoolean("SpawnSkeletons"));
        variant(Math.clamp(tag.getInt("Invul"), 0, 220));
        entityData.set(HOVER, Math.clamp(tag.getInt("Hover"), 0, 120));
        // Old saves had only the timer. Hold position until a fresh destination is chosen.
        hoverX = tag.contains("HoverX") ? tag.getDouble("HoverX") : getX();
        hoverZ = tag.contains("HoverZ") ? tag.getDouble("HoverZ") : getZ();
        action(Math.clamp(tag.getInt("Ram"), 0, 200));
        int[] times = tag.getIntArray("HeadDelay"), counts = tag.getIntArray("IdleHeads");
        for (int i = 0; i < 3; i++) {
            delay[i] = times.length == 3 ? Math.max(0, times[i]) : 0;
            idle[i] = counts.length == 3 ? Math.max(0, counts[i]) : 0;
        }
    }
}
