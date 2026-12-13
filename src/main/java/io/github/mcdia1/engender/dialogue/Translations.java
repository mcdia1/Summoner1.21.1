package io.github.mcdia1.engender.dialogue;

import java.util.random.RandomGenerator;

import net.minecraft.network.chat.Component;

public final class Translations {
    private Translations() {}

    /** The first variant uses the unsuffixed key, followed by .1 through .(count - 1). */
    public static String variant(String base, int count, RandomGenerator random) {
        int index = count > 1 ? random.nextInt(count) : 0;
        return index == 0 ? base : base + "." + index;
    }

    public static String translateServer(String key, Object... arguments) {
        return Component.translatable(key, arguments).getString();
    }
}
