package io.github.mcdia1.engender.music;

import javax.annotation.Nullable;

import net.minecraft.world.entity.player.Player;

/** Implemented by entities that choose a theme based on phase or allegiance. */
@FunctionalInterface
public interface BossMusicSource {
    @Nullable
    BossTheme themeFor(Player listener);
}
