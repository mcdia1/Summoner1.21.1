package io.github.mcdia1.engender.client.renderer;

import io.github.mcdia1.engender.EngenderMod;
import io.github.mcdia1.engender.compat.draconicevolution.DraconicCompat;
import io.github.mcdia1.engender.compat.draconicevolution.DraconicGuardianClient;
import io.github.mcdia1.engender.entity.projectile.FriendlyArrow;
import io.github.mcdia1.engender.entity.tier1.EntityChicken;
import io.github.mcdia1.engender.entity.tier1.EntityCow;
import io.github.mcdia1.engender.entity.tier1.EntityMooshroom;
import io.github.mcdia1.engender.entity.tier1.EntityPig;
import io.github.mcdia1.engender.entity.tier1.EntitySheep;
import io.github.mcdia1.engender.registry.EngenderProjectiles;
import io.github.mcdia1.engender.registry.EngenderRegistries;
import io.github.mcdia1.engender.registry.FriendlyEntities;
import net.minecraft.client.model.ChickenModel;
import net.minecraft.client.model.CowModel;
import net.minecraft.client.model.PigModel;
import net.minecraft.client.model.geom.ModelLayers;
import net.minecraft.client.particle.PortalParticle;
import net.minecraft.client.renderer.entity.ArrowRenderer;
import net.minecraft.client.renderer.entity.NoopRenderer;
import net.minecraft.client.renderer.entity.ThrownItemRenderer;
import net.minecraft.client.renderer.entity.WitherSkullRenderer;
import net.minecraft.resources.ResourceLocation;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.EntityRenderersEvent;
import net.neoforged.neoforge.client.event.RegisterParticleProvidersEvent;

@EventBusSubscriber(value = Dist.CLIENT, modid = EngenderMod.MOD_ID)
public final class FriendlyRenderers {
    private FriendlyRenderers() {}

    @SubscribeEvent
    public static void layers(EntityRenderersEvent.RegisterLayerDefinitions event) {
        FriendlyLayers.register(event);
        StormMeshes.register(event);
    }

    @SubscribeEvent
    public static void particles(RegisterParticleProvidersEvent event) {
        event.registerSpriteSet(EngenderRegistries.POWER_UP.get(), PortalParticle.Provider::new);
    }

