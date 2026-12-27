package io.github.mcdia1.engender.client.renderer;

import com.mojang.blaze3d.vertex.PoseStack;
import io.github.mcdia1.engender.entity.base.FriendlySpecies;
import io.github.mcdia1.engender.entity.tier3.EntityZombie;
import io.github.mcdia1.engender.registry.FriendlyEntities;
import java.util.List;
import net.minecraft.client.model.geom.ModelLayerLocation;
import net.minecraft.client.model.geom.ModelLayers;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.EntityType;
import net.neoforged.neoforge.client.event.EntityRenderersEvent;

final class SpeciesRenderers {
    private SpeciesRenderers() {}

    static void register(EntityRenderersEvent.RegisterRenderers event) {
        bind(event, FriendlyEntities.RABBIT.get(), ModelLayers.RABBIT, "rabbit/brown,rabbit/white,rabbit/black,rabbit/white_splotched,rabbit/gold,rabbit/salt,rabbit/caerbannog", 0.24F);
        bind(event, FriendlyEntities.VILLAGER.get(), ModelLayers.VILLAGER, "villager/villager", 0.3F);
        bind(event, FriendlyEntities.SILVERFISH.get(), ModelLayers.SILVERFISH, "silverfish", 0.24F);
        bind(event, FriendlyEntities.ENDERMITE.get(), ModelLayers.ENDERMITE, "ageofminecraft:endermite", 0.24F);
        bind(event, FriendlyEntities.WOLF.get(), ModelLayers.WOLF, "wolf/wolf,wolf/wolf_angry", 0.36F);
        bind(event, FriendlyEntities.SPIDER.get(), ModelLayers.SPIDER, "minecraft:spider/spider,ageofminecraft:survival_test_spider", 0.9F);
        bind(event, FriendlyEntities.ZOMBIE.get(), ModelLayers.ZOMBIE, "minecraft:zombie/zombie,minecraft:zombie/husk,ageofminecraft:prisonzombie", 0.3F);
        bind(event, FriendlyEntities.POLAR_BEAR.get(), ModelLayers.POLAR_BEAR, "bear/polarbear", 0.78F);
        bind(event, FriendlyEntities.LLAMA.get(), ModelLayers.LLAMA, "llama/creamy,llama/white,llama/brown,llama/gray", 0.54F);
        bind(event, FriendlyEntities.SNOWMAN.get(), ModelLayers.SNOW_GOLEM, "snow_golem", 0.42F);
        bind(event, FriendlyEntities.SKELETON.get(), ModelLayers.SKELETON, "skeleton/skeleton,skeleton/wither_skeleton,skeleton/stray", 0.3F);
        bind(event, FriendlyEntities.OCELOT.get(), ModelLayers.OCELOT, "cat/ocelot", 0.36F);
        bind(event, FriendlyEntities.CREEPER.get(), ModelLayers.CREEPER, "creeper/creeper", 0.3F);
        bind(event, FriendlyEntities.SLIME.get(), ModelLayers.SLIME, "slime/slime", 0.3F);
        bind(event, FriendlyEntities.MAGMA_CUBE.get(), ModelLayers.MAGMA_CUBE, "slime/magmacube", 0.3F);
        bind(event, FriendlyEntities.PRISON_SLIME.get(), ModelLayers.SLIME, "ageofminecraft:prison_slime", 0.3F);
        bind(event, FriendlyEntities.SQUID.get(), ModelLayers.SQUID, "squid/squid", 0.54F);
        bind(event, FriendlyEntities.GUARDIAN.get(), ModelLayers.GUARDIAN, "guardian", 0.6F);
        bind(event, FriendlyEntities.ELDER_GUARDIAN.get(), ModelLayers.ELDER_GUARDIAN, "guardian_elder", 1.41F);
        bind(event, FriendlyEntities.BAT.get(), ModelLayers.BAT, "bat", 0.3F);
        bind(event, FriendlyEntities.PARROT.get(), ModelLayers.PARROT, "parrot/parrot_red_blue,parrot/parrot_blue,parrot/parrot_green,parrot/parrot_yellow_blue,parrot/parrot_grey", 0.18F);
        bind(event, FriendlyEntities.VEX.get(), ModelLayers.VEX, "illager/vex,illager/vex_charging", 0.24F);
        bind(event, FriendlyEntities.BLAZE.get(), ModelLayers.BLAZE, "blaze", 0.36F);
        bind(event, FriendlyEntities.GHASTHER.get(), FriendlyLayers.GHASTHER, "ageofminecraft:giant_ghast,ageofminecraft:giant_ghast_shooting", 4.5F);
        bind(event, FriendlyEntities.GHAST.get(), ModelLayers.GHAST, "ghast/ghast,ghast/ghast_shooting", 2F);
        bind(event, FriendlyEntities.CAVE_SPIDER.get(), ModelLayers.CAVE_SPIDER, "spider/cave_spider", 0.48F);
        bind(event, FriendlyEntities.CREEDER.get(), FriendlyLayers.CREEDER, "ageofminecraft:creeder", 0.3F);
        bind(event, FriendlyEntities.ENDERMAN.get(), ModelLayers.ENDERMAN, "enderman/enderman", 0.3F);
        bind(event, FriendlyEntities.ICE_SPIDER.get(), ModelLayers.SPIDER, "ageofminecraft:ice_spider", 0.9F);
        bind(event, FriendlyEntities.ICY_ENDER_CREEPER.get(), FriendlyLayers.ICY_ENDER, "ageofminecraft:icy_ender_creeper", 0.3F);
        bind(event, FriendlyEntities.PIG_ZOMBIE.get(), ModelLayers.ZOMBIFIED_PIGLIN, "piglin/zombified_piglin", 0.3F);
        bind(event, FriendlyEntities.PRISON_SPIDER.get(), ModelLayers.SPIDER, "ageofminecraft:prison_spider", 0.9F);
        bind(event, FriendlyEntities.SHULKER.get(), ModelLayers.SHULKER, "shulker/shulker", 0.6F);
        bind(event, FriendlyEntities.VINDICATOR.get(), ModelLayers.VINDICATOR, "illager/vindicator", 0.3F);
        bind(event, FriendlyEntities.WITCH.get(), ModelLayers.WITCH, "witch", 0.3F);
        bind(event, FriendlyEntities.ABOMNIABLE_SNOWMAN.get(), FriendlyLayers.ICE_GOLEM, "ageofminecraft:abominable_snowman", 1.5F);
        bind(event, FriendlyEntities.EVERSOURCE.get(), ModelLayers.CHICKEN, "chicken", 0.24F);
        bind(event, FriendlyEntities.EVOKER.get(), ModelLayers.EVOKER, "illager/evoker", 0.3F);
        bind(event, FriendlyEntities.GIANT.get(), ModelLayers.ZOMBIE, "zombie/zombie", 1.8F);
        bind(event, FriendlyEntities.ICE_GOLEM.get(), FriendlyLayers.ICE_GOLEM, "ageofminecraft:ice_golem", 0.75F);
        bind(event, FriendlyEntities.ILLUSIONER.get(), ModelLayers.ILLUSIONER, "illager/illusioner,villager/villager,illager/vindicator,illager/evoker", 0.3F);
        bind(event, FriendlyEntities.IRON_GOLEM.get(), ModelLayers.IRON_GOLEM, "iron_golem/iron_golem", 0.75F);
        bind(event, FriendlyEntities.MAGMA_GOLEM.get(), ModelLayers.IRON_GOLEM, "ageofminecraft:magma_golem", 0.75F);
        bind(event, FriendlyEntities.PRISON_GOLEM.get(), ModelLayers.IRON_GOLEM, "ageofminecraft:prisongolem1,ageofminecraft:prisongolem2", 0.75F);
    }

