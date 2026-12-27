package io.github.mcdia1.engender.client.renderer;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import io.github.mcdia1.engender.entity.base.EntityFriendlyCreature;
import io.github.mcdia1.engender.entity.base.FriendlySpecies;
import io.github.mcdia1.engender.entity.tier2.EntitySnowman;
import io.github.mcdia1.engender.entity.tier3.EntitySkeleton;
import io.github.mcdia1.engender.entity.tier3.EntitySpider;
import io.github.mcdia1.engender.entity.tier3.EntityZombie;
import io.github.mcdia1.engender.entity.tier4.EntityCreeder;
import io.github.mcdia1.engender.entity.tier4.EntityEnderman;
import io.github.mcdia1.engender.entity.tier4.EntityIceSpider;
import io.github.mcdia1.engender.entity.tier4.EntityPrisonSpider;
import io.github.mcdia1.engender.entity.tier4.EntityWitch;
import io.github.mcdia1.engender.entity.tier5.EntityEversource;
import io.github.mcdia1.engender.entity.tier5.EntityIronGolem;
import io.github.mcdia1.engender.entity.tier5.EntityWither;
import io.github.mcdia1.engender.item.LearningBook;
import net.minecraft.client.model.BookModel;
import net.minecraft.client.model.EntityModel;
import net.minecraft.client.model.HierarchicalModel;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.model.geom.ModelLayerLocation;
import net.minecraft.client.model.geom.ModelLayers;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.RenderLayerParent;
import net.minecraft.client.renderer.entity.layers.HumanoidArmorLayer;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.entity.player.PlayerModelPart;
import net.minecraft.world.entity.projectile.Arrow;
import net.minecraft.world.item.ArmorItem;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Blocks;

/** Shared by all friendly mob renderers. Only allocate extra meshes for compatible families. */
final class FriendlyAttachments<T extends EntityFriendlyCreature, M extends EntityModel<T>> extends RenderLayer<T, M> {
    private static final String[] WITHER_PARTS = {"shoulders", "ribcage", "tail", "center_head", "right_head", "left_head"};
    private final EntityRendererProvider.Context context;
    private final ModelLayerLocation layer;
    private final BookModel book;
    private final ModelPart cape, gel, stray, witherArmor;
    private final Armor<T> armor, villagerArmor;

    FriendlyAttachments(FriendlyRenderer<T, M> parent, EntityRendererProvider.Context context, ModelLayerLocation layer) {
        super(parent);
        this.context = context;
        this.layer = layer;
        book = new BookModel(context.bakeLayer(ModelLayers.BOOK));
        ModelPart player = context.bakeLayer(ModelLayers.PLAYER);
        cape = player.hasChild("cloak") ? player.getChild("cloak") : null;
        gel = layer == ModelLayers.SLIME ? context.bakeLayer(ModelLayers.SLIME_OUTER) : null;
        witherArmor = layer == ModelLayers.WITHER ? context.bakeLayer(ModelLayers.WITHER_ARMOR) : null;
        stray = layer == ModelLayers.SKELETON ? context.bakeLayer(ModelLayers.STRAY_OUTER_LAYER) : null;
        armor = layer == ModelLayers.ZOMBIE || layer == ModelLayers.ZOMBIFIED_PIGLIN || layer == ModelLayers.SKELETON
                ? new Armor<>(context, ModelLayers.ZOMBIE_INNER_ARMOR, ModelLayers.ZOMBIE_OUTER_ARMOR) : null;
        villagerArmor = layer == ModelLayers.ZOMBIE ? new Armor<>(context, ModelLayers.ZOMBIE_VILLAGER_INNER_ARMOR,
                ModelLayers.ZOMBIE_VILLAGER_OUTER_ARMOR) : null;
    }

    private static ResourceLocation texture(String path) {
        return ResourceLocation.withDefaultNamespace("textures/entity/" + path + ".png");
    }

    private ModelPart root() {
        return getParentModel() instanceof HierarchicalModel<?> model ? model.root() : null;
    }

    private static void anchor(PoseStack pose, ModelPart root, String name) {
        if (root != null && root.hasChild(name)) root.getChild(name).translateAndRotate(pose);
    }

