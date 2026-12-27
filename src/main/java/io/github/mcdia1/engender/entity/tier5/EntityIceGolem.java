package io.github.mcdia1.engender.entity.tier5;

import io.github.mcdia1.engender.entity.ai.FollowLeaderGoal;
import io.github.mcdia1.engender.entity.ai.FriendlyMeleeGoal;
import io.github.mcdia1.engender.entity.ai.FriendlyRangedGoal;
import io.github.mcdia1.engender.entity.base.FriendlyFlyer;
import io.github.mcdia1.engender.entity.base.FriendlyGolem;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.FlyingMob;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.goal.FloatGoal;
import net.minecraft.world.entity.ai.goal.RandomLookAroundGoal;
import net.minecraft.world.entity.ai.goal.RandomStrollGoal;
import io.github.mcdia1.engender.entity.projectile.HarmfulSnowball;
import net.minecraft.world.level.Level;

public final class EntityIceGolem extends FriendlyGolem {
    public EntityIceGolem(EntityType<? extends EntityIceGolem> type, Level level) {
        super(type, level, .75, .45, 10, false);
        xpReward = 20;
    }

    @Override
    protected void registerGoals() {
        super.registerGoals();
        goalSelector.addGoal(0, new FloatGoal(this));
        goalSelector.addGoal(2, new FollowLeaderGoal(this, 1.0, 48.0F, 8.0F));
        goalSelector.addGoal(5, new RandomStrollGoal(this, 0.67, 80));
        goalSelector.addGoal(8, new RandomLookAroundGoal(this));
        goalSelector.addGoal(2, new FriendlyRangedGoal(this, 1, 40, 40, 32, this::snowball) {
            @Override public boolean canUse() {
                LivingEntity enemy = getTarget();
                return super.canUse() && (distanceToSqr(enemy) > 100 || enemy instanceof FlyingMob
                        || enemy instanceof FriendlyFlyer || enemy.getY() > getY() + 4);
            }
        });
        goalSelector.addGoal(3, new FriendlyMeleeGoal(this, 1));
    }

    private void snowball(LivingEntity target, float power) {
        action(10);
        playSound(SoundEvents.SNOW_GOLEM_SHOOT, 1, 1);
        HarmfulSnowball shot = new HarmfulSnowball(this, 4);
        launch(shot, target, target.getY(1) - 2, .25, 1.6F, 1);
    }

    @Override
    public void aiStep() {
        super.aiStep();
        if (!(level() instanceof ServerLevel world) || !isAlive()) return;
        if (isInWaterRainOrBubble() || world.getBiome(blockPosition()).value().getBaseTemperature() > 1) {
            hurt(damageSources().onFire(), 1);
        }
    }
}
