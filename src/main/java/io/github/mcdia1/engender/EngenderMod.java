package io.github.mcdia1.engender;

import io.github.mcdia1.engender.dialogue.Dialogue;
import io.github.mcdia1.engender.nexudium.NexudiumSync;
import io.github.mcdia1.engender.registry.EngenderGameRules;
import io.github.mcdia1.engender.registry.EngenderRegistries;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.common.Mod;

@Mod(EngenderMod.MOD_ID)
public final class EngenderMod {
    public static final String MOD_ID = "ageofminecraft";

    public EngenderMod(IEventBus modBus) {
        EngenderRegistries.register(modBus);
        modBus.addListener(EngenderGameRules::onCommonSetup);
        modBus.addListener(NexudiumSync::register);
        modBus.addListener(Dialogue::register);
    }
}
