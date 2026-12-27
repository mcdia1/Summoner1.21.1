package io.github.mcdia1.engender.entity.tier4;

import io.github.mcdia1.engender.entity.base.FriendlyFuse;
import io.github.mcdia1.engender.entity.tier3.EntitySpider;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LightningBolt;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;

public final class EntityCreeder extends EntitySpider {
    private static final EntityDataAccessor<Boolean> IGNITED =
            SynchedEntityData.defineId(EntityCreeder.class, EntityDataSerializers.BOOLEAN);

    @Override protected void defineSynchedData(SynchedEntityData.Builder builder) {
        super.defineSynchedData(builder);
        builder.define(IGNITED, false);
    }

    public EntityCreeder(EntityType<? extends EntityCreeder> type, Level level) {
        super(type, level);
        xpReward = 10;
    }

    @Override protected boolean usesPounce() { return false; }
    @Override public float modelScale() { return 1 + action() * .01F; }

    @Override
    public boolean doHurtTarget(Entity victim) {
        if (!super.doHurtTarget(victim)) return false;
        if (variant() == 1 && level() instanceof ServerLevel world) {
            LightningBolt bolt = EntityType.LIGHTNING_BOLT.create(world);
            if (bolt != null) {
                bolt.moveTo(victim.position());
                bolt.setVisualOnly(true);
                world.addFreshEntity(bolt);
                victim.thunderHit(world, bolt);
            }
        }
        return true;
    }

    private final FriendlyFuse fuse = new FriendlyFuse(this, IGNITED, true);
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
