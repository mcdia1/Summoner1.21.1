package io.github.mcdia1.engender.entity.base;

import io.github.mcdia1.engender.registry.EngenderSounds;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.level.Level;

public abstract class FriendlySwarm extends FriendlySpecies {
    protected FriendlySwarm(EntityType<? extends FriendlySwarm> type, Level level) {
        super(type, level);
    }

    @Override
    public void aiStep() {
        super.aiStep();
        if (!(level() instanceof ServerLevel world) || !isAlive()) return;
        if (!isHero() || !combatReady()) return;
        if (enemy() != null && getSpecialAttackTimer() == 0) {
            setSpecialAttackTimer(400);
            playSound(EngenderSounds.BUG_SPECIAL.value(), 10, 1);
            for (int i = 0; i < 2; i++) {
                if (getType().create(world) instanceof FriendlySwarm child) {
                    child.moveTo(getX(), getY(), getZ(), getYRot(), 0);
                    child.finalizeSpawn(world, world.getCurrentDifficultyAt(blockPosition()), MobSpawnType.MOB_SUMMONED, null);
                    addAlly(world, child);
                }
            }
        }
        if (getSpecialAttackTimer() >= 380) {
            freezeHorizontal();
            world.sendParticles(ParticleTypes.END_ROD, getX(), getY(), getZ(), 8, .25, .3, .25, .1);
        }
    }
}
