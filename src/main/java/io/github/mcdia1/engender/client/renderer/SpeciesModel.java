package io.github.mcdia1.engender.client.renderer;

import io.github.mcdia1.engender.entity.base.FriendlyGolem;
import io.github.mcdia1.engender.entity.base.FriendlySpecies;
import io.github.mcdia1.engender.entity.base.FriendlySpellcaster;
import io.github.mcdia1.engender.entity.base.FriendlyTeleporter;
import io.github.mcdia1.engender.entity.tier1.EntityBat;
import io.github.mcdia1.engender.entity.tier1.EntityOcelot;
import io.github.mcdia1.engender.entity.tier1.EntityParrot;
import io.github.mcdia1.engender.entity.tier1.EntityRabbit;
import io.github.mcdia1.engender.entity.tier2.EntityEndermite;
import io.github.mcdia1.engender.entity.tier2.EntityLlama;
import io.github.mcdia1.engender.entity.tier2.EntitySilverfish;
import io.github.mcdia1.engender.entity.tier2.EntityWolf;
import io.github.mcdia1.engender.entity.tier3.EntitySkeleton;
import io.github.mcdia1.engender.entity.tier3.EntitySlime;
import io.github.mcdia1.engender.entity.tier3.EntityVex;
import io.github.mcdia1.engender.entity.tier3.EntityZombie;
import io.github.mcdia1.engender.entity.tier4.EntityBlaze;
import io.github.mcdia1.engender.entity.tier4.EntityCreeder;
import io.github.mcdia1.engender.entity.tier4.EntityEnderman;
import io.github.mcdia1.engender.entity.tier4.EntityGuardian;
import io.github.mcdia1.engender.entity.tier4.EntityPigZombie;
import io.github.mcdia1.engender.entity.tier4.EntityShulker;
import io.github.mcdia1.engender.entity.tier4.EntityVindicator;
import io.github.mcdia1.engender.entity.tier4.EntityWitch;
import io.github.mcdia1.engender.entity.tier5.EntityGhasther;
import io.github.mcdia1.engender.entity.tier5.EntityGiant;
import io.github.mcdia1.engender.entity.tier5.EntityIronGolem;
import io.github.mcdia1.engender.item.LearningBook;
import net.minecraft.client.model.HierarchicalModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.Vec3;

/** Use the baked vanilla parts without casting a friendly mob to a vanilla subclass. */
final class SpeciesModel<T extends FriendlySpecies> extends HierarchicalModel<T> {
    private final ModelPart root;

    SpeciesModel(ModelPart root) { this.root = root; }

    @Override
    public ModelPart root() { return root; }

    private void rotate(String part, float x, float y, float z) {
        if (!root.hasChild(part)) return;
        ModelPart bone = root.getChild(part);
        bone.xRot += x;
        bone.yRot += y;
        bone.zRot += z;
    }

