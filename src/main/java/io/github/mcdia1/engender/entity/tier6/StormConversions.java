package io.github.mcdia1.engender.entity.tier6;

import io.github.mcdia1.engender.compat.LegacyUuid;
import java.util.UUID;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.saveddata.SavedData;

/** Keep the receipt even when the successor leaves this dimension or its chunk unloads. */
final class StormConversions extends SavedData {
    private final CompoundTag completed;

    private StormConversions(CompoundTag tag) { completed = tag.getCompound("Completed").copy(); }

    static StormConversions get(ServerLevel world) {
        Factory<StormConversions> factory = new Factory<>(() -> new StormConversions(new CompoundTag()),
                (tag, registries) -> new StormConversions(tag));
        return world.getServer().overworld().getDataStorage().computeIfAbsent(factory, "ageofminecraft_storm_conversions");
    }

    boolean contains(UUID parent) { return LegacyUuid.read(completed, parent.toString()) != null; }

    void record(UUID parent, UUID successor) {
        completed.putUUID(parent.toString(), successor);
        setDirty();
    }

    @Override public CompoundTag save(CompoundTag tag, HolderLookup.Provider registries) {
        tag.put("Completed", completed.copy());
        return tag;
    }
}
