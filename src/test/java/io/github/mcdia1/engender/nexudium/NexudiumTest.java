package io.github.mcdia1.engender.nexudium;

import java.util.List;
import java.util.UUID;

import net.minecraft.nbt.CompoundTag;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class NexudiumTest {
    @Test
    void repeatedLoginReusesTheTeamWithoutDirtyingTheWorldAgain() {
        Nexudium world = new Nexudium();
        UUID player = UUID.randomUUID();
        EngenderTeam team = world.ensurePlayerTeam(player);
        assertTrue(world.isDirty());
        world.setDirty(false);
        assertSame(team, world.ensurePlayerTeam(player));
        assertSame(team, world.createTeam(team.id(), UUID.randomUUID()));
        assertEquals(1, world.teams().size());
        assertFalse(world.isDirty());
        assertFalse(new Nexudium().leaderExists(player));
    }

    @Test
    void preservesOwnedAndNaturalTeamsAcrossWorldSaves() {
        Nexudium world = new Nexudium();
        EngenderTeam natural = world.createTeam(null);
        UUID leader = UUID.randomUUID();
        EngenderTeam owned = world.createTeam(leader);
        CompoundTag saved = world.save(new CompoundTag(), null);
        Nexudium loaded = Nexudium.loadTeams(saved);
        assertEquals(natural, loaded.getTeam(natural.id()));
        assertEquals(owned, loaded.ensurePlayerTeam(leader));
        assertFalse(loaded.isDirty());
        assertTrue(loaded.removeTeam(owned.id()));
        assertFalse(loaded.leaderExists(leader));
        assertTrue(loaded.isDirty());
        loaded.reset();
        assertTrue(loaded.teams().isEmpty());
        assertEquals(2, world.teams().size());
    }

    @Test
    void legacyLongPairsRetainLeaderAndBoostInModernNbt() {
        UUID id = UUID.randomUUID();
        UUID leader = UUID.randomUUID();
        CompoundTag legacy = new CompoundTag();
        legacy.putLong("leaderMost", leader.getMostSignificantBits());
        legacy.putLong("leaderLeast", leader.getLeastSignificantBits());
        legacy.putBoolean("hasHealthBoostI", true);
        EngenderTeam team = EngenderTeam.load(id, legacy);
        assertEquals(new EngenderTeam(id, leader, true), team);
        assertEquals(leader, team.save().getUUID("leader"));
        assertEquals(team, EngenderTeam.load(id, team.save()));
    }

    @Test
    void incompleteIdsAreNotSilentlyReassigned() {
        CompoundTag tag = new CompoundTag();
        tag.putLong("leaderMost", 42L);
        assertThrows(IllegalArgumentException.class, () -> EngenderTeam.load(UUID.randomUUID(), tag));
        CompoundTag root = new CompoundTag();
        root.put("invalid", new CompoundTag());
        assertThrows(IllegalArgumentException.class, () -> Nexudium.loadTeams(root));
    }

    @Test
    void deletingOneOfTwoTeamsForALeaderKeepsTheOtherIndexed() {
        Nexudium world = new Nexudium();
        UUID leader = UUID.randomUUID();
        EngenderTeam first = world.createTeam(leader);
        EngenderTeam other = world.createTeam(leader);
        assertTrue(world.removeTeam(first.id()));
        assertEquals(other, world.ensurePlayerTeam(leader));
        assertEquals(List.of(other), List.copyOf(world.teams()));
    }
}
