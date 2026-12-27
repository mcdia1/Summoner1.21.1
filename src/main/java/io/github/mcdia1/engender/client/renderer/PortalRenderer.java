package io.github.mcdia1.engender.client.renderer;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import io.github.mcdia1.engender.entity.EntityPortal;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.block.BlockRenderDispatcher;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;

final class PortalRenderer extends EntityRenderer<EntityPortal> {
    private final BlockRenderDispatcher blocks;

    PortalRenderer(EntityRendererProvider.Context context) {
        super(context);
        blocks = context.getBlockRenderDispatcher();
    }

    @Override public ResourceLocation getTextureLocation(EntityPortal portal) {
        return ResourceLocation.withDefaultNamespace("textures/atlas/blocks.png");
    }

    @Override
    public void render(EntityPortal portal, float yaw, float partial, PoseStack pose, MultiBufferSource buffers, int light) {
        super.render(portal, yaw, partial, pose, buffers, light);
        if (portal.isInvisible()) return;
        var parts = portal.getParts();
        for (int i = 0; i < parts.length; i++) {
            var box = parts[i].getBoundingBox();
            pose.pushPose();
            pose.translate(box.minX - portal.getX(), box.minY - portal.getY(), box.minZ - portal.getZ());
            pose.scale((float)box.getXsize(), (float)box.getYsize(), (float)box.getZsize());
            Block material = i == 0 ? Blocks.CRYING_OBSIDIAN : i > 4 ? Blocks.OBSIDIAN :
                    portal.variant() > 2 ? Blocks.SEA_LANTERN : Blocks.END_STONE_BRICKS;
            int glow = i > 0 && i <= portal.variant() + 1 ? 15728880 : light;
            blocks.renderSingleBlock(material.defaultBlockState(), pose, buffers, glow, OverlayTexture.NO_OVERLAY);
            if (i == 0) {
                pose.translate(.5, 1.002, .5);
                pose.mulPose(Axis.YP.rotationDegrees((portal.tickCount + partial) * .5F));
                pose.scale(.68F, .012F, .68F);
                pose.translate(-.5, 0, -.5);
                blocks.renderSingleBlock(Blocks.PURPLE_STAINED_GLASS.defaultBlockState(), pose, buffers,
                        15728880, OverlayTexture.NO_OVERLAY);
            }
            pose.popPose();
        }
    }
}