    private static <T extends FriendlySpecies> SpeciesModel<T> bake(ModelLayerLocation layer, ModelPart parts) {
        // The 1.21.1 Vex layer wraps the animated head and body under a named root.
        return new SpeciesModel<>(layer == ModelLayers.VEX ? parts.getChild("root") : parts);
    }

    private static <T extends FriendlySpecies> void bind(EntityRenderersEvent.RegisterRenderers event,
            EntityType<T> type, ModelLayerLocation layer, String texture, float shadow) {
        String[] skins = texture.split(",");
        ResourceLocation[] locations = new ResourceLocation[skins.length];
        for (int i = 0; i < skins.length; i++) {
            locations[i] = FriendlyRenderer.skin(skins[i]);
        }
        event.registerEntityRenderer(type, context -> new FriendlyRenderer<T, SpeciesModel<T>>(
                context, layer, parts -> bake(layer, parts), skins[0], shadow) {
            private final SpeciesModel<T> regular = model;
            private final ModelLayerLocation disguiseLayer = type.equals(FriendlyEntities.BAT.get()) ? ModelLayers.BLAZE
                    : type.equals(FriendlyEntities.BLAZE.get()) ? ModelLayers.VEX
                    : type.equals(FriendlyEntities.CREEPER.get()) ? ModelLayers.PIG
                    : type.equals(FriendlyEntities.IRON_GOLEM.get()) ? ModelLayers.VILLAGER : null;
            private final SpeciesModel<T> disguise = disguiseLayer == null ? null : bake(disguiseLayer, context.bakeLayer(disguiseLayer));
            private final List<SpeciesModel<T>> forms = layer == ModelLayers.ILLUSIONER ? List.of(
                    regular, new SpeciesModel<>(context.bakeLayer(ModelLayers.VILLAGER)),
                    new SpeciesModel<>(context.bakeLayer(ModelLayers.VINDICATOR)),
                    new SpeciesModel<>(context.bakeLayer(ModelLayers.EVOKER))) : List.of();
            private final SpeciesModel<T> villager = layer == ModelLayers.ZOMBIE
                    ? new SpeciesModel<>(context.bakeLayer(ModelLayers.ZOMBIE_VILLAGER)) : null;

            @Override public void render(T mob, float yaw, float partial, PoseStack pose, MultiBufferSource buffers, int light) {
                if (!forms.isEmpty()) model = forms.get(Math.clamp(mob.variant(), 0, forms.size() - 1));
                else if (disguise != null && mob.illusionTicks() > 0) model = disguise;
                else if (villager != null && mob instanceof EntityZombie zombie && zombie.villagerProfession() >= 0)
                    model = villager;
                else model = regular;
                super.render(mob, yaw, partial, pose, buffers, light);
            }

            @Override
            public ResourceLocation getTextureLocation(T mob) {
                if (disguise != null && mob.illusionTicks() > 0) {
                    String path = disguiseLayer == ModelLayers.BLAZE ? "blaze" : disguiseLayer == ModelLayers.VEX
                            ? "illager/vex" : disguiseLayer == ModelLayers.PIG ? "pig/pig" : "villager/villager";
                    return ResourceLocation.withDefaultNamespace("textures/entity/" + path + ".png");
                }
                if (mob instanceof EntityZombie zombie && zombie.villagerProfession() >= 0)
                    return ResourceLocation.withDefaultNamespace("textures/entity/zombie_villager/zombie_villager.png");
                if (layer == ModelLayers.RABBIT && mob.getName().getString().equals("Toast")) {
                    return ResourceLocation.withDefaultNamespace("textures/entity/rabbit/toast.png");
                }
                if (mob instanceof io.github.mcdia1.engender.entity.tier4.EntityShulker) {
                    String color = net.minecraft.world.item.DyeColor.byId(mob.variant()).getName();
                    return ResourceLocation.withDefaultNamespace("textures/entity/shulker/shulker_" + color + ".png");
                }
                return locations[Math.clamp(mob.variant(), 0, locations.length - 1)];
            }

            @Override
            protected void scale(T mob, com.mojang.blaze3d.vertex.PoseStack pose, float partial) {
                super.scale(mob, pose, partial);
                float size = mob.getAgeScale() * mob.modelScale();
                if (layer == ModelLayers.CREEPER && mob.illusionTicks() == 0) size *= 1 + mob.action() * .01F;
                if (layer == ModelLayers.CAVE_SPIDER) size *= .7F;
                pose.scale(size, size, size);
                if (layer == FriendlyLayers.GHASTHER) {
                    pose.translate(0, mob.isPassenger() ? -.175 : -.05, 0);
                    if (mob.tickCount > 0 && mob.tickCount <= 81)
                        pose.translate(0, 1.25 - Math.sqrt((mob.tickCount + partial - 1) * .02), 0);
                }
                if (mob instanceof io.github.mcdia1.engender.entity.tier4.EntityShulker shell && shell.face() != net.minecraft.core.Direction.DOWN) {
                    pose.translate(0, -.5, 0);
                    pose.mulPose(shell.face().getOpposite().getRotation());
                    pose.translate(0, .5, 0);
                }
            }
        });
    }
}
