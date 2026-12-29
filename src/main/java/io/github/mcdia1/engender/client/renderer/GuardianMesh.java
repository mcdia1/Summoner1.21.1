package io.github.mcdia1.engender.client.renderer;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import io.github.mcdia1.engender.EngenderMod;
import io.github.mcdia1.engender.entity.tier6.GuardianPhase;
import java.util.Set;
import net.minecraft.client.model.geom.ModelLayerLocation;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.client.model.geom.builders.PartDefinition;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.core.Direction;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.client.model.pipeline.VertexConsumerWrapper;
import org.joml.Quaternionf;

/** Own geometry, with the joint names and 10-pixel chain pitch driven by DE's guardian animator. */
public final class GuardianMesh {
    public static final ModelLayerLocation LAYER = new ModelLayerLocation(
            ResourceLocation.fromNamespaceAndPath(EngenderMod.MOD_ID, "chaos_guardian"), "main");

    private GuardianMesh() {}

    private static CubeListBuilder armour() {
        return CubeListBuilder.create().texOffs(0, 16);
    }

    private static CubeListBuilder crystal() {
        return CubeListBuilder.create().texOffs(120, 88);
    }

    public static LayerDefinition create() {
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition root = mesh.getRoot();
        PartDefinition head = root.addOrReplaceChild("head", armour().addBox(-9, -8, -8, 18, 14, 16)
                .texOffs(64, 64).addBox(-7, -4, -15, 14, 7, 8)
                .texOffs(32, 16).addBox(-5, -3, -19, 10, 6, 5), PartPose.ZERO);
        head.addOrReplaceChild("crest", crystal().addBox(-3, -3, -2, 6, 6, 4),
                PartPose.offsetAndRotation(0, -6, -8, 0, 0, Mth.PI / 4));
        PartDefinition jaw = head.addOrReplaceChild("jaw", armour().addBox(-6, 0, 0, 12, 3, 3),
                PartPose.offset(0, 3, -6));
        PartDefinition mandible = jaw.addOrReplaceChild("mandible", armour().addBox(-5, 0, -12, 10, 3, 12),
                PartPose.ZERO);
        PartDefinition body = root.addOrReplaceChild("body", CubeListBuilder.create().texOffs(0, 0)
                .addBox(-12, 0, -32, 24, 24, 64), PartPose.offset(0, 4, 24));
        body.addOrReplaceChild("breastplate", armour().addBox(-11, -8, -6, 22, 16, 12),
                PartPose.offsetAndRotation(0, 13, -31, -.25F, 0, 0));
        body.addOrReplaceChild("heart", crystal().addBox(-4, -4, -3, 8, 8, 6),
                PartPose.offsetAndRotation(0, 12, -37, 0, 0, Mth.PI / 4));
        for (int i = 0; i < 4; ++i) {
            body.addOrReplaceChild("ridge_" + i, armour().addBox(-3, -14 + i, -3, 6, 16 - i, 7),
                    PartPose.offsetAndRotation(0, 1, -21 + 14 * i, -.62F, 0, 0));
        }
        PartDefinition chain = root.addOrReplaceChild("neck", armour().addBox(-6, -6, -6, 12, 12, 12),
                PartPose.ZERO);
        chain.addOrReplaceChild("fin", crystal().addBox(-1, -7, -2, 2, 8, 4),
                PartPose.offsetAndRotation(0, -5, 0, -.57F, 0, 0));
        for (int side : new int[]{1, -1}) {
            String name = side == 1 ? "left" : "right";
            head.addOrReplaceChild(name + "_eye", crystal().addBox(-3, -1, -1, 6, 2, 3),
                    PartPose.offsetAndRotation(6 * side, -4, -8.5F, 0, -.26F * side, -.32F * side));
            head.addOrReplaceChild(name + "_cheek", armour().addBox(-2, -3, -3, 4, 6, 18),
                    PartPose.offsetAndRotation(8 * side, 0, -4, .14F, .55F * side, 0));
            PartDefinition horn = head.addOrReplaceChild(name + "_crown", armour().addBox(-3, -13, -3, 6, 15, 6)
                    .texOffs(120, 88).addBox(-2, -22, -2, 4, 11, 4),
                    PartPose.offsetAndRotation(6 * side, -6, 1, -.94F, 0, .52F * side));
            horn.addOrReplaceChild("prong", crystal().addBox(-1, -10, -1, 2, 11, 2),
                    PartPose.offsetAndRotation(0, -7, 0, .55F, 0, .36F * side));
            mandible.addOrReplaceChild(name + "_tusk", crystal().addBox(-1, -5, -1, 2, 6, 2),
                    PartPose.offsetAndRotation(side * 5, 1, -10, .12F, 0, .2F * side));
            body.addOrReplaceChild(name + "_mantle", armour().addBox(-4, -6, -9, 8, 13, 19),
                    PartPose.offsetAndRotation(12 * side, 5, -20, .2F, .18F * side, .3F * side));
            wing(root, name, side);
            leg(root, name + "_front", side, true);
            leg(root, name + "_hind", side, false);
        }
        root.addOrReplaceChild("link", crystal().addBox(-1, 0, -1, 2, 8, 2), PartPose.ZERO);
        return LayerDefinition.create(mesh, 256, 256);
    }

