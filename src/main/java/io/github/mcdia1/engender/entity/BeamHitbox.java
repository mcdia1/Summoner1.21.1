package io.github.mcdia1.engender.entity;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import javax.annotation.Nullable;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.CollisionContext;

/** Geometry shared by the server collision check and client rendering. */
public final class BeamHitbox {
    public interface Handler {
        void onBlockCollision(BlockPos position);
        void onEntityCollision(Entity entity);
    }

    private final String name;
    private double size;
    private Vec3 start;
    private Vec3 end;
    private Vec3 direction;
    private double length;

    public BeamHitbox(String name, double size) {
        this.name = name;
        this.size = size;
    }

    public BeamHitbox setPosition(Vec3 start, Vec3 end) {
        this.start = Objects.requireNonNull(start);
        this.end = Objects.requireNonNull(end);
        direction = end.subtract(start);
        length = direction.length();
        return this;
    }

    public BeamHitbox setPosition(Vec3 start, float yawDegrees, float pitchDegrees, double distance) {
        double yaw = Math.toRadians(yawDegrees);
        double pitch = Math.toRadians(pitchDegrees);
        double horizontal = Math.cos(pitch) * distance;
        return setPosition(start, start.add(-Math.sin(yaw) * horizontal,
                Math.sin(pitch) * distance, Math.cos(yaw) * horizontal));
    }

    public void resetPosition() {
        start = end = direction = null;
        length = 0;
    }

    public boolean hasPosition() {
        return start != null && end != null;
    }

    @Nullable
    public Vec3 getStartPos() {
        return start;
    }

    @Nullable
    public Vec3 getEndPos() {
        return end;
    }

    public String getName() {
        return name;
    }

    public double getSize() {
        return size;
    }

    public BeamHitbox setSize(double size) {
        this.size = size;
        return this;
    }

    /** Original entity tests use point-to-line distance, including points beyond either endpoint. */
    public double distance(Vec3 point) {
        if (!hasPosition()) {
            return -1;
        }
        return length == 0 ? Double.NaN : point.subtract(start).cross(direction).length() / length;
    }

    /** Swept point-to-segment check for a moving projectile, including both end caps. */
    public boolean intersectsSegment(Vec3 point) {
        if (!hasPosition()) return false;
        return closestPoint(point).distanceToSqr(point) <= size * size;
    }

    public Vec3 closestPoint(Vec3 point) {
        if (!hasPosition()) throw new IllegalStateException("Missing beam endpoints");
        double t = length == 0 ? 0 : Math.clamp(point.subtract(start).dot(direction) / (length * length), 0, 1);
        return start.add(direction.scale(t));
    }

    public BlockHitResult firstBlock(Level level) {
        if (!hasPosition() || length == 0) throw new IllegalStateException("Empty beam");
        return level.clip(new ClipContext(start, end, ClipContext.Block.OUTLINE,
                ClipContext.Fluid.NONE, CollisionContext.empty()));
    }

    public void tick(Level level, Handler handler) {
        if (!(level instanceof ServerLevel server) || !hasPosition() || length == 0) {
            return;
        }
        BlockHitResult hit = firstBlock(server);
        if (hit.getType() == HitResult.Type.BLOCK) {
            handler.onBlockCollision(hit.getBlockPos());
        }
        // Callbacks can change the loaded entity set. Finish the traversal before invoking them.
        List<Entity> contacts = new ArrayList<>();
        for (Entity entity : server.getAllEntities()) {
            if (entity.isAttackable() && distance(entity.position()) <= size) {
                contacts.add(entity);
            }
        }
        contacts.forEach(handler::onEntityCollision);
    }
}
