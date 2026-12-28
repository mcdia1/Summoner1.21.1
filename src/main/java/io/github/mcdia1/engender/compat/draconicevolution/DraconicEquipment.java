package io.github.mcdia1.engender.compat.draconicevolution;

import com.brandon3055.draconicevolution.api.capability.DECapabilities;
import com.brandon3055.draconicevolution.api.capability.ModuleHost;
import com.brandon3055.draconicevolution.init.EquipCfg;
import com.brandon3055.draconicevolution.items.equipment.IModularArmor;
import com.brandon3055.draconicevolution.items.equipment.ModularBow;
import com.brandon3055.draconicevolution.items.equipment.ModularSword;
import com.brandon3055.draconicevolution.items.tools.DraconiumCapacitor;
import io.github.mcdia1.engender.entity.base.EntityFriendlyCreature;
import io.github.mcdia1.engender.entity.tier3.EntitySkeleton;
import io.github.mcdia1.engender.entity.tier3.EntityZombie;
import javax.annotation.Nullable;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.damagesource.DamageTypes;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.enchantment.EnchantmentEffectComponents;
import net.minecraft.world.item.enchantment.EnchantmentHelper;
import net.neoforged.neoforge.event.entity.living.LivingDamageEvent;

final class DraconicEquipment {
    private static final EquipmentSlot[] SLOTS = {EquipmentSlot.CHEST, EquipmentSlot.MAINHAND, EquipmentSlot.OFFHAND};

    private DraconicEquipment() {}

    private static boolean supportsEquipment(EntityFriendlyCreature mob) {
        // Do not implicitly opt in pig zombies, prison zombies or other subclasses.
        return mob.getClass() == EntityZombie.class || mob.getClass() == EntitySkeleton.class;
    }

    @Nullable
    private static EquipmentSlot slotFor(EntityFriendlyCreature mob, ItemStack stack) {
        if (stack.isEmpty()) return null;
        if (stack.getItem() instanceof IModularArmor) return EquipmentSlot.CHEST;
        if (stack.getItem() instanceof DraconiumCapacitor) return EquipmentSlot.OFFHAND;
        if (stack.getItem() instanceof ModularSword || mob instanceof EntitySkeleton && stack.getItem() instanceof ModularBow)
            return EquipmentSlot.MAINHAND;
        return null;
    }

    static boolean equipped(EntityFriendlyCreature mob, EquipmentSlot slot) {
        return supportsEquipment(mob) && slotFor(mob, mob.getItemBySlot(slot)) == slot;
    }

    static InteractionResult interact(EntityFriendlyCreature mob, Player player, InteractionHand hand) {
        if (!supportsEquipment(mob) || hand != InteractionHand.MAIN_HAND || !mob.isOwner(player) || player.isSpectator()
                || mob.isBaby() || mob.isPassenger() || mob.isUsingItem()) return InteractionResult.PASS;
        ItemStack offered = player.getItemInHand(hand);
        EquipmentSlot slot = slotFor(mob, offered);
        if (offered.isEmpty() && player.isShiftKeyDown()) {
            for (EquipmentSlot candidate : SLOTS) {
                if (equipped(mob, candidate)) {
                    slot = candidate;
                    break;
                }
            }
        } else if (slot == null || offered.getCount() != 1
                || slot == EquipmentSlot.CHEST && !offered.canEquip(slot, mob)) {
            return InteractionResult.PASS;
        }
        if (slot == null) return InteractionResult.PASS;
        ItemStack previous = mob.getItemBySlot(slot);
        if (!player.isCreative() && EnchantmentHelper.has(previous, EnchantmentEffectComponents.PREVENT_ARMOR_CHANGE))
            return InteractionResult.FAIL;
        if (!mob.level().isClientSide()) {
            // Swap entire stacks. The native slots persist and sync every module and OP component.
            player.setItemInHand(hand, previous);
            mob.setItemSlot(slot, offered);
            mob.setPersistenceRequired();
        }
        return InteractionResult.sidedSuccess(mob.level().isClientSide());
    }

    static void afterMelee(LivingDamageEvent.Post event) {
        if (event.getNewDamage() <= 0 || !event.getSource().is(DamageTypes.MOB_ATTACK)
                || !(event.getSource().getDirectEntity() instanceof EntityFriendlyCreature mob)
                || mob.level().isClientSide() || !supportsEquipment(mob)) return;
        ItemStack stack = mob.getMainHandItem();
        if (!(stack.getItem() instanceof ModularSword sword)) return;
        // DE's onLeftClickEntity only runs for players. Use its cost, without a second attack or AoE.
        long cost;
        try (ModuleHost host = DECapabilities.getHost(stack)) {
            if (host == null) return;
            cost = (long) (EquipCfg.energyAttack * sword.getAttackDamage(host, stack));
        }
        if (cost > 0) sword.extractEnergy(null, stack, cost);
    }

    static boolean canShoot(EntitySkeleton skeleton) {
        ItemStack stack = skeleton.getMainHandItem();
        if (!(stack.getItem() instanceof ModularBow bow)) return false;
        long cost = ModularBow.calculateShotEnergy(stack, skeleton.registryAccess());
        return cost >= 0 && bow.getEnergyStored(stack) >= cost;
    }

    /** Full-draw damage at the target. A non-player cannot use ModularBow.releaseUsing. */
    static float fireBow(EntitySkeleton skeleton) {
        ItemStack stack = skeleton.getMainHandItem();
        if (!(stack.getItem() instanceof ModularBow bow) || skeleton.level().isClientSide()) return 0;
        float damage = ModularBow.calculateDamage(stack, skeleton.registryAccess());
        long cost = ModularBow.calculateShotEnergy(stack, skeleton.registryAccess());
        if (!Float.isFinite(damage) || damage <= 0 || cost < 0 || bow.getEnergyStored(stack) < cost) return 0;
        if (cost > 0 && bow.extractEnergy(null, stack, cost) != cost) return 0;
        return damage;
    }
}
