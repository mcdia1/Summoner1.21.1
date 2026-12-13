package io.github.mcdia1.engender.nexudium;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.UUID;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NbtIo;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import static org.junit.jupiter.api.Assertions.*;

class LegacyTeamsTest {
    @TempDir Path world;

    private final UUID id = UUID.randomUUID();
    private final UUID leader = UUID.randomUUID();

    private Path writeLegacy(String name) throws IOException {
        Path file = Files.createDirectories(world.resolve("engender")).resolve(name);
        CompoundTag team = new CompoundTag();
        team.putLong("leaderMost", leader.getMostSignificantBits());
        team.putLong("leaderLeast", leader.getLeastSignificantBits());
        team.putBoolean("hasHealthBoostI", true);
        CompoundTag root = new CompoundTag();
        root.put(id.toString(), team);
        NbtIo.writeCompressed(root, file);
        return file;
    }

    @Test
    void importsCompressedTeamFileWithoutChangingItsContents() throws IOException {
        Path file = writeLegacy("nexudium.dat");
        byte[] original = Files.readAllBytes(file);
        Nexudium imported = LegacyTeams.importIfPresent(world);
        assertEquals(new EngenderTeam(id, leader, true), imported.ensurePlayerTeam(leader));
        assertTrue(imported.isDirty());
        assertArrayEquals(original, Files.readAllBytes(file));
        assertFalse(Files.exists(world.resolve("data")));
    }

    @Test
    void readsBackupWhenOriginalIsDamaged() throws IOException {
        writeLegacy("nexudium.dat.bak");
        Path damaged = Files.writeString(world.resolve("engender/nexudium.dat"), "invalid");
        assertEquals(id, LegacyTeams.importIfPresent(world).ensurePlayerTeam(leader).id());
        assertEquals("invalid", Files.readString(damaged));
    }

    @Test
    void refusesToReplaceUnreadableDataWithAnEmptyDirectory() throws IOException {
        assertFalse(LegacyTeams.importIfPresent(world).isDirty());
        Files.createDirectories(world.resolve("engender"));
        Files.writeString(world.resolve("engender/nexudium.dat"), "invalid");
        assertThrows(IllegalStateException.class, () -> LegacyTeams.importIfPresent(world));
        writeLegacy("nexudium.dat");
        Files.createDirectories(world.resolve("data"));
        Files.writeString(world.resolve("data/ageofminecraft_nexudium.dat"), "invalid");
        assertThrows(IllegalStateException.class, () -> LegacyTeams.importIfPresent(world));
    }
}
