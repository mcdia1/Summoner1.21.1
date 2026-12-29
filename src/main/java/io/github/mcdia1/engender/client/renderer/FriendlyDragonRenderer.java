package io.github.mcdia1.engender.client.renderer;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import io.github.mcdia1.engender.entity.base.DragonCompanion;
import io.github.mcdia1.engender.entity.base.MultipartBoss;
import io.github.mcdia1.engender.entity.cameos.darkness.EntityDarkness;
import io.github.mcdia1.engender.entity.tier5.EntityEnderDragon;
import io.github.mcdia1.engender.entity.tier6.EntityChaosGuardian;
import io.github.mcdia1.engender.entity.tier6.GuardianPhase;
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
    private static final ResourceLocation CRYSTAL = ResourceLocation.withDefaultNamespace("textures/entity/end_crystal/end_crystal.png");
    private final ModelPart root, laser, crystal;
    private final ModelPart[] bones;
    private final BookModel book;
    private final EntityRendererProvider.Context context;

    static FriendlyDragonRenderer<EntityChaosGuardian> legacyGuardian(EntityRendererProvider.Context context) {
        return new FriendlyDragonRenderer<>(context, GuardianMesh.LAYER);
    }

    FriendlyDragonRenderer(EntityRendererProvider.Context context) {
        this(context, ModelLayers.ENDER_DRAGON);
    }

    private FriendlyDragonRenderer(EntityRendererProvider.Context context, net.minecraft.client.model.geom.ModelLayerLocation layer) {
        super(context);
        this.context = context;
        book = new BookModel(context.bakeLayer(ModelLayers.BOOK));
        root = context.bakeLayer(layer);
        crystal = context.bakeLayer(ModelLayers.END_CRYSTAL);
        bones = root.getAllParts().toArray(ModelPart[]::new);
        laser = context.bakeLayer(FriendlyLayers.BEAM).getChild("beam");
    }

    private static ResourceLocation skin(String name) {
        return ResourceLocation.withDefaultNamespace("textures/entity/enderdragon/" + name + ".png");
    }

    @Override public ResourceLocation getTextureLocation(T dragon) {
        return dragon instanceof EntityChaosGuardian ? GuardianCrystalSkin.TEXTURE : SKIN;
    }

    @Override public void render(T dragon, float yaw, float partial, PoseStack pose, MultiBufferSource buffers, int light) {
        super.render(dragon, yaw, partial, pose, buffers, light);
        if (dragon.isInvisible()) return;
        if (dragon instanceof EntityDarkness dark && dark.isAlive()) links(dark, partial, pose, buffers);
        if (dragon instanceof DragonCompanion companion && companion.isAlive()) {
            crystalLink(companion, partial, pose, buffers);
            if (companion instanceof EntityChaosGuardian guardian && guardian.phase().needsApproach())
                chargeEffect(guardian, partial, pose, buffers);
        }
        ResourceLocation texture = getTextureLocation(dragon);
        int tint = dragon instanceof EntityChaosGuardian ? 0xffff9bb6 : -1;
        int overlay = OverlayTexture.pack(0, OverlayTexture.v(dragon.hurtTime > 0));
        float scale = Math.max(.01F, dragon.getFittness() * (dragon instanceof EntityDarkness ? 2.5F : 1));
        Vec3 body = dragon.getParts()[2].center(partial);
        Vec3 offset = body.subtract(dragon.getPosition(partial));
        float heading = Mth.rotLerp(partial, dragon.yRotO, dragon.getYRot()) + (dragon instanceof EntityDarkness ? 180 : 0);
        pose.pushPose();
        try {
            pose.translate(offset.x, offset.y, offset.z);
            pose.mulPose(Axis.YP.rotationDegrees(180 - heading));
            pose.scale(-scale, -scale, scale);
            if (dragon.deathTime > 0) {
                int alpha = Mth.clamp((int) ((dragon.deathTime + partial) * 255 / 200), 0, 255);
                draw(dragon, partial, heading, scale, body, pose, buffers.getBuffer(RenderType.dragonExplosionAlpha(dragon instanceof EntityChaosGuardian ? texture : DECAY)),
                        light, overlay, alpha << 24 | 0xFFFFFF);
                draw(dragon, partial, heading, scale, body, pose, buffers.getBuffer(RenderType.entityDecal(texture)), light, overlay, tint);
            } else {
                draw(dragon, partial, heading, scale, body, pose, buffers.getBuffer(RenderType.entityCutoutNoCull(texture)),
                        light, overlay, tint);
                if (dragon instanceof EntityChaosGuardian guardian && guardian.shieldRatio() > 0) {
                    pose.pushPose();
                    try {
                        pose.scale(1.015F, 1.015F, 1.015F);
                        // Use the same UVs and wing transparency as the base skin. Scrolling the
                        // wither armour atlas across these bones creates detached, opaque bands.
                        float pulse = 62 + 14 * Mth.sin((dragon.tickCount + partial) * .12F);
                        int alpha = (int) (pulse * guardian.shieldRatio());
                        draw(dragon, partial, heading, scale, body, pose,
                                buffers.getBuffer(RenderType.entityTranslucentEmissive(texture)), 0xF000F0,
                                OverlayTexture.NO_OVERLAY, alpha << 24 | 0xFF5060);
                    } finally { pose.popPose(); }
                }
                if (!(dragon instanceof EntityChaosGuardian)) {
                    draw(dragon, partial, heading, scale, body, pose, buffers.getBuffer(RenderType.eyes(EYES)),
                            15728880, OverlayTexture.NO_OVERLAY, -1);
                }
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
        // Invert the same yaw and two-axis reflection as the mesh, keeping its winding.
        return point.subtract(origin).yRot(heading * Mth.DEG_TO_RAD).multiply(16 / scale, -16 / scale, -16 / scale);
    }

    private void draw(T dragon, float partial, float heading, float scale, Vec3 body, PoseStack pose,
                      VertexConsumer vertices, int light, int overlay, int color) {
        for (ModelPart bone : bones) bone.resetPose();
        float pulse = dragon instanceof DragonCompanion companion
                ? companion.wingPhase(partial) : (dragon.tickCount + partial) * .3F;
        if (dragon instanceof EntityChaosGuardian guardian) {
            GuardianMesh.animate(root, guardian.phase(), guardian.phaseTicks() + partial, guardian.chargeTicks(), pulse);
            vertices = GuardianMesh.legacySkin(vertices);
        }
        var parts = dragon.getParts();
        for (String name : BODY) {
            ModelPart piece = root.getChild(name);
            // The vanilla torso spans y=4..28 and z=-8..56. Centre every socket on part 2.
            piece.y -= 16;
            piece.z -= 24;
            if (!name.equals("body")) {
                boolean front = name.contains("front");
                float flex = .1F * Mth.sin(pulse);
                piece.xRot = (front ? 1.3F : 1F) + flex;
                ModelPart shin = piece.getChild(name + "_tip");
                shin.xRot = (front ? -.5F : .5F) + flex;
                shin.getChild(name.replace("_leg", "_foot")).xRot = .75F + flex;
            }
            piece.render(pose, vertices, light, overlay, color);
        }
        for (int i = 0; i < 2; i++) {
            Vec3 wing = local(parts[6 + i].center(partial), body, heading, scale);
            // Slot order is stable even during spawn or a sharp turn when projected X is zero.
            String name = i == 0 ? "left_wing" : "right_wing";
            ModelPart arm = root.getChild(name);
            float side = i == 0 ? 1 : -1;
            arm.zRot = dragon instanceof DragonCompanion ? -side * (Mth.sin(pulse) + .125F) * .8F
                    : (float) Math.atan2(wing.y - (arm.y - 16), Math.max(1, Math.abs(wing.x - arm.x))) * side;
            arm.y -= 16;
            arm.z -= 24;
            arm.xRot = .125F - Mth.cos(pulse) * .2F;
            arm.yRot = -.25F * side;
            arm.getChild(name + "_tip").zRot = side * (Mth.sin(pulse + 2) + .5F) * .75F;
            arm.render(pose, vertices, light, overlay, color);
        }
        for (int[] chain : CHAINS) {
            Vec3 start = new Vec3(0, 0, chain[0] == 1 ? -28 : 28);
            for (int slot : chain) {
                Vec3 end = local(parts[slot].center(partial), body, heading, scale);
                Vec3 delta = end.subtract(start);
                // Leave a small overlap between 10px cubes when adjacent segments bend.
                int steps = Mth.clamp((int) Math.ceil(delta.length() / 8), 1, 32);
                for (int k = 1; k <= steps; k++) {
                    boolean head = slot == 0 && k == steps;
                    ModelPart bone = root.getChild(head ? "head" : "neck");
                    if (head) {
                        boolean attack = dragon instanceof EntityEnderDragon boss && boss.jawsOpen()
                                || dragon instanceof EntityChaosGuardian guardian && guardian.phase() == GuardianPhase.CHARGE_PLAYER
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
        double reach = dragon instanceof DragonCompanion companion && companion.beamOwnerId() >= 0 ? 25 : 0;
        if (dragon instanceof EntityChaosGuardian guardian) {
            if (guardian.phase() == GuardianPhase.LASER_BEAM) reach = 205;
            else if (guardian.beamOwnerId() >= 0) reach = 55;
        }
        return StormRenderer.visible(dragon, frustum, x, y, z, Math.max(reach, 12 * dragon.getFittness()));
    }

    // A visual-only projection has no entity id, hitbox, explosion or connection to an island fight.
    private void chargeEffect(EntityChaosGuardian guardian, float partial, PoseStack pose, MultiBufferSource buffers) {
        int duration = guardian.chargeTicks();
        if (duration <= 0) return;
        Vec3 start = guardian.getParts()[0].center(partial);
        Vec3 offset = start.subtract(guardian.getPosition(partial));
        float age = guardian.phaseTicks() + partial;
        if (age < duration) {
            crystal(offset.add(0, 1.5, 0), guardian.tickCount + partial, .35F + age / duration * 1.5F, true, pose, buffers);
            return;
        }
        if (guardian.phase() != GuardianPhase.LASER_BEAM || guardian.focusId() < 0) return;
        if (!(guardian.level().getEntity(guardian.focusId()) instanceof net.minecraft.world.entity.LivingEntity target)
                || !target.isAlive() || guardian.isOwner(target)) return;
        Vec3 delta = target.getPosition(partial).add(0, target.getBbHeight() * .5, 0).subtract(start);
        float width = .5F + GuardianPhase.beamPower((int) age - duration) * .09F;
        drawLaser(offset, delta, width, guardian.tickCount + partial, 0xffff3940, pose, buffers);
    }

    private void crystalLink(DragonCompanion dragon, float partial, PoseStack pose, MultiBufferSource buffers) {
        int id = dragon.beamOwnerId();
        if (id < 0 || !(dragon.level().getEntity(id) instanceof net.minecraft.world.entity.player.Player owner)
                || !dragon.isOwner(owner) || !owner.isAlive() || owner.isSpectator()) return;
        boolean chaos = dragon instanceof EntityChaosGuardian;
        float time = owner.tickCount + partial;
        Vec3 origin = dragon.getPosition(partial);
        Vec3 source = owner.getPosition(partial).subtract(origin).add(0, owner.getBbHeight() + (chaos ? 2.1 : 1) + .16 * Mth.sin(time * .1F), 0);
        crystal(source, time, 1.35F, chaos, pose, buffers);
        Vec3 body = dragon.getParts()[2].center(partial).subtract(origin);
        Vec3 beam = source.subtract(body);
        if (beam.lengthSqr() < .01) return;
        if (chaos) {
            GuardianMesh.recoveryBeam(root, body, beam, time, pose, GuardianMesh.legacySkin(
                    buffers.getBuffer(RenderType.entityCutoutNoCull(GuardianCrystalSkin.TEXTURE))));
            return;
        }
        pose.pushPose();
        try {
            // The vanilla beam helper translates the narrow end up two blocks.
            pose.translate(body.x, body.y - 2, body.z);
            EnderDragonRenderer.renderCrystalBeams((float) beam.x, (float) beam.y, (float) beam.z, partial,
                    dragon.tickCount, pose, buffers, 0xF000F0);
        } finally { pose.popPose(); }
    }

    private void crystal(Vec3 offset, float age, float scale, boolean chaos, PoseStack pose, MultiBufferSource buffers) {
        var vertices = buffers.getBuffer(RenderType.entityCutoutNoCull(chaos ? GuardianCrystalSkin.TEXTURE : CRYSTAL));
        if (chaos) vertices = new GuardianCrystalSkin(vertices);
        pose.pushPose();
        try {
            pose.translate(offset.x, offset.y, offset.z);
            pose.scale(scale, scale, scale);
            for (int i = 0; i < 3; i++) {
                pose.mulPose(Axis.YP.rotationDegrees(age * 3));
                pose.mulPose(new Quaternionf().setAngleAxis(Mth.PI / 3, .70710677F, 0, .70710677F));
                crystal.getChild(i == 2 ? "cube" : "glass").render(pose, vertices, 0xF000F0,
                        OverlayTexture.NO_OVERLAY, -1);
                pose.scale(.875F, .875F, .875F);
            }
        } finally { pose.popPose(); }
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
        drawLaser(start.subtract(origin), delta, 4, dark.tickCount + partial, 0xffff9b00, pose, buffers);
    }

    private void drawLaser(Vec3 offset, Vec3 delta, float width, float age, int color, PoseStack pose, MultiBufferSource buffers) {
        float length = (float) delta.length();
        if (length < .001F) return;
        pose.pushPose();
        try {
            pose.translate(offset.x, offset.y, offset.z);
            pose.mulPose(new Quaternionf().rotationTo(0, -1, 0, (float) delta.x, (float) delta.y, (float) delta.z));
            pose.scale(width, length / 16, width);
            float scroll = -age * .04F % 1;
            laser.render(pose, buffers.getBuffer(RenderType.energySwirl(RAY, 0, scroll)),
                    0xF000F0, OverlayTexture.NO_OVERLAY, color);
        } finally {
            pose.popPose();
        }
    }
}
