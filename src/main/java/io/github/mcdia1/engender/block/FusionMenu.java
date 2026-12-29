package io.github.mcdia1.engender.block;

import io.github.mcdia1.engender.item.FusionItem;
import io.github.mcdia1.engender.item.ManaCollector;
import io.github.mcdia1.engender.registry.EngenderBlocks;
import net.minecraft.world.Container;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ContainerData;
import net.minecraft.world.inventory.SimpleContainerData;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;

public final class FusionMenu extends AbstractContainerMenu {
    static final int FIELD_COUNT = 8;

    public enum Status { IDLE, UNAVAILABLE, NEED_MANA, NEED_ENTROPY, OUTPUT_BLOCKED, RUNNING }
    private static final int FIRST_PLAYER = 3;
    private static final int HOTBAR = 30;
    private static final int END = 39;
    private final Container machine;
    private final ContainerData fields;

    public FusionMenu(int id, Inventory inventory) {
        this(id, inventory, new SimpleContainer(3), new SimpleContainerData(FIELD_COUNT));
    }

    FusionMenu(int id, Inventory inventory, Container machine, ContainerData fields) {
        super(EngenderBlocks.MENU.get(), id);
        checkContainerSize(machine, FIRST_PLAYER);
        checkContainerDataCount(fields, FIELD_COUNT);
        this.machine = machine;
        this.fields = fields;
        addSlot(new Slot(machine, 0, 79, 17) {
            @Override public boolean mayPlace(ItemStack stack) { return FusionRecipes.find(stack) != null; }
        });
        addSlot(new Slot(machine, 1, 27, 4) {
            @Override public boolean mayPlace(ItemStack stack) { return stack.getItem() instanceof ManaCollector; }
            @Override public int getMaxStackSize() { return 1; }
        });
        addSlot(new Slot(machine, 2, 79, 58) {
            @Override public boolean mayPlace(ItemStack stack) { return false; }
        });
        for (int row = 0; row < 3; row++) {
            for (int col = 0; col < 9; ++col) {
                addSlot(new Slot(inventory, 9 + col + row * 9, 8 + col * 18, 84 + row * 18));
            }
        }
        for (int col = 0; col < 9; ++col) addSlot(new Slot(inventory, col, 8 + col * 18, 142));
        addDataSlots(fields);
    }

    @Override public boolean stillValid(Player player) { return machine.stillValid(player); }
    public int progress() { return fields.get(0); }
    public int duration() { return fields.get(1); }
    public Status status() { return Status.values()[fields.get(7)]; }
    public int progressPixels() { return FusionRecipes.progressPixels(progress(), duration()); }

    public int mana() { return (fields.get(2) & 65535) | ((fields.get(3) & 65535) << 16); }
    public int power() { return fields.get(6) < 0 ? -1 : (fields.get(5) & 65535) | (fields.get(6) << 16); }
    public int entropy() { return fields.get(4); }

    @Override
    public ItemStack quickMoveStack(Player player, int index) {
        if (!stillValid(player) || index < 0 || index >= END) return ItemStack.EMPTY;
        Slot slot = slots.get(index);
        if (!slot.hasItem() || !slot.mayPickup(player)) return ItemStack.EMPTY;
        ItemStack source = slot.getItem();
        ItemStack original = source.copy();
        boolean moved;
        if (index < FIRST_PLAYER) moved = moveItemStackTo(source, FIRST_PLAYER, END, index == 2);
        else if (source.getItem() instanceof FusionItem) moved = moveItemStackTo(source, 0, 1, false);
        else if (source.getItem() instanceof ManaCollector) moved = moveItemStackTo(source, 1, 2, false);
        else if (index < HOTBAR) moved = moveItemStackTo(source, HOTBAR, END, false);
        else moved = moveItemStackTo(source, FIRST_PLAYER, HOTBAR, false);
        if (!moved || source.getCount() == original.getCount()) return ItemStack.EMPTY;
        if (source.isEmpty()) slot.setByPlayer(ItemStack.EMPTY);
        else slot.setChanged();
        slot.onTake(player, source);
        return original;
    }
}
