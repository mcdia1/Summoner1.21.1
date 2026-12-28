package io.github.mcdia1.engender.entity.tier6;

import java.util.ArrayList;
import java.util.HashSet;
import net.minecraft.core.BlockPos;
import net.minecraft.world.phys.Vec3;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class GuardianLaserTest {
    @Test void protectionStopsTheRayBeforeItCanChangeTheNextVoxel() {
        var traversed = new ArrayList<BlockPos>();
        var barrier = new BlockPos(16, 60, 7);
        var stop = GuardianLaser.firstStop(new Vec3(12.5, 60.5, 7.5), new Vec3(19.5, 60.5, 7.5), pos -> {
            if (pos.equals(barrier)) return false;
            traversed.add(pos);
            return true;
        });
        assertEquals(barrier, stop);
        assertEquals(4, traversed.size());
        assertEquals(12, traversed.getFirst().getX());
        assertEquals(15, traversed.getLast().getX());
    }

    @Test void obliqueRayCrossesNegativeChunksWithoutSkippingOrRepeatingBlocks() {
        var visited = new HashSet<BlockPos>();
        assertNull(GuardianLaser.firstStop(new Vec3(5.7, 121.2, -7.3), new Vec3(-20.2, 65.1, 14.9), pos -> {
            assertTrue(visited.add(pos));
            return true;
        }));
        assertEquals(1 + 26 + 56 + 22, visited.size());
        assertTrue(visited.contains(new BlockPos(-21, 65, 14)));
    }
}
