package io.github.mcdia1.engender.client.renderer;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import io.github.mcdia1.engender.entity.tier6.EntityCommandBlockWither;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.level.block.Blocks;

final class CommandWitherRenderer extends FriendlyRenderer<EntityCommandBlockWither, FriendlyWitherModel<EntityCommandBlockWither>> {
    private static final ResourceLocation MATTER = ResourceLocation.withDefaultNamespace("textures/block/obsidian.png");
    private static final ResourceLocation BEAM = ResourceLocation.withDefaultNamespace("textures/entity/beacon_beam.png");

    CommandWitherRenderer(EntityRendererProvider.Context context) {
        super(context, FriendlyLayers.COMMAND, FriendlyWitherModel::new, "wither/wither", 1);
        ModelPart details = context.bakeLayer(FriendlyLayers.MATTER);
        attach(new RenderLayer<>(this) {
            @Override public void render(PoseStack pose, MultiBufferSource buffers, int light, EntityCommandBlockWither mob,
                                         float swing, float amount, float partial, float age, float yaw, float pitch) {
                if (mob.isInvisible()) return;
                int growth = mob.growth();
                int overlay = OverlayTexture.pack(0, OverlayTexture.v(mob.hurtTime > 0));
                if (growth < 6000) {
                    pose.pushPose();
                    try {
                        getParentModel().root().getChild("ribcage").translateAndRotate(pose);
                        pose.translate(0, 5 / 16F, -2 / 16F);
                        pose.mulPose(Axis.XP.rotationDegrees(100));
                        pose.mulPose(Axis.YP.rotationDegrees(-11));
                        pose.mulPose(Axis.ZP.rotationDegrees(-43));
                        pose.scale(.7F, -.7F, -.7F);
                        pose.translate(-.5, -.5, -.5);
                        context.getBlockRenderDispatcher().renderSingleBlock(Blocks.COMMAND_BLOCK.defaultBlockState(),
                                pose, buffers, light, overlay);
                    } finally { pose.popPose(); }
                }
                if (growth < 1000) return;
                VertexConsumer solid = buffers.getBuffer(RenderType.entityCutoutNoCull(MATTER));
                ModelPart body = details.getChild("matter");
                body.render(pose, solid, light, overlay);
                if (growth >= 5000) cluster(body, pose, solid, light, overlay, 1.51F, 0, .45F, 0);
                if (growth >= 5250) cluster(body, pose, solid, light, overlay, 1, 1.3F, -.5F, 30);
                if (growth >= 8000) {
                    pose.pushPose();
                    try {
                        pose.translate(.4, -.8, 1);
                        pose.mulPose(Axis.YP.rotationDegrees(-90));
                        pose.mulPose(Axis.XP.rotationDegrees(-30));
                        ModelPart link = details;
                        for (int i = 0; i < 6; i++) {
                            link = link.getChild("link" + i);
                            link.xRot = .2F * Mth.sin(age * .08F - i * .45F);
                        }
                        details.getChild("link0").render(pose, solid, light, overlay);
                    } finally { pose.popPose(); }
                }
                if (growth >= 12250) cluster(body, pose, solid, light, overlay, 4, -.5F, -.5F, 0);
                if (growth >= 6000 && mob.isAlive()) {
                    pose.pushPose();
                    try {
                        getParentModel().root().getChild("center_head").translateAndRotate(pose);
                        pose.mulPose(Axis.XP.rotationDegrees(90));
                        pose.scale(.5F, 4, .5F);
                        pose.translate(0, 0, .5);
                        details.getChild("beam").render(pose, buffers.getBuffer(RenderType.energySwirl(BEAM, 0, -age * .02F % 1)),
                                15728880, OverlayTexture.NO_OVERLAY, 0x99895BFF);
                    } finally { pose.popPose(); }
                }
            }
        });
    }

    private static void cluster(ModelPart body, PoseStack pose, VertexConsumer vertices, int light, int overlay,
                                float scale, float y, float z, float tilt) {
        pose.pushPose();
        try {
            if (scale == 4) pose.mulPose(Axis.YP.rotationDegrees(180));
            pose.scale(scale, scale, scale);
            pose.translate(0, y, z);
            pose.mulPose(Axis.XP.rotationDegrees(tilt));
            body.render(pose, vertices, light, overlay);
        } finally { pose.popPose(); }
    }

    @Override protected void scale(EntityCommandBlockWither mob, PoseStack pose, float partial) {
        super.scale(mob, pose, partial);
        pose.scale(2, 2, 2);
        if (!mob.onGround() && !mob.isVehicle()) pose.translate(0, Mth.cos((mob.tickCount + partial) * .2F) * .2F, 0);
        if (mob.growth() >= 1000) pose.translate(0, .1, -.3);
        if (mob.isShiftKeyDown()) pose.translate(0, .3, 0);
    }

    @Override public ResourceLocation getTextureLocation(EntityCommandBlockWither mob) {
        return mob.action() > 0 || mob.growth() >= 5000
                ? ResourceLocation.withDefaultNamespace("textures/entity/wither/wither_invulnerable.png")
                : super.getTextureLocation(mob);
    }
}
