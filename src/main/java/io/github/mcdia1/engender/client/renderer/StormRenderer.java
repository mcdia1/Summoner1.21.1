package io.github.mcdia1.engender.client.renderer;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import io.github.mcdia1.engender.entity.tier6.EntityWitherStorm;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.culling.Frustum;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;

final class StormRenderer extends EntityRenderer<EntityWitherStorm> {
    private final ModelPart core, body, debris;
    private final ResourceLocation skin = texture("wither_storm");
    private final ResourceLocation hull = texture("wither_storm_hue");
    private final ResourceLocation broken = texture("wither_storm_hue_small");

    StormRenderer(EntityRendererProvider.Context context) {
        super(context);
        core = context.bakeLayer(StormMeshes.CORE);
        body = context.bakeLayer(StormMeshes.BODY);
        debris = context.bakeLayer(FriendlyLayers.MATTER).getChild("matter");
    }

    static ResourceLocation texture(String name) {
        return FriendlyRenderer.skin("ageofminecraft:" + name);
    }

    static boolean visible(Entity entity, Frustum frustum, double x, double y, double z, double radius) {
        double range = 2048 + radius;
        return entity.distanceToSqr(x, y, z) <= range * range
                && frustum.isVisible(entity.getBoundingBox().inflate(radius));
    }

    @Override public boolean shouldRender(EntityWitherStorm storm, Frustum frustum, double x, double y, double z) {
        double scale = .01 + storm.growth() * .000025;
        return visible(storm, frustum, x, y, z, storm.severed() ? 96 : Math.max(80, scale * 80));
    }

    @Override public ResourceLocation getTextureLocation(EntityWitherStorm storm) {
        return storm.severed() ? broken : skin;
    }

    @Override public void render(EntityWitherStorm storm, float yaw, float partial, PoseStack pose,
                                 MultiBufferSource buffers, int light) {
        if (!storm.isInvisible()) {
            pose.pushPose();
            try {
                pose.mulPose(Axis.YP.rotationDegrees(180 - Mth.rotLerp(partial, storm.yRotO, storm.getYRot())));
                pose.scale(-1, -1, 1);
                pose.translate(0, -1.501, 0);
                if (storm.severed()) {
                    // The debris mesh spans (-12,9,-8)..(14,32,8) in pixels. Keep its centre
                    // at the centre of the detached storm, between the three head anchors.
                    pose.translate(0, 1.501 - storm.getBbHeight() * .5, 0);
                    pose.scale(10, 9, 12);
                    pose.translate(-1 / 16F, -20.5F / 16F, 0);
                    debris.render(pose, buffers.getBuffer(RenderType.entityCutoutNoCull(broken)), light, OverlayTexture.NO_OVERLAY);
                } else {
                    core.render(pose, buffers.getBuffer(RenderType.entityCutoutNoCull(skin)), light, OverlayTexture.NO_OVERLAY);
                    float g = storm.growth();
                    float scale = .01F + g * .000025F;
                    // Pin the front lower edge of TopBody1 to the core. Growth and pitch
                    // must not multiply the distance between the hull and the heads.
                    pose.translate(0, -3, .5);
                    pose.scale(scale, scale, scale);
                    pose.mulPose(Axis.XP.rotationDegrees(storm.isShiftKeyDown() ? -60 : -20));
                    if (g >= 300000) {
                        float age = (storm.tickCount + partial) * .05F;
                        float xy = 1 + .01F * Mth.cos(age);
                        pose.scale(xy, xy, 1 + .01F * Mth.sin(age));
                    }
                    // TopBody1 is already pitched -20° around its base, with half-depth 128px.
                    float tilt = 20 * Mth.DEG_TO_RAD;
                    pose.translate(0, 8 * Mth.sin(tilt), 8 * Mth.cos(tilt));
                    body.render(pose, buffers.getBuffer(RenderType.entityCutoutNoCull(hull)), light, OverlayTexture.NO_OVERLAY);
                }
            } finally {
                pose.popPose();
            }
        }
        super.render(storm, yaw, partial, pose, buffers, light);
    }
}
