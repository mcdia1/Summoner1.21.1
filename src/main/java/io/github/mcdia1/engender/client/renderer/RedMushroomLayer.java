package io.github.mcdia1.engender.client.renderer;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import io.github.mcdia1.engender.entity.tier1.EntityMooshroom;
import net.minecraft.client.model.CowModel;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.block.BlockRenderDispatcher;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.world.level.block.Blocks;

final class RedMushroomLayer extends RenderLayer<EntityMooshroom, CowModel<EntityMooshroom>> {
    private final BlockRenderDispatcher blocks;

    RedMushroomLayer(FriendlyRenderer<EntityMooshroom, CowModel<EntityMooshroom>> parent,
                     BlockRenderDispatcher blocks) {
        super(parent);
        this.blocks = blocks;
    }

    @Override
    public void render(PoseStack pose, MultiBufferSource buffers, int light, EntityMooshroom cow,
                       float swing, float amount, float partial, float age, float yaw, float pitch) {
        if (cow.isBaby() || cow.isInvisible()) return;
        pose.pushPose();
        pose.scale(1, -1, 1);
        pose.translate(0.2, 0.35, 0.5);
        pose.mulPose(Axis.YP.rotationDegrees(42));
        mushroom(pose, buffers, light);
        pose.translate(0.1, 0, -0.6);
        pose.mulPose(Axis.YP.rotationDegrees(42));
        mushroom(pose, buffers, light);
        pose.popPose();

        pose.pushPose();
        getParentModel().getHead().translateAndRotate(pose);
        pose.scale(1, -1, 1);
        pose.translate(0, 0.7, -0.2);
        pose.mulPose(Axis.YP.rotationDegrees(12));
        mushroom(pose, buffers, light);
        pose.popPose();
    }

    private void mushroom(PoseStack pose, MultiBufferSource buffers, int light) {
        pose.pushPose();
        pose.translate(-0.5, -0.5, -0.5);
        blocks.renderSingleBlock(Blocks.RED_MUSHROOM.defaultBlockState(), pose, buffers, light, OverlayTexture.NO_OVERLAY);
        pose.popPose();
    }
}
