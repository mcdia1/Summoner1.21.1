package io.github.mcdia1.engender.nexudium;

import java.util.LinkedHashMap;
import java.util.Map;
import java.util.UUID;

/** Client main-thread state, isolated from the integrated server and free of client-only imports. */
public final class NexudiumClient {
    public static final NexudiumClient INSTANCE = new NexudiumClient();

    private Map<UUID, EngenderTeam> current = Map.of();
    private Map<UUID, EngenderTeam> pending;

    public Map<UUID, EngenderTeam> teams() {
        return current;
    }

    void receive(NexudiumSync page) {
        if (page.first()) {
            pending = new LinkedHashMap<>();
        }
        if (pending == null) {
            throw new IllegalStateException("Team snapshot missing its first page");
        }
        for (EngenderTeam team : page.teams()) {
            if (pending.putIfAbsent(team.id(), team) != null) {
                pending = null;
                throw new IllegalArgumentException("Duplicate team in snapshot " + team.id());
            }
        }
        if (page.last()) {
            current = Map.copyOf(pending);
            pending = null;
        }
    }

    public void disconnect() {
        current = Map.of();
        pending = null;
    }
}
