package io.github.mcdia1.engender.entity.base;

import java.util.Arrays;
import net.minecraft.core.BlockPos;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.BlockTags;
import net.minecraft.util.Mth;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MoverType;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.common.CommonHooks;

/** Independent of both island fights. The crystal link uses the tracked owner entity id. */
public abstract class DragonCompanion extends MultipartBoss {
    private static final EntityDataAccessor<Integer> BEAM_OWNER =
            SynchedEntityData.defineId(DragonCompanion.class, EntityDataSerializers.INT);
    private final float[] yawTrail = new float[64];
    private final double[] heightTrail = new double[64];
    private int cursor = -1, growlTime = 100;
    private float previousWing, wing;
    private static final EntityDataAccessor<Boolean> OBSTRUCTED =
            SynchedEntityData.defineId(DragonCompanion.class, EntityDataSerializers.BOOLEAN);

    protected DragonCompanion(EntityType<? extends DragonCompanion> type, Level world, int xp) {
        super(type, world, xp, 1, 1, 1, 3, 3, 5, 3, 2, 2, 2, 2, 2, 2, 4, 2, 4, 2);
        noPhysics = true;
        noCulling = true;
    }

    @Override protected void defineSynchedData(SynchedEntityData.Builder builder) {
        super.defineSynchedData(builder);
        builder.define(BEAM_OWNER, -1);
        builder.define(OBSTRUCTED, false);
    }

    @Override protected boolean randomFlightAllowed() { return false; }
    @Override protected boolean dampIdleFlight() { return false; }
    @Override protected int bodySlot() { return 2; }
    @Override public boolean fireImmune() { return true; }
    @Override public SoundSource getSoundSource() { return SoundSource.HOSTILE; }
    @Override protected SoundEvent getAmbientSound() { return SoundEvents.ENDER_DRAGON_AMBIENT; }
    @Override protected SoundEvent getHurtSound(DamageSource source) { return SoundEvents.ENDER_DRAGON_HURT; }
    @Override protected float getSoundVolume() { return 5; }
    protected final void obstructed(boolean blocked) { entityData.set(OBSTRUCTED, blocked); }
    protected boolean sitting() { return false; }
    protected boolean crystalInRange(double distanceSquared) { return DragonFlight.inCrystalRange(distanceSquared); }
    protected void updateCrystalRecovery(boolean linked) {
        if (linked && tickCount % 10 == 0 && getHealth() < getMaxHealth()) heal(1);
    }
    protected final void unlinkCrystal() { entityData.set(BEAM_OWNER, -1); }
    protected boolean usesNativeBody() { return false; }
    public final int beamOwnerId() { return entityData.get(BEAM_OWNER); }

    private void updateCrystal() {
        Player owner = getOwner();
        boolean linked = owner != null && owner.level() == level() && owner.isAlive() && !owner.isSpectator()
                && isOwner(owner) && crystalInRange(distanceToSqr(owner));
        updateCrystalRecovery(linked);
        // Vanilla keeps its beam at full health. Range and owner eligibility alone govern visibility.
        entityData.set(BEAM_OWNER, linked ? owner.getId() : -1);
    }

    public final float wingPhase(float partial) {
        return Mth.lerp(partial, previousWing, wing) * Mth.TWO_PI;
    }

    private void animate() {
        previousWing = wing;
        wing += DragonFlight.wingStep(getDeltaMovement(), sitting(), entityData.get(OBSTRUCTED));
        if (isSilent()) return;
        if (Mth.cos(wingPhase(0)) <= -.3F && Mth.cos(wingPhase(1)) >= -.3F)
            localSound(SoundEvents.ENDER_DRAGON_FLAP, 5);
        if (!sitting() && --growlTime < 0) {
            localSound(SoundEvents.ENDER_DRAGON_GROWL, 2.5F);
            growlTime = 200 + random.nextInt(200);
        }
    }

    private void localSound(SoundEvent sound, float volume) {
        level().playLocalSound(getX(), getY(), getZ(), sound, getSoundSource(), volume, .8F + random.nextFloat() * .3F, false);
    }

    // Flight phases own acceleration. Skip terrestrial friction and gravity, and move only on the
    // authoritative side (the local pilot for a ridden dragon, otherwise the server).
    @Override public void travel(Vec3 input) {
        if (!isControlledByLocalInstance() || !isAlive() || !isVehicle() && !combatReady()) return;
        Vec3 motion = getDeltaMovement();
        Vec3 destination = position().add(motion);
        if (!level().hasChunkAt(BlockPos.containing(destination)) || !level().getWorldBorder().isWithinBounds(BlockPos.containing(destination))) {
            setDeltaMovement(Vec3.ZERO);
            return;
        }
        move(MoverType.SELF, entityData.get(OBSTRUCTED) ? motion.scale(.8) : motion);
        if (!isVehicle()) setDeltaMovement(afterFlightMove(motion));
        fallDistance = 0;
    }

