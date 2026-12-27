package io.github.mcdia1.engender.item;

import io.github.mcdia1.engender.entity.base.EntityFriendlyCreature;
import net.minecraft.core.BlockPos;
import net.minecraft.core.component.DataComponents;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.common.DeferredSpawnEggItem;

import java.util.Optional;
import java.util.function.Supplier;

public final class FriendlySpawnEgg extends DeferredSpawnEggItem {
    public FriendlySpawnEgg(Supplier<? extends EntityType<? extends Mob>> type, int primary, int secondary) {
        super(type, primary, secondary, new Properties());
    }

    @Override
    public Optional<Mob> spawnOffspringFromSpawnEgg(Player player, Mob parent, EntityType<? extends Mob> type,
                                                   ServerLevel level, Vec3 pos, ItemStack stack) {
        if (!(parent instanceof EntityFriendlyCreature friendly) || !parent.isAlive()
                || type != parent.getType() || getType(stack) != type
                || (!friendly.isWild() && friendly.getOwnerUUID() == null)) return Optional.empty();
        Mob spawned = type.create(level, null, BlockPos.containing(pos), MobSpawnType.SPAWN_EGG, false, false);
        if (!(spawned instanceof EntityFriendlyCreature baby)) return Optional.empty();
        baby.moveTo(pos.x, pos.y, pos.z, parent.getYRot(), 0);
        baby.setBaby(true);
        baby.setOwnerId(friendly.getOwnerUUID());
        baby.setCustomName(stack.get(DataComponents.CUSTOM_NAME));
        if (!level.addFreshEntity(baby)) return Optional.empty();
        stack.consume(1, player);
        return Optional.of(baby);
    }
}
