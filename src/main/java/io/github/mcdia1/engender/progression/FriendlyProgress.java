package io.github.mcdia1.engender.progression;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.Tag;

/** The legacy level is a zero-based index. Only total experience is authoritative. */
public final class FriendlyProgress {
    public static final int MAX_INDEX = 299;
    private static final double LEVEL_FACTOR = 0.045;
    private static final float EXP_FACTOR = 1.0F / (float) LEVEL_FACTOR;

    private FriendlyProgress() {}

    public static float threshold(int index) {
        return (float) index * index * EXP_FACTOR;
    }

    public static int index(float total) {
        if (!(total > 0)) return 0;
        int estimate = Math.min(MAX_INDEX, (int) (float) Math.sqrt(total * LEVEL_FACTOR));
        // The old float reciprocal and double square root can straddle an exact level boundary.
        if (estimate > 0 && total < threshold(estimate)) return estimate - 1;
        return estimate < MAX_INDEX && total >= threshold(estimate + 1) ? estimate + 1 : estimate;
    }

    public static float read(CompoundTag tag) {
        if (tag.contains("Level", Tag.TAG_ANY_NUMERIC)) {
            return threshold(Math.clamp(tag.getInt("Level"), 0, MAX_INDEX));
        }
        float total = tag.getFloat("TotalEXP");
        return Float.isFinite(total) ? Math.max(0, total) : 0;
    }
}
