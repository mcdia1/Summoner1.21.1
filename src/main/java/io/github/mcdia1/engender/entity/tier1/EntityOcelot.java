package io.github.mcdia1.engender.entity.tier1;

import io.github.mcdia1.engender.entity.ai.FollowLeaderGoal;
import io.github.mcdia1.engender.entity.ai.FriendlyLeapGoal;
import io.github.mcdia1.engender.entity.ai.FriendlyMeleeGoal;
import io.github.mcdia1.engender.entity.base.FriendlySpecies;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.ai.goal.FloatGoal;
import net.minecraft.world.entity.ai.goal.RandomStrollGoal;
import net.minecraft.world.entity.ai.util.DefaultRandomPos;
import net.minecraft.world.entity.monster.Creeper;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

public final class EntityOcelot extends FriendlySpecies {
    public EntityOcelot(EntityType<? extends EntityOcelot> type, Level level) {
        super(type, level);
        xpReward = 1;
    }

    @Override
    protected void registerGoals() {
        super.registerGoals();
        goalSelector.addGoal(1, new FloatGoal(this));
        goalSelector.addGoal(2, new FollowLeaderGoal(this, 1.33, 15.0F, 4.0F));
        goalSelector.addGoal(3, new FriendlyLeapGoal(this, 0.3F, 0.6F, 0.8F, 0.5F, 3.0, 20.0));
        goalSelector.addGoal(4, new FriendlyMeleeGoal(this, 1.33));
        goalSelector.addGoal(5, new RandomStrollGoal(this, 0.8, 80));
    }

    @Override
    public void aiStep() {
        super.aiStep();
        if (!(level() instanceof ServerLevel world) || !isAlive()) return;
        if (tickCount % 40 != 0 || !combatReady()) return;
        for (Creeper creeper : world.getEntitiesOfClass(Creeper.class, getBoundingBox().inflate(16))) {
            if (!creeper.isAlive() || distanceToSqr(creeper) > 36) continue;
            Vec3 escape = DefaultRandomPos.getPosAway(creeper, 16, 7, position());
            if (escape != null) creeper.getNavigation().moveTo(escape.x, escape.y, escape.z, 1.75);
        }
    }

    @Override public boolean causeFallDamage(float distance, float multiplier, DamageSource source) { return false; }
}
