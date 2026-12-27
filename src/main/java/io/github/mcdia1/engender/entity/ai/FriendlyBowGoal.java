package io.github.mcdia1.engender.entity.ai;

import io.github.mcdia1.engender.entity.base.FriendlySpecies;
import java.util.function.BiConsumer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.Items;

public final class FriendlyBowGoal extends FriendlyRangedGoal {
    private final int cooldown;

    public FriendlyBowGoal(FriendlySpecies mob, double speed, int cooldown, float range,
                           BiConsumer<LivingEntity, Float> shoot) {
        super(mob, speed, cooldown, cooldown, range, shoot);
        this.cooldown = cooldown;
    }

    @Override public boolean canUse() { return super.canUse() && mob.getMainHandItem().is(Items.BOW); }

    @Override
    protected void attack(boolean visible, float distance) {
        if (mob.isUsingItem()) {
            if (sight < -60) mob.stopUsingItem();
            else if (visible && mob.getTicksUsingItem() >= 20) {
                mob.stopUsingItem();
                if (distance * distance < radius * radius * .1F) mob.doHurtTarget(target);
                else shoot.accept(target, 1F);
                delay = cooldown;
            }
        } else if (--delay <= 0 && sight >= -60) mob.startUsingItem(InteractionHand.MAIN_HAND);
    }

    @Override public void stop() {
        if (mob.getUseItem().is(Items.BOW)) mob.stopUsingItem();
        super.stop();
    }
}
