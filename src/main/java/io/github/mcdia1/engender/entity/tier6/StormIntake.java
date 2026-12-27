package io.github.mcdia1.engender.entity.tier6;

import io.github.mcdia1.engender.entity.base.EntityFriendlyCreature;
import io.github.mcdia1.engender.entity.projectile.FriendlyArrow;
import io.github.mcdia1.engender.registry.EngenderItems;
import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.entity.item.FallingBlockEntity;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.projectile.AbstractArrow;
import net.minecraft.world.entity.projectile.Arrow;
import net.minecraft.world.entity.projectile.SpectralArrow;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.LiquidBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.entity.EntityTypeTest;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.common.Tags;
import net.neoforged.neoforge.event.EventHooks;

/** Transient work only. A sample never carries a block state or a credit across ticks. */
final class StormIntake {
    private static final int PER_TICK = 512, CAPACITY = 4096;
    private final LinkedHashSet<UUID> pending = new LinkedHashSet<>();
    private int quota, cursor;
    private long dropped, expired, processed;

    void clear() {
        expired += pending.size();
        pending.clear();
        quota = cursor = 0;
    }

    void tick(ServerLevel world, EntityWitherStorm storm) {
        if (EventHooks.canEntityGrief(world, storm)) {
            quota += storm.growth() / 100;
            int samples = quota / 20;
            quota %= 20;
            dropped += Math.max(0, samples - PER_TICK);
            for (int i = 0; i < Math.min(samples, PER_TICK); i++) lift(world, storm);
        } else quota = 0;

        AABB area = storm.getBoundingBox();
        if (storm.tickCount % 60 == 0) {
            for (PathfinderMob mob : world.getEntitiesOfClass(PathfinderMob.class, area.inflate(128),
                    m -> !(m instanceof EntityFriendlyCreature) && !m.getType().is(Tags.EntityTypes.BOSSES)
                            && m.getType() != EntityType.ENDERMAN && storm.validTarget(m))) {
                Vec3 to = mob.position().add(mob.position().subtract(storm.position()).normalize().scale(16));
                if (world.hasChunkAt(BlockPos.containing(to))) mob.getNavigation().moveTo(to.x, to.y, to.z, 1.5);
            }
        }

        // Resume enumeration beyond a full page. Re-resolve every UUID at consumption time.
        if (pending.isEmpty()) {
            List<Entity> page = new ArrayList<>();
            int[] seen = {0};
            world.getEntities(EntityTypeTest.forClass(Entity.class), area.inflate(256),
                    e -> eligible(e, area) && seen[0]++ >= cursor, page, CAPACITY);
            cursor = page.size() == CAPACITY ? cursor + page.size() : 0;
            for (Entity entity : page) pending.add(entity.getUUID());
        }
        for (int i = 0; i < PER_TICK && !pending.isEmpty(); i++) {
            Entity e = world.getEntity(pending.removeFirst());
            if (e == null || !world.hasChunkAt(e.blockPosition()) || !eligible(e, area)) {
                expired++;
                continue;
            }
            processed++;
            boolean debris = !(e instanceof ItemEntity || e instanceof AbstractArrow);
            if (debris && !(e instanceof FallingBlockEntity) && storm.tickCount <= 20) continue;
            Vec3 target = debris ? storm.getEyePosition() : storm.position().add(0, 2, 0);
            double damp = debris ? .5 : .6;
            e.setDeltaMovement(e.getDeltaMovement().scale(damp)
                    .add(target.subtract(e.position()).normalize().scale(damp * damp)));
            e.hasImpulse = true;
            if (e instanceof FallingBlockEntity) {
                for (LivingEntity hit : world.getEntitiesOfClass(LivingEntity.class, e.getBoundingBox(), storm::validTarget))
                    hit.hurt(storm.damageSources().inWall(), 5);
                if (e.isAlive() && area.intersects(e.getBoundingBox())) {
                    e.discard();
                    storm.consume(3, 2);
                }
            } else if (!debris && area.inflate(4).intersects(e.getBoundingBox())) {
                int amount = e instanceof ItemEntity item ? 1 + item.getItem().getCount() : 1;
                e.discard();
                storm.consume(amount, amount);
            }
        }
    }

    private boolean eligible(Entity e, AABB area) {
        if (!e.isAlive() || e.isSpectator()) return false;
        if (e instanceof ItemEntity item)
            return !item.getItem().isEmpty() && !item.getItem().is(EngenderItems.get("withered_nether_star"))
                    && area.inflate(256).intersects(e.getBoundingBox());
        if (e instanceof Arrow || e instanceof SpectralArrow)
            return !(e instanceof FriendlyArrow) && area.inflate(256).intersects(e.getBoundingBox());
        return (e instanceof FallingBlockEntity || e.getEyeHeight() == 0 && e.getBbWidth() == .98F && e.getBbHeight() == .98F)
                && area.inflate(128).intersects(e.getBoundingBox());
    }

    private void lift(ServerLevel world, EntityWitherStorm storm) {
        RandomSource r = storm.getRandom();
        if (r.nextBoolean()) return;
        BlockPos column = storm.blockPosition().offset(r.nextInt(2, 129) * r.nextInt(-1, 2), 0,
                r.nextInt(2, 129) * r.nextInt(-1, 2));
        if (!world.hasChunkAt(column) || !world.getWorldBorder().isWithinBounds(column)) return;
        BlockPos pos = world.getHeightmapPos(Heightmap.Types.MOTION_BLOCKING, column).below();
        if (world.isOutsideBuildHeight(pos) || !world.isEmptyBlock(pos.above())) return;
        BlockState state = world.getBlockState(pos);
        if (state.isAir() || state.hasBlockEntity() || state.is(Blocks.END_PORTAL_FRAME)
                || state.getDestroySpeed(world, pos) < 0
                || !state.canEntityDestroy(world, pos, storm) || !EventHooks.onEntityDestroyBlock(storm, pos, state)) return;
        if (state.getBlock() instanceof LiquidBlock) world.removeBlock(pos, false);
        else FallingBlockEntity.fall(world, pos, state);
    }

    @Override public String toString() {
        return "pending=" + pending.size() + ", processed=" + processed + ", expired=" + expired + ", droppedSamples=" + dropped;
    }
}
