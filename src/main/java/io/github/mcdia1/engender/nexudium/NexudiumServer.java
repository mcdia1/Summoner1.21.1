package io.github.mcdia1.engender.nexudium;

import io.github.mcdia1.engender.EngenderMod;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.server.ServerStartingEvent;
import net.neoforged.neoforge.event.tick.ServerTickEvent;
import net.neoforged.neoforge.network.PacketDistributor;

@EventBusSubscriber(modid = EngenderMod.MOD_ID)
public final class NexudiumServer {
    private NexudiumServer() {}

    @SubscribeEvent
    public static void onStarting(ServerStartingEvent event) {
        syncAll(event.getServer());
    }

    @SubscribeEvent
    public static void onLogin(PlayerEvent.PlayerLoggedInEvent event) {
        if (event.getEntity() instanceof ServerPlayer player) {
            MinecraftServer server = player.serverLevel().getServer();
            Nexudium directory = Nexudium.get(server);
            directory.ensurePlayerTeam(player.getUUID());
            if (directory.needsSync()) syncAll(server);
            else NexudiumSync.send(directory.teams(), page -> PacketDistributor.sendToPlayer(player, page));
        }
    }

    @SubscribeEvent
    public static void onServerTick(ServerTickEvent.Post event) {
        MinecraftServer server = event.getServer();
        if (!server.getPlayerList().getPlayers().isEmpty() && Nexudium.get(server).needsSync()) syncAll(server);
    }

    public static void syncAll(MinecraftServer server) {
        Nexudium directory = Nexudium.get(server);
        if (!server.getPlayerList().getPlayers().isEmpty()) {
            NexudiumSync.send(directory.teams(), page -> PacketDistributor.sendToAllPlayers(page));
            directory.markSynced();
        }
    }
}
