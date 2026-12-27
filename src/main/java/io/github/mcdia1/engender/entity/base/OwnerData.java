package io.github.mcdia1.engender.entity.base;

import java.util.UUID;
import java.util.regex.Pattern;
import javax.annotation.Nullable;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.Tag;

/** The owner portion of an entity save. Never retain the rest of the entity's NBT. */
record OwnerData(@Nullable UUID id, @Nullable CompoundTag unresolved) {
    private static final String UUID_KEY = "OwnerUUID";
    private static final String NAME_KEY = "Owner";
    private static final Pattern PLAYER_NAME = Pattern.compile("[a-zA-Z0-9_]{1,16}");

    static OwnerData read(CompoundTag tag) {
        // The original empty OwnerUUID explicitly meant wild, even if Owner was also present.
        String key = tag.contains(UUID_KEY) ? UUID_KEY : NAME_KEY;
        if (!tag.contains(key)) {
            return new OwnerData(null, null);
        }
        if (tag.hasUUID(key)) {
            return new OwnerData(tag.getUUID(key), null);
        }
        if (tag.contains(key, Tag.TAG_STRING)) {
            String value = tag.getString(key);
            if (value.isEmpty()) {
                return new OwnerData(null, null);
            }
            if (value.length() == 36) {
                try {
                    UUID id = UUID.fromString(value);
                    if (id.toString().equalsIgnoreCase(value)) {
                        return new OwnerData(id, null);
                    }
                } catch (IllegalArgumentException invalid) {
                    // Keep the unrecognized value for recovery instead of silently releasing the mob.
                }
            }
        }

        CompoundTag pending = new CompoundTag();
        pending.put(key, tag.get(key).copy());
        if (key.equals(UUID_KEY) && tag.contains(NAME_KEY)) {
            pending.put(NAME_KEY, tag.get(NAME_KEY).copy());
        }
        return new OwnerData(null, pending);
    }

    @Nullable
    String legacyName() {
        if (unresolved == null || unresolved.contains(UUID_KEY)) {
            return null;
        }
        String name = unresolved.getString(NAME_KEY);
        return PLAYER_NAME.matcher(name).matches() ? name : null;
    }

    void write(CompoundTag tag) {
        tag.remove(UUID_KEY);
        tag.remove(NAME_KEY);
        if (id != null) {
            tag.putUUID(UUID_KEY, id);
        } else if (unresolved != null) {
            tag.merge(unresolved);
        }
    }
}
