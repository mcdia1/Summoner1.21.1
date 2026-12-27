package io.github.mcdia1.engender.client;

import java.util.List;

import io.github.mcdia1.engender.dialogue.Dialogue;
import io.github.mcdia1.engender.dialogue.DialogueQueue;
import io.github.mcdia1.engender.EngenderMod;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import net.minecraft.util.FormattedCharSequence;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.RegisterGuiLayersEvent;
import net.neoforged.neoforge.client.gui.VanillaGuiLayers;

@EventBusSubscriber(modid = EngenderMod.MOD_ID, value = Dist.CLIENT)
public final class DialogueOverlay {
    private DialogueOverlay() {}

    @SubscribeEvent
    public static void register(RegisterGuiLayersEvent event) {
        event.registerBelow(VanillaGuiLayers.HOTBAR, Dialogue.TYPE.id(), DialogueOverlay::render);
    }

    private static void render(GuiGraphics graphics, DeltaTracker delta) {
        Minecraft client = Minecraft.getInstance();
        if (client.player == null || client.level == null || client.options.hideGui) {
            return;
        }
        var frame = DialogueQueue.CLIENT.renderFrame(client.isPaused());
        if (frame == null || frame.alpha() == 0) {
            return;
        }

        int width = Math.min(300, graphics.guiWidth() - 8);
        int x = (graphics.guiWidth() - width) / 2;
        int y = graphics.guiHeight() - 90;
        int alpha = frame.alpha() << 24;
        Dialogue message = frame.message();
        graphics.fill(x, y, x + width, y + 42, alpha | (message.frameColor() & 0xFFFFFF));
        graphics.fill(x + 2, y + 2, x + width - 2, y + 40, (frame.alpha() / 2 << 24) | 0x323232);
        if (frame.showText()) {
            Font font = client.font;
            graphics.drawString(font, message.speaker(), x + 8, y - 10, alpha | (message.nameColor() & 0xFFFFFF), false);
            List<FormattedCharSequence> lines = font.split(Component.literal(frame.visibleText()), width - 10);
            int first = Math.max(0, lines.size() - 4);
            for (int i = first; i < lines.size(); i++) {
                graphics.drawString(font, lines.get(i), x + 4, y + 4 + (i - first) * 9, alpha | 0xEEEEEE, false);
            }
        }
    }
}
