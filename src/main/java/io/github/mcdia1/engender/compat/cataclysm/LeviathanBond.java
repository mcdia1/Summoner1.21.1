package io.github.mcdia1.engender.compat.cataclysm;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import io.netty.buffer.ByteBuf;
import java.util.UUID;
import net.minecraft.core.UUIDUtil;
import net.minecraft.network.codec.StreamCodec;

/** Presence on a native boss marks ownership. Skills carry the same pair across chunk unloads. */
record LeviathanBond(UUID caster, UUID owner) {
    static final Codec<LeviathanBond> CODEC = RecordCodecBuilder.create(instance -> instance.group(
            UUIDUtil.CODEC.fieldOf("caster").forGetter(LeviathanBond::caster),
            UUIDUtil.CODEC.fieldOf("owner").forGetter(LeviathanBond::owner)
    ).apply(instance, LeviathanBond::new));

    static final StreamCodec<ByteBuf, LeviathanBond> STREAM_CODEC = StreamCodec.composite(
            UUIDUtil.STREAM_CODEC, LeviathanBond::caster,
            UUIDUtil.STREAM_CODEC, LeviathanBond::owner, LeviathanBond::new);

    boolean permitsPlayer(UUID player, boolean allied, boolean pvp, boolean canHarm) {
        return !owner.equals(player) && !allied && pvp && canHarm;
    }
}