    @Override public void render(PoseStack pose, MultiBufferSource buffers, int light, T mob, float swing,
                                 float amount, float partial, float age, float yaw, float pitch) {
        if (mob.isInvisible()) return;
        ModelPart root = root();
        boolean disguised = mob.illusionTicks() > 0 && (layer == ModelLayers.BAT || layer == ModelLayers.BLAZE
                || layer == ModelLayers.IRON_GOLEM || layer == ModelLayers.CREEPER);
        if (stray != null && mob instanceof EntitySkeleton skeleton && skeleton.variant() == 2) {
            copyLimbs(root, stray);
            stray.render(pose, buffers.getBuffer(RenderType.entityCutoutNoCull(texture("skeleton/stray_overlay"))),
                    light, OverlayTexture.NO_OVERLAY);
        }
        if (armor != null && root != null) {
            Armor<T> active = villagerArmor != null && mob instanceof EntityZombie zombie && zombie.villagerProfession() >= 0
                    ? villagerArmor : armor;
            active.render(root, pose, buffers, light, mob, swing, amount, partial, age, yaw, pitch);
        }
        if (!disguised) details(pose, buffers, light, mob, root, age);
        ItemStack helmet = mob.getItemBySlot(EquipmentSlot.HEAD);
        if (!mob.isBaby() && !helmet.isEmpty() && !(armor != null && helmet.getItem() instanceof ArmorItem))
            headItem(pose, buffers, light, mob, root, helmet);
        if (mob.getMainHandItem().getItem() instanceof LearningBook) {
            drawBook(book, pose, buffers, light, mob, age);
        } else if (root != null && !disguised) {
            held(pose, buffers, light, mob, root, mob.getMainHandItem(), mob.getMainArm() == HumanoidArm.LEFT);
            held(pose, buffers, light, mob, root, mob.getOffhandItem(), mob.getMainArm() != HumanoidArm.LEFT);
        }
        if (mob.getArrowCount() > 0) arrows(context, pose, buffers, light, mob, partial);
        if (!mob.isBaby() && mob.getOwner() instanceof AbstractClientPlayer owner && owner.isModelPartShown(PlayerModelPart.CAPE)
                && !mob.getItemBySlot(EquipmentSlot.CHEST).is(Items.ELYTRA) && cape != null && canWearCape()) {
            ResourceLocation skin = owner.getSkin().capeTexture();
            if (skin != null) {
                pose.pushPose();
                try {
                    pose.translate(0, mob.isShiftKeyDown() ? .2 : 0, .16);
                    pose.mulPose(Axis.XP.rotationDegrees(7 + amount * 20 + (mob.onGround() ? 0 : 25)));
                    pose.mulPose(Axis.YP.rotationDegrees(180));
                    cape.render(pose, buffers.getBuffer(RenderType.entitySolid(skin)), light, OverlayTexture.NO_OVERLAY);
                } finally { pose.popPose(); }
            }
        }
        if (gel != null && root != null) {
            gel.copyFrom(root);
            gel.render(pose, buffers.getBuffer(RenderType.entityTranslucent(getTextureLocation(mob))),
                    light, OverlayTexture.NO_OVERLAY);
        }
        if (!disguised) glow(pose, buffers, mob, age);
    }

    private boolean canWearCape() {
        return armor != null || layer == ModelLayers.CREEPER || layer == ModelLayers.ENDERMAN
                || layer == ModelLayers.IRON_GOLEM || layer == ModelLayers.SPIDER || layer == ModelLayers.WITHER
                || layer == ModelLayers.BLAZE || layer == ModelLayers.EVOKER || layer == ModelLayers.VINDICATOR
                || layer == ModelLayers.WITCH || layer == ModelLayers.VEX || layer == ModelLayers.GHAST
                || layer == FriendlyLayers.GHASTHER || layer == FriendlyLayers.CREEDER || layer == FriendlyLayers.ICE_GOLEM || layer == FriendlyLayers.ICY_ENDER;
    }

