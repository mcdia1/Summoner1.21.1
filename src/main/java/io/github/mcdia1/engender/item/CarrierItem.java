package io.github.mcdia1.engender.item;

import io.github.mcdia1.engender.EngenderMod;
import io.github.mcdia1.engender.entity.base.EntityFriendlyCreature;
import io.github.mcdia1.engender.entity.tier4.EntityShulker;
import io.github.mcdia1.engender.entity.tier5.EntityEnderDragon;
import io.github.mcdia1.engender.registry.EngenderItems;
import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.CustomData;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.phys.Vec3;

public final class CarrierItem extends Item {
    public CarrierItem() {
        super(new Properties().stacksTo(1));
    }

    @Override
    public boolean isFoil(ItemStack stack) {
        return stack.has(EngenderItems.CAPTURED.get());
    }

    @Override
    public InteractionResult interactLivingEntity(ItemStack stack, Player player, LivingEntity target, InteractionHand hand) {
        if (!(target instanceof EntityFriendlyCreature mob) || !mob.isAlive() || player.isSpectator()
                || !mob.isOwner(player) || mob.isVehicle() || mob.isPassenger() || mob.hasLimitedLife()
                || mob.isLeashed() || isFoil(stack)) return InteractionResult.FAIL;
        if (player.level().isClientSide()) return InteractionResult.SUCCESS;
        CompoundTag data = new CompoundTag();
        if (!mob.save(data)) return InteractionResult.FAIL;
        data.remove("GPX");
        data.remove("GPY");
        data.remove("GPZ");
        data.remove("GuardDimension");
        stack.set(EngenderItems.CAPTURED.get(), CustomData.of(data));
        mob.discard();
        return InteractionResult.CONSUME;
    }

    @Override
    public InteractionResult useOn(UseOnContext context) {
        BlockPos pos = SummonItem.placement(context);
        ItemStack stack = context.getItemInHand();
        CustomData snapshot = stack.get(EngenderItems.CAPTURED.get());
        if (pos == null || snapshot == null) return InteractionResult.FAIL;
        if (!(context.getLevel() instanceof ServerLevel world)) return InteractionResult.SUCCESS;
        CompoundTag data = snapshot.copyTag();
        ResourceLocation key = ResourceLocation.tryParse(data.getString("id"));
        if (key == null || !key.getNamespace().equals(EngenderMod.MOD_ID)
                || data.contains("Passengers") || !data.hasUUID("UUID")) return InteractionResult.FAIL;
        for (ServerLevel level : world.getServer().getAllLevels()) {
            if (level.getEntity(data.getUUID("UUID")) != null) return InteractionResult.FAIL;
        }
        EntityType<?> type = BuiltInRegistries.ENTITY_TYPE.getOptional(key).orElse(null);
        if (type == null || !(type.create(world) instanceof EntityFriendlyCreature mob)) return InteractionResult.FAIL;
        try {
            mob.load(data);
        } catch (net.minecraft.ReportedException | IllegalArgumentException invalid) {
            return InteractionResult.FAIL;
        }
        if (!mob.isAlive() || !mob.isOwner(context.getPlayer()) || mob.hasLimitedLife()) return InteractionResult.FAIL;
        mob.moveTo(pos.getX() + .5, pos.getY(), pos.getZ() + .5, mob.getYRot(), mob.getXRot());
        if (mob instanceof EntityEnderDragon) mob.moveTo(context.getPlayer().position().add(0, 4, 0));
        mob.setDeltaMovement(Vec3.ZERO);
        if (!world.noCollision(mob) || !world.getWorldBorder().isWithinBounds(mob.getBoundingBox())
                || !world.addFreshEntity(mob)) return InteractionResult.FAIL;
        if (mob instanceof EntityShulker) mob.startRiding(context.getPlayer());
        stack.remove(EngenderItems.CAPTURED.get());
        return InteractionResult.CONSUME;
    }
}
