package io.github.mcdia1.engender.client.renderer;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import io.github.mcdia1.engender.entity.base.MultipartBoss;
import io.github.mcdia1.engender.entity.cameos.darkness.EntityDarkness;
import io.github.mcdia1.engender.entity.tier5.EntityEnderDragon;
import io.github.mcdia1.engender.item.LearningBook;
import net.minecraft.client.model.BookModel;
import net.minecraft.client.model.geom.ModelLayers;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.culling.Frustum;
import net.minecraft.client.renderer.entity.EnderDragonRenderer;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.Vec3;
import org.joml.Quaternionf;

/** All passes use the same partial tick and the same independently positioned hit volumes. */
final class FriendlyDragonRenderer<T extends MultipartBoss> extends EntityRenderer<T> {
    private static final ResourceLocation SKIN = skin("dragon");
    private static final ResourceLocation EYES = skin("dragon_eyes");
    private static final ResourceLocation DECAY = skin("dragon_exploding");
    private static final String[] BODY = {"body", "left_front_leg", "right_front_leg", "left_hind_leg", "right_hind_leg"};
    private static final int[][] CHAINS = {{1, 0}, {3, 4, 5}};
    private static final ResourceLocation RAY = ResourceLocation.withDefaultNamespace("textures/entity/beacon_beam.png");
    private final ModelPart root, laser;
    private final ModelPart[] bones;
    private final BookModel book;
    private final EntityRendererProvider.Context context;

    FriendlyDragonRenderer(EntityRendererProvider.Context context) {
        super(context);
        this.context = context;
        book = new BookModel(context.bakeLayer(ModelLayers.BOOK));
        root = context.bakeLayer(ModelLayers.ENDER_DRAGON);
        bones = root.getAllParts().toArray(ModelPart[]::new);
        laser = context.bakeLayer(FriendlyLayers.MATTER).getChild("beam");
    }

    private static ResourceLocation skin(String name) {
        return ResourceLocation.withDefaultNamespace("textures/entity/enderdragon/" + name + ".png");
    }

    @Override public ResourceLocation getTextureLocation(T dragon) { return SKIN; }

    @Override public void render(T dragon, float yaw, float partial, PoseStack pose, MultiBufferSource buffers, int light) {
        super.render(dragon, yaw, partial, pose, buffers, light);
        if (dragon.isInvisible()) return;
        if (dragon instanceof EntityDarkness dark && dark.isAlive()) links(dark, partial, pose, buffers);
        int overlay = OverlayTexture.pack(0, OverlayTexture.v(dragon.hurtTime > 0));
        float scale = Math.max(.01F, dragon.getFittness() * (dragon instanceof EntityDarkness ? 2.5F : 1));
        Vec3 body = dragon.getParts()[2].center(partial);
        Vec3 offset = body.subtract(dragon.getPosition(partial));
        float heading = Mth.rotLerp(partial, dragon.yRotO, dragon.getYRot()) + (dragon instanceof EntityDarkness ? 180 : 0);
        pose.pushPose();
        try {
            pose.translate(offset.x, offset.y, offset.z);
            pose.mulPose(Axis.YP.rotationDegrees(180 - heading));
            pose.scale(scale, -scale, scale);
            if (dragon.deathTime > 0) {
                int alpha = Mth.clamp((int) ((dragon.deathTime + partial) * 255 / 200), 0, 255);
                draw(dragon, partial, heading, scale, body, pose, buffers.getBuffer(RenderType.dragonExplosionAlpha(DECAY)),
                        light, overlay, alpha << 24 | 0xFFFFFF);
                draw(dragon, partial, heading, scale, body, pose, buffers.getBuffer(RenderType.entityDecal(SKIN)), light, overlay, -1);
            } else {
                draw(dragon, partial, heading, scale, body, pose, buffers.getBuffer(RenderType.entityCutoutNoCull(SKIN)),
                        light, overlay, -1);
                draw(dragon, partial, heading, scale, body, pose, buffers.getBuffer(RenderType.eyes(EYES)),
                        15728880, OverlayTexture.NO_OVERLAY, -1);
                if (dragon instanceof EntityEnderDragon) {
                    if (dragon.getArrowCount() > 0) {
                        pose.pushPose();
                        try {
                            pose.translate(0, -.5, 0);
                            pose.scale(3, 1, 3);
                            FriendlyAttachments.arrows(context, pose, buffers, light, dragon, partial);
                        } finally { pose.popPose(); }
                    }
                    if (dragon.getMainHandItem().getItem() instanceof LearningBook) {
                        Vec3 head = local(dragon.getParts()[0].center(partial), body, heading, scale);
                        pose.translate(head.x / 16, head.y / 16, head.z / 16 - 1.25);
                        FriendlyAttachments.drawBook(book, pose, buffers, light, dragon, dragon.tickCount + partial);
                    }
                }
            }
        } finally { pose.popPose(); }
    }

