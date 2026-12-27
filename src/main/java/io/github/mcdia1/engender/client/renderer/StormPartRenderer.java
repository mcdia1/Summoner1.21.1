package io.github.mcdia1.engender.client.renderer;

import com.mojang.blaze3d.vertex.PoseStack;
import io.github.mcdia1.engender.entity.tier6.StormPart;
import net.minecraft.client.model.GhastModel;
import net.minecraft.client.model.geom.ModelLayers;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.MobRenderer;
import net.minecraft.resources.ResourceLocation;

final class StormPartRenderer extends MobRenderer<StormPart, GhastModel<StormPart>> {
    StormPartRenderer(EntityRendererProvider.Context context) {
        super(context, new GhastModel<>(context.bakeLayer(ModelLayers.GHAST)), 0);
    }

    @Override protected void scale(StormPart part, PoseStack pose, float partial) {
        float width = part.getBbWidth();
        pose.scale(width, width, width);
    }

    @Override public ResourceLocation getTextureLocation(StormPart part) {
        return ResourceLocation.withDefaultNamespace("textures/entity/ghast/ghast" + (part.mouthOpen() ? "_shooting" : "") + ".png");
    }
}
