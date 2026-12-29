package io.github.mcdia1.engender.music;

import javax.annotation.Nullable;

/** The order of active entities resolves ties between themes of equal priority. */
public enum BossTheme {
    DRAGON(3),
    CHAOS_GUARDIAN(6),
    WITHER(3),
    GHASTHER(4),
    COMMAND_BLOCK_WITHER(6),
    STORM(6),
    STORM_2(6),
    STORM_3(6),
    DARKNESS(7),
    DARKNESS_MAX(7);

    private final int priority;

    BossTheme(int priority) {
        this.priority = priority;
    }

    public static BossTheme storm(int growth) {
        if (growth >= 250_000) {
            return STORM_3;
        }
        return growth >= 50_000 ? STORM_2 : STORM;
    }

    public static BossTheme darkness(int phase) {
        return phase > 0 ? DARKNESS_MAX : DARKNESS;
    }

    @Nullable
    public static BossTheme wither(boolean allied) {
        return allied ? null : WITHER;
    }

    @Nullable
    public static BossTheme ghasther(boolean allied) {
        return allied ? null : GHASTHER;
    }

    @Nullable
    public static BossTheme prefer(@Nullable BossTheme first, @Nullable BossTheme next) {
        if (first == null || (next != null && next.priority > first.priority)) {
            return next;
        }
        return first;
    }
}
