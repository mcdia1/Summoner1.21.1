package io.github.mcdia1.engender.entity.ai;

import io.github.mcdia1.engender.entity.base.EntityFriendlyCreature;
import net.minecraft.world.entity.ai.goal.Goal;

import java.util.Comparator;
import java.util.EnumSet;

public final class WildAdultGoal extends Goal {
    private final EntityFriendlyCreature child;
    private EntityFriendlyCreature adult;
    private int delay;

    public WildAdultGoal(EntityFriendlyCreature child) {
        this.child = child;
        setFlags(EnumSet.of(Flag.MOVE));
    }

    @Override
    public boolean canUse() {
        if (!child.isBaby() || !child.isWild()) return false;
        adult = child.level().getEntitiesOfClass(EntityFriendlyCreature.class, child.getBoundingBox().inflate(16),
                mob -> mob.getType() == child.getType() && !mob.isBaby() && mob.isWild() && mob.isAlive())
                .stream().min(Comparator.comparingDouble(child::distanceToSqr)).orElse(null);
        if (canContinueToUse()) return true;
        adult = null;
        return false;
    }

    @Override
    public boolean canContinueToUse() {
        return adult != null && adult.isAlive() && adult.level() == child.level() && adult.isWild()
                && !adult.isBaby() && child.isWild() && child.isBaby()
                && child.distanceToSqr(adult) >= 16 && child.distanceToSqr(adult) <= 256;
    }

    @Override
    public void tick() {
        if (--delay <= 0) {
            delay = adjustedTickDelay(20);
            child.getNavigation().moveTo(adult, 1.25);
        }
    }

    @Override
    public void stop() {
        child.getNavigation().stop();
        adult = null;
        delay = 0;
    }
}
