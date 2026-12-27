package io.github.mcdia1.engender.item;

import java.util.List;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;

public final class FusionItem extends Item {
    public final int mana;
    public final int entropy;

    public FusionItem(int mana, int entropy) {
        super(new Properties().stacksTo(16));
        this.mana = mana;
        this.entropy = entropy;
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> lines, TooltipFlag flag) {
        lines.add(Component.translatable("tooltip.ageofminecraft.cost", mana, entropy));
    }
}
