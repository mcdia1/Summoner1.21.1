package io.github.mcdia1.engender.nexudium;

import java.util.Objects;
import java.util.UUID;
import javax.annotation.Nullable;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.Tag;

/** A null leader denotes an unowned team. The boost flag is historical save data. */
public record EngenderTeam(UUID id, @Nullable UUID leader, boolean hasHealthBoostI) {
    public EngenderTeam {
        Objects.requireNonNull(id, "Team ID");
    }

    public static EngenderTeam load(UUID id, CompoundTag tag) {
        UUID leader = null;
        if (tag.hasUUID("leader")) {
            leader = tag.getUUID("leader");
        } else if (tag.contains("leaderMost", Tag.TAG_LONG) && tag.contains("leaderLeast", Tag.TAG_LONG)) {
            // Forge 1.12.2 wrote UUIDs as two longs.
            leader = new UUID(tag.getLong("leaderMost"), tag.getLong("leaderLeast"));
        } else if (tag.contains("leader") || tag.contains("leaderMost") || tag.contains("leaderLeast")) {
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
