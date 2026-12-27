package io.github.mcdia1.engender.entity.ai;

import io.github.mcdia1.engender.entity.base.FriendlySpecies;
import io.github.mcdia1.engender.registry.EngenderAttributes;
import java.util.EnumSet;
import java.util.function.BiConsumer;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.goal.Goal;

public class FriendlyRangedGoal extends Goal {
    protected final FriendlySpecies mob;
    private final double speed;
    private final int min, max;
    protected final float radius;
    protected final BiConsumer<LivingEntity, Float> shoot;
    protected LivingEntity target;
    protected int sight, delay = -1;

    public FriendlyRangedGoal(FriendlySpecies mob, double speed, int min, int max, float radius,
                              BiConsumer<LivingEntity, Float> shoot) {
        this.mob = mob;
        this.speed = speed;
        this.min = min;
        this.max = max;
        this.radius = radius;
        this.shoot = shoot;
        setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK));
    }

    @Override public boolean canUse() { return mob.combatReady() && mob.validTarget(mob.getTarget()); }
    @Override public boolean canContinueToUse() { return canUse() && mob.getTarget() == target; }
    @Override public boolean requiresUpdateEveryTick() { return true; }
    @Override public void start() { target = mob.getTarget(); }

    @Override
    public void tick() {
        if (!canContinueToUse()) return;
        boolean visible = mob.hasLineOfSight(target);
        sight = visible ? Math.max(0, sight) + 1 : Math.min(0, sight) - 1;
        float distance = mob.distanceTo(target);
        if (distance <= radius && sight >= 20 || speed == 0) mob.getNavigation().stop();
        else mob.getNavigation().moveTo(target, speed);
        mob.getLookControl().setLookAt(target, 30, 30);
        attack(visible, distance);
    }

    protected void attack(boolean visible, float distance) {
        float ratio = distance / radius;
        if (delay > 0 && --delay > 0) return;
        if (delay == 0 && visible) shoot.accept(target, Mth.clamp(ratio, .1F, 1F));
        delay = Math.max(1, Mth.floor(min + (max - min) * ratio
                - mob.getAttributeBaseValue(EngenderAttributes.DEXTERITY) * .2));
    }

    @Override
    public void stop() {
        target = null;
        sight = 0;
        delay = -1;
        mob.getNavigation().stop();
    }
}
