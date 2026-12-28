package io.github.mcdia1.engender.client.renderer;

import com.mojang.blaze3d.vertex.PoseStack;
import io.github.mcdia1.engender.entity.base.FriendlyFlyer;
import io.github.mcdia1.engender.entity.tier5.EntityWither;
import io.github.mcdia1.engender.entity.tier6.EntityCommandBlockWither;
import io.github.mcdia1.engender.entity.tier6.GuardianWither;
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
final class FriendlyWitherModel<T extends FriendlyFlyer> extends HierarchicalModel<T> {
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
        ModelPart ribs = root.getChild("ribcage");
        ModelPart tail = root.getChild("tail");
        if (mob instanceof EntityWither wither) {
            ribs.xRot = wither.ribPitch(age);
            tail.xRot = wither.tailPitch(age);
        } else {
            // The command block is part of the textured ribcage throughout this form.
            // Only the legacy extra item layer went away when the beam activated.
            boolean crouch = mob.isShiftKeyDown();
            float pulse = Mth.cos(age * (crouch ? .25F : .1F));
            ribs.xRot = (crouch ? .35F + .025F * pulse : .065F + .05F * pulse) * Mth.PI;
            tail.xRot = (crouch ? .7F : .365F) * Mth.PI + .1F * pulse * Mth.PI;
        }
        tail.y = ribs.y + Mth.cos(ribs.xRot) * 10;
        tail.z = ribs.z + Mth.sin(ribs.xRot) * 10;
        for (int i = 0; i < heads.length; i++) {
            ModelPart head = heads[i];
            // Hit volumes supply aim only. The baked pivots already include the skull offsets.
            Vec3 origin = mob.getEyePosition(partial);
            int id = mob.focusId();
            if (mob instanceof EntityWither wither) {
                id = wither.headTarget(i);
                origin = wither.getParts()[i].center(partial);
            } else if (mob instanceof EntityCommandBlockWither command) {
                origin = mob.getPosition(partial).add(0, command.skullHeight(), 0);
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

    static MobRenderer<GuardianWither, FriendlyWitherModel<GuardianWither>> escort(EntityRendererProvider.Context context) {
        return new FriendlyRenderer<GuardianWither, FriendlyWitherModel<GuardianWither>>(context, ModelLayers.WITHER,
                FriendlyWitherModel::new, "wither/wither", 1);
    }

    static MobRenderer<EntityWither, FriendlyWitherModel<EntityWither>> renderer(EntityRendererProvider.Context context) {
        return new FriendlyRenderer<EntityWither, FriendlyWitherModel<EntityWither>>(context, ModelLayers.WITHER,
                FriendlyWitherModel::new, "wither/wither", 1) {
            @Override public ResourceLocation getTextureLocation(EntityWither mob) {
                return mob.variant() > 0
                        ? ResourceLocation.withDefaultNamespace("textures/entity/wither/wither_invulnerable.png")
                        : super.getTextureLocation(mob);
            }

            @Override protected void scale(EntityWither mob, PoseStack pose, float partial) {
                float s = mob.modelScale();
                pose.scale(s, s, s);
            }
        };
    }
}
