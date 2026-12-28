package io.github.mcdia1.engender.config;

import net.neoforged.neoforge.common.ModConfigSpec;

public final class EngenderConfig {
    public static final ModConfigSpec SPEC;
    public static final ModConfigSpec.BooleanValue MESSAGES, MUSIC, BLEEDING;
    public static final ModConfigSpec.BooleanValue MANA, NATURAL, HIT_SOUNDS, DRAGON_EGG, CHUNKS, HEROES;
    public static final ModConfigSpec.DoubleValue MANA_RANGE, LEVEL_FACTOR;
    public static final ModConfigSpec.IntValue MAX_LEVEL, FUSION_POWER_COST;
    public static final ModConfigSpec.IntValue CHAOS_SHIELD, CHAOS_RECOVERY_DELAY, CHAOS_RECHARGE;

    static {
        ModConfigSpec.Builder builder = new ModConfigSpec.Builder();
        MESSAGES = builder.define("general.useMessage", true);
        MUSIC = builder.define("general.useMusic", true);
        BLEEDING = builder.define("general.useBleeding", true);
        MANA = builder.define("general.mana", true);
        MANA_RANGE = builder.defineInRange("general.manaDistance", 16.0, 0, 1024);
        DRAGON_EGG = builder.define("general.dragonEgg", true);
        NATURAL = builder.define("mobs.naturalSpawns", false);
        HIT_SOUNDS = builder.define("mobs.useHitSounds", true);
        HEROES = builder.define("mobs.useHeros", true);
        CHUNKS = builder.define("mobs.chunkLoading", true);
        LEVEL_FACTOR = builder.defineInRange("mobs.levelFactor", 0.045, 0.000001, 100.0);
        MAX_LEVEL = builder.defineInRange("mobs.maxLevel", 300, 2, 1000000);
        FUSION_POWER_COST = builder.comment("FE or OP for one extra fusion tick. Set to 0 to disable assistance.")
                .defineInRange("draconic.fusionPowerCost", 256, 0, 1000000);
        CHAOS_SHIELD = builder.comment("Friendly shield capacity. -1 follows DE, 0 disables the shield.")
                .defineInRange("draconic.guardianShield", -1, -1, 10000000);
        CHAOS_RECOVERY_DELAY = builder.defineInRange("draconic.guardianShieldDelayTicks", 100, 0, 72000);
        CHAOS_RECHARGE = builder.defineInRange("draconic.guardianShieldRechargeTicks", 200, 1, 72000);
        SPEC = builder.build();
    }

    private EngenderConfig() {}
}
