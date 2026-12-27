package io.github.mcdia1.engender.entity.tier5;

import io.github.mcdia1.engender.entity.ai.FollowLeaderGoal;
import io.github.mcdia1.engender.entity.ai.FriendlyMeleeGoal;
import io.github.mcdia1.engender.entity.ai.FriendlyRangedGoal;
import io.github.mcdia1.engender.entity.base.FriendlyFlyer;
import io.github.mcdia1.engender.entity.base.FriendlyGolem;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.FlyingMob;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.goal.FloatGoal;
import net.minecraft.world.entity.ai.goal.RandomLookAroundGoal;
import net.minecraft.world.entity.ai.goal.RandomStrollGoal;
import io.github.mcdia1.engender.entity.projectile.HarmfulSnowball;
import net.minecraft.world.level.Level;

public final class EntityAbomniableSnowman extends FriendlyGolem {
    public EntityAbomniableSnowman(EntityType<? extends EntityAbomniableSnowman> type, Level level) {
        super(type, level, 2.5, 1, 15, false);
        xpReward = 50;
    }

    @Override
    protected void registerGoals() {
        super.registerGoals();
        goalSelector.addGoal(0, new FloatGoal(this));
        goalSelector.addGoal(2, new FollowLeaderGoal(this, 1.0, 48.0F, 8.0F));
        goalSelector.addGoal(3, new FriendlyMeleeGoal(this, 1.0));
        goalSelector.addGoal(5, new RandomStrollGoal(this, 0.67, 80));
        goalSelector.addGoal(8, new RandomLookAroundGoal(this));
        goalSelector.addGoal(2, new FriendlyRangedGoal(this, 1, 40, 40, 32, this::snowball) {
            @Override public boolean canUse() {
                LivingEntity enemy = getTarget();
                return super.canUse() && (distanceToSqr(enemy) > 100 || enemy instanceof FlyingMob
                        || enemy instanceof FriendlyFlyer || enemy.getY() > getY() + 4);
            }
            @Override protected void attack(boolean visible, float distance) {
                if (--delay > 0 || !visible) return;
                if (getHealth() <= getMaxHealth() / 2) {
                    if (delay <= -20 && delay >= -100 && delay % 2 == 0) snowball(target, 1);
                    if (delay <= -120) delay = 20;
                } else {
                    if (delay % 20 == 0) snowball(target, 2);
                    if (delay <= -80) delay = 40;
                }
            }
        });
    }

    @Override protected boolean leaps() { return false; }
    @Override public float modelScale() { return 2; }

    private void snowball(LivingEntity target, float power) {
        action(10);
        playSound(SoundEvents.SNOW_GOLEM_SHOOT, 1, 1);
        HarmfulSnowball shot = new HarmfulSnowball(this, power > 1 ? 8 : 4);
        launch(shot, target, target.getY(1) - 2, .25, 1.6F, 1);
    }
}
