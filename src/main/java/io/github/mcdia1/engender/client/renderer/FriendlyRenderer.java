package io.github.mcdia1.engender.client.renderer;

import com.mojang.blaze3d.vertex.PoseStack;
import io.github.mcdia1.engender.entity.base.EntityFriendlyCreature;
import io.github.mcdia1.engender.entity.tier5.EntityGhasther;
import net.minecraft.client.model.EntityModel;
import net.minecraft.client.model.geom.ModelLayerLocation;
import net.minecraft.client.model.geom.ModelLayers;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.MobRenderer;
import net.minecraft.client.renderer.entity.layers.ElytraLayer;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;

import java.util.function.Function;
import java.util.function.Predicate;

class FriendlyRenderer<T extends EntityFriendlyCreature, M extends EntityModel<T>> extends MobRenderer<T, M> {
    private final ResourceLocation texture;

    static ResourceLocation skin(String name) {
        ResourceLocation id = ResourceLocation.parse(name);
        String directory = id.getNamespace().equals("minecraft") ? "textures/entity/" : "textures/entities/";
        return id.withPath(directory + id.getPath() + ".png");
    }

    FriendlyRenderer(EntityRendererProvider.Context context, ModelLayerLocation layer,
                     Function<ModelPart, M> model, String texture, float shadow) {
        super(context, model.apply(context.bakeLayer(layer)), shadow);
        this.texture = skin(texture);
        addLayer(new FriendlyAttachments<>(this, context, layer));
        if (layer == ModelLayers.ZOMBIE || layer == ModelLayers.ZOMBIFIED_PIGLIN || layer == ModelLayers.SKELETON)
            addLayer(new ElytraLayer<>(this, context.getModelSet()));
    }

    void attach(RenderLayer<T, M> layer) {
        addLayer(layer);
    }

    @FunctionalInterface
    interface Tint<T> {
        int color(T mob, float partial);
    }

    void overlay(M outer, String path, Predicate<T> visible, Tint<T> tint) {
        ResourceLocation skin = ResourceLocation.withDefaultNamespace("textures/entity/" + path + ".png");
        addLayer(new RenderLayer<T, M>(this) {
            @Override
            public void render(PoseStack pose, MultiBufferSource buffers, int light, T mob,
                               float swing, float amount, float partial, float age, float yaw, float pitch) {
                if (mob.isInvisible() || !visible.test(mob)) return;
                getParentModel().copyPropertiesTo(outer);
                outer.prepareMobModel(mob, swing, amount, partial);
                outer.setupAnim(mob, swing, amount, age, yaw, pitch);
                renderColoredCutoutModel(outer, skin, pose, buffers, light, mob, tint.color(mob, partial));
            }
        });
    }

    @Override
    public void render(T mob, float yaw, float partial, PoseStack pose, MultiBufferSource buffers, int light) {
        super.render(mob, yaw, partial, pose, buffers, light);
        if (mob.mirrorTicks() <= 0 || mob.isInvisible()) return;
        float phase = (mob.mirrorTicks() - partial) / 3;
        for (int i = 0; i < 3; ++i) {
            float angle = phase * .1F + i * 2 * Mth.PI / 3;
            pose.pushPose();
            try {
                pose.translate(2 * Mth.cos(angle), Mth.sin(phase + i) * .2, 2 * Mth.sin(angle));
                super.render(mob, yaw, partial, pose, buffers, light);
            } finally {
                pose.popPose();
            }
        }
    }

    @Override
    protected void scale(T entity, PoseStack pose, float partial) {
        float factor = entity.getFittness() * (entity.isHero() ? 1.05F : 1);
        if (!(entity instanceof EntityGhasther) && entity.tickCount > 0 && entity.tickCount <= 21) {
            factor *= Mth.sqrt(Mth.clamp((entity.tickCount + partial - 1) * 0.08F, 0.001F, 1));
        }
        pose.scale(factor, factor, factor);
    }

    @Override
    public ResourceLocation getTextureLocation(T entity) {
        return texture;
    }
}
