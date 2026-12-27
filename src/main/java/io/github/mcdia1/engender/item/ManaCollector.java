package io.github.mcdia1.engender.item;

import java.util.List;
import net.minecraft.core.component.DataComponents;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Rarity;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.component.CustomData;
import net.minecraft.world.level.Level;

public final class ManaCollector extends Item {
    public enum Channel { MANA, ENTROPY, BOTH }
    private static final int[] MANA = {1000, 1500, 3000, 5000, 10000, 35000, 75000, 125000, 250000, 1000000};
    private static final int[] ENTROPY = {20, 40, 80, 150, 400, 750, 1000, 2000, 5000, 10000};
    private final Channel channel;

    public ManaCollector(Channel channel) {
        super(new Properties().stacksTo(1).rarity(Rarity.EPIC));
        this.channel = channel;
    }

    public ItemStack creativeStack(boolean full) {
        ItemStack stack = OrderItem.rankedStack(this, channel == Channel.BOTH ? 0 : 9);
        if (full) {
            charge(stack, false, Integer.MAX_VALUE);
            charge(stack, true, Integer.MAX_VALUE);
        }
        return stack;
    }

    private static CompoundTag data(ItemStack stack) {
        return stack.getOrDefault(DataComponents.CUSTOM_DATA, CustomData.EMPTY).copyTag();
    }

    public int capacity(ItemStack stack, boolean entropy) {
        if (!stack.is(this)) return 0;
        if (channel == Channel.BOTH) return Integer.MAX_VALUE;
        if (entropy != (channel == Channel.ENTROPY)) return 0;
        return (entropy ? ENTROPY : MANA)[Math.clamp(data(stack).getInt("Rank"), 0, 9)];
    }

    public int balance(ItemStack stack, boolean entropy) {
        return Math.clamp(data(stack).getInt(entropy ? "entropy" : "mana"), 0, capacity(stack, entropy));
    }

    private void store(ItemStack stack, boolean entropy, int amount) {
        CompoundTag tag = data(stack);
        tag.putInt(entropy ? "entropy" : "mana", amount);
        stack.set(DataComponents.CUSTOM_DATA, CustomData.of(tag));
    }

    public int charge(ItemStack stack, boolean entropy, int offered) {
        int current = balance(stack, entropy);
        int accepted = Math.clamp(offered, 0, capacity(stack, entropy) - current);
        if (accepted > 0) store(stack, entropy, current + accepted);
        return accepted;
    }

    public int drain(ItemStack stack, boolean entropy, int requested) {
        int current = balance(stack, entropy);
        int taken = Math.clamp(requested, 0, current);
        if (taken > 0) store(stack, entropy, current - taken);
        return taken;
    }

    /** Re-read the inventory when an orb arrives. Never deposit into a cached stack after a slot change. */
    public static int deposit(Player player, ItemStack expected, boolean entropy, int amount) {
        if (player.level().isClientSide() || !player.isAlive() || player.isSpectator()
                || !(expected.getItem() instanceof ManaCollector item)) return 0;
        Inventory inventory = player.getInventory();
        for (int i = 0; i < inventory.getContainerSize(); i++) {
            if (inventory.getItem(i) == expected) return item.charge(expected, entropy, amount);
        }
        return 0;
    }

    public interface Orb {
        boolean entropy();
        void attract(Player player, ItemStack stack);
    }

    @Override
    public void inventoryTick(ItemStack stack, Level level, Entity holder, int slot, boolean selected) {
        if (!(level instanceof ServerLevel world) || !(holder instanceof Player player)
                || !player.isAlive() || player.isSpectator()) return;
        for (Entity entity : world.getEntities(player, player.getBoundingBox().inflate(24), e -> e instanceof Orb)) {
            Orb orb = (Orb)entity;
            if (balance(stack, orb.entropy()) < capacity(stack, orb.entropy())) orb.attract(player, stack);
        }
    }

    @Override public boolean isFoil(ItemStack stack) { return true; }
    @Override public boolean isBarVisible(ItemStack stack) { return channel != Channel.BOTH; }
    @Override public int getBarColor(ItemStack stack) { return channel == Channel.ENTROPY ? 0xff4444 : 0x44ddff; }
    @Override public int getBarWidth(ItemStack stack) {
        boolean entropy = channel == Channel.ENTROPY;
        int current = balance(stack, entropy);
        int max = capacity(stack, entropy);
        return current == 0 ? 0 : current >= max * .75 ? 13 : current >= max * .5 ? 10 : current >= max * .25 ? 7 : 3;
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> lines, TooltipFlag flag) {
        lines.add(Component.translatable("tooltip.ageofminecraft.cost",
                balance(stack, false) + "/" + capacity(stack, false), balance(stack, true) + "/" + capacity(stack, true)));
    }
}
