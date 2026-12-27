package io.github.mcdia1.engender.entity.base;

import io.github.mcdia1.engender.compat.LegacyUuid;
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
        String key = LegacyUuid.present(tag, UUID_KEY) ? UUID_KEY : NAME_KEY;
        if (!LegacyUuid.present(tag, key) || tag.contains(key, Tag.TAG_STRING) && tag.getString(key).isEmpty())
            return new OwnerData(null, null);
        UUID id = LegacyUuid.read(tag, key);
        if (id != null) return new OwnerData(id, null);

        CompoundTag pending = new CompoundTag();
        for (String name : new String[]{UUID_KEY, NAME_KEY}) {
            for (String suffix : new String[]{"", "Most", "Least"}) {
                String field = name + suffix;
                if (tag.contains(field)) pending.put(field, tag.get(field).copy());
            }
        }
        return new OwnerData(null, pending);
    }

    @Nullable
    String legacyName() {
        if (unresolved == null || LegacyUuid.present(unresolved, UUID_KEY)) {
            return null;
        }
        String name = unresolved.getString(NAME_KEY);
        return PLAYER_NAME.matcher(name).matches() ? name : null;
    }

    void write(CompoundTag tag) {
        for (String name : new String[]{UUID_KEY, NAME_KEY}) {
            tag.remove(name);
            tag.remove(name + "Most");
            tag.remove(name + "Least");
        }
        if (id != null) {
            tag.putUUID(UUID_KEY, id);
        } else if (unresolved != null) {
            tag.merge(unresolved);
        }
    }
}