    protected Vec3 afterFlightMove(Vec3 motion) { return motion.scale(.91); }

    @Override public void aiStep() {
        super.aiStep();
        if (!usesNativeBody()) locateParts();
        if (!isAlive()) return;
        if (level() instanceof ServerLevel) {
            getNavigation().stop();
            updateCrystal();
        } else if (!usesNativeBody()) animate();
    }

    @Override public void onAddedToLevel() {
        super.onAddedToLevel();
        cursor = -1;
        locateParts();
    }

    protected final void checkDragonWalls(ServerLevel world, boolean guardian) {
        boolean blocked = false;
        for (int i = 0; i <= 2; i++) blocked |= breakBlocks(world, parts[i].getBoundingBox(), guardian);
        obstructed(blocked);
    }

    private boolean breakBlocks(ServerLevel world, AABB box, boolean guardian) {
        // Avoid unbounded iteration on malformed legacy fitness attributes.
        if (box.getXsize() > 64 || box.getYsize() > 64 || box.getZsize() > 64) return true;
        boolean blocked = false;
        BlockPos effect = null;
        for (BlockPos pos : BlockPos.betweenClosed(BlockPos.containing(box.minX, box.minY, box.minZ),
                BlockPos.containing(box.maxX, box.maxY, box.maxZ))) {
            if (world.isOutsideBuildHeight(pos) || !world.hasChunkAt(pos) || !world.getWorldBorder().isWithinBounds(pos)) continue;
            var state = world.getBlockState(pos);
            if (state.isAir() || state.is(BlockTags.DRAGON_TRANSPARENT) || guardian && state.is(BlockTags.FIRE)) continue;
            // CommonHooks includes mobGriefing, block-specific immunity and the NeoForge veto.
            BlockPos at = pos.immutable();
            if (state.is(BlockTags.DRAGON_IMMUNE)
                    || guardian && (state.is(Blocks.NETHER_BRICKS) || state.is(Blocks.NETHER_BRICK_SLAB))
                    || !CommonHooks.canEntityDestroy(world, at, this)) blocked = true;
            else if (world.removeBlock(at, false)) effect = at;
        }
        if (effect != null) world.levelEvent(2008, effect, 0);
        return blocked;
    }

    protected final boolean hasPose() { return cursor >= 0; }

    protected boolean rigidSpine() { return false; }

    protected void locateParts() {
        if (cursor < 0 || Math.abs(heightTrail[cursor] - getY()) > 32) {
            Arrays.fill(yawTrail, getYRot());
            Arrays.fill(heightTrail, getY());
        }
        cursor = (cursor + 1) & 63;
        yawTrail[cursor] = getYRot();
        heightTrail[cursor] = getY();
        int past = (cursor - 5) & 63;
        double pitch = Math.toRadians((heightTrail[past] - heightTrail[(cursor - 10) & 63]) * 10);
        // A guardian can dive several blocks per tick. Feeding the unbounded height trail
        // into sine/cosine can fold its head through the torso and stretch the tail vertically.
        if (rigidSpine()) pitch = DragonFlight.guardianPitch(heightTrail[past] - getY());
        double slope = Math.sin(pitch), horizontal = Math.cos(pitch), scale = getFittness();
        Vec3 forward = Vec3.directionFromRotation(0, getYRot());
        Vec3 across = new Vec3(forward.z, 0, -forward.x);
        double offsetY = sitting() ? -1 : heightTrail[past] - getY();
        if (rigidSpine()) offsetY = 1;
        for (int i = 0; i < 2; i++) {
            double reach = 6.5 - i;
            place(i, position().add(forward.scale(reach * horizontal * scale)).add(0, (offsetY + slope * reach) * scale, 0));
            place(6 + i, position().add(across.scale((i == 0 ? 4.5 : -4.5) * scale)).add(0, 2 * scale, 0));
        }
        place(2, position().add(forward.scale(.5 * scale)));
        for (int i = 0; i < 3; i++) {
            int sample = (cursor - 12 - i * 2) & 63;
            float bend = Mth.wrapDegrees(yawTrail[sample] - yawTrail[past]);
            if (rigidSpine()) bend = Mth.clamp(bend, -55, 55);
            Vec3 trail = Vec3.directionFromRotation(0, getYRot() + bend);
            double length = 2 * (i + 1);
            Vec3 behind = forward.scale(-1.5).add(trail.scale(-length)).scale(horizontal);
            double height = heightTrail[sample] - heightTrail[past] - (length + 1.5) * slope + 1.5;
            if (rigidSpine()) height = 1.5 - (length + 1.5) * slope;
            place(3 + i, position().add(behind.add(0, height, 0).scale(scale)));
        }
    }
}
