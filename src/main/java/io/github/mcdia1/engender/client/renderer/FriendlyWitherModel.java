package io.github.mcdia1.engender.client.renderer;

import com.mojang.blaze3d.vertex.PoseStack;
import io.github.mcdia1.engender.entity.base.FlyingBoss;
import io.github.mcdia1.engender.entity.tier5.EntityWither;
import io.github.mcdia1.engender.entity.tier6.EntityCommandBlockWither;
import net.minecraft.client.model.HierarchicalModel;
import net.minecraft.client.model.geom.ModelLayers;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.MobRenderer;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.Vec3;

/** The vanilla geometry is reusable, but its animation expects a vanilla WitherBoss. */
final class FriendlyWitherModel<T extends FlyingBoss> extends HierarchicalModel<T> {
    private final ModelPart root;
    private final ModelPart[] heads;

    FriendlyWitherModel(ModelPart root) {
        this.root = root;
        heads = new ModelPart[]{root.getChild("center_head"), root.getChild("right_head"), root.getChild("left_head")};
    }

    @Override public ModelPart root() { return root; }

    @Override public void setupAnim(T mob, float stride, float amount, float age, float yaw, float pitch) {
        root.getAllParts().forEach(ModelPart::resetPose);
        float partial = Mth.clamp(age - mob.tickCount, 0, 1);
        float bodyYaw = Mth.rotLerp(partial, mob.yBodyRotO, mob.yBodyRot);
        boolean crouch = mob.isShiftKeyDown() || mob instanceof EntityWither && mob.action() > 100 && mob.action() < 180;
        float pulse = Mth.cos(age * (crouch ? .25F : .1F));
        ModelPart ribs = root.getChild("ribcage");
        ribs.xRot = (crouch ? .35F + .025F * pulse : .065F + .05F * pulse) * Mth.PI;
        ModelPart tail = root.getChild("tail");
        tail.y = ribs.y + Mth.cos(ribs.xRot) * 10;
        tail.z = ribs.z + Mth.sin(ribs.xRot) * 10;
        tail.xRot = (crouch ? .7F : mob instanceof EntityCommandBlockWither ? .365F : .265F) * Mth.PI
                + .1F * pulse * Mth.PI;
        for (int i = 0; i < heads.length; i++) {
            ModelPart head = heads[i];
            Vec3 origin = mob.getEyePosition(partial);
            int id = mob.focusId();
            if (mob instanceof EntityWither wither) {
                id = wither.headTarget(i);
                origin = wither.getParts()[i].center(partial);
                if (mob.tickCount > 20 && mob.isAlive()) {
                    Vec3 local = origin.subtract(mob.getPosition(partial)).yRot(bodyYaw * Mth.DEG_TO_RAD);
                    float factor = (2 - wither.variant() / 440F) * mob.getFittness() * (mob.isHero() ? 1.05F : 1);
                    double pixels = 16 / Math.max(.01F, factor);
                    head.setPos((float) (local.x * pixels), 24 - (float) (local.y * pixels) + (i == 0 ? 4 : 0),
                            (float) (-local.z * pixels));
                }
            } else if (mob instanceof EntityCommandBlockWither) {
                origin = mob.getPosition(partial).add(0, 1.75, 0);
            }
            Entity victim = id < 0 ? null : mob.level().getEntity(id);
            head.yRot = yaw * Mth.DEG_TO_RAD;
            head.xRot = pitch * Mth.DEG_TO_RAD;
            if (victim != null && victim.isAlive() && mob.isAlive()) {
                Vec3 delta = victim.getEyePosition(partial).subtract(origin);
                if (delta.lengthSqr() > 1e-8) {
                    float desired = (float) Math.atan2(-delta.x, delta.z) * Mth.RAD_TO_DEG;
                    head.yRot = Mth.wrapDegrees(desired - bodyYaw) * Mth.DEG_TO_RAD;
                    head.xRot = (float) -Math.atan2(delta.y, delta.horizontalDistance());
                }
            }
            if (mob.hurtTime > 0) head.zRot = Mth.sin((mob.hurtTime - partial) * .35F) * (i == 2 ? -.16F : .16F);
            if (mob.deathTime > 0) head.xRot += Math.min(1, (mob.deathTime + partial) / 20F);
        }
    }

    static MobRenderer<EntityWither, FriendlyWitherModel<EntityWither>> renderer(EntityRendererProvider.Context context) {
        return new FriendlyRenderer<EntityWither, FriendlyWitherModel<EntityWither>>(context, ModelLayers.WITHER,
                FriendlyWitherModel::new, "wither/wither", 1) {
            @Override public ResourceLocation getTextureLocation(EntityWither mob) {
                return mob.variant() > 0 || mob.armored() && mob.tickCount % 10 < 5
                        ? ResourceLocation.withDefaultNamespace("textures/entity/wither/wither_invulnerable.png")
                        : super.getTextureLocation(mob);
            }

            @Override protected void scale(EntityWither mob, PoseStack pose, float partial) {
                super.scale(mob, pose, partial);
                float s = 2 - mob.variant() / 440F;
                pose.scale(s, s, s);
            }
        };
    }
}
