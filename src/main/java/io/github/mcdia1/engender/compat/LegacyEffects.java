package io.github.mcdia1.engender.compat;

import javax.annotation.Nullable;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.Tag;
import net.minecraft.world.effect.MobEffectInstance;

/** Fixed vanilla 1.12 IDs. Never resolve a mod's world-specific number against today's registry. */
public final class LegacyEffects {
    private static final String[] IDS = {
            "", "speed", "slowness", "haste", "mining_fatigue", "strength", "instant_health",
            "instant_damage", "jump_boost", "nausea", "regeneration", "resistance", "fire_resistance",
            "water_breathing", "invisibility", "blindness", "night_vision", "hunger", "weakness",
            "poison", "wither", "health_boost", "absorption", "saturation", "glowing", "levitation",
            "luck", "unluck"
    };

    private LegacyEffects() {}

    @Nullable
    public static MobEffectInstance read(CompoundTag input) {
        if (!input.contains("Id")) return MobEffectInstance.load(input);
        int id = input.getInt("Id");
        if (id <= 0 || id >= IDS.length || !input.contains("Duration", Tag.TAG_ANY_NUMERIC)) return null;
        CompoundTag effect = new CompoundTag();
        effect.putString("id", "minecraft:" + IDS[id]);
        effect.putInt("duration", Math.max(0, input.getInt("Duration")));
        effect.putInt("amplifier", Math.clamp(input.getInt("Amplifier"), 0, 255));
        effect.putBoolean("ambient", input.getBoolean("Ambient"));
        effect.putBoolean("show_particles", !input.contains("ShowParticles") || input.getBoolean("ShowParticles"));
        return MobEffectInstance.load(effect);
    }
}
