package io.github.mcdia1.engender.item;

import io.github.mcdia1.engender.EngenderMod;
import io.github.mcdia1.engender.compat.cataclysm.LeviathanCompat;
import io.github.mcdia1.engender.entity.base.EntityFriendlyCreature;
import io.github.mcdia1.engender.registry.EngenderItems;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.entity.PartEntity;
import net.neoforged.neoforge.event.entity.player.PlayerInteractEvent;

/** Handle tools before species-specific mounting, trading and feeding take the click. */
@EventBusSubscriber(modid = EngenderMod.MOD_ID)
public final class FriendlyInteractions {
    private FriendlyInteractions() {}

    @SubscribeEvent
    public static void interact(PlayerInteractEvent.EntityInteract event) {
        Player player = event.getEntity();
        if (player.isSpectator() || !player.isAlive()) return;
        Entity target = event.getTarget();
        if (target instanceof PartEntity<?> part && LeviathanCompat.isPilot(part.getParent(), player)) {
            target = part.getParent();
        }
        if (!(target instanceof Mob mob) || !mob.isAlive()) return;
        ItemStack held = event.getItemStack();
        Item item = held.getItem();
        InteractionResult result;
        if (LeviathanCompat.isPilot(mob, player)) {
            if (item instanceof CarrierItem) {
                result = item.interactLivingEntity(held, player, mob, event.getHand());
            } else if ((held.isEmpty() || held.is(Items.SADDLE)) && !player.isShiftKeyDown()
                    && !mob.isVehicle() && !mob.isPassenger() && !player.isPassenger()) {
                result = player.level().isClientSide() ? InteractionResult.SUCCESS
                        : player.startRiding(mob) ? InteractionResult.CONSUME : InteractionResult.FAIL;
            } else return;
        } else if (!(mob instanceof EntityFriendlyCreature friendly)) {
            return;
        } else if (held.isEmpty() && player.isCrouching() && friendly.isOwner(player) && friendly.guardPos() != null) {
            if (!player.level().isClientSide()) friendly.guard(null);
            result = InteractionResult.sidedSuccess(player.level().isClientSide());
        } else if (item instanceof CarrierItem || item instanceof LearningBook || item instanceof CleaverItem
                || item instanceof OrderItem && item != EngenderItems.get("trainingstick") && item.getUseDuration(held, player) == 0) {
            result = item.interactLivingEntity(held, player, mob, event.getHand());
        } else return;
        event.setCancellationResult(result);
        event.setCanceled(true);
    }
}
