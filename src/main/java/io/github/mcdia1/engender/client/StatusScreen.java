package io.github.mcdia1.engender.client;

import io.github.mcdia1.engender.entity.base.EntityFriendlyCreature;
import io.github.mcdia1.engender.menu.StatusMenu;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.player.Inventory;

final class StatusScreen extends AbstractContainerScreen<StatusMenu> {
    private static final EquipmentSlot[] GEAR = {EquipmentSlot.HEAD, EquipmentSlot.CHEST, EquipmentSlot.LEGS,
            EquipmentSlot.FEET, EquipmentSlot.MAINHAND, EquipmentSlot.OFFHAND};
    private static final String[] STATS = {"STR", "STA", "INT", "DEX", "AGI"};

    StatusScreen(StatusMenu menu, Inventory inventory, Component title) {
        super(menu, inventory, title);
        imageWidth = 228;
        imageHeight = 170;
    }

    @Override protected void renderBg(GuiGraphics g, float partial, int x, int y) {
        int l = leftPos, t = topPos;
        g.fill(l, t, l + imageWidth, t + imageHeight, 0xff172433);
        g.fill(l + 1, t + 1, l + imageWidth - 1, t + 22, 0xff354656);
        g.fill(l + 151, t + 29, l + 152, t + 139, 0xff425569);
    }

    @Override protected void renderLabels(GuiGraphics g, int x, int y) {
        g.drawString(font, font.plainSubstrByWidth(title.getString(), imageWidth - 20), 10, 8, 0xffffff);
        line(g, 30, "level", menu.value(0), menu.value(14) == 1 ? "★" : "");
        g.drawString(font, Component.translatable("gui.ageofminecraft.tier", menu.value(16)), 124, 30, 0xffdc86);
        if (minecraft != null && minecraft.level != null
                && minecraft.level.getEntity(menu.value(17)) instanceof EntityFriendlyCreature mob) {
            for (int i = 0; i < GEAR.length; i++) {
                int left = 10 + i * 23;
                g.fill(left, 144, left + 18, 162, 0xff354656);
                g.renderItem(mob.getItemBySlot(GEAR[i]), left + 1, 145);
            }
        }
        line(g, 46, "hp", menu.value(4), menu.value(5));
        line(g, 62, "energy", menu.value(6));
        line(g, 78, "armor", menu.value(7), menu.value(8));
        line(g, 94, "xp", menu.value(1), menu.value(2));
        line(g, 110, "total", menu.value(3));
        line(g, 126, "special", menu.value(15));
        for (int i = 0; i < STATS.length; i++) {
            g.drawString(font, Component.translatable("gui.ageofminecraft." + STATS[i]), 162, 32 + i * 23, 0x83cfe4);
            g.drawString(font, Integer.toString(menu.value(9 + i)), 190, 32 + i * 23, 0xffdc86);
        }
    }

    private void line(GuiGraphics g, int y, String key, Object... values) {
        Component text = Component.translatable("gui.ageofminecraft." + key, values);
        g.drawString(font, font.plainSubstrByWidth(text.getString(), 136), 10, y, 0xffffff);
    }
}
