package io.github.mcdia1.engender.block;

import io.github.mcdia1.engender.entity.tier6.EntityChaosGuardian;
import io.github.mcdia1.engender.entity.EntityPortal;
import io.github.mcdia1.engender.entity.base.EntityFriendlyCreature;
import io.github.mcdia1.engender.entity.base.FlyingBoss;
import io.github.mcdia1.engender.entity.tier4.EntityGhast;
import io.github.mcdia1.engender.entity.tier4.EntityShulker;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;

public final class GuardBlock extends Block {
    public GuardBlock() {
        super(Properties.of().strength(5, 6000000).sound(SoundType.METAL).lightLevel(state -> 15));
    }

    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
        if (player.isSpectator()) return InteractionResult.FAIL;
        if (level instanceof ServerLevel world) {
            for (EntityFriendlyCreature mob : world.getEntitiesOfClass(EntityFriendlyCreature.class,
                    player.getBoundingBox().inflate(48), e -> e.isAlive() && !e.isBaby() && e.isOwner(player))) {
                if (mob instanceof EntityChaosGuardian guardian) {
                    guardian.standGuard(player, pos);
                    continue;
                }
                if (mob instanceof EntityGhast || mob instanceof EntityShulker || mob instanceof FlyingBoss || mob instanceof EntityPortal) continue;
                mob.guard(pos);
                mob.spawnAnim();
            }
            world.playSound(null, pos, SoundEvents.ZOMBIE_VILLAGER_CONVERTED, SoundSource.BLOCKS, 1, 1);
        }
        return InteractionResult.sidedSuccess(level.isClientSide());
    }

    @Override
    public void animateTick(BlockState state, Level level, BlockPos pos, RandomSource random) {
        level.addParticle(ParticleTypes.END_ROD, pos.getX() + .5, pos.getY() + 1.1, pos.getZ() + .5, 0, 0, 0);
    }
}
