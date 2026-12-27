package io.github.mcdia1.engender.entity.ai;

import io.github.mcdia1.engender.entity.base.EntityFriendlyCreature;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.pathfinder.PathType;
import net.minecraft.world.phys.Vec3;

import java.util.EnumSet;

public final class FollowLeaderGoal extends Goal {
    private final EntityFriendlyCreature mob;
    private final double speed;
    private final float startDistance;
    private final float stopDistance;
    private Player owner;
    private int delay;
    private float waterCost;

    public FollowLeaderGoal(EntityFriendlyCreature mob, double speed, float startDistance, float stopDistance) {
        this.mob = mob;
        this.speed = speed;
        this.startDistance = startDistance;
        this.stopDistance = stopDistance;
        setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK));
    }

    private boolean canFollow(float distance) {
        return owner != null && owner == mob.getOwner() && owner.isAlive() && !owner.isSpectator()
                && !mob.isNoAi() && !mob.isPassenger() && !mob.isVehicle() && !mob.isFallFlying()
                && !mob.hasRestriction() && mob.getTarget() == null
                && (mob.distanceTo(owner) >= distance || owner.isCrouching());
    }

    @Override
    public boolean canUse() {
        owner = mob.getOwner();
        if (canFollow(startDistance)) return true;
        owner = null;
        return false;
    }

    @Override
    public boolean canContinueToUse() {
        return canFollow(stopDistance);
    }

    @Override
    public void start() {
        delay = 0;
        waterCost = mob.getPathfindingMalus(PathType.WATER);
        mob.setPathfindingMalus(PathType.WATER, 0);
    }

    @Override
    public boolean requiresUpdateEveryTick() {
        return true;
    }

    @Override
    public void tick() {
        if (!canFollow(stopDistance)) return;
        mob.getLookControl().setLookAt(owner, 180, 40);
        if (--delay > 0 && !owner.isCrouching()) return;
        delay = 20;
        Vec3 look = owner.getLookAngle().scale(1 + mob.getBbWidth() + mob.getBbHeight());
        boolean routed = mob.getNavigation().moveTo(owner.xo - look.x, owner.yo, owner.zo - look.z, speed);
        if (mob instanceof io.github.mcdia1.engender.entity.base.FriendlyAquatic
                || mob.getNavigation() instanceof net.minecraft.world.entity.ai.navigation.FlyingPathNavigation) return;
        if ((!routed || mob.isInWater() || mob.isInLava()) && !mob.isLeashed()
                && mob.distanceTo(owner) >= startDistance + 4) {
            teleportNearOwner();
        }
    }

    private void teleportNearOwner() {
        for (int x = -2; x <= 2; ++x) {
            for (int z = -2; z <= 2; ++z) {
                if (Math.abs(x) != 2 && Math.abs(z) != 2) continue;
                BlockPos pos = owner.blockPosition().offset(x, 0, z);
                if (!mob.level().hasChunkAt(pos) || !mob.level().getWorldBorder().isWithinBounds(pos)
                        || !mob.level().getBlockState(pos.below()).isFaceSturdy(mob.level(), pos.below(), Direction.UP)
                        || !mob.level().getFluidState(pos).isEmpty()) continue;
                Vec3 point = Vec3.atBottomCenterOf(pos);
                if (mob.level().noCollision(mob, mob.getBoundingBox().move(point.subtract(mob.position())))) {
                    mob.teleportTo(point.x, point.y, point.z);
                    mob.fallDistance = 0;
                    mob.getNavigation().stop();
                    return;
                }
            }
        }
    }

    @Override
    public void stop() {
        owner = null;
        mob.getNavigation().stop();
        mob.setPathfindingMalus(PathType.WATER, waterCost);
    }
}
