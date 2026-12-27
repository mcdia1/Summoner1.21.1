package io.github.mcdia1.engender.entity.ai;

import io.github.mcdia1.engender.entity.base.EntityFriendlyCreature;
import java.util.EnumSet;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.phys.Vec3;

public final class FriendlyLeapGoal extends Goal {
    private final EntityFriendlyCreature mob;
    private final double height, power, inertia, minSqr, maxSqr;
    private LivingEntity target;

    public FriendlyLeapGoal(EntityFriendlyCreature mob, double height, double speed, double factor,
                            double carry, double minSqr, double maxSqr) {
        this.mob = mob;
        this.height = height;
        power = speed * factor;
        inertia = 1 + carry;
        this.minSqr = minSqr;
        this.maxSqr = maxSqr;
        setFlags(EnumSet.of(Flag.MOVE, Flag.JUMP));
    }

    @Override
    public boolean canUse() {
        LivingEntity enemy = mob.getTarget();
        if (!mob.combatReady() || !mob.validTarget(enemy) || !mob.onGround() || mob.isVehicle()) return false;
        double dist = mob.distanceToSqr(enemy);
        if (dist < minSqr || dist > maxSqr || !mob.getRandom().nextBoolean()) return false;
        target = enemy;
        return true;
    }

    @Override
    public void start() {
        Vec3 dir = target.position().subtract(mob.position()).multiply(1, 0, 1).normalize();
        mob.getNavigation().stop();
        mob.setDeltaMovement(mob.getDeltaMovement().multiply(inertia, 0, inertia).add(dir.scale(power)).add(0, height, 0));
        mob.hasImpulse = true;
        if (mob.distanceToSqr(target) <= minSqr + 16 && mob.validTarget(target)) mob.doHurtTarget(target);
    }

    @Override public boolean canContinueToUse() { return !mob.onGround() && mob.validTarget(target); }
    @Override public void stop() { target = null; }
}
