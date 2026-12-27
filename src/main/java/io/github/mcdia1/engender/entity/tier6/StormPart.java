package io.github.mcdia1.engender.entity.tier6;

import io.github.mcdia1.engender.registry.EngenderSounds;
import io.github.mcdia1.engender.registry.FriendlyEntities;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.util.Mth;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageTypes;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

/** Disposable hit volume. Only the body owns a save record, rewards and combat decisions. */
public final class StormPart extends Mob {
    private static final EntityDataAccessor<Boolean> OPEN =
            SynchedEntityData.defineId(StormPart.class, EntityDataSerializers.BOOLEAN);
    private static final EntityDataAccessor<Integer> PARENT =
            SynchedEntityData.defineId(StormPart.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Integer> SLOT =
            SynchedEntityData.defineId(StormPart.class, EntityDataSerializers.INT);
    private EntityWitherStorm parent;
    private int slot, mouthTicks;

    public StormPart(EntityType<? extends StormPart> type, Level level) {
        super(type, level);
        noPhysics = true;
        setNoGravity(true);
        setNoAi(true);
        setPersistenceRequired();
    }

    @Override protected void defineSynchedData(SynchedEntityData.Builder data) {
        super.defineSynchedData(data);
        data.define(OPEN, false);
        data.define(PARENT, -1);
        data.define(SLOT, -1);
    }

    void bind(EntityWitherStorm storm, int index) {
        parent = storm;
        slot = index;
        entityData.set(PARENT, storm.getId());
        entityData.set(SLOT, index);
    }

    /** The client can start tracking a limb before its parent. Fall back to its own packet then. */
    public Vec3 attachmentOffset(float partial) {
        if (!(level().getEntity(entityData.get(PARENT)) instanceof EntityWitherStorm storm)) return Vec3.ZERO;
        float yaw = Mth.rotLerp(partial, storm.yRotO, storm.getYRot());
        return StormParts.anchor(storm.getPosition(partial), yaw, storm.severed(), entityData.get(SLOT))
                .subtract(getPosition(partial));
    }

    public EntityWitherStorm parent() { return parent; }
    public boolean mouthOpen() { return entityData.get(OPEN); }
    void open(int ticks) {
        mouthTicks = ticks;
        entityData.set(OPEN, true);
    }

    @Override public void playAmbientSound() {
        if (!level().isClientSide() && parent != null && getType() == FriendlyEntities.STORM_HEAD.get()) {
            open(30);
            playSound(EngenderSounds.WITHER_STORM_ROAR.value(), 4, 1);
        }
    }

    @Override public boolean isPushable() { return false; }
    @Override public boolean isAlliedTo(Entity e) { return parent != null && parent.isAlliedTo(e); }
    @Override public boolean fireImmune() { return true; }

    @Override public void tick() {
        if (!level().isClientSide() && (parent == null || parent.isRemoved() || parent.level() != level())) {
            discard();
            return;
        }
        setDeltaMovement(Vec3.ZERO);
        super.tick();
        if (mouthTicks > 0 && --mouthTicks == 0) entityData.set(OPEN, false);
        if (parent != null && tickCount % 10 == 0) heal(1);
    }

    @Override public boolean hurt(DamageSource source, float amount) {
        EntityWitherStorm body = parent;
        if (body == null || !body.isAlive() || source.getEntity() instanceof LivingEntity who && body.isAlliedTo(who)
                || source.is(DamageTypeTags.IS_PROJECTILE) || source.is(DamageTypeTags.IS_FIRE)
                || source.is(DamageTypes.MAGIC) || source.is(DamageTypes.INDIRECT_MAGIC) || source.is(DamageTypes.IN_WALL)
                || source.is(DamageTypes.FALL) || source.is(DamageTypes.DROWN)) return false;
        float limited = Math.min(50, amount);
        if (!super.hurt(source, limited)) return false;
        if (body.isAlive()) body.hurt(source, limited * .3F);
        return true;
    }

    @Override public void die(DamageSource source) {
        if (parent != null && !isRemoved()) {
            playSound(EngenderSounds.WITHER_STORM_FALL.value(), 10, 1);
            parent.breakPart(slot, source);
        }
        discard();
    }

    @Override public void onRemovedFromLevel() {
        if (parent != null) parent.parts.unlink(slot, this);
        parent = null;
        super.onRemovedFromLevel();
    }
}
