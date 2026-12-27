package io.github.mcdia1.engender.entity.tier3;

import io.github.mcdia1.engender.entity.ai.FollowLeaderGoal;
import io.github.mcdia1.engender.entity.ai.FriendlyMeleeGoal;
import io.github.mcdia1.engender.entity.base.FriendlyFuse;
import io.github.mcdia1.engender.entity.base.FriendlySpecies;
import io.github.mcdia1.engender.entity.tier1.EntityOcelot;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LightningBolt;
import net.minecraft.world.entity.ai.goal.AvoidEntityGoal;
import net.minecraft.world.entity.ai.goal.FloatGoal;
import net.minecraft.world.entity.ai.goal.RandomLookAroundGoal;
import net.minecraft.world.entity.ai.goal.RandomStrollGoal;
import net.minecraft.world.entity.animal.Ocelot;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;

public final class EntityCreeper extends FriendlySpecies {
    private static final EntityDataAccessor<Boolean> IGNITED =
            SynchedEntityData.defineId(EntityCreeper.class, EntityDataSerializers.BOOLEAN);

    @Override protected void defineSynchedData(SynchedEntityData.Builder builder) {
        super.defineSynchedData(builder);
        builder.define(IGNITED, false);
    }

    public EntityCreeper(EntityType<? extends EntityCreeper> type, Level level) {
        super(type, level);
        xpReward = 5;
    }

    @Override
    protected void registerGoals() {
        super.registerGoals();
        goalSelector.addGoal(0, new FloatGoal(this));
        goalSelector.addGoal(2, new FollowLeaderGoal(this, 1.0, 32.0F, 6.0F));
        goalSelector.addGoal(3, new FriendlyMeleeGoal(this, 1.2));
        goalSelector.addGoal(5, new RandomStrollGoal(this, 0.8, 80));
        goalSelector.addGoal(8, new RandomLookAroundGoal(this));
        goalSelector.addGoal(0, new AvoidEntityGoal<>(this, EntityOcelot.class, 6, 1.75, 1.25));
        goalSelector.addGoal(0, new AvoidEntityGoal<>(this, Ocelot.class, 6, 1.75, 1.25));
    }

    private final FriendlyFuse fuse = new FriendlyFuse(this, IGNITED, false);
    @Override public void thunderHit(ServerLevel level, LightningBolt bolt) { fuse.charge(); }

    @Override
    protected InteractionResult mobInteract(Player player, InteractionHand hand) {
        return player.getItemInHand(hand).is(Items.FLINT_AND_STEEL) ? fuse.light(player, hand) : super.mobInteract(player, hand);
    }

    @Override
    public void aiStep() {
        super.aiStep();
        if (!(level() instanceof ServerLevel world) || !isAlive()) return;
        fuse.tick(world);
    }

    @Override
    public void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        fuse.save(tag);
    }

    @Override
    public void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        fuse.read(tag);
    }
}
