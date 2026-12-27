package io.github.mcdia1.engender.entity.tier1;

import io.github.mcdia1.engender.entity.ai.FollowLeaderGoal;
import io.github.mcdia1.engender.entity.ai.FriendlyMeleeGoal;
import io.github.mcdia1.engender.entity.base.FriendlyFlyer;
import java.util.List;
import javax.annotation.Nullable;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.DifficultyInstance;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.SpawnGroupData;
import net.minecraft.world.entity.ai.goal.FloatGoal;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.ServerLevelAccessor;

public final class EntityParrot extends FriendlyFlyer {
    public EntityParrot(EntityType<? extends EntityParrot> type, Level level) {
        super(type, level);
        xpReward = 0;
    }

    @Override
    protected void registerGoals() {
        super.registerGoals();
        goalSelector.addGoal(0, new FloatGoal(this));
        goalSelector.addGoal(1, new FollowLeaderGoal(this, 1.33, 15.0F, 4.0F));
        goalSelector.addGoal(2, new FriendlyMeleeGoal(this, 1.0));
    }

    @Override
    public SpawnGroupData finalizeSpawn(ServerLevelAccessor world, DifficultyInstance difficulty,
            MobSpawnType reason, @Nullable SpawnGroupData group) {
        SpawnGroupData data = super.finalizeSpawn(world, difficulty, reason, group);
        variant(random.nextInt(5));
        return data;
    }

    @Override
    public void aiStep() {
        super.aiStep();
        if (!(level() instanceof ServerLevel world) || !isAlive()) return;
        if (isSilent() || random.nextInt(50) != 0) return;
        List<Mob> nearby = world.getEntitiesOfClass(Mob.class, getBoundingBox().inflate(20), m -> m != this && !m.isSilent());
        if (nearby.isEmpty()) return;
        String kind = BuiltInRegistries.ENTITY_TYPE.getKey(nearby.get(random.nextInt(nearby.size())).getType()).getPath();
        String path = "entity.parrot.imitate." + kind.replace("helpful", "");
        BuiltInRegistries.SOUND_EVENT.getOptional(ResourceLocation.withDefaultNamespace(path))
                .ifPresent(sound -> playSound(sound, .7F, .8F + random.nextFloat() * .4F));
    }

    @Override
    public void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        tag.putInt("Variant", variant());
    }

    @Override
    public void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        variant(Math.clamp(tag.getInt("Variant"), 0, 4));
    }
}