    private void details(PoseStack pose, MultiBufferSource buffers, int light, T mob, ModelPart root, float age) {
        if (mob instanceof EntityEnderman ender && ender.carrying()) {
            pose.pushPose();
            try {
                pose.translate(-.25, .3, -.68);
                pose.scale(.5F, -.5F, .5F);
                context.getBlockRenderDispatcher().renderSingleBlock(ender.carriedBlock().orElseThrow(), pose, buffers, light,
                        OverlayTexture.NO_OVERLAY);
            } finally { pose.popPose(); }
        }
        if (mob instanceof EntityIronGolem golem && golem.offeringFlower()) {
            pose.pushPose();
            try {
                anchor(pose, root, "right_arm");
                pose.translate(-.73, 1.45, -.15);
                pose.scale(.4F, -.4F, .4F);
                context.getBlockRenderDispatcher().renderSingleBlock(Blocks.POPPY.defaultBlockState(), pose, buffers,
                        light, OverlayTexture.NO_OVERLAY);
            } finally { pose.popPose(); }
        }
        // RenderIceGolem and RenderAbomniableSnowman have their own nested pumpkin layers.
        if (layer == FriendlyLayers.ICE_GOLEM)
            headItem(pose, buffers, light, mob, root, new ItemStack(Items.CARVED_PUMPKIN));
        if (!mob.isBaby() && mob.getItemBySlot(EquipmentSlot.HEAD).isEmpty()) {
            if (mob instanceof EntitySnowman snow && snow.variant() == 0)
                headItem(pose, buffers, light, mob, root, new ItemStack(Items.CARVED_PUMPKIN));
            if (mob instanceof EntityEversource) {
                ResourceLocation overlay = FriendlyRenderer.skin("ageofminecraft:eversource_overlay");
                getParentModel().renderToBuffer(pose, buffers.getBuffer(RenderType.entityCutoutNoCull(overlay)),
                        light, OverlayTexture.NO_OVERLAY);
            }
        }
    }

    private void headItem(PoseStack pose, MultiBufferSource buffers, int light, T mob, ModelPart root, ItemStack item) {
        pose.pushPose();
        try {
            if (root != null && layer == ModelLayers.VEX) root.translateAndRotate(pose);
            if (root != null && root.hasChild("head")) anchor(pose, root, "head");
            else if (root != null && root.hasChild("center_head")) anchor(pose, root, "center_head");
            else pose.translate(0, 1.5 - mob.getBbHeight(), 0);
            pose.translate(0, -.25, 0);
            pose.mulPose(Axis.YP.rotationDegrees(180));
            float scale = layer == FriendlyLayers.ICE_GOLEM ? .55F : .625F;
            pose.scale(scale, -scale, -scale);
            context.getItemInHandRenderer().renderItem(mob, item, ItemDisplayContext.HEAD, false, pose, buffers, light);
        } finally { pose.popPose(); }
    }

    private void held(PoseStack pose, MultiBufferSource buffers, int light, T mob, ModelPart root, ItemStack stack, boolean left) {
        if (stack.isEmpty()) return;
        String hand = left ? "left_arm" : "right_arm";
        boolean witch = mob instanceof EntityWitch;
        boolean vex = layer == ModelLayers.VEX;
        ModelPart parent = vex ? root.getChild("body") : root;
        if (!witch && (!parent.hasChild(hand) || !parent.getChild(hand).visible)) return;
        pose.pushPose();
        try {
            if (vex) {
                root.translateAndRotate(pose);
                parent.translateAndRotate(pose);
            }
            anchor(pose, parent, witch ? "head" : hand);
            if (vex) {
                pose.scale(.55F, .55F, .55F);
                pose.translate(left ? -.046875 : .046875, -.15625, .078125);
            }
            if (witch) pose.translate(0, .25, -.45);
            else pose.translate(left ? .0625 : -.0625, .625, -.125);
            pose.mulPose(Axis.XP.rotationDegrees(-90));
            pose.mulPose(Axis.YP.rotationDegrees(180));
            context.getItemInHandRenderer().renderItem(mob, stack, left ? ItemDisplayContext.THIRD_PERSON_LEFT_HAND
                    : ItemDisplayContext.THIRD_PERSON_RIGHT_HAND, left, pose, buffers, light);
        } finally { pose.popPose(); }
    }

