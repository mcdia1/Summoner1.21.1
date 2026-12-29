package io.github.mcdia1.engender.compat.cataclysm;

import javax.annotation.Nullable;
import net.minecraft.world.entity.Entity;

/** Implemented by the optional Cataclysm body mixin using the native accessor. */
public interface LeviathanHooks {
    @Nullable Entity getTongue();
}
