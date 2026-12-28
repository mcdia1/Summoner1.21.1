package io.github.mcdia1.engender.entity.base;

import io.github.mcdia1.engender.music.BossMusicSource;
import io.github.mcdia1.engender.music.BossTheme;
import net.minecraft.server.level.ServerBossEvent;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Mth;
import net.minecraft.world.BossEvent;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

/** Common tracking lifecycle. The entity owns the bar, the client music manager owns playback. */
public abstract class FlyingBoss extends FriendlyFlyer implements BossMusicSource {
    protected final ServerBossEvent bar = createBossBar();

    protected ServerBossEvent createBossBar() {
        return new ServerBossEvent(getDisplayName(), BossEvent.BossBarColor.PURPLE, BossEvent.BossBarOverlay.PROGRESS);
    }

    protected FlyingBoss(EntityType<? extends FlyingBoss> type, Level level, int xp, double speed) {
        super(type, level);
        xpReward = xp;
        getAttribute(Attributes.FLYING_SPEED).setBaseValue(speed);
    }

    protected abstract BossTheme music(Player listener);

    @Override public final BossTheme themeFor(Player listener) {
        return isAlive() && listener.level() == level() ? music(listener) : null;
    }

    @Override public void startSeenByPlayer(ServerPlayer player) {
        super.startSeenByPlayer(player);
        if (isAlive()) bar.addPlayer(player);
    }

    @Override public void stopSeenByPlayer(ServerPlayer player) {
        bar.removePlayer(player);
        super.stopSeenByPlayer(player);
    }

    protected float bossProgress() { return getHealth() / getMaxHealth(); }

    @Override public void aiStep() {
        super.aiStep();
        if (!level().isClientSide() && isAlive()) {
            bar.setName(getDisplayName());
            bar.setProgress(Mth.clamp(bossProgress(), 0, 1));
        }
    }

    @Override public void die(DamageSource source) {
        super.die(source);
        if (dead || isRemoved()) {
            bar.removeAllPlayers();
            setTarget(null);
            focus(null);
        }
    }

    protected void flyTo(Vec3 destination, double speed, double response) {
        Vec3 delta = destination.subtract(position());
        Vec3 desired = delta.normalize().scale(Math.min(speed, delta.length()));
        setDeltaMovement(getDeltaMovement().lerp(desired, response));
    }

    protected void blast(float strength, boolean terrain) {
        level().explode(this, getX(), getEyeY(), getZ(), strength,
                terrain ? Level.ExplosionInteraction.MOB : Level.ExplosionInteraction.NONE);
    }
}
