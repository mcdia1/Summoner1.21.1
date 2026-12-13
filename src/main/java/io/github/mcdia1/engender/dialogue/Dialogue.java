package io.github.mcdia1.engender.dialogue;

import io.github.mcdia1.engender.EngenderMod;
import io.netty.buffer.ByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.neoforge.network.PacketDistributor;
import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;

/** Engender's dialogue senders use plain text with a name and a colored frame. */
public record Dialogue(String speaker, String text, boolean forced, int nameColor, int frameColor)
        implements CustomPacketPayload {
    public static final int TEXT_NORMAL = 0xAAAAAA;
    public static final int TEXT_ENEMY = 0xFF6666;
    public static final int TEXT_ALLY = 0x6666FF;
    public static final int BACKGROUND_NORMAL = 0x443020;
    public static final int BACKGROUND_ENEMY = 0x751000;
    public static final int BACKGROUND_ALLY = 0x002275;

    public static final Type<Dialogue> TYPE =
            new Type<>(ResourceLocation.fromNamespaceAndPath(EngenderMod.MOD_ID, "dialogue"));
    public static final StreamCodec<ByteBuf, Dialogue> CODEC = StreamCodec.composite(
            ByteBufCodecs.STRING_UTF8, Dialogue::speaker,
            ByteBufCodecs.STRING_UTF8, Dialogue::text,
            ByteBufCodecs.BOOL, Dialogue::forced,
            ByteBufCodecs.INT, Dialogue::nameColor,
            ByteBufCodecs.INT, Dialogue::frameColor,
            Dialogue::new);

    public static void register(RegisterPayloadHandlersEvent event) {
        event.registrar("1").playToClient(TYPE, CODEC, (message, context) -> {
            if (context.connection().isConnected()) {
                DialogueQueue.CLIENT.add(message);
            }
        });
    }

    public void sendTo(ServerPlayer recipient) {
        PacketDistributor.sendToPlayer(recipient, this);
    }

    @Override
    public Type<Dialogue> type() {
        return TYPE;
    }
}
