package io.github.mcdia1.engender;

import io.github.mcdia1.engender.compat.draconicevolution.DraconicCompat;
import io.github.mcdia1.engender.compat.cataclysm.LeviathanCompat;
import io.github.mcdia1.engender.config.EngenderConfig;
import io.github.mcdia1.engender.dialogue.Dialogue;
import io.github.mcdia1.engender.event.MobTickets;
import io.github.mcdia1.engender.nexudium.NexudiumSync;
import io.github.mcdia1.engender.registry.EngenderGameRules;
import io.github.mcdia1.engender.registry.EngenderRegistries;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.ModContainer;
import net.neoforged.fml.common.Mod;
import net.neoforged.fml.config.ModConfig;

@Mod(EngenderMod.MOD_ID)
public final class EngenderMod {
    public static final String MOD_ID = "ageofminecraft";

    public EngenderMod(IEventBus modBus, ModContainer container) {
        container.registerConfig(ModConfig.Type.COMMON, EngenderConfig.SPEC);
        EngenderRegistries.register(modBus);
        DraconicCompat.initialize(modBus);
        LeviathanCompat.initialize(modBus);
        modBus.addListener(EngenderGameRules::onCommonSetup);
        modBus.addListener(NexudiumSync::register);
        modBus.addListener(Dialogue::register);
        modBus.addListener(MobTickets::register);
    }
}
