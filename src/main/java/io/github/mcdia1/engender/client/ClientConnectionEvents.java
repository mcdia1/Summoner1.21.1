package io.github.mcdia1.engender.client;

import io.github.mcdia1.engender.EngenderMod;
import io.github.mcdia1.engender.dialogue.DialogueQueue;
import io.github.mcdia1.engender.nexudium.NexudiumClient;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ClientPlayerNetworkEvent;

@EventBusSubscriber(modid = EngenderMod.MOD_ID, value = Dist.CLIENT)
public final class ClientConnectionEvents {
    private ClientConnectionEvents() {}

    @SubscribeEvent
    public static void onDisconnect(ClientPlayerNetworkEvent.LoggingOut event) {
        NexudiumClient.INSTANCE.disconnect();
        DialogueQueue.CLIENT.clear();
    }
}
