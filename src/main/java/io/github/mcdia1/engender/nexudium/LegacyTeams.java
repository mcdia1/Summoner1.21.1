package io.github.mcdia1.engender.nexudium;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;

import com.mojang.logging.LogUtils;
import net.minecraft.nbt.NbtAccounter;
import net.minecraft.nbt.NbtIo;
import org.slf4j.Logger;

/** Read-only migration of the original MAC 2.5 team file, only when no modern save exists. */
final class LegacyTeams {
    private static final Logger LOGGER = LogUtils.getLogger();
    private static final long MAX_NBT_BYTES = 64L * 1024 * 1024;

    private LegacyTeams() {}

    static Nexudium importIfPresent(Path world) {
        Path current = world.resolve("data").resolve(Nexudium.STORAGE_ID + ".dat");
        // DimensionDataStorage also calls the factory if an existing file could not be decoded.
        if (!Files.notExists(current)) {
            throw new IllegalStateException("Cannot safely replace unreadable team data at " + current);
        }
        Path file = world.resolve("engender/nexudium.dat");
        Path backup = file.resolveSibling("nexudium.dat.bak");
        if (Files.notExists(file) && Files.notExists(backup)) {
            return new Nexudium();
        }
        try {
            return read(file);
        } catch (IOException | RuntimeException original) {
            LOGGER.warn("Cannot read {}. Trying the legacy backup.", file, original);
            try {
                return read(backup);
            } catch (IOException | RuntimeException fallback) {
                original.addSuppressed(fallback);
                throw new IllegalStateException("Unable to import team data from " + file + " or " + backup, original);
            }
        }
    }

    private static Nexudium read(Path file) throws IOException {
        Nexudium imported = Nexudium.loadTeams(NbtIo.readCompressed(file, NbtAccounter.create(MAX_NBT_BYTES)));
        imported.setDirty();
        LOGGER.info("Imported {} teams from {}", imported.teams().size(), file);
        return imported;
    }
}