    public static VertexConsumer glow(MultiBufferSource buffers, ResourceLocation skin, boolean charging) {
        return new VertexConsumerWrapper(buffers.getBuffer(RenderType.entityTranslucentEmissive(skin))) {
            @Override public VertexConsumer setColor(int r, int g, int b, int a) {
                return super.setColor(255, 215, 235, charging ? 105 : 42);
            }
        };
    }

    // The island beam flares out around a giant crystal. Keep the near end narrow above a player's camera.
    public static void recoveryBeam(ModelPart root, Vec3 origin, Vec3 vector, float time, PoseStack pose,
                                    VertexConsumer vertices) {
        float length = (float) vector.length();
        if (length < .001F) return;
        pose.pushPose();
        try {
            pose.translate(origin.x, origin.y, origin.z);
            pose.mulPose(new Quaternionf().rotationTo(0, 1, 0, (float) vector.x, (float) vector.y, (float) vector.z));
            float width = 1 + .12F * Mth.sin(time * .21F);
            pose.scale(width, 2 * length, width);
            root.getChild("link").render(pose, vertices, 0xF000F0, OverlayTexture.NO_OVERLAY, 0xFFFF809E);
        } finally {
            pose.popPose();
        }
    }

    // A legacy save without DE still has the supplied crystal sheet. Its upper right
    // red face and lower obsidian face are opaque, unlike the surrounding frame UVs.
    static VertexConsumer legacySkin(VertexConsumer parent) {
        return new VertexConsumerWrapper(parent) {
            @Override public VertexConsumer setUv(float u, float v) {
                boolean bright = u >= 112 / 256F && v >= 88 / 256F;
                // Stay in the shared opaque columns even where a quad straddles both patches.
                return super.setUv((64.5F + u * 7) / 128, (bright ? 17 + v * 14 : 33 + v * 22) / 128);
            }
        };
    }

    private static void wing(PartDefinition root, String name, int side) {
        String joint = name + "_wing";
        int x = side == 1 ? 0 : -56;
        // Both the skin and the shield render without culling. A single face avoids two
        // coincident, differently textured surfaces on the transparent parts of each sail.
        PartDefinition wing = root.addOrReplaceChild(joint, armour().addBox(-4, -5, -5, 8, 10, 10),
                PartPose.offset(side * 11, 6, 2));
        wing.addOrReplaceChild("arm", CubeListBuilder.create().mirror(side == 1)
                .texOffs(112, 88).addBox(x, -4, -4, 56, 8, 8)
                .texOffs(-56, 88).addBox(x, 0, 2, 56, 0, 56, Set.of(Direction.DOWN)),
                PartPose.ZERO);
        PartDefinition elbow = wing.addOrReplaceChild(joint + "_tip", armour().addBox(-4, -5, -5, 8, 10, 10),
                PartPose.offset(56 * side, 0, 0));
        PartDefinition tip = elbow.addOrReplaceChild("fan", CubeListBuilder.create().mirror(side == 1)
                .texOffs(112, 136).addBox(x, -2, -2, 56, 4, 4)
                .texOffs(-56, 144).addBox(x, 0, 2, 56, 0, 56, Set.of(Direction.DOWN)),
                PartPose.ZERO);
        tip.addOrReplaceChild("talon", armour().addBox(-2, -2, -17, 4, 4, 19),
                PartPose.offsetAndRotation(0, 0, 0, 0, -.32F * side, 0));
        tip.addOrReplaceChild("blade", crystal().addBox(side > 0 ? 0 : -24, -2, -2, 24, 4, 4),
                PartPose.offsetAndRotation(54 * side, 0, 0, 0, -.63F * side, 0));
    }

