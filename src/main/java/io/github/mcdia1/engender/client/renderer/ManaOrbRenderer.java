package io.github.mcdia1.engender.client.renderer;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import io.github.mcdia1.engender.entity.effect.ManaOrb;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;

final class ManaOrbRenderer extends EntityRenderer<ManaOrb> {
    private static final ResourceLocation SHEET = FriendlyRenderer.skin("ageofminecraft:essence_orb");

    ManaOrbRenderer(EntityRendererProvider.Context context) {
        super(context);
        shadowRadius = .15F;
    }

    @Override public ResourceLocation getTextureLocation(ManaOrb orb) { return SHEET; }

    @Override public void render(ManaOrb orb, float yaw, float partial, PoseStack pose,
                                 MultiBufferSource buffers, int light) {
        if (orb.isInvisible()) return;
        // The sheet has eight columns, with the last column cropped by one pixel.
        int amount = orb.amount();
        boolean entropy = orb.entropy();
        int frame = orb.tickCount % (entropy ? 30 : 20);
        int phase = frame * 3 / (entropy ? 30 : 20);
        int tile;
        if (entropy) {
            tile = amount >= 30 ? 20 + phase : amount >= 20 ? 13 + phase
                    : amount >= 10 ? (phase == 2 ? 12 : 6 + phase) : amount >= 5 ? 5 : 4;
        } else {
            tile = amount >= 128 ? 16 + phase : amount >= 24 ? 9 + phase
                    : amount >= 8 ? (frame < 10 ? 3 : 8) : amount >= 4 ? 2 : amount >= 2 ? 1 : 0;
        }
        int pulse = (int) (127.5F * (1 + Mth.sin((orb.tickCount + partial) * .5F)));
        int color = entropy ? 0xffff0000 | pulse << 8 | pulse : 0xff00ffff | pulse << 16;
        pose.pushPose();
        try {
            pose.mulPose(entityRenderDispatcher.cameraOrientation());
            pose.scale(.5F, .5F, .5F);
            var out = buffers.getBuffer(RenderType.entityTranslucent(SHEET));
            vertex(out, pose.last(), tile, 0, 1, color);
            vertex(out, pose.last(), tile, 1, 1, color);
            vertex(out, pose.last(), tile, 1, 0, color);
            vertex(out, pose.last(), tile, 0, 0, color);
        } finally {
            pose.popPose();
        }
    }

    private static void vertex(VertexConsumer out, PoseStack.Pose pose, int tile, int x, int y, int color) {
        float u = Math.min(127, (tile % 8 + 1 - x) * 16) / 127F;
        float v = (tile / 8 + y) * .25F;
        out.addVertex(pose, x - .5F, .75F - y, 0).setColor(color).setUv(u, v)
                .setOverlay(OverlayTexture.NO_OVERLAY).setLight(0xF000F0).setNormal(pose, 0, 0, 1);
    }
}
