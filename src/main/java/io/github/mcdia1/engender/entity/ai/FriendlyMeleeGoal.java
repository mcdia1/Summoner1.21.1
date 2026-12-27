package io.github.mcdia1.engender.entity.ai;

import io.github.mcdia1.engender.entity.base.EntityFriendlyCreature;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.goal.Goal;

import java.util.EnumSet;

public class FriendlyMeleeGoal extends Goal {
    private final EntityFriendlyCreature mob;
    private final double speed;

    public FriendlyMeleeGoal(EntityFriendlyCreature mob, double speed) {
        this.mob = mob;
        this.speed = speed;
        setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK));
    }

    @Override
    public boolean canUse() {
        return mob.combatReady() && !mob.isVehicle() && !mob.shouldFlee() && mob.validMeleeTarget(mob.getTarget());
    }

    @Override
    public void start() {
        mob.setAggressive(true);
    }

    @Override
    public boolean requiresUpdateEveryTick() {
        return true;
    }

    @Override
    public void tick() {
        LivingEntity target = mob.getTarget();
        if (!canUse()) return;
        mob.getLookControl().setLookAt(target, 30, 30);
        if (mob.distanceToSqr(target) > mob.meleeReachSquared(target)) {
            mob.getNavigation().moveTo(target, speed);
        } else {
            mob.getNavigation().stop();
            mob.tryMelee(target);
        }
    }

    @Override
    public void stop() {
        mob.setAggressive(false);
        mob.getNavigation().stop();
    }
}
