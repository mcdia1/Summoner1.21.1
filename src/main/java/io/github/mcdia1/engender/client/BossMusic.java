package io.github.mcdia1.engender.client;

import io.github.mcdia1.engender.config.EngenderConfig;
import java.util.LinkedHashMap;
import java.util.Map;
import javax.annotation.Nullable;
import net.minecraft.client.multiplayer.ClientLevel;

import io.github.mcdia1.engender.EngenderMod;
import io.github.mcdia1.engender.music.BossMusicSource;
import io.github.mcdia1.engender.music.BossTheme;
import io.github.mcdia1.engender.registry.EngenderSounds;
import net.minecraft.client.Minecraft;
import net.minecraft.client.resources.sounds.AbstractTickableSoundInstance;
import net.minecraft.client.resources.sounds.SoundInstance;
import net.minecraft.client.sounds.SoundManager;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.boss.enderdragon.EnderDragon;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ClientPlayerNetworkEvent;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.sound.PlaySoundEvent;
import net.neoforged.neoforge.event.entity.EntityJoinLevelEvent;
import net.neoforged.neoforge.event.entity.EntityLeaveLevelEvent;

@EventBusSubscriber(modid = EngenderMod.MOD_ID, value = Dist.CLIENT)
public final class BossMusic {
    private static final Map<Entity, BossMusicSource> SOURCES = new LinkedHashMap<>();
    private static ClientLevel activeLevel;
    private static Track current;
    private static Track fading;

    private BossMusic() {}

    @SubscribeEvent
    public static void onJoin(EntityJoinLevelEvent event) {
        if (event.getLevel().isClientSide()) {
            Entity entity = event.getEntity();
            if (entity instanceof BossMusicSource source) {
                SOURCES.put(entity, source);
            } else if (entity instanceof EnderDragon) {
                SOURCES.put(entity, listener -> BossTheme.DRAGON);
            }
        }
    }

    @SubscribeEvent
    public static void onLeave(EntityLeaveLevelEvent event) {
        if (event.getLevel().isClientSide()) {
            SOURCES.remove(event.getEntity());
        }
    }

    @SubscribeEvent
    public static void onLogout(ClientPlayerNetworkEvent.LoggingOut event) {
        activeLevel = null;
        SOURCES.clear();
        stop(Minecraft.getInstance().getSoundManager());
    }

    @SubscribeEvent
    public static void onTick(ClientTickEvent.Post event) {
        Minecraft client = Minecraft.getInstance();
        SoundManager sounds = client.getSoundManager();
        if (activeLevel != client.level) {
            stop(sounds);
            SOURCES.keySet().removeIf(entity -> entity.level() != client.level);
            activeLevel = client.level;
        }
        if (client.level == null || client.player == null || !EngenderConfig.MUSIC.get()) {
            stop(sounds);
            return;
        }
        if (client.isPaused()) {
            return;
        }
        if (client.options.getSoundSourceVolume(SoundSource.MUSIC) <= 0) {
            stop(sounds);
            return;
        }

        if (current != null && !sounds.isActive(current)) {
            current = null;
        }
        if (fading != null && !sounds.isActive(fading)) {
            fading = null;
        }
        BossTheme selected = null;
        for (var entry : SOURCES.entrySet()) {
            if (entry.getKey().level() == client.level && !entry.getKey().isRemoved()) {
                BossTheme candidate = entry.getValue().themeFor(client.player);
                if (candidate == null) continue;
                var definition = sounds.getSoundEvent(sound(candidate).getLocation());
                if (definition != null && definition.getWeight() > 0) selected = BossTheme.prefer(selected, candidate);
            }
        }
        switchTrack(sounds, selected == null ? null : sound(selected));
    }

    private static SoundEvent sound(BossTheme theme) {
        return switch (theme) {
            case CHAOS_GUARDIAN -> EngenderSounds.CHAOSGUARDIANTHEME.value();
            case DRAGON -> SoundEvents.MUSIC_DRAGON.value();
            case WITHER -> EngenderSounds.WITHERTHEME.value();
            case GHASTHER -> EngenderSounds.GHASTHERTHEME.value();
            case COMMAND_BLOCK_WITHER -> EngenderSounds.WITHERSTORMTHEMEINITIAL.value();
            case STORM -> EngenderSounds.WITHER_STORM_THEME.value();
            case STORM_2 -> EngenderSounds.WITHER_STORM_THEME2.value();
            case STORM_3 -> EngenderSounds.WITHER_STORM_THEME3.value();
            case DARKNESS -> EngenderSounds.DARKNESS.value();
            case DARKNESS_MAX -> EngenderSounds.DARKNESS_MAX.value();
        };
    }

    private static void switchTrack(SoundManager sounds, @Nullable SoundEvent next) {
        if (current == null ? next == null : next != null && current.getLocation().equals(next.getLocation())) {
            return;
        }
        if (fading != null) {
            sounds.stop(fading);
        } else if (current == null) {
            sounds.stop(null, SoundSource.MUSIC);
        }
        fading = current;
        if (fading != null) {
            fading.fadeOut = true;
        }
        current = next == null ? null : new Track(next);
        if (current != null) {
            sounds.play(current);
        }
    }

    @SubscribeEvent(priority = EventPriority.LOWEST)
    public static void onSound(PlaySoundEvent event) {
        SoundInstance sound = event.getSound();
        Track active = current != null ? current : fading;
        if (active != null && sound != null && sound.getSource() == SoundSource.MUSIC
                && sound != current && sound != fading) {
            event.setSound(null);
        }
    }

    private static void stop(SoundManager sounds) {
        if (current != null) {
            sounds.stop(current);
            current = null;
        }
        if (fading != null) {
            sounds.stop(fading);
            fading = null;
        }
    }

    private static final class Track extends AbstractTickableSoundInstance {
        private boolean fadeOut;
        private int gain = 1;

        Track(SoundEvent sound) {
            super(sound, SoundSource.MUSIC, SoundInstance.createUnseededRandom());
            relative = true;
            looping = true;
            attenuation = SoundInstance.Attenuation.NONE;
            volume = 0.01F;
        }

        @Override
        public void tick() {
            gain = fadeOut ? Math.max(0, gain - 1) : Math.min(100, gain + 1);
            volume = gain / 100.0F;
            if (gain == 0) {
                stop();
            }
        }
    }
}
