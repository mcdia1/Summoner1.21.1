package io.github.mcdia1.engender.client.renderer;

import com.mojang.blaze3d.vertex.VertexConsumer;
import io.github.mcdia1.engender.EngenderMod;
import net.minecraft.resources.ResourceLocation;
import net.neoforged.neoforge.client.model.pipeline.VertexConsumerWrapper;

/** The vanilla/DE crystal UVs cover a 2:1 image. The supplied square sheet stores it in the top half. */
public final class GuardianCrystalSkin extends VertexConsumerWrapper {
    public static final ResourceLocation TEXTURE = ResourceLocation.fromNamespaceAndPath(
            EngenderMod.MOD_ID, "textures/entities/draconicevolution/chaos_crystal.png");

    public GuardianCrystalSkin(VertexConsumer parent) {
        super(parent);
    }

    @Override public VertexConsumer setUv(float u, float v) {
        return super.setUv(u, v * .5F);
    }
}