    private static Vec3 local(Vec3 point, Vec3 origin, float heading, float scale) {
        return point.subtract(origin).yRot(heading * Mth.DEG_TO_RAD).scale(-16 / scale);
    }

    private void draw(T dragon, float partial, float heading, float scale, Vec3 body, PoseStack pose,
                      VertexConsumer vertices, int light, int overlay, int color) {
        for (ModelPart bone : bones) bone.resetPose();
        float pulse = (dragon.tickCount + partial) * .3F;
        var parts = dragon.getParts();
        for (String name : BODY) {
            if (!root.hasChild(name)) continue;
            ModelPart piece = root.getChild(name);
            piece.y -= 16;
            if (!name.equals("body")) piece.xRot += .2F * Mth.sin(pulse) + (dragon.onGround() ? .6F : 0);
            piece.render(pose, vertices, light, overlay, color);
        }
        for (int i = 0; i < 2; i++) {
            Vec3 wing = local(parts[6 + i].center(partial), body, heading, scale);
            String name = wing.x < 0 ? "left_wing" : "right_wing";
            ModelPart arm = root.getChild(name);
            float side = wing.x < 0 ? -1 : 1;
            arm.zRot = (float) Math.atan2(wing.y - (arm.y - 16), Math.max(1, Math.abs(wing.x - arm.x))) * side;
            arm.y -= 16;
            arm.xRot = .125F - Mth.cos(pulse) * .25F;
            if (arm.hasChild(name + "_tip")) arm.getChild(name + "_tip").zRot = side * (.45F + Mth.cos(pulse) * .5F);
            arm.render(pose, vertices, light, overlay, color);
        }
        for (int[] chain : CHAINS) {
            Vec3 start = Vec3.ZERO;
            for (int slot : chain) {
                Vec3 end = local(parts[slot].center(partial), body, heading, scale);
                Vec3 delta = end.subtract(start);
                int steps = Mth.clamp((int) Math.ceil(delta.length() / 10), 1, 16);
                for (int k = 1; k <= steps; k++) {
                    boolean head = slot == 0 && k == steps;
                    ModelPart bone = root.getChild(head ? "head" : "neck");
                    if (head) {
                        boolean attack = dragon instanceof EntityEnderDragon boss && boss.jawsOpen()
                                || dragon instanceof EntityDarkness dark && dark.moveSet() == 1;
                        bone.getChild("jaw").xRot = (attack ? .75F : .2F) + .18F * Mth.sin(pulse);
                    }
                    Vec3 point = start.lerp(end, (double) k / steps);
                    bone.setPos((float) point.x, (float) point.y, (float) point.z);
                    bone.yRot = (float) Math.atan2(-delta.x, -delta.z);
                    bone.xRot = (float) Math.atan2(delta.y, delta.horizontalDistance());
                    bone.render(pose, vertices, light, overlay, color);
                }
                start = end;
            }
        }
    }

    @Override public boolean shouldRender(T dragon, Frustum frustum, double x, double y, double z) {
        if (dragon instanceof EntityDarkness) return StormRenderer.visible(dragon, frustum, x, y, z, 300);
        return super.shouldRender(dragon, frustum, x, y, z);
    }

    private void links(EntityDarkness dark, float partial, PoseStack pose, MultiBufferSource buffers) {
        Vec3 origin = dark.getPosition(partial);
        for (var crystal : dark.visibleCrystals()) {
            if (!crystal.isAlive()) continue;
            Vec3 end = crystal.getPosition(partial).subtract(origin);
            float bob = Mth.sin((crystal.time + partial) * .2F) * .5F + .5F;
            EnderDragonRenderer.renderCrystalBeams((float) end.x, (float) end.y + (bob * bob + bob) * .4F - 1.4F,
                    (float) end.z, partial, dark.tickCount, pose, buffers, 0xF000F0);
        }
        if (dark.moveSet() != 1 || dark.focusId() < 0) return;
        Entity target = dark.level().getEntity(dark.focusId());
        if (target == null || !target.isAlive()) return;
        Vec3 start = dark.getParts()[0].getPosition(partial);
        Vec3 delta = target.getPosition(partial).subtract(start);
        float length = (float) delta.length();
        if (length < .001F) return;
        Vec3 offset = start.subtract(origin);
        pose.pushPose();
        try {
            pose.translate(offset.x, offset.y, offset.z);
            pose.mulPose(new Quaternionf().rotationTo(0, -1, 0, (float) delta.x, (float) delta.y, (float) delta.z));
            pose.scale(4, length / 16, 4);
            float scroll = -(dark.tickCount + partial) * .04F % 1;
            laser.render(pose, buffers.getBuffer(RenderType.energySwirl(RAY, 0, scroll)),
                    0xF000F0, OverlayTexture.NO_OVERLAY, 0xffff9b00);
        } finally {
            pose.popPose();
        }
    }
}
