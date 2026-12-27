package io.github.mcdia1.engender.client.renderer;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import io.github.mcdia1.engender.entity.tier6.StormPart;
import net.minecraft.client.model.geom.ModelLayerLocation;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.culling.Frustum;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;

final class StormPartRenderer extends EntityRenderer<StormPart> {
    private static final ResourceLocation BEAM = FriendlyRenderer.skin("ageofminecraft:tractor_beam");
    private final ModelPart root, beam;
    private final ModelPart[] joints;
    private final ResourceLocation skin;
    private final boolean head, maw;

    StormPartRenderer(EntityRendererProvider.Context context, ModelLayerLocation layer) {
        super(context);
        head = layer.equals(StormMeshes.HEAD);
        maw = layer.equals(StormMeshes.MAW);
        root = context.bakeLayer(layer);
        skin = StormRenderer.texture(head ? "wither_storm_head" : "wither_storm_hue");
        beam = head ? context.bakeLayer(FriendlyLayers.MATTER).getChild("beam") : null;
        String[] names = head ? new String[]{"Jaw"} : new String[]{
                "TentecleBlock", "TentecleBase1", "TentecleBase2", "TentecleBase3", "TentecleBase4", "TentecleMiddle1", "TentecleMiddle2", "TentecleMiddle3", "TentecleTip1", "TentecleTip2", "TentecleTip3"};
        joints = new ModelPart[names.length];
        for (int i = 0; i < names.length; i++) {
            String name = names[i];
            joints[i] = root.getAllParts().filter(p -> p.hasChild(name)).findFirst().orElseThrow().getChild(name);
        }
    }

    @Override public ResourceLocation getTextureLocation(StormPart part) { return skin; }

    @Override public boolean shouldRender(StormPart part, Frustum frustum, double x, double y, double z) {
        return StormRenderer.visible(part, frustum, x, y, z, head ? 620 : maw ? 320 : 160);
    }

    @Override public void render(StormPart part, float yaw, float partial, PoseStack pose,
                                 MultiBufferSource buffers, int light) {
        float age = part.tickCount + partial;
        if (part.isInvisible() || age <= 1) return;
        pose.pushPose();
        try {
            pose.mulPose(Axis.YP.rotationDegrees(180 - yaw));
            pose.mulPose(Axis.XP.rotationDegrees(-part.getViewXRot(partial)));
            float scale = (head ? 2 : maw ? 3 : 1.5F) * Mth.sqrt(Mth.clamp((age - 1) * .04F, 0, 1));
            pose.scale(-scale, -scale, scale);
            pose.translate(0, head ? -1.751 : -2.001, head ? 2.25 : -2);
            if (head) joints[0].xRot = part.mouthOpen() ? .5F : 0;
            else animate(age);
            root.render(pose, buffers.getBuffer(RenderType.entityCutoutNoCull(skin)), light, OverlayTexture.NO_OVERLAY);
            if (head && part.isAlive()) {
                pose.mulPose(Axis.XP.rotationDegrees(90));
                pose.scale(1.5F, 18, 1.5F);
                pose.translate(.025, -.1, .475);
                beam.render(pose, buffers.getBuffer(RenderType.energySwirl(BEAM, 0, -age * .005F % 1)),
                        0xF000F0, OverlayTexture.NO_OVERLAY, 0x997f36ff);
            }
        } finally {
            pose.popPose();
        }
    }

    private void animate(float age) {
        if (maw) {
            joints[0].xRot = 1.575F;
            joints[1].yRot = (0.4F * Mth.sin(age * 0.031200068F + 3.9F));
            joints[2].xRot = 0.4F;
            joints[3].xRot = -0.1F;
            joints[4].xRot = -0.1F;
            joints[5].xRot = -0.1F;
            joints[6].xRot = -0.1F;
            joints[7].xRot = -0.1F;
            joints[8].xRot = -0.1F;
            joints[9].xRot = -0.1F;
            joints[10].xRot = -0.1F;
            joints[1].zRot = (0.5F * Mth.sin(age * 0.02F + 3.9F));
            joints[2].zRot = (0.5F * Mth.sin(age * 0.02F + 3.6F));
            joints[3].zRot = (0.25F * Mth.sin(age * 0.02F + 3.3F));
            joints[4].zRot = (0.2F * Mth.sin(age * 0.02F + 3.0F));
            joints[5].zRot = (0.15F * Mth.sin(age * 0.02F + 2.8F));
            joints[6].zRot = (0.15F * Mth.sin(age * 0.02F + 2.4F));
            joints[7].zRot = (0.15F * Mth.sin(age * 0.02F + 2.0F));
            joints[8].zRot = (0.1F * Mth.sin(age * 0.02F + 1.8F));
            joints[9].zRot = (0.1F * Mth.sin(age * 0.02F + 1.4F));
            joints[10].zRot = (0.2F * Mth.sin(age * 0.02F + 1.0F));
            joints[1].xRot = (0.3F * Mth.sin(age * 0.05F + 1.0F));
        } else {
            joints[0].xRot = 1.575F;
            joints[1].yRot = (0.45F * Mth.sin(age * 0.031200068F + 3.9F));
            joints[1].zRot = (0.5F * Mth.sin(age * 0.04F + 3.9F));
            joints[2].zRot = (0.2F * Mth.sin(age * 0.04F + 3.6F));
            joints[3].zRot = (0.2F * Mth.sin(age * 0.04F + 3.3F));
            joints[4].zRot = (0.2F * Mth.sin(age * 0.04F + 3.0F));
            joints[5].zRot = (0.15F * Mth.sin(age * 0.04F + 2.8F));
            joints[6].zRot = (0.15F * Mth.sin(age * 0.04F + 2.4F));
            joints[7].zRot = (0.15F * Mth.sin(age * 0.04F + 2.0F));
            joints[8].zRot = (0.1F * Mth.sin(age * 0.04F + 1.8F));
            joints[9].zRot = (0.1F * Mth.sin(age * 0.04F + 1.4F));
            joints[10].zRot = (0.2F * Mth.sin(age * 0.04F + 1.0F));
            joints[1].xRot = (0.5F * Mth.sin(age * 0.075F + 3.9F));
            joints[2].xRot = (0.3F * Mth.sin(age * 0.075F + 3.6F));
            joints[3].xRot = (0.2F * Mth.sin(age * 0.075F + 3.3F));
            joints[4].xRot = (0.2F * Mth.sin(age * 0.075F + 3.0F));
            joints[5].xRot = (0.2F * Mth.sin(age * 0.075F + 2.8F));
            joints[6].xRot = (0.2F * Mth.sin(age * 0.075F + 2.4F));
            joints[7].xRot = (0.2F * Mth.sin(age * 0.075F + 2.0F));
            joints[8].xRot = (0.1F * Mth.sin(age * 0.075F + 1.8F));
            joints[9].xRot = (0.1F * Mth.sin(age * 0.075F + 1.4F));
            joints[10].xRot = (0.2F * Mth.sin(age * 0.075F + 1.0F));
        }
    }
}
