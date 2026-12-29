package io.github.mcdia1.engender.client.renderer;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import io.github.mcdia1.engender.EngenderMod;
import io.github.mcdia1.engender.entity.projectile.ChaosBolt;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.client.renderer.texture.TextureAtlas;
import net.minecraft.resources.ResourceLocation;

final class ChaosBoltRenderer extends EntityRenderer<ChaosBolt> {
    private static final ResourceLocation FIRE = projectile("fire");
    private static final ResourceLocation ENERGY = projectile("energy");
    private static final ResourceLocation CHAOS = projectile("chaos");
    private static final ResourceLocation IGNITION = projectile("ignition");
    private static final ResourceLocation ERASURE = ResourceLocation.fromNamespaceAndPath(
            EngenderMod.MOD_ID, "entities/projectiles/projectile_erasure");

    private static ResourceLocation projectile(String name) {
        return ResourceLocation.fromNamespaceAndPath(EngenderMod.MOD_ID, "entities/draconicevolution/projectile_" + name);
    }

    static ResourceLocation spriteFor(int type) {
        return switch (type) {
            case ChaosBolt.TELEPORT -> ERASURE;
            case ChaosBolt.ENERGY_CHASER -> ENERGY;
            case ChaosBolt.CHAOS_CHASER, ChaosBolt.MINI_CHAOS_CHASER -> CHAOS;
            case ChaosBolt.IGNITION_CHARGE -> IGNITION;
            default -> FIRE;
        };
    }

    ChaosBoltRenderer(EntityRendererProvider.Context context) { super(context); }

    @Override public ResourceLocation getTextureLocation(ChaosBolt bolt) {
        return TextureAtlas.LOCATION_BLOCKS;
    }

    @Override public void render(ChaosBolt bolt, float yaw, float partial, PoseStack pose,
                                 MultiBufferSource buffers, int light) {
        if (bolt.isInvisible()) return;
        pose.pushPose();
        try {
            pose.translate(0, bolt.getBbHeight() * .5, 0);
            pose.mulPose(entityRenderDispatcher.cameraOrientation());
            // Atlas animation follows the uploaded mcmeta. Wrap local UVs onto just the current frame.
            var atlas = getTextureLocation(bolt);
            var sprite = Minecraft.getInstance().getTextureAtlas(atlas).apply(spriteFor(bolt.shotType()));
            VertexConsumer out = sprite.wrap(buffers.getBuffer(RenderType.entityTranslucent(atlas)));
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
