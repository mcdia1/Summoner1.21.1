package io.github.mcdia1.engender.entity.tier6;

import io.github.mcdia1.engender.compat.draconicevolution.DraconicCompat;
import java.util.function.Predicate;
import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.common.CommonHooks;

/** Trace each crossed voxel once, including thin slivers at chunk corners. A veto stops the beam. */
final class GuardianLaser {
    private GuardianLaser() {}

    @Nullable static BlockPos firstStop(Vec3 start, Vec3 end, Predicate<BlockPos> clear) {
        return BlockGetter.traverseBlocks(start, end, clear, (test, cursor) -> {
            BlockPos pos = cursor.immutable();
            return test.test(pos) ? null : pos;
        }, test -> null);
    }

    static void fire(ServerLevel world, EntityChaosGuardian guardian, LivingEntity target, float power, boolean hit) {
        Vec3 start = guardian.muzzle();
        Vec3 end = target.getBoundingBox().getCenter();
        if (start.distanceToSqr(end) > 220 * 220) return;
        BlockPos stop = firstStop(start, end, pos -> {
            if (world.isOutsideBuildHeight(pos) || !world.getWorldBorder().isWithinBounds(pos)
                    || !world.hasChunkAt(pos)) return false;
            var state = world.getBlockState(pos);
            if (state.isAir()) return true;
            if (state.is(Blocks.BEDROCK) || state.is(Blocks.END_PORTAL) || state.is(Blocks.END_PORTAL_FRAME)
                    || state.is(Blocks.END_GATEWAY) || state.getDestroySpeed(world, pos) < 0
                    || !CommonHooks.canEntityDestroy(world, pos, guardian)) return false;
            // removeBlock would replace water with the same fluid and report a false obstruction.
            return world.setBlock(pos, Blocks.AIR.defaultBlockState(), Block.UPDATE_ALL);
        });
        Vec3 point = stop == null ? end : new AABB(stop).clip(start, end).orElse(start);
        DraconicCompat.beam(guardian, point, power / 20);
        if (stop == null && hit && guardian.validTarget(target)) {
            var source = GuardianDamage.ranged(guardian, guardian, true);
            target.hurt(source, GuardianPhase.voidDamage(power / 40F, DraconicCompat.chaoticArmor(target)));
        }
    }
}
