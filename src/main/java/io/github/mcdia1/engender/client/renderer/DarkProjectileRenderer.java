package io.github.mcdia1.engender.client.renderer;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import io.github.mcdia1.engender.EngenderMod;
import io.github.mcdia1.engender.entity.cameos.darkness.EntityDarkProjectile;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;

final class DarkProjectileRenderer extends EntityRenderer<EntityDarkProjectile> {
    private final ResourceLocation sprite;

    DarkProjectileRenderer(EntityRendererProvider.Context context) {
        super(context);
        var path = ResourceLocation.fromNamespaceAndPath(EngenderMod.MOD_ID, "textures/entities/projectiles/projectile_erasure.png");
        sprite = Minecraft.getInstance().getResourceManager().getResource(path).isPresent() ? path
                : ResourceLocation.withDefaultNamespace("textures/item/ender_pearl.png");
    }

    @Override public ResourceLocation getTextureLocation(EntityDarkProjectile entity) { return sprite; }

    @Override public void render(EntityDarkProjectile entity, float yaw, float partial, PoseStack pose,
                                 MultiBufferSource buffers, int light) {
        if (entity.isInvisible()) return;
        pose.pushPose();
        try {
            float size = entity.radius();
            pose.scale(size, size, size);
            pose.mulPose(entityRenderDispatcher.cameraOrientation());
            VertexConsumer out = buffers.getBuffer(RenderType.entityTranslucent(sprite));
            // Standalone entity textures do not use the atlas animation ticker.
            int frames = sprite.getNamespace().equals(EngenderMod.MOD_ID) ? 8 : 1;
            int frame = entity.tickCount % frames;
            vertex(out, pose.last(), 0, 1, frame, frames);
            vertex(out, pose.last(), 1, 1, frame, frames);
            vertex(out, pose.last(), 1, 0, frame, frames);
            vertex(out, pose.last(), 0, 0, frame, frames);
        } finally {
            pose.popPose();
        }
    }

    private static void vertex(VertexConsumer out, PoseStack.Pose pose, float u, float v, int frame, int frames) {
        out.addVertex(pose, u - .5F, .75F - v, 0).setColor(-1).setUv(u, (frame + v) / frames)
                .setOverlay(OverlayTexture.NO_OVERLAY).setLight(0xF000F0).setNormal(pose, 0, 0, 1);
    }
}
