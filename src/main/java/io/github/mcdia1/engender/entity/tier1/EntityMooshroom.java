package io.github.mcdia1.engender.entity.tier1;

import io.github.mcdia1.engender.registry.EngenderSounds;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.storage.loot.LootTable;

public final class EntityMooshroom extends EntityCow {
    public EntityMooshroom(EntityType<? extends EntityMooshroom> type, Level level) {
        super(type, level);
        xpReward = 3;
    }

    @Override
    protected Block preferredGround() { return Blocks.MYCELIUM; }

    @Override
    protected InteractionResult mobInteract(Player player, InteractionHand hand) {
        ItemStack held = player.getItemInHand(hand);
        if (!isBaby() && isOwner(player) && held.is(Items.BOWL)) {
            return fillContainer(player, hand, Items.MUSHROOM_STEW);
        }
        // The original explicitly refused generic shearing. Manual shears leave the cow intact.
        if (!isBaby() && held.is(Items.SHEARS)) {
            if (level() instanceof ServerLevel server) {
                server.sendParticles(ParticleTypes.EXPLOSION, getX(), getEyeY(), getZ(), 1, 0, 0, 0, 0);
                for (int i = 0; i < 5; i++) spawnAtLocation(new ItemStack(Blocks.RED_MUSHROOM), getBbHeight());
                held.hurtAndBreak(16, player, LivingEntity.getSlotForHand(hand));
                playSound(SoundEvents.GENERIC_EXPLODE.value(), 0.5F, 0.5F);
            }
            return InteractionResult.sidedSuccess(level().isClientSide());
        }
        return super.mobInteract(player, hand);
    }

    @Override
    protected SoundEvent getHurtSound(DamageSource source) {
        if (source.is(DamageTypeTags.IS_PROJECTILE)) return EngenderSounds.PIERCE_WOOD.value();
        if (source.is(DamageTypeTags.IS_EXPLOSION)) return EngenderSounds.CRUSH_WOOD.value();
        return EngenderSounds.SLICE_WOOD.value();
    }

    @Override
    protected ResourceKey<LootTable> getDefaultLootTable() {
        return EntityType.MOOSHROOM.getDefaultLootTable();
    }
}
