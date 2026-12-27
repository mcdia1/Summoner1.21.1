package io.github.mcdia1.engender.event;

import io.github.mcdia1.engender.EngenderMod;
import io.github.mcdia1.engender.config.EngenderConfig;
import io.github.mcdia1.engender.entity.base.EntityFriendlyCreature;
import io.github.mcdia1.engender.entity.cameos.darkness.EntityDarkness;
import io.github.mcdia1.engender.entity.tier5.EntityEnderDragon;
import io.github.mcdia1.engender.entity.tier5.EntityGhasther;
import io.github.mcdia1.engender.entity.tier5.EntityWither;
import io.github.mcdia1.engender.entity.tier6.EntityWitherStorm;
import io.github.mcdia1.engender.entity.tier6.StormPart;
import io.github.mcdia1.engender.registry.EngenderProjectiles;
import java.util.HashSet;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.ChunkPos;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.common.world.chunk.RegisterTicketControllersEvent;
import net.neoforged.neoforge.common.world.chunk.TicketController;
import net.neoforged.neoforge.event.entity.EntityLeaveLevelEvent;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.level.LevelEvent;
import net.neoforged.neoforge.event.server.ServerStoppingEvent;
import net.neoforged.neoforge.event.tick.EntityTickEvent;

/** One 5x5 footprint per legacy loader. Keep only accepted tickets, including across overlapping moves. */
@EventBusSubscriber(modid = EngenderMod.MOD_ID)
public final class MobTickets {
    private static final TicketController CONTROLLER = new TicketController(
            ResourceLocation.fromNamespaceAndPath(EngenderMod.MOD_ID, "mob_chunks"), (world, helper) -> {
                // Do not resurrect unloaded entities by replaying stale tickets after a restart.
                for (UUID owner : List.copyOf(helper.getEntityTickets().keySet())) helper.removeAllTickets(owner);
            });
    private static final Map<Entity, Footprint> ACTIVE = new IdentityHashMap<>();

    private MobTickets() {}

    public static void register(RegisterTicketControllersEvent event) {
        event.register(CONTROLLER);
    }

    private static final class Footprint {
        final ServerLevel world;
        final UUID id;
        final Set<ChunkPos> held = new HashSet<>();
        ChunkPos center;

        Footprint(ServerLevel world, Entity entity) {
            this.world = world;
            id = entity.getUUID();
        }

        void move(ChunkPos next) {
            if (next.equals(center) && held.size() == 25) return;
            center = next;
            for (int x = next.x - 2; x <= next.x + 2; x++) {
                for (int z = next.z - 2; z <= next.z + 2; z++) {
                    ChunkPos pos = new ChunkPos(x, z);
                    if (!held.contains(pos) && CONTROLLER.forceChunk(world, id, x, z, true, true)) held.add(pos);
                }
            }
            held.removeIf(pos -> (Math.abs(pos.x - next.x) > 2 || Math.abs(pos.z - next.z) > 2)
                    && CONTROLLER.forceChunk(world, id, pos.x, pos.z, false, true));
        }

        void release() {
            for (ChunkPos pos : held) CONTROLLER.forceChunk(world, id, pos.x, pos.z, false, true);
            held.clear();
        }
    }

    private static boolean eligible(Entity entity) {
        if (!(entity instanceof EntityWither || entity instanceof EntityEnderDragon || entity instanceof EntityGhasther
                || entity instanceof EntityDarkness || entity instanceof EntityWitherStorm || entity instanceof StormPart
                || entity.getType() == EngenderProjectiles.LIGHTNING.get())) return false;
        if (!entity.isAlive() || entity.isRemoved() || !EngenderConfig.CHUNKS.get()) return false;
        if (entity instanceof StormPart part) return part.parent() != null && eligible(part.parent());
        return !(entity instanceof EntityFriendlyCreature mob) || mob.isWild() || mob.getOwner() != null;
    }

    @SubscribeEvent
    public static void tick(EntityTickEvent.Post event) {
        Entity entity = event.getEntity();
        if (!(entity.level() instanceof ServerLevel world)) return;
        Footprint previous = ACTIVE.get(entity);
        if (previous != null && previous.world != world) release(entity);
        if (eligible(entity)) {
            ACTIVE.computeIfAbsent(entity, key -> new Footprint(world, key)).move(entity.chunkPosition());
        } else if (previous != null) release(entity);
    }

    private static void release(Entity entity) {
        Footprint tickets = ACTIVE.remove(entity);
        if (tickets != null) tickets.release();
    }

    @SubscribeEvent
    public static void leave(EntityLeaveLevelEvent event) {
        if (event.getLevel() instanceof ServerLevel) release(event.getEntity());
    }

    @SubscribeEvent
    public static void playerLeft(PlayerEvent.PlayerLoggedOutEvent event) {
        if (event.getEntity() instanceof ServerPlayer player) releaseOwned(player);
    }

    @SubscribeEvent
    public static void playerMoved(PlayerEvent.PlayerChangedDimensionEvent event) {
        if (event.getEntity() instanceof ServerPlayer player) releaseOwned(player);
    }

    private static void releaseOwned(ServerPlayer player) {
        for (Entity entity : List.copyOf(ACTIVE.keySet())) {
            Entity parent = entity instanceof StormPart part ? part.parent() : entity;
            if (parent instanceof EntityFriendlyCreature mob && mob.isOwner(player)) release(entity);
        }
    }

    @SubscribeEvent
    public static void unload(LevelEvent.Unload event) {
        if (event.getLevel() instanceof ServerLevel world) {
            for (Entity entity : List.copyOf(ACTIVE.keySet())) {
                Footprint current = ACTIVE.get(entity);
                if (current != null && current.world == world) release(entity);
            }
        }
    }

    @SubscribeEvent
    public static void stop(ServerStoppingEvent event) {
        for (Entity entity : List.copyOf(ACTIVE.keySet())) release(entity);
    }
}