    private static void leg(PartDefinition root, String name, int side, boolean front) {
        int length = front ? 17 : 20;
        PartDefinition leg = root.addOrReplaceChild(name + "_leg", armour().addBox(-5, -2, -5, 10, length + 2, 10),
                PartPose.offset(side * 12, front ? 19 : 17, front ? 2 : 42));
        PartDefinition shin = leg.addOrReplaceChild(name + "_leg_tip", armour().addBox(-4, -2, -4, 8, 19, 8),
                PartPose.offset(0, length - 1, 0));
        PartDefinition foot = shin.addOrReplaceChild(name + "_foot", armour().addBox(-5, -2, -8, 10, 6, 12),
                PartPose.offset(0, 16, 0));
        for (int i = -1; i <= 1; ++i) {
            foot.addOrReplaceChild("claw_" + i, crystal().addBox(-1, -1, -8, 2, 3, 9),
                    PartPose.offsetAndRotation(i * 3, 2, -7, .32F, -i * .15F, 0));
        }
    }

    /** Absolute poses because one baked root is reused by every visible companion and every pass. */
    public static void animate(ModelPart root, GuardianPhase phase, float phaseAge, int chargeTicks, float pulse) {
        float ramp = (float) Mth.smoothstep(Mth.clamp(phaseAge / 10F, 0, 1));
        float dive = phase == GuardianPhase.CHARGE_PLAYER ? ramp : 0;
        float charge = phase.needsApproach() ? Math.min(1, phaseAge / Math.max(1, chargeTicks)) : 0;
        float breath = switch (phase) {
            case LASER_BEAM -> charge;
            case BOMBARD_PLAYER, COVER_FIRE, ARIAL_BOMBARD -> ramp * (.55F + .35F * Mth.sin(phaseAge * .72F));
            default -> dive * .7F;
        };
        ModelPart head = root.getChild("head");
        head.getChild("jaw").getChild("mandible").xRot = .55F * breath - .14F * (1 + Mth.sin(pulse));
        ModelPart heart = root.getChild("body").getChild("heart");
        heart.xScale = heart.yScale = 1 + charge * (.45F + .08F * Mth.sin(phaseAge * .4F));
        // DE rotates the two parent joints during every pass. Add a delayed upstroke,
        // a folded diving posture and an extended charging posture around the same hinge.
        float lift = Mth.sin(pulse);
        float roll = .17F * lift - .10F * Mth.sin(2 * pulse) - .10F;
        float fold = .16F * Mth.cos(pulse);
        float steady = dive + charge;
        roll = Mth.lerp(steady, roll, .8F * (lift + .125F) - .72F * dive - .22F * charge);
        fold = Mth.lerp(steady, fold, 1.54F * dive + .17F * charge - .75F * (Mth.sin(pulse + 2) + .5F));
        poseSide(root, "left", 1, dive, charge, roll, fold);
        poseSide(root, "right", -1, dive, charge, roll, fold);
    }

    private static void poseSide(ModelPart root, String side, int sign, float dive, float charge, float roll, float fold) {
        ModelPart crown = root.getChild("head").getChild(side + "_crown");
        crown.xRot = -.94F - .44F * dive + .55F * charge;
        crown.zRot = sign * (.52F + .32F * charge);
        ModelPart wing = root.getChild(side + "_wing");
        wing.getChild("arm").zRot = sign * roll;
        ModelPart elbow = wing.getChild(side + "_wing_tip");
        elbow.x = sign * 56 * (float) Math.cos(roll);
        elbow.y = 56 * (float) Math.sin(roll);
        ModelPart tip = elbow.getChild("fan");
        tip.zRot = sign * (roll + fold);
        tip.getChild("talon").yRot = sign * (-.32F + .8F * charge - .38F * dive);
        tip.getChild("blade").yRot = sign * (-.63F - .78F * dive + .44F * charge);
    }
}
