package io.github.mcdia1.engender.item;

import io.github.mcdia1.engender.EngenderMod;
import io.github.mcdia1.engender.entity.base.EntityFriendlyCreature;
import io.github.mcdia1.engender.registry.EngenderItems;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.player.PlayerInteractEvent;

/** Handle tools before species-specific mounting, trading and feeding take the click. */
@EventBusSubscriber(modid = EngenderMod.MOD_ID)
public final class FriendlyInteractions {
    private FriendlyInteractions() {}

    @SubscribeEvent
    public static void interact(PlayerInteractEvent.EntityInteract event) {
        Player player = event.getEntity();
        if (!(event.getTarget() instanceof EntityFriendlyCreature mob) || player.isSpectator() || !mob.isAlive()) return;
        ItemStack held = event.getItemStack();
        Item item = held.getItem();
        InteractionResult result;
        if (held.isEmpty() && player.isCrouching() && mob.isOwner(player) && mob.guardPos() != null) {
            if (!player.level().isClientSide()) mob.guard(null);
            result = InteractionResult.sidedSuccess(player.level().isClientSide());
        } else if (item instanceof CarrierItem || item instanceof LearningBook || item instanceof CleaverItem
                || item instanceof OrderItem && item != EngenderItems.get("trainingstick") && item.getUseDuration(held, player) == 0) {
            result = item.interactLivingEntity(held, player, mob, event.getHand());
        } else return;
        event.setCancellationResult(result);
        event.setCanceled(true);
    }
}
