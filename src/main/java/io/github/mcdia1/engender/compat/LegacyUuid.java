package io.github.mcdia1.engender.compat;

import java.util.UUID;
import javax.annotation.Nullable;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.Tag;

/** Decode identifiers without consulting the player list or inventing an offline identity. */
public final class LegacyUuid {
    private LegacyUuid() {}

    public static boolean present(CompoundTag tag, String key) {
        return tag.contains(key) || tag.contains(key + "Most") || tag.contains(key + "Least");
    }

    @Nullable
    public static UUID read(CompoundTag tag, String key) {
        if (tag.hasUUID(key)) return tag.getUUID(key);
        if (tag.contains(key)) {
            String raw = tag.getString(key);
            if (raw.length() != 36) return null;
            try {
                UUID id = UUID.fromString(raw);
                return id.toString().equalsIgnoreCase(raw) ? id : null;
            } catch (IllegalArgumentException invalid) {
                return null;
            }
        }
        if (tag.contains(key + "Most", Tag.TAG_LONG) && tag.contains(key + "Least", Tag.TAG_LONG))
            return new UUID(tag.getLong(key + "Most"), tag.getLong(key + "Least"));
        return null;
    }

    /** Call only on a copy. Never let Entity.load silently allocate a replacement UUID. */
    public static boolean normalizeEntity(CompoundTag snapshot) {
        UUID id = read(snapshot, "UUID");
        if (id == null) return false;
        snapshot.putUUID("UUID", id);
        snapshot.remove("UUIDMost");
        snapshot.remove("UUIDLeast");
        return true;
    }
}
