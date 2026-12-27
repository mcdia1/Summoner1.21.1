package io.github.mcdia1.engender.entity.tier6;

import java.util.Arrays;
import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.Vec3;

/** Server-only controller. A change of target must not reset the altitude clock. */
final class StormFlight {
    private static final int MIN = 35, MAX = 65;
    private final int[] samples = new int[5];
    private int clearance, remaining;
    private double ground = Double.NaN;
    private double climb;

    void tick(ServerLevel world, EntityWitherStorm storm, @Nullable LivingEntity follow) {
        if (remaining <= 0) {
            clearance = Mth.nextInt(storm.getRandom(), MIN, MAX);
            remaining = Mth.nextInt(storm.getRandom(), 300, 500);
        }
        remaining--;
        if (Double.isNaN(ground) || storm.tickCount % 10 == 0) {
            // The intake can excavate the centre column faster than its surroundings.
            // Use the median of loaded columns so a single shaft or pillar cannot jerk the body.
            int x = storm.getBlockX(), z = storm.getBlockZ(), y = storm.getBlockY();
            int count = sample(world, 0, x, y, z);
            count = sample(world, count, x - 4, y, z);
            count = sample(world, count, x + 4, y, z);
            count = sample(world, count, x, y, z - 4);
            count = sample(world, count, x, y, z + 4);
            if (count > 0) {
                Arrays.sort(samples, 0, count);
                int surface = samples[count / 2];
                ground = Double.isNaN(ground) ? surface : Mth.lerp(.25, ground, surface);
            }
        }

        // Hold the last ground estimate over voids. Do not let vertical error slow horizontal pursuit.
        Vec3 motion = storm.getDeltaMovement();
        if (follow != null) {
            Vec3 delta = follow.position().subtract(storm.position()).multiply(1, 0, 1);
            Vec3 desired = delta.normalize().scale(Math.min(.8, delta.length() * .2));
            motion = motion.lerp(desired, .1);
        }
        double target = Double.isNaN(ground) ? storm.getY()
                : Math.min(ground + clearance, world.getMaxBuildHeight() - 1);
        double error = target - storm.getY();
        double speed = Math.abs(error) < .15 ? 0 : Mth.clamp(error * .045, -.32, .32);
        // Integrate separately from LivingEntity drag. Limit acceleration to 0.012 blocks/tick².
        climb += Mth.clamp(speed - climb, -.012, .012);
        storm.setDeltaMovement(motion.x, climb, motion.z);
    }

    private int sample(ServerLevel world, int count, int x, int y, int z) {
        var chunk = world.getChunkSource().getChunkNow(x >> 4, z >> 4);
        if (chunk == null) return count;
        int surface = chunk.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, x, z) + 1;
        if (world.dimensionType().hasCeiling() && surface > y) {
            // Find the floor of the local cavern, excluding any roof we might be inside.
            BlockPos.MutableBlockPos probe = new BlockPos.MutableBlockPos();
            surface = y;
            while (surface > world.getMinBuildHeight() &&
                    !chunk.getBlockState(probe.set(x, surface - 1, z)).isAir()) --surface;
            while (surface > world.getMinBuildHeight() &&
                    chunk.getBlockState(probe.set(x, surface - 1, z)).isAir()) --surface;
        }
        if (surface > world.getMinBuildHeight()) samples[count++] = surface;
        return count;
    }

    void resetSurface() {
        ground = Double.NaN;
        climb = 0;
    }

    void save(CompoundTag tag) {
        tag.putInt("StormClearance", clearance);
        tag.putInt("StormAltitudeTicks", remaining);
    }

    void load(CompoundTag tag) {
        resetSurface();
        clearance = tag.getInt("StormClearance");
        remaining = clearance >= MIN && clearance <= MAX ? Mth.clamp(tag.getInt("StormAltitudeTicks"), 0, 500) : 0;
    }
}