    private void glow(PoseStack pose, MultiBufferSource buffers, T mob, float age) {
        if (mob instanceof EntitySpider || mob instanceof EntityEnderman) {
            ResourceLocation skin = FriendlyRenderer.skin(mob instanceof EntityEnderman ? "enderman/enderman_eyes"
                    : mob instanceof EntityCreeder ? "ageofminecraft:creeder_eyes"
                    : mob instanceof EntityIceSpider ? "ageofminecraft:ice_spider_eyes"
                    : mob instanceof EntityPrisonSpider ? "ageofminecraft:prison_spider_eyes" : "spider_eyes");
            getParentModel().renderToBuffer(pose, buffers.getBuffer(RenderType.eyes(skin)), 15728880, OverlayTexture.NO_OVERLAY);
        }
        if (witherArmor != null && mob instanceof EntityWither wither && wither.armored() && mob.isAlive()) {
            for (String part : WITHER_PARTS) witherArmor.getChild(part).copyFrom(root().getChild(part));
            witherArmor.render(pose, buffers.getBuffer(RenderType.energySwirl(texture("wither/wither_armor"),
                    Mth.cos(age * .02F) * 3, age * .01F % 1)), 15728880, OverlayTexture.NO_OVERLAY, 0xFF808080);
        }
        boolean charged = mob instanceof FriendlySpecies species && species.variant() == 1
                && (layer == ModelLayers.CREEPER || layer == FriendlyLayers.CREEDER);
        if (charged) {
            pose.pushPose();
            try {
                pose.scale(1.04F, 1.04F, 1.04F);
                var skin = texture("creeper/creeper_armor");
                getParentModel().renderToBuffer(pose, buffers.getBuffer(RenderType.energySwirl(skin, age * .01F % 1,
                        age * .01F % 1)), 15728880, OverlayTexture.NO_OVERLAY, 0xFF808080);
            } finally { pose.popPose(); }
        }
    }

    static void drawBook(BookModel book, PoseStack pose, MultiBufferSource buffers, int light,
                         EntityFriendlyCreature mob, float age) {
        pose.pushPose();
        try {
            pose.translate(0, mob.isShiftKeyDown() ? .65 : .45, -.65);
            pose.mulPose(Axis.XP.rotationDegrees(65));
            pose.mulPose(Axis.ZP.rotationDegrees(180));
            float page = age * .02F % 1;
            book.setupAnim(age, page, 1 - page, 1);
            book.renderToBuffer(pose, buffers.getBuffer(RenderType.entityCutoutNoCull(
                    texture("enchanting_table_book"))), light, OverlayTexture.NO_OVERLAY, -1);
        } finally { pose.popPose(); }
    }

    static void arrows(EntityRendererProvider.Context context, PoseStack pose, MultiBufferSource buffers, int light,
                       EntityFriendlyCreature mob, float partial) {
        RandomSource random = RandomSource.create(mob.getId());
        Arrow arrow = new Arrow(EntityType.ARROW, mob.level());
        for (int i = 0; i < mob.getArrowCount(); i++) {
            float angle = random.nextFloat() * 360;
            float x = Mth.sin(angle * Mth.DEG_TO_RAD) * .22F;
            float z = Mth.cos(angle * Mth.DEG_TO_RAD) * .22F;
            arrow.yRotO = angle;
            arrow.setYRot(angle);
            arrow.xRotO = random.nextFloat() * 60 - 30;
            arrow.setXRot(arrow.xRotO);
            pose.pushPose();
            try {
                pose.translate(x, .1 + random.nextFloat(), z);
                context.getEntityRenderDispatcher().render(arrow, 0, 0, 0, angle, partial, pose, buffers, light);
            } finally { pose.popPose(); }
        }
    }

    private static void copyLimbs(ModelPart from, ModelPart to) {
        for (String name : new String[]{"head", "hat", "body", "right_arm", "left_arm", "right_leg", "left_leg"})
            if (from.hasChild(name) && to.hasChild(name)) to.getChild(name).copyFrom(from.getChild(name));
    }

    /** Adapt the friendly skeleton to the vanilla trim, material and glint renderer. */
    private static final class Armor<T extends EntityFriendlyCreature> implements RenderLayerParent<T, HumanoidModel<T>> {
        private final ModelPart parts;
        private final HumanoidModel<T> model;
        private final HumanoidArmorLayer<T, HumanoidModel<T>, HumanoidModel<T>> armor;

        Armor(EntityRendererProvider.Context context, ModelLayerLocation inner, ModelLayerLocation outer) {
            parts = context.bakeLayer(ModelLayers.ZOMBIE);
            model = new HumanoidModel<>(parts);
            armor = new HumanoidArmorLayer<>(this, new HumanoidModel<>(context.bakeLayer(inner)),
                    new HumanoidModel<>(context.bakeLayer(outer)), context.getModelManager());
        }

        @Override public HumanoidModel<T> getModel() { return model; }
        @Override public ResourceLocation getTextureLocation(T mob) { return texture("zombie/zombie"); }

        void render(ModelPart root, PoseStack pose, MultiBufferSource buffers, int light, T mob, float swing,
                    float amount, float partial, float age, float yaw, float pitch) {
            copyLimbs(root, parts);
            model.young = false; // The species renderer already applies age scale.
            armor.render(pose, buffers, light, mob, swing, amount, partial, age, yaw, pitch);
        }
    }
}
