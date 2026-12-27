package io.github.mcdia1.engender.client;

import io.github.mcdia1.engender.EngenderMod;
import io.github.mcdia1.engender.block.FusionMenu;
import io.github.mcdia1.engender.registry.EngenderBlocks;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.RegisterMenuScreensEvent;

@EventBusSubscriber(value = Dist.CLIENT, modid = EngenderMod.MOD_ID, bus = EventBusSubscriber.Bus.MOD)
public final class FusionScreen extends AbstractContainerScreen<FusionMenu> {
    public FusionScreen(FusionMenu menu, Inventory inventory, Component title) {
        super(menu, inventory, title);
    }

    @SubscribeEvent
    public static void screens(RegisterMenuScreensEvent event) {
        event.register(EngenderBlocks.MENU.get(), FusionScreen::new);
    }

    @Override protected void renderBg(GuiGraphics graphics, float partial, int mouseX, int mouseY) {
        int x = leftPos, y = topPos;
        graphics.fill(x, y, x + imageWidth, y + imageHeight, 0xff233240);
        graphics.fill(x + 3, y + 80, x + imageWidth - 3, y + 162, 0xff354656);
        for (var slot : menu.slots) {
            int sx = x + slot.x, sy = y + slot.y;
            graphics.fill(sx - 1, sy - 1, sx + 17, sy + 17, 0xff637483);
            graphics.fill(sx, sy, sx + 16, sy + 16, 0xff15212b);
        }
        int fill = menu.duration() == 0 ? 0 : menu.progress() * 17 / menu.duration();
        graphics.fill(x + 84, y + 36, x + 90, y + 53, 0xff15212b);
        graphics.fill(x + 84, y + 36, x + 90, y + 36 + fill, 0xffffbf45);
    }

    @Override protected void renderLabels(GuiGraphics graphics, int mouseX, int mouseY) {
        graphics.drawString(font, font.plainSubstrByWidth(title.getString(), 114), 53, 5, 0xffffff);
        graphics.drawString(font, Component.translatable("gui.ageofminecraft.mana"), 7, 27, 0xff6fe9ff);
        graphics.drawString(font, Integer.toString(menu.mana()), 7, 38, 0xffffffff);
        graphics.drawString(font, Component.translatable("gui.ageofminecraft.entropy"), 7, 53, 0xffff8888);
        graphics.drawString(font, Integer.toString(menu.entropy()), 7, 64, 0xffffffff);
        graphics.drawString(font, menu.progress() + "/" + menu.duration(), 101, 40, 0xffffbf45);
    }

    @Override public void render(GuiGraphics graphics, int mouseX, int mouseY, float partial) {
        super.render(graphics, mouseX, mouseY, partial);
        renderTooltip(graphics, mouseX, mouseY);
    }
}
