package io.github.mcdia1.engender.entity.base;

import io.github.mcdia1.engender.entity.tier6.GuardianDamage;
import java.util.Collections;
import java.util.IdentityHashMap;
import java.util.Set;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityDimensions;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Pose;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.entity.PartEntity;

/** One spawn record, contiguous client/server part ids and one damage route. */
public abstract class MultipartBoss extends FlyingBoss {
    protected final BossPart[] parts;
    private final Set<DamageSource> contacts = Collections.newSetFromMap(new IdentityHashMap<>());
    private final Set<Projectile> projectiles = Collections.newSetFromMap(new IdentityHashMap<>());
    private long contactTick = Long.MIN_VALUE;
    private int hitSlot = -1;

    /** The part for this synchronous damage event, including nested hits. */
    protected final int hitSlot() { return hitSlot < 0 ? bodySlot() : hitSlot; }

    protected MultipartBoss(EntityType<? extends MultipartBoss> type, Level world, int xp, double speed, float... sizes) {
        super(type, world, xp, speed);
        parts = new BossPart[sizes.length / 2];
        for (int i = 0; i < parts.length; i++) parts[i] = new BossPart(this, i, sizes[2 * i], sizes[2 * i + 1]);
        setId(ENTITY_COUNTER.getAndAdd(parts.length + 1) + 1);
    }

    // Only the wither and the dragon opt in via canRide. Their vertical axis follows the view.
    @Override public boolean canJump() { return false; }

    @Override protected Vec3 getRiddenInput(Player rider, Vec3 input) {
        // Vanilla travel still handles collisions. Supply velocity once, without ground acceleration.
        return Vec3.ZERO;
    }

    @Override protected void tickRidden(Player rider, Vec3 input) {
        super.tickRidden(rider, input);
        if (rider.getVehicle() != this || !isControlledByLocalInstance()) return;
        setDeltaMovement(RidingMotion.flight(rider.getLookAngle(), rider.getYRot(), rider.zza, rider.xxa,
                getRiddenSpeed(rider)));
        fallDistance = 0;
    }

    // Both old multipart creatures explicitly disallow child forms.
    @Override public void setGrowingAge(int ticks) { super.setGrowingAge(Math.max(0, ticks)); }
    @Override public boolean isPickable() { return false; }
    @Override public boolean isMultipartEntity() { return true; }
    @Override public BossPart[] getParts() { return parts; }

    @Override public void setId(int id) {
        super.setId(id);
        if (parts != null) for (int i = 0; i < parts.length; i++) parts[i].setId(id + i + 1);
    }

    protected final void placeCentered(int slot, Vec3 center) {
        place(slot, center.add(0, -.5 * parts[slot].size.height() * getFittness(), 0));
    }

    protected final void place(int slot, Vec3 point) {
        BossPart part = parts[slot];
        Vec3 offset = point.subtract(position());
        // PartEntity has no level tick. Entity.getPosition reads xo/yo/zo, while
        // EntityRenderDispatcher draws F3+B from xOld/yOld/zOld. Anchor both histories
        // to the parent's corresponding sample, even when it snaps or lerps a teleport.
        if (part.offset == null || part.placementTick != tickCount) {
            Vec3 previous = part.offset == null ? offset : part.offset;
            part.xo = xo + previous.x;
            part.yo = yo + previous.y;
            part.zo = zo + previous.z;
            part.xOld = xOld + previous.x;
            part.yOld = yOld + previous.y;
            part.zOld = zOld + previous.z;
            part.placementTick = tickCount;
        }
        part.offset = offset;
        part.setPos(point);
        float scale = getFittness();
        part.setBoundingBox(EntityDimensions.fixed(part.size.width() * scale, part.size.height() * scale).makeBoundingBox(point));
    }

    @Override public final boolean hurt(DamageSource source, float amount) {
        // Guardian blasts and pulses already select the parent once per stage. A second stage
        // is intentional even when the projectile and tick are the same. Part hits still deduplicate.
        if (GuardianDamage.bypassesDefense(source)) return hurtParent(bodySlot(), source, amount);
        return forward(bodySlot(), source, amount);
    }

    protected int bodySlot() { return 0; }

    private boolean forward(int slot, DamageSource source, float amount) {
        if (level().isClientSide() || !isAlive()) return false;
        if (contactTick != level().getGameTime()) {
            contactTick = level().getGameTime();
            contacts.clear();
            projectiles.clear();
        }
        if (!contacts.add(source)) return false;
        // A piercing shot can construct a different damage source for each overlapping part.
        if (source.getDirectEntity() instanceof Projectile shot && !projectiles.add(shot)) return false;
        if (source.is(DamageTypeTags.BYPASSES_INVULNERABILITY)) return hurtAtSlot(slot, source, amount);
        return hurtParent(slot, source, partDamage(slot, source, amount));
    }

    private boolean hurtParent(int slot, DamageSource source, float adjusted) {
        float before = getHealth();
        boolean taken = adjusted > 0 && hurtAtSlot(slot, source, adjusted);
        if (taken && isAlive()) afterPartHit(source, before - getHealth());
        return taken;
    }

    private boolean hurtAtSlot(int slot, DamageSource source, float amount) {
        int outerSlot = hitSlot;
        hitSlot = slot;
        try {
            return super.hurt(source, amount);
        } finally {
            hitSlot = outerSlot;
        }
    }

    protected abstract void afterPartHit(DamageSource source, float lost);
    protected abstract float partDamage(int slot, DamageSource source, float amount);

    public static final class BossPart extends PartEntity<MultipartBoss> {
        private Vec3 offset;
        private int placementTick;
        private final int slot;

        public Vec3 center(float partial) {
            if (offset == null) return getParent().getPosition(partial).add(0, getParent().getBbHeight() * .5, 0);
            return getPosition(partial).add(0, getBoundingBox().getYsize() * .5, 0);
        }
        private final EntityDimensions size;

        private BossPart(MultipartBoss parent, int slot, float width, float height) {
            super(parent);
            this.slot = slot;
            size = EntityDimensions.fixed(width, height);
            refreshDimensions();
        }

        @Override public EntityDimensions getDimensions(Pose pose) {
            return size == null ? super.getDimensions(pose) : size;
        }
        @Override public boolean isPickable() { return getParent().isAlive(); }
        @Override public boolean is(Entity other) { return other == this || other == getParent(); }
        @Override public boolean hurt(DamageSource source, float amount) { return getParent().forward(slot, source, amount); }
        @Override public InteractionResult interact(Player player, InteractionHand hand) { return player.interactOn(getParent(), hand); }

        // PartEntity has no independent spawn packet or save. All synced data lives on the parent.
        @Override protected void defineSynchedData(SynchedEntityData.Builder builder) {}
        @Override protected void readAdditionalSaveData(CompoundTag tag) {}
        @Override protected void addAdditionalSaveData(CompoundTag tag) {}
    }
}