    @SubscribeEvent
    public static void register(EntityRenderersEvent.RegisterRenderers event) {
        SpeciesRenderers.register(event);
        event.registerEntityRenderer(FriendlyEntities.DARKNESS.get(), FriendlyDragonRenderer::new);
        event.registerEntityRenderer(EngenderProjectiles.DARK_BALL.get(), DarkProjectileRenderer::new);
        event.registerEntityRenderer(FriendlyEntities.STORM_HEAD.get(), ctx -> new StormPartRenderer(ctx, StormMeshes.HEAD));
        event.registerEntityRenderer(FriendlyEntities.STORM_ARM.get(), ctx -> new StormPartRenderer(ctx, StormMeshes.ARM));
        event.registerEntityRenderer(FriendlyEntities.STORM_MAW.get(), ctx -> new StormPartRenderer(ctx, StormMeshes.MAW));
        event.registerEntityRenderer(FriendlyEntities.STORM.get(), StormRenderer::new);
        event.registerEntityRenderer(FriendlyEntities.COMMAND_WITHER.get(), CommandWitherRenderer::new);
        if (DraconicCompat.loaded()) DraconicGuardianClient.register(event);
        else {
            event.registerEntityRenderer(FriendlyEntities.CHAOS_GUARDIAN.get(), FriendlyDragonRenderer::new);
            // No physical DE crystal can spawn without DE. Legacy saves project it on the dragon's beam.
            event.registerEntityRenderer(EngenderProjectiles.GUARDIAN_CRYSTAL.get(), NoopRenderer::new);
        }
        event.registerEntityRenderer(EngenderProjectiles.CHAOS_BOLT.get(), ChaosBoltRenderer::new);
        event.registerEntityRenderer(FriendlyEntities.DRAGON.get(), FriendlyDragonRenderer::new);
        event.registerEntityRenderer(FriendlyEntities.GUARDIAN_WITHER.get(), FriendlyWitherModel::escort);
        event.registerEntityRenderer(FriendlyEntities.WITHER.get(), FriendlyWitherModel::renderer);
        event.registerEntityRenderer(EngenderProjectiles.LIGHTNING.get(), NoopRenderer::new);
        event.registerEntityRenderer(EngenderProjectiles.FROST.get(), NoopRenderer::new);
        event.registerEntityRenderer(EngenderProjectiles.DISINTEGRATE.get(), NoopRenderer::new);
        event.registerEntityRenderer(EngenderProjectiles.CLOUD.get(), NoopRenderer::new);
        event.registerEntityRenderer(EngenderProjectiles.ORB.get(), ManaOrbRenderer::new);
        event.registerEntityRenderer(EngenderProjectiles.SNOWBALL.get(), ThrownItemRenderer::new);
        event.registerEntityRenderer(EngenderProjectiles.ARROW.get(), context ->
                new ArrowRenderer<FriendlyArrow>(context) {
                    @Override public ResourceLocation getTextureLocation(FriendlyArrow arrow) {
                        return ResourceLocation.withDefaultNamespace(arrow.getColor() < 0
                                ? "textures/entity/projectiles/arrow.png" : "textures/entity/projectiles/tipped_arrow.png");
                    }
                });
        event.registerEntityRenderer(EngenderProjectiles.SKULL.get(), context -> new WitherSkullRenderer(context) {
            @Override public ResourceLocation getTextureLocation(net.minecraft.world.entity.projectile.WitherSkull skull) {
                return FriendlyRenderer.skin("ageofminecraft:wither_storm_skull");
            }
        });
        event.registerEntityRenderer(EngenderProjectiles.MISSILE.get(), ThrownItemRenderer::new);
        event.registerEntityRenderer(EngenderProjectiles.FANGS.get(), NoopRenderer::new);
        event.registerEntityRenderer(FriendlyEntities.PORTAL.get(), PortalRenderer::new);
        event.registerEntityRenderer(FriendlyEntities.CHICKEN.get(), context ->
                new FriendlyRenderer<EntityChicken, ChickenModel<EntityChicken>>(context, ModelLayers.CHICKEN,
                        ChickenModel::new, "chicken", 0.3F) {
                    @Override
                    protected float getBob(EntityChicken chicken, float partial) {
                        return chicken.wingBob(partial);
                    }
                });
        event.registerEntityRenderer(FriendlyEntities.COW.get(), context ->
                new FriendlyRenderer<EntityCow, CowModel<EntityCow>>(context, ModelLayers.COW,
                        CowModel::new, "cow/cow", 0.7F));
        event.registerEntityRenderer(FriendlyEntities.MOOSHROOM.get(), context -> {
            var renderer = new FriendlyRenderer<EntityMooshroom, CowModel<EntityMooshroom>>(context,
                    ModelLayers.MOOSHROOM, CowModel::new, "cow/red_mooshroom", 0.9F);
            renderer.attach(new RedMushroomLayer(renderer, context.getBlockRenderDispatcher()));
            return renderer;
        });
        event.registerEntityRenderer(FriendlyEntities.PIG.get(), context -> {
            var renderer = new FriendlyRenderer<EntityPig, PigModel<EntityPig>>(context, ModelLayers.PIG,
                    PigModel::new, "pig/pig", 0.75F);
            renderer.overlay(new PigModel<>(context.bakeLayer(ModelLayers.PIG_SADDLE)),
                    "pig/pig_saddle", EntityPig::isSaddled, (pig, partial) -> -1);
            return renderer;
        });
        event.registerEntityRenderer(FriendlyEntities.SHEEP.get(), context -> {
            var renderer = new FriendlyRenderer<EntitySheep, FriendlySheepModel>(context, ModelLayers.SHEEP,
                    FriendlySheepModel::new, "sheep/sheep", 0.8F);
            renderer.overlay(new FriendlySheepModel(context.bakeLayer(ModelLayers.SHEEP_FUR)),
                    "sheep/sheep_fur", sheep -> !sheep.isSheared(), FriendlySheepModel::woolColor);
            return renderer;
        });
    }
}
