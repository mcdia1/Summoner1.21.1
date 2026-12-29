package io.github.mcdia1.engender.client;

import io.github.mcdia1.engender.EngenderMod;
import io.github.mcdia1.engender.block.FusionBlockEntity;
import io.github.mcdia1.engender.block.FusionMenu;
import io.github.mcdia1.engender.registry.EngenderBlocks;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.player.Inventory;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.RegisterMenuScreensEvent;

@EventBusSubscriber(value = Dist.CLIENT, modid = EngenderMod.MOD_ID)
public final class FusionScreen extends AbstractContainerScreen<FusionMenu> {
    private static final ResourceLocation BACKGROUND =
            ResourceLocation.fromNamespaceAndPath(EngenderMod.MOD_ID, "textures/fusion_crafter.png");

    public FusionScreen(FusionMenu menu, Inventory inventory, Component title) {
        super(menu, inventory, title);
    }

    @SubscribeEvent
    public static void screens(RegisterMenuScreensEvent event) {
        event.register(EngenderBlocks.MENU.get(), FusionScreen::new);
        event.register(EngenderBlocks.STATUS.get(), StatusScreen::new);
    }

    @Override protected void renderBg(GuiGraphics graphics, float partial, int mouseX, int mouseY) {
        int x = leftPos, y = topPos;
        graphics.blit(BACKGROUND, x, y, 0, 0, imageWidth, imageHeight);
        int fill = menu.progressPixels();
        int mana = Math.clamp(menu.mana() * 80 / FusionBlockEntity.MAX_MANA, 0, 80);
        int entropy = Math.clamp(menu.entropy() * 28 / FusionBlockEntity.MAX_ENTROPY, 0, 28);
        graphics.blit(BACKGROUND, x + 85, y + 34, 177, 0, 4, fill);
        graphics.blit(BACKGROUND, x + 47, y + 10, 0, 166, mana, 5);
        graphics.blit(BACKGROUND, x + 47, y + 21, 0, 171, entropy, 5);
    }

    @Override protected void renderLabels(GuiGraphics graphics, int mouseX, int mouseY) {
        graphics.drawString(font, font.plainSubstrByWidth(title.getString(), 122), 48, 1, 0x303030, false);
        graphics.drawString(font, Component.translatable("gui.ageofminecraft.mana"), 7, 27, 0x005770, false);
        FusionMenu.Status status = menu.status();
        int manaColor = status == FusionMenu.Status.NEED_MANA ? 0xA00000 : 0x303030;
        int entropyColor = status == FusionMenu.Status.NEED_ENTROPY ? 0xA00000 : 0x303030;
        graphics.drawString(font, Integer.toString(menu.mana()), 7, 38, manaColor, false);
        graphics.drawString(font, Component.translatable("gui.ageofminecraft.entropy"), 7, 53, 0x8d1212, false);
        graphics.drawString(font, Integer.toString(menu.entropy()), 7, 64, entropyColor, false);
        if (menu.power() >= 0) {
            graphics.drawString(font, Component.translatable("gui.ageofminecraft.power"), 101, 54, 0x4c2673, false);
            graphics.drawString(font, Integer.toString(menu.power()), 101, 65, 0x303030, false);
        }
        if (status != FusionMenu.Status.IDLE) {
            String key = "gui.ageofminecraft.fusion." + status.name().toLowerCase(java.util.Locale.ROOT);
            graphics.drawString(font, Component.translatable(key), 101, 28,
                    status == FusionMenu.Status.RUNNING ? 0x146020 : 0xA00000, false);
            graphics.drawString(font, menu.progress() + "/" + menu.duration(), 101, 40, 0x653900, false);
        }
    }

    @Override public void render(GuiGraphics graphics, int mouseX, int mouseY, float partial) {
        super.render(graphics, mouseX, mouseY, partial);
        renderTooltip(graphics, mouseX, mouseY);
    }
}
