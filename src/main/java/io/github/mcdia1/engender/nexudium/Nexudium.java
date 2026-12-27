package io.github.mcdia1.engender.nexudium;

import java.util.Collection;
import java.util.Collections;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Objects;
import java.util.UUID;
import javax.annotation.Nullable;

import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.Tag;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.level.saveddata.SavedData;
import net.minecraft.world.level.storage.LevelResource;

/** All dimensions of one server share its overworld's team directory. */
public final class Nexudium extends SavedData {
    static final String STORAGE_ID = "ageofminecraft_nexudium";

    private final Map<UUID, EngenderTeam> teams = new LinkedHashMap<>();
    private final Map<UUID, UUID> byLeader = new HashMap<>();

    // SavedData's dirty flag may be cleared by a disk save before the next broadcast.
    private boolean syncPending;

    private void directoryChanged() {
        setDirty();
        syncPending = true;
    }

    boolean needsSync() { return syncPending; }
    void markSynced() { syncPending = false; }

    public static Nexudium get(MinecraftServer server) {
        Factory<Nexudium> factory = new Factory<>(
                () -> LegacyTeams.importIfPresent(server.getWorldPath(LevelResource.ROOT)),
                (tag, registries) -> loadTeams(tag));
        return server.overworld().getDataStorage().computeIfAbsent(factory, STORAGE_ID);
    }

    public static Nexudium loadTeams(CompoundTag root) {
        Nexudium directory = new Nexudium();
        for (String name : root.getAllKeys()) {
            if (!root.contains(name, Tag.TAG_COMPOUND)) {
                throw new IllegalArgumentException("Invalid team entry " + name);
            }
            UUID id = UUID.fromString(name);
            if (directory.teams.containsKey(id)) {
                throw new IllegalArgumentException("Duplicate team UUID " + name);
            }
            directory.index(EngenderTeam.load(id, root.getCompound(name)));
        }
        return directory;
    }

    @Override
    public CompoundTag save(CompoundTag root, HolderLookup.Provider registries) {
        for (EngenderTeam team : teams.values()) {
            root.put(team.id().toString(), team.save());
        }
        return root;
    }

    public Collection<EngenderTeam> teams() {
        return Collections.unmodifiableCollection(teams.values());
    }

    @Nullable
    public EngenderTeam getTeam(UUID id) {
        return teams.get(id);
    }

    public boolean teamExists(UUID id) {
        return teams.containsKey(id);
    }

    public boolean leaderExists(UUID leader) {
        return byLeader.containsKey(leader);
    }

    /** Resolving a saved owner must not recreate a removed team or require a logged-in player. */
    @Nullable
    public EngenderTeam getTeamByLeader(UUID leader) {
        UUID id = byLeader.get(leader);
        return id == null ? null : teams.get(id);
    }

    public EngenderTeam ensurePlayerTeam(UUID player) {
        Objects.requireNonNull(player, "Player UUID");
        EngenderTeam existing = getTeamByLeader(player);
        return existing == null ? createTeam(player) : existing;
    }

    public EngenderTeam createTeam(@Nullable UUID leader) {
        return createTeam(UUID.randomUUID(), leader);
    }

    public EngenderTeam createTeam(UUID id, @Nullable UUID leader) {
        EngenderTeam existing = teams.get(id);
        if (existing != null) {
            return existing;
        }
        EngenderTeam created = new EngenderTeam(id, leader, false);
        index(created);
        directoryChanged();
        return created;
    }

    private void index(EngenderTeam team) {
        teams.put(team.id(), team);
        if (team.leader() != null) {
            byLeader.putIfAbsent(team.leader(), team.id());
        }
    }

    public boolean removeTeam(UUID id) {
        EngenderTeam removed = teams.remove(id);
        if (removed == null) {
            return false;
        }
        UUID leader = removed.leader();
        if (leader != null && byLeader.remove(leader, id)) {
            // Older saves can contain several teams for the same leader.
            for (EngenderTeam other : teams.values()) {
                if (leader.equals(other.leader())) {
                    byLeader.put(leader, other.id());
                    break;
                }
            }
        }
        directoryChanged();
        return true;
    }

    public void reset() {
        if (!teams.isEmpty()) {
            teams.clear();
            byLeader.clear();
            directoryChanged();
        }
    }
}