    @Override
    public void setupAnim(T mob, float swing, float amount, float age, float yaw, float pitch) {
        root.getAllParts().forEach(ModelPart::resetPose);
        if (mob.isNoAi()) {
            amount = 0;
            age = 1;
        }
        if (mob.isBaby() && root.hasChild("head")) {
            ModelPart head = root.getChild("head");
            head.xScale = head.yScale = head.zScale = mob instanceof EntityRabbit ? 4F / 3 : 1.5F;
            if (mob instanceof EntityLlama) {
                head.xScale = 1.4285715F;
                head.yScale = 1.2987013F;
                head.zScale = 1.5873016F;
            }
        }
        if (mob.illusionTicks() > 0 && mob instanceof EntityBat && root.hasChild("part0")) {
            animateRods(age);
            return;
        }
        if (mob.illusionTicks() > 0 && mob instanceof EntityBlaze && root.hasChild("body")) {
            ModelPart body = root.getChild("body");
            if (body.hasChild("left_wing") && body.hasChild("right_wing")) {
                float flap = Mth.cos(age * .8F) * .8F;
                body.getChild("left_wing").yRot = flap;
                body.getChild("right_wing").yRot = -flap;
            }
            return;
        }
        if (mob instanceof EntityGuardian && root.hasChild("head")) {
            ModelPart head = root.getChild("head");
            ModelPart bone = head;
            for (int i = 0; i < 3 && bone.hasChild("tail" + i); i++) {
                bone = bone.getChild("tail" + i);
                bone.yRot = Mth.sin(age * .35F) * Mth.PI * .05F * (i + 1);
            }
            if (head.hasChild("eye")) {
                ModelPart eye = head.getChild("eye");
                Entity target = mob.level().getEntity(mob.focusId());
                if (target != null) {
                    Vec3 to = target.getEyePosition().subtract(mob.getEyePosition()).normalize();
                    Vec3 look = mob.getLookAngle();
                    eye.x = (float) (look.z * to.x - look.x * to.z) * 2;
                    eye.y = to.y > 0 ? 0 : 1;
                }
            }
            for (int i = 0; i < 12 && head.hasChild("spike" + i); i++) {
                ModelPart spike = head.getChild("spike" + i);
                float factor = 1 + Mth.cos(age * 1.5F + i) * .01F - Math.min(.45F, amount * .45F);
                spike.x *= factor;
                spike.z *= factor;
                spike.y = 16 + (spike.y - 16) * factor;
            }
        }
        if ((mob instanceof EntityVex || mob instanceof EntityBat) && root.hasChild("body")) {
            ModelPart body = root.getChild("body");
            float flap = mob instanceof EntityBat && mob.variant() == 1 ? .15F : Mth.cos(age * .8F) * .9F;
            if (body.hasChild("left_wing")) body.getChild("left_wing").yRot = -flap;
            if (body.hasChild("right_wing")) body.getChild("right_wing").yRot = flap;
            if (mob instanceof EntityVex && mob.variant() == 1 && body.hasChild("right_arm"))
                body.getChild("right_arm").xRot = -2.4F;
        }
        if (mob instanceof EntitySlime) {
            float squash = (float) Mth.clamp(mob.getDeltaMovement().y, -.35, .35);
            root.yScale = 1 + squash;
            root.xScale = root.zScale = 1 / Mth.sqrt(root.yScale);
            root.y = 24 * (1 - root.yScale);
            for (int i = 0; i < 8 && root.hasChild("cube" + i); i++)
                root.getChild("cube" + i).y += (i - 4) * squash;
        }
        if (mob instanceof EntityGhasther) {
            ModelPart body = root.getChild("body");
            body.xRot = pitch * Mth.DEG_TO_RAD;
            body.yRot = yaw * Mth.DEG_TO_RAD;
            for (int i = 0; i < 9; i++) {
                ModelPart arm = body.getChild("tentacle" + i);
                arm.xRot = .4F + .2F * Mth.sin(age * .3F + i);
                if ((i == 0 || i == 2) && mob.getMainHandItem().getItem() instanceof LearningBook)
                    arm.xRot = -1.4F + Mth.sin(age * .1F) * .01F;
            }
            return;
        }
        float step = Mth.cos(swing * 0.6662F) * amount * 1.4F;
        rotate("head", pitch * Mth.DEG_TO_RAD, yaw * Mth.DEG_TO_RAD, 0);
        rotate("right_leg", step, 0, 0);
        rotate("left_leg", -step, 0, 0);
        rotate("right_arm", -step, 0, 0);
        rotate("left_arm", step, 0, 0);
        if (mob instanceof io.github.mcdia1.engender.entity.tier3.EntityPolarBear) {
            rotate("body", -mob.action() * .12F, 0, 0);
            rotate("head", mob.action() * .08F, 0, 0);
        }
        if (mob instanceof io.github.mcdia1.engender.entity.tier2.EntityWolf && mob.action() > 0) {
            rotate("head", 0, 0, Mth.sin(age * .8F) * .35F);
        }
        if (root.hasChild("right_middle_front_leg")) {
            rotate("right_middle_front_leg", 0, step, 0);
            rotate("left_middle_front_leg", 0, -step, 0);
            rotate("right_middle_hind_leg", 0, -step, 0);
            rotate("left_middle_hind_leg", 0, step, 0);
        }
        if (mob instanceof FriendlyTeleporter) {
            if (mob.action() > 0 && root.hasChild("head")) root.getChild("head").y -= 5;
            if (mob instanceof EntityEnderman enderman && enderman.carrying()) {
                rotate("right_arm", -.7F, 0, .05F);
                rotate("left_arm", -.7F, 0, -.05F);
            }
        }
        if (mob instanceof EntityShulker && root.hasChild("lid")) {
            root.getChild("lid").y = 24 - mob.action() * .12F;
            rotate("lid", 0, mob.action() * .03F, 0);
        }
        if (mob instanceof EntityWitch && mob.action() != 0) {
            rotate("head", mob.action() == 1 ? -.8F : -.4F, 0, .2F * Mth.sin(age));
            rotate("arms", -.7F, 0, 0);
        }
        if (mob instanceof EntityVindicator) {
            if (root.hasChild("arms")) root.getChild("arms").visible = mob.action() == 0;
            if (root.hasChild("right_arm")) root.getChild("right_arm").visible = mob.action() != 0;
            if (root.hasChild("left_arm")) root.getChild("left_arm").visible = mob.action() != 0;
        }
        if ((mob instanceof EntityVindicator || mob instanceof EntityPigZombie) && mob.action() != 0) {
            rotate("right_arm", -2.2F + Mth.sin(age * .6F), 0, 0);
        }
        if (mob instanceof EntityIronGolem golem && golem.offeringFlower() && mob.illusionTicks() == 0)
            rotate("right_arm", -.8F + Mth.sin(age * .1F) * .05F, 0, 0);
        if (mob instanceof FriendlyGolem && mob.action() != 0) {
            float raise = -2.8F * Mth.sin(mob.action() * Mth.PI / 11);
            rotate("right_arm", raise, 0, 0);
            rotate("left_arm", raise, 0, 0);
        }
        if (mob instanceof FriendlySpellcaster) {
            boolean casting = mob.action() != 0 && mob.variant() != 1;
            boolean aiming = mob.isUsingItem() && mob.variant() != 1;
            if (root.hasChild("arms")) root.getChild("arms").visible = !casting && !aiming;
            if (root.hasChild("right_arm")) root.getChild("right_arm").visible = casting || aiming;
            if (root.hasChild("left_arm")) root.getChild("left_arm").visible = casting || aiming;
            if (casting) {
                rotate("right_arm", Mth.cos(age * .67F) * .25F, 0, 2.35F);
                rotate("left_arm", Mth.cos(age * .67F) * .25F, 0, -2.35F);
            } else if (aiming) {
                rotate("right_arm", -1.57F, yaw * Mth.DEG_TO_RAD, 0);
                rotate("left_arm", -1.57F, yaw * Mth.DEG_TO_RAD + .4F, 0);
            }
        }
        float wing = Mth.cos(age * .8F) * .65F;
        if (mob instanceof EntityParrot) {
            if (mob.isShiftKeyDown()) {
                root.getChild("head").y = 17.59F;
                root.getChild("tail").xRot = 1.5388988F;
                root.getChild("tail").y = 22.97F;
                root.getChild("body").y = 18.4F;
                for (String side : new String[]{"left", "right"}) {
                    ModelPart feather = root.getChild(side + "_wing");
                    feather.y = 18.84F;
                    feather.zRot = side.equals("left") ? -.0873F : .0873F;
                    root.getChild(side + "_leg").y++;
                    rotate(side + "_leg", 1, 0, 0);
                }
                return;
            }
            if (mob.onGround()) wing = .08F;
            else {
                rotate("right_leg", .698F, 0, 0);
                rotate("left_leg", .698F, 0, 0);
            }
        }
        if (mob instanceof EntityOcelot) {
            if (mob.isShiftKeyDown()) {
                root.getChild("body").y++;
                root.getChild("head").y += 2;
            }
            rotate("tail2", Mth.cos(swing) * amount * (mob.isSprinting() ? .31F : .78F), 0, 0);
        }
        if (mob instanceof EntityWolf) {
            rotate("tail", .5F + amount, mob.variant() == 1 ? 0 : step, 0);
        }
        if (mob instanceof EntityCreeder) {
            for (int i = 0; i < 3; i++) {
                float phase = swing * .6662F + i * Mth.PI / 3;
                float fan = Mth.cos(phase * 2) * amount * .4F;
                float lift = Math.abs(Mth.sin(phase)) * amount * .4F;
                rotate("right_claw" + i, 0, fan, lift);
                rotate("left_claw" + i, 0, -fan, -lift);
            }
        }
        if (mob instanceof EntitySilverfish || mob instanceof EntityEndermite) {
            for (int i = 0; i < 7; i++) {
                String segment = "segment" + i;
                if (!root.hasChild(segment)) continue;
                float phase = age * .9F + i * .15F * Mth.PI;
                float scale = mob.isShiftKeyDown() ? .25F : 1;
                root.getChild(segment).x += Mth.sin(phase) * .2F * Mth.PI * Math.abs(i - 2) * scale;
                rotate(segment, 0, Mth.cos(phase) * .05F * Mth.PI * (1 + Math.abs(i - 2)) * scale, 0);
            }
            for (int i = 0; i < 3; i++) {
                int part = i == 0 ? 2 : i == 1 ? 4 : 1;
                if (root.hasChild("layer" + i) && root.hasChild("segment" + part)) {
                    ModelPart plate = root.getChild("layer" + i);
                    ModelPart segment = root.getChild("segment" + part);
                    plate.x = segment.x;
                    plate.yRot = segment.yRot;
                }
            }
        }
        if (mob instanceof EntityBlaze) animateRods(age);
        if (mob instanceof EntityZombie || mob instanceof EntitySkeleton || mob instanceof EntityGiant) {
            if (mob.isUsingItem()) {
                rotate("right_arm", -1.57F + pitch * Mth.DEG_TO_RAD, yaw * Mth.DEG_TO_RAD, 0);
                rotate("left_arm", -1.57F + pitch * Mth.DEG_TO_RAD, yaw * Mth.DEG_TO_RAD + .4F, 0);
            } else if (!(mob instanceof EntitySkeleton) || attackTime > 0) {
                float attack = -1.5F - Mth.sin(attackTime * Mth.PI) * .8F;
                rotate("right_arm", attack, -.1F, .05F);
                rotate("left_arm", attack, .1F, -.05F);
            }
        }
        rotate("right_wing", 0, -wing, -.3F);
        rotate("left_wing", 0, wing, .3F);
        for (int i = 0; i < 9; ++i) rotate("tentacle" + i, .3F + .22F * Mth.sin(age * .22F + i), 0, 0);
        if (mob instanceof EntityBat && mob.variant() == 1) {
            root.zRot = Mth.PI;
            root.y = 24;
        }
        if (mob instanceof EntityRabbit) {
            float jump = mob.onGround() ? 0 : Mth.sin((age % 10) * Mth.PI / 10);
            for (String side : new String[]{"right", "left"}) {
                rotate(side + "_haunch", jump * .87F, 0, 0);
                rotate(side + "_hind_foot", jump * .87F, 0, 0);
                rotate(side + "_front_leg", -jump * .7F, 0, 0);
                rotate(side + "_ear", pitch * Mth.DEG_TO_RAD, yaw * Mth.DEG_TO_RAD, 0);
            }
            rotate("nose", pitch * Mth.DEG_TO_RAD, yaw * Mth.DEG_TO_RAD, 0);
            return;
        }
        float hop = mob.onGround() ? 0 : 0.75F;
        rotate("right_haunch", hop, 0, 0);
        rotate("left_haunch", hop, 0, 0);
        rotate("right_front_leg", -step - hop, 0, 0);
        rotate("left_front_leg", step - hop, 0, 0);
        rotate("right_hind_leg", step + hop, 0, 0);
        rotate("left_hind_leg", -step + hop, 0, 0);
    }

    private void animateRods(float age) {
        for (int i = 0; i < 12; i++) {
            if (!root.hasChild("part" + i)) continue;
            ModelPart rod = root.getChild("part" + i);
            float angle = i + age * (i < 4 ? -.1F : i < 8 ? .03F : -.05F) * Mth.PI;
            float radius = i < 4 ? 9 : i < 8 ? 7 : 5;
            rod.x = Mth.cos(angle) * radius;
            rod.z = Mth.sin(angle) * radius;
            rod.y = (i < 4 ? -2 : i < 8 ? 2 : 11) + Mth.cos(age * .25F + i);
        }
    }
}
