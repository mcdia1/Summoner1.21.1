package io.github.mcdia1.engender.nexudium;

import java.util.Collection;
import java.util.List;
import java.util.Optional;
import java.util.function.Consumer;

import io.github.mcdia1.engender.EngenderMod;
import io.netty.buffer.ByteBuf;
import net.minecraft.core.UUIDUtil;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;

/** One ordered page of a complete server-to-client directory snapshot. */
public record NexudiumSync(boolean first, boolean last, List<EngenderTeam> teams) implements CustomPacketPayload {
    public static final Type<NexudiumSync> TYPE =
            new Type<>(ResourceLocation.fromNamespaceAndPath(EngenderMod.MOD_ID, "nexudium"));
    // Each entry is at most 34 bytes, including the optional leader and boost flag.
    static final int PAGE_SIZE = 1024;
    private static final StreamCodec<ByteBuf, EngenderTeam> TEAM_CODEC = StreamCodec.composite(
            UUIDUtil.STREAM_CODEC, EngenderTeam::id,
            ByteBufCodecs.optional(UUIDUtil.STREAM_CODEC), team -> Optional.ofNullable(team.leader()),
            ByteBufCodecs.BOOL, EngenderTeam::hasHealthBoostI,
            (id, leader, boosted) -> new EngenderTeam(id, leader.orElse(null), boosted));
    public static final StreamCodec<ByteBuf, NexudiumSync> CODEC = StreamCodec.composite(
            ByteBufCodecs.BOOL, NexudiumSync::first,
            ByteBufCodecs.BOOL, NexudiumSync::last,
            TEAM_CODEC.apply(ByteBufCodecs.list(PAGE_SIZE)), NexudiumSync::teams,
            NexudiumSync::new);

    public NexudiumSync {
        if (teams.size() > PAGE_SIZE || (!last && teams.size() != PAGE_SIZE)) {
            throw new IllegalArgumentException("Invalid team page length " + teams.size());
        }
        teams = List.copyOf(teams);
    }

    public static void register(RegisterPayloadHandlersEvent event) {
        event.registrar("1").playToClient(TYPE, CODEC, (page, context) -> {
            if (context.connection().isConnected()) {
                NexudiumClient.INSTANCE.receive(page);
            }
        });
    }

    static void send(Collection<EngenderTeam> teams, Consumer<NexudiumSync> sender) {
        List<EngenderTeam> snapshot = List.copyOf(teams);
        int start = 0;
        // An empty directory must also replace any previous snapshot.
        do {
            int end = Math.min(snapshot.size(), start + PAGE_SIZE);
            sender.accept(new NexudiumSync(start == 0, end == snapshot.size(), snapshot.subList(start, end)));
            start = end;
        } while (start < snapshot.size());
    }

    @Override
    public Type<NexudiumSync> type() {
        return TYPE;
    }
}
