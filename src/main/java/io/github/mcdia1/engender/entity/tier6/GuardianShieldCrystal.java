package io.github.mcdia1.engender.entity.tier6;

import io.github.mcdia1.engender.compat.draconicevolution.DraconicCompat;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;

/** A transient hit volume, deliberately neither an EndCrystal nor a DE island crystal. */
public final class GuardianShieldCrystal extends Entity {
    private EntityChaosGuardian guardian;

    public GuardianShieldCrystal(EntityType<? extends GuardianShieldCrystal> type, Level level) {
        super(type, level);
        noPhysics = true;
    }

    void follow(EntityChaosGuardian parent, Player owner) {
        guardian = parent;
        setPos(parent.crystalCenter(owner).add(0, -1, 0));
    }

    @Override public void tick() {
        super.tick();
        if (level().isClientSide()) return;
        if (guardian == null || !guardian.ownsCrystal(this)) discard();
    }

    @Override public boolean hurt(DamageSource source, float amount) {
        if (!(level() instanceof ServerLevel world) || !(amount > 0) || guardian == null
                || !guardian.ownsCrystal(this)) return false;
        boolean destroyed = DraconicCompat.chaoticWeapon(source);
        guardian.onCrystalTargeted(source.getEntity(), destroyed);
        if (!destroyed) return false;
        playSound(SoundEvents.GLASS_BREAK, 2, .6F);
        world.sendParticles(ParticleTypes.REVERSE_PORTAL, getX(), getY(.5), getZ(), 48, .5, .5, .5, .1);
        return true;
    }

    @Override public boolean isPickable() { return !isRemoved(); }
    @Override public boolean canUsePortal(boolean allowPassengers) { return false; }

    // noSave: the parent persists the broken state, respawn deadline and recovery progress.
    @Override protected void defineSynchedData(SynchedEntityData.Builder builder) {}
    @Override protected void readAdditionalSaveData(CompoundTag tag) {}
    @Override protected void addAdditionalSaveData(CompoundTag tag) {}
}
