package io.github.mcdia1.engender.item;

import io.github.mcdia1.engender.EngenderMod;
import io.github.mcdia1.engender.compat.LegacyStacks;
import io.github.mcdia1.engender.compat.LegacyUuid;
import io.github.mcdia1.engender.compat.cataclysm.LeviathanCompat;
import io.github.mcdia1.engender.compat.cataclysm.LeviathanHooks;
import io.github.mcdia1.engender.entity.base.EntityFriendlyCreature;
import io.github.mcdia1.engender.entity.tier4.EntityShulker;
import io.github.mcdia1.engender.entity.tier5.EntityEnderDragon;
import io.github.mcdia1.engender.entity.tier6.EntityChaosGuardian;
import io.github.mcdia1.engender.registry.EngenderItems;
import java.util.UUID;
import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.Tag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.item.ItemEntity;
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

    @Nullable
    public static CompoundTag snapshot(ItemStack stack) {
        CustomData captured = stack.get(EngenderItems.CAPTURED.get());
        if (captured != null) return captured.copyTag();
        CustomData legacy = stack.get(DataComponents.CUSTOM_DATA);
        if (legacy == null) return null;
        CompoundTag data = legacy.copyTag();
        if (!data.contains("Entity", Tag.TAG_COMPOUND)) return null;
        return data.getCompound("Entity");
    }

    private static void clearSnapshot(ItemStack stack) {
        if (stack.has(EngenderItems.CAPTURED.get())) {
            stack.remove(EngenderItems.CAPTURED.get());
            return;
        }
        CustomData legacy = stack.get(DataComponents.CUSTOM_DATA);
        if (legacy == null) return;
        CompoundTag data = legacy.copyTag();
        if (!data.contains("Entity")) return;
        for (String key : new String[]{"Entity", "EntityName", "IsBoss", "IsHero", "WitherStorm"}) data.remove(key);
        if (data.isEmpty()) stack.remove(DataComponents.CUSTOM_DATA);
        else stack.set(DataComponents.CUSTOM_DATA, CustomData.of(data));
    }

    @Override
    public boolean isFoil(ItemStack stack) {
        return stack.has(EngenderItems.CAPTURED.get())
                || stack.getOrDefault(DataComponents.CUSTOM_DATA, CustomData.EMPTY).contains("Entity");
    }

    @Nullable
    private static UUID carrierOwner(Mob mob) {
        if (mob instanceof EntityFriendlyCreature friendly) {
            return friendly.hasLimitedLife() ? null : friendly.getOwnerUUID();
        }
        return LeviathanCompat.ownerId(mob);
    }

    @Override
    public InteractionResult interactLivingEntity(ItemStack stack, Player player, LivingEntity target, InteractionHand hand) {
        if (!(target instanceof Mob mob) || !mob.isAlive() || mob.isRemoved() || player.isSpectator()
                || !player.getUUID().equals(carrierOwner(mob)) || mob.isVehicle() || mob.isPassenger()
                || mob.isLeashed() || stack.getCount() != 1 || isFoil(stack)) return InteractionResult.FAIL;
        if (player.level().isClientSide()) return InteractionResult.SUCCESS;
        CompoundTag data = new CompoundTag();
        if (!mob.save(data)) return InteractionResult.FAIL;
        data.remove("GPX");
        data.remove("GPY");
        data.remove("GPZ");
        data.remove("GuardDimension");
        stack.set(EngenderItems.CAPTURED.get(), CustomData.of(data));
        if (mob instanceof LeviathanHooks boss) {
            // The native grab goal normally removes its tongue. It will no longer tick in storage.
            Entity tongue = boss.getTongue();
            if (tongue != null && LeviathanCompat.isCaster(tongue, mob)) tongue.discard();
        }
        mob.discard();
        return InteractionResult.CONSUME;
    }

    @Override
    public boolean onEntityItemUpdate(ItemStack stack, ItemEntity entity) {
        if (entity.level() instanceof ServerLevel && entity.tickCount <= 1) {
            if (entity.getAge() == 0) entity.setPickUpDelay(40);
            entity.setUnlimitedLifetime();
        }
        return false;
    }

    @Override
    public void onDestroyed(ItemEntity entity, DamageSource source) {
        // ItemEntity calls this for lethal damage, never for pickup or dimension unload.
        if (entity.level() instanceof ServerLevel world && !entity.isRemoved()) {
            ItemStack stack = entity.getItem();
            if (!isFoil(stack) || release(stack, world, entity.position(), null)) return;
            // The damage hook cannot cancel discard. Rescue a blocked snapshot once, out of the damage loop.
            ItemEntity recovery = new ItemEntity(world, entity.getX(), entity.getY(), entity.getZ(), stack.copy());
            recovery.setInvulnerable(true);
            recovery.setUnlimitedLifetime();
            recovery.setPickUpDelay(40);
            if (!world.addFreshEntity(recovery))
                com.mojang.logging.LogUtils.getLogger().warn("Unable to recover carrier at {}", entity.blockPosition());
        }
    }

    @Override
    public InteractionResult useOn(UseOnContext context) {
        BlockPos pos = SummonItem.placement(context);
        ItemStack stack = context.getItemInHand();
        Player player = context.getPlayer();
        if (pos == null || !isFoil(stack) || player == null || player.isSpectator()) return InteractionResult.FAIL;
        if (!(context.getLevel() instanceof ServerLevel world)) return InteractionResult.SUCCESS;
        return release(stack, world, Vec3.atBottomCenterOf(pos), player) ? InteractionResult.CONSUME : InteractionResult.FAIL;
    }

    private static boolean release(ItemStack stack, ServerLevel world, Vec3 position, @Nullable Player player) {
        if (stack.getCount() != 1 || stack.has(EngenderItems.CAPTURED.get())
                && stack.getOrDefault(DataComponents.CUSTOM_DATA, CustomData.EMPTY).contains("Entity")) return false;
        CompoundTag data = snapshot(stack);
        if (data == null) return false;
        ResourceLocation key = ResourceLocation.tryParse(data.getString("id").toLowerCase(java.util.Locale.ROOT));
        if (key == null) return false;
        boolean leviathan = key.equals(LeviathanCompat.ID);
        if (leviathan) {
            if (!LeviathanCompat.available() || !stack.has(EngenderItems.CAPTURED.get())) return false;
        } else if (!key.getNamespace().equals(EngenderMod.MOD_ID)) return false;
        if (data.contains("Passengers") || !LegacyUuid.normalizeEntity(data)
                || !LegacyStacks.prepareEquipment(world.registryAccess(), data)) return false;
        for (ServerLevel level : world.getServer().getAllLevels()) {
            if (level.getEntity(data.getUUID("UUID")) != null) return false;
        }
        EntityType<?> type = BuiltInRegistries.ENTITY_TYPE.getOptional(key).orElse(null);
        if (type == null || !(type.create(world) instanceof Mob mob)) return false;
        if (leviathan ? !(mob instanceof LeviathanHooks) : !(mob instanceof EntityFriendlyCreature)) return false;
        try {
            mob.load(data);
        } catch (net.minecraft.ReportedException | IllegalArgumentException invalid) {
            return false;
        }
        UUID ownerId = carrierOwner(mob);
        if (!mob.isAlive() || ownerId == null || player != null && !ownerId.equals(player.getUUID())) return false;
        if (mob instanceof EntityChaosGuardian guardian) {
            // Use the same clearance as a new summon, without reinitializing shield or crystal timers.
            position = position.add(0, 8, 0);
            if (!guardian.fits(world, position) || player != null && !world.mayInteract(player, BlockPos.containing(position))) {
                return false;
            }
        } else if (mob instanceof EntityEnderDragon) {
            Player owner = player != null ? player : world.getPlayerByUUID(ownerId);
            position = (owner == null ? position : owner.position()).add(0, 4, 0);
        }
        mob.moveTo(position, mob.getYRot(), mob.getXRot());
        mob.setDeltaMovement(Vec3.ZERO);
        if (leviathan && (world.isOutsideBuildHeight(mob.blockPosition())
                || mob.getBoundingBox().maxY > world.getMaxBuildHeight())) return false;
        if (!world.noCollision(mob) || !world.getWorldBorder().isWithinBounds(mob.getBoundingBox())
                || !world.addFreshEntity(mob)) return false;
        if (player != null && mob instanceof EntityShulker) mob.startRiding(player);
        clearSnapshot(stack);
        return true;
    }
}
