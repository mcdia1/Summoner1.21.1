package io.github.mcdia1.engender.progression;

import io.github.mcdia1.engender.config.EngenderConfig;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.Tag;

/** The legacy level is a zero-based index. Only total experience is authoritative. */
public final class FriendlyProgress {
    public static int maxIndex() {
        return EngenderConfig.SPEC.isLoaded() ? EngenderConfig.MAX_LEVEL.get() - 1 : 299;
    }

    private static double levelFactor() {
        return EngenderConfig.SPEC.isLoaded() ? EngenderConfig.LEVEL_FACTOR.get() : .045;
    }

    private FriendlyProgress() {}

    public static float threshold(int index) {
        return (float) index * index * (1.0F / (float) levelFactor());
    }

    public static int index(float total) {
        if (!(total > 0)) return 0;
        int estimate = Math.min(maxIndex(), (int) (float) Math.sqrt(total * levelFactor()));
        // The old float reciprocal and double square root can straddle an exact level boundary.
        if (estimate > 0 && total < threshold(estimate)) return estimate - 1;
        return estimate < maxIndex() && total >= threshold(estimate + 1) ? estimate + 1 : estimate;
    }

    public static float read(CompoundTag tag) {
        if (tag.contains("Level", Tag.TAG_ANY_NUMERIC)) {
            return threshold(Math.clamp(tag.getInt("Level"), 0, maxIndex()));
        }
        float total = tag.getFloat("TotalEXP");
        return Float.isFinite(total) ? Math.max(0, total) : 0;
    }
}
