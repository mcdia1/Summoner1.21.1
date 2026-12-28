package io.github.mcdia1.engender.client.renderer;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import io.github.mcdia1.engender.compat.draconicevolution.DraconicCompat;
import io.github.mcdia1.engender.entity.projectile.ChaosBolt;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;

final class ChaosBoltRenderer extends EntityRenderer<ChaosBolt> {
    private static final ResourceLocation CHAOS = ResourceLocation.fromNamespaceAndPath(
            DraconicCompat.ID, "textures/entity/guardian_fireball.png");
    private static final ResourceLocation DRAGON = ResourceLocation.withDefaultNamespace(
            "textures/entity/enderdragon/dragon_fireball.png");

    ChaosBoltRenderer(EntityRendererProvider.Context context) { super(context); }

    @Override public ResourceLocation getTextureLocation(ChaosBolt bolt) {
        return DraconicCompat.loaded() ? CHAOS : DRAGON;
    }

    @Override public void render(ChaosBolt bolt, float yaw, float partial, PoseStack pose,
                                 MultiBufferSource buffers, int light) {
        if (bolt.isInvisible()) return;
        pose.pushPose();
        try {
            pose.translate(0, bolt.getBbHeight() * .5, 0);
            pose.mulPose(entityRenderDispatcher.cameraOrientation());
            VertexConsumer out = buffers.getBuffer(RenderType.entityCutoutNoCull(getTextureLocation(bolt)));
            corner(out, pose.last(), 0, 1);
            corner(out, pose.last(), 1, 1);
            corner(out, pose.last(), 1, 0);
            corner(out, pose.last(), 0, 0);
        } finally { pose.popPose(); }
    }

    private static void corner(VertexConsumer out, PoseStack.Pose pose, int u, int v) {
        out.addVertex(pose.pose(), 2 * u - 1, 1 - 2 * v, 0).setColor(-1).setUv(u, v)
                .setOverlay(OverlayTexture.NO_OVERLAY).setLight(0xF000F0).setNormal(pose, 0, 0, 1);
    }
}
