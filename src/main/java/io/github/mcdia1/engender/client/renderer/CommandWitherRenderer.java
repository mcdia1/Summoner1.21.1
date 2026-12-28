package io.github.mcdia1.engender.client.renderer;

import com.mojang.blaze3d.vertex.PoseStack;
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

final class CommandWitherRenderer extends FriendlyRenderer<EntityCommandBlockWither, FriendlyWitherModel<EntityCommandBlockWither>> {
    private static final float SHOULDER_SCALE = 1.51F;
    private static final float ARM_SCALE = .05F / SHOULDER_SCALE;
    private static final ResourceLocation MATTER = FriendlyRenderer.skin("ageofminecraft:wither_storm_hue_small");
    private static final ResourceLocation ARM = StormRenderer.texture("wither_storm_hue");
    private static final ResourceLocation BEAM = FriendlyRenderer.skin("ageofminecraft:tractor_beam");

    CommandWitherRenderer(EntityRendererProvider.Context context) {
        super(context, FriendlyLayers.COMMAND, FriendlyWitherModel::new, "ageofminecraft:command_block_wither", 1);
        ModelPart body = context.bakeLayer(FriendlyLayers.COMMAND_BODY);
        ModelPart shoulder = body.getChild("shoulder");
        ModelPart socket = shoulder.getChild("arm_socket");
        ModelPart lower = body.getChild("lower");
        ModelPart hull = body.getChild("hull");
        shoulder.xScale = shoulder.yScale = shoulder.zScale = SHOULDER_SCALE;
        hull.xScale = hull.yScale = hull.zScale = 4;
        ModelPart beam = context.bakeLayer(FriendlyLayers.BEAM).getChild("beam");
        ModelPart arm = context.bakeLayer(StormMeshes.ARM);
        ModelPart[] joints = StormPartRenderer.joints(arm, false);
        attach(new RenderLayer<>(this) {
            @Override public void render(PoseStack pose, MultiBufferSource buffers, int light, EntityCommandBlockWither mob,
                                         float swing, float amount, float partial, float age, float yaw, float pitch) {
                if (mob.isInvisible()) return;
                int growth = mob.growth();
                int overlay = OverlayTexture.pack(0, OverlayTexture.v(mob.hurtTime > 0));
                if (growth < 1000) return;
                shoulder.visible = growth >= 5000;
                lower.visible = growth >= 5250;
                hull.visible = growth >= 12250;
                pose.pushPose();
                try {
                    getParentModel().root().getChild("ribcage").translateAndRotate(pose);
                    body.render(pose, buffers.getBuffer(RenderType.entityCutoutNoCull(MATTER)), light, overlay);
                    if (growth >= 8000) {
                        // Reuse the shoulder transform, including its scale, across texture passes.
                        shoulder.translateAndRotate(pose);
                        socket.translateAndRotate(pose);
                        pose.scale(ARM_SCALE, ARM_SCALE, ARM_SCALE);
                        StormPartRenderer.animate(joints, false, age);
                        arm.render(pose, buffers.getBuffer(RenderType.entityCutoutNoCull(ARM)), light, overlay);
                    }
                } finally { pose.popPose(); }
                if (growth >= 6000 && mob.isAlive()) {
                    pose.pushPose();
                    try {
                        getParentModel().root().getChild("center_head").translateAndRotate(pose);
                        pose.translate(0, 0, -.25);
                        pose.mulPose(Axis.XP.rotationDegrees(90));
                        pose.scale(.5F, 4, .5F);
                        beam.render(pose, buffers.getBuffer(RenderType.energySwirl(BEAM, 0, -age * .02F % 1)),
                                15728880, OverlayTexture.NO_OVERLAY, 0x99895BFF);
                    } finally { pose.popPose(); }
                }
            }
        });
    }

    @Override protected void scale(EntityCommandBlockWither mob, PoseStack pose, float partial) {
        super.scale(mob, pose, partial);
        pose.scale(2, 2, 2);
        if (!mob.onGround() && !mob.isVehicle()) pose.translate(0, Mth.cos((mob.tickCount + partial) * .2F) * .2F, 0);
        if (mob.isShiftKeyDown()) pose.translate(0, .3, 0);
    }

    @Override public ResourceLocation getTextureLocation(EntityCommandBlockWither mob) {
        return mob.growth() >= 5000
                ? FriendlyRenderer.skin("ageofminecraft:command_block_wither_cycloptic")
                : super.getTextureLocation(mob);
    }
}
