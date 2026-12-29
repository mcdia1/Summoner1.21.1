package io.github.mcdia1.engender.client;

import io.github.mcdia1.engender.EngenderMod;
import io.github.mcdia1.engender.entity.base.EntityFriendlyCreature;
import io.github.mcdia1.engender.item.CarrierItem;
import io.github.mcdia1.engender.item.ManaCollector;
import io.github.mcdia1.engender.registry.EngenderItems;
import java.util.List;
import net.minecraft.client.renderer.item.ItemProperties;
import net.minecraft.core.component.DataComponents;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.CustomData;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.fml.event.lifecycle.FMLClientSetupEvent;

@EventBusSubscriber(value = Dist.CLIENT, modid = EngenderMod.MOD_ID)
public final class ClientItemProperties {
    private ClientItemProperties() {}

    @SubscribeEvent
    public static void setup(FMLClientSetupEvent event) {
        event.enqueueWork(() -> {
            ItemProperties.register(EngenderItems.get("carrier"), key("carrying"),
                    (stack, level, holder, seed) -> carrying(stack));
            for (String id : List.of("mana_collector", "entropy_collector")) {
                boolean entropy = id.equals("entropy_collector");
                ManaCollector collector = (ManaCollector) EngenderItems.get(id);
                ItemProperties.register(collector, key("percent"), (stack, level, holder, seed) -> {
                    int value = collector.balance(stack, entropy);
                    int max = collector.capacity(stack, entropy);
                    if (value <= 0 || max <= 0) return 0;
                    return value >= max * .75 ? 1 : value >= max * .5 ? .75F : value >= max * .25 ? .5F : .25F;
                });
            }
        });
    }

    private static ResourceLocation key(String id) {
        return ResourceLocation.fromNamespaceAndPath(EngenderMod.MOD_ID, id);
    }

    private static float carrying(ItemStack stack) {
        CompoundTag tag = CarrierItem.snapshot(stack);
        if (tag == null) return 0;
        CompoundTag flags = stack.has(EngenderItems.CAPTURED.get()) ? new CompoundTag()
                : stack.getOrDefault(DataComponents.CUSTOM_DATA, CustomData.EMPTY).copyTag();
        return carrying(tag, flags);
    }

    static float carrying(CompoundTag tag, CompoundTag flags) {
        String id = tag.getString("id").toLowerCase(java.util.Locale.ROOT);
        if (id.equals("ageofminecraft:chaosguardianhelpful")) return .7F;
        if (id.equals("cataclysm:the_leviathan")) return .8F;
        if (id.equals("ageofminecraft:witherstormbosshelpful") || flags.getBoolean("WitherStorm")) return 1;
        boolean boss = EntityFriendlyCreature.isBossType(id) || flags.getBoolean("IsBoss");
        return tag.getBoolean("Hero") || flags.getBoolean("IsHero") ? (boss ? .6F : .4F) : (boss ? .3F : .1F);
    }
}
