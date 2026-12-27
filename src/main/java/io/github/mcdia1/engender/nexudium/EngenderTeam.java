package io.github.mcdia1.engender.nexudium;

import io.github.mcdia1.engender.compat.LegacyUuid;
import java.util.Objects;
import java.util.UUID;
import javax.annotation.Nullable;

import net.minecraft.nbt.CompoundTag;

/** A null leader denotes an unowned team. The boost flag is historical save data. */
public record EngenderTeam(UUID id, @Nullable UUID leader, boolean hasHealthBoostI) {
    public EngenderTeam {
        Objects.requireNonNull(id, "Team ID");
    }

    public static EngenderTeam load(UUID id, CompoundTag tag) {
        UUID leader = LegacyUuid.read(tag, "leader");
        if (leader == null && LegacyUuid.present(tag, "leader")) {
            throw new IllegalArgumentException("Invalid leader UUID in team " + id);
        }
        return new EngenderTeam(id, leader, tag.getBoolean("hasHealthBoostI"));
    }

    public CompoundTag save() {
        CompoundTag data = new CompoundTag();
        if (leader != null) {
            data.putUUID("leader", leader);
        }
        data.putBoolean("hasHealthBoostI", hasHealthBoostI);
        return data;
    }
}
