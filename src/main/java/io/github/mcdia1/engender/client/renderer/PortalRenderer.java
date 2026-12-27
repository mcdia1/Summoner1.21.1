package io.github.mcdia1.engender.client.renderer;

import com.mojang.blaze3d.vertex.PoseStack;
import io.github.mcdia1.engender.entity.EntityPortal;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;

final class PortalRenderer extends EntityRenderer<EntityPortal> {
    private static final ResourceLocation FRAME = FriendlyRenderer.skin("ageofminecraft:portals/portal");
    private static final ResourceLocation SURFACE = FriendlyRenderer.skin("ageofminecraft:portals/portal_portal");
    private static final ResourceLocation[] GLOW = {
            FriendlyRenderer.skin("ageofminecraft:portals/portal_glow"),
            FriendlyRenderer.skin("ageofminecraft:portals/portal_glow2"),
            FriendlyRenderer.skin("ageofminecraft:portals/portal_glow3"),
            FriendlyRenderer.skin("ageofminecraft:portals/portal_glow4"),
            FriendlyRenderer.skin("ageofminecraft:portals/portal_glow5")
    };
    private final ModelPart root;

    PortalRenderer(EntityRendererProvider.Context context) {
        super(context);
        root = context.bakeLayer(FriendlyLayers.PORTAL);
    }

    @Override public ResourceLocation getTextureLocation(EntityPortal portal) { return FRAME; }

    @Override
    public void render(EntityPortal portal, float yaw, float partial, PoseStack pose, MultiBufferSource buffers, int light) {
        super.render(portal, yaw, partial, pose, buffers, light);
        if (portal.isInvisible()) return;
        float age = portal.tickCount + partial;
        float tilt = portal.deathTime > 0 ? -.4375F - portal.deathTime * .02F
                : age < 60 ? 1.6F - age / 30 : -.4375F - .021875F * Mth.PI * Mth.cos(age * .05F);
        for (int i = 0; i < 4; i++) root.getChild("spike" + i).xRot = tilt;
        ResourceLocation glow = GLOW[Math.clamp(portal.variant(), 0, GLOW.length - 1)];
        pose.pushPose();
        try {
            pose.scale(-4, -4, 4);
            root.render(pose, buffers.getBuffer(RenderType.entityCutoutNoCull(FRAME)), light, OverlayTexture.NO_OVERLAY);
            root.render(pose, buffers.getBuffer(RenderType.eyes(glow)), 0xF000F0, OverlayTexture.NO_OVERLAY);
            pose.translate(0, -.001, 0);
            root.getChild("base").render(pose, buffers.getBuffer(RenderType.energySwirl(SURFACE, age * .002F % 1, 0)),
                    0xF000F0, OverlayTexture.NO_OVERLAY);
        } finally {
            pose.popPose();
        }
    }
}
