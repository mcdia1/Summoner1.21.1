package io.github.mcdia1.engender.entity.ai;

import io.github.mcdia1.engender.entity.tier6.EntityChaosGuardian;
import io.github.mcdia1.engender.entity.base.EntityFriendlyCreature;
import java.util.EnumSet;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.Vec3;

public final class GuardGoal extends Goal {
    private final EntityFriendlyCreature mob;
    private BlockPos destination;

    public GuardGoal(EntityFriendlyCreature mob) {
        this.mob = mob;
        setFlags(EnumSet.of(Flag.MOVE));
    }

    @Override public boolean canUse() {
        return !(mob instanceof EntityChaosGuardian) && mob.guardPos() != null && mob.getTarget() == null && mob.combatReady() && !mob.isVehicle()
                && !mob.isPassenger() && mob.level().hasChunkAt(mob.guardPos());
    }

    @Override public void start() { destination = null; }
    @Override public void stop() { mob.getNavigation().stop(); }

    @Override public void tick() {
        BlockPos center = mob.guardPos();
        if (center == null) return;
        if (destination == null || mob.tickCount % 20 == 0 && mob.getRandom().nextInt(20) == 0) {
            BlockPos next = center.offset(mob.getRandom().nextInt(25) - 12, 0, mob.getRandom().nextInt(25) - 12);
            if (!mob.level().hasChunkAt(next)) return;
            destination = mob.level().getHeightmapPos(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, next);
        }
        if (!mob.level().hasChunkAt(destination)) return;
        Vec3 pos = Vec3.atBottomCenterOf(destination);
        double distance = mob.distanceToSqr(pos);
        if (distance <= 4) return;
        double reach = mob.getAttributeValue(Attributes.FOLLOW_RANGE);
        if (distance > reach * reach && mob.level().getWorldBorder().isWithinBounds(destination)
                && mob.level().noCollision(mob, mob.getBoundingBox().move(pos.subtract(mob.position())))) {
            mob.teleportTo(pos.x, pos.y, pos.z);
        } else if (mob.getNavigation().isDone()) mob.getNavigation().moveTo(pos.x, pos.y, pos.z, 1);
    }
}
