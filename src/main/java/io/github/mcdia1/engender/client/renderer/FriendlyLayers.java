package io.github.mcdia1.engender.client.renderer;

import io.github.mcdia1.engender.EngenderMod;
import java.util.Random;
import net.minecraft.client.model.geom.ModelLayerLocation;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeDeformation;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.client.model.geom.builders.PartDefinition;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.neoforged.neoforge.client.event.EntityRenderersEvent;

/** Only meshes that differ from the baked vanilla family need local definitions. */
final class FriendlyLayers {
    static final ModelLayerLocation PORTAL = layer("portal");
    static final ModelLayerLocation CREEDER = layer("creeder");
    static final ModelLayerLocation ICE_GOLEM = layer("ice_golem");
    static final ModelLayerLocation ICY_ENDER = layer("icy_ender_creeper");

    static final ModelLayerLocation GHASTHER = layer("ghasther");
    static final ModelLayerLocation COMMAND = layer("command_wither");
    static final ModelLayerLocation COMMAND_BODY = layer("command_body");
    static final ModelLayerLocation MATTER = layer("command_matter");
    static final ModelLayerLocation BEAM = layer("tractor_beam");

    private FriendlyLayers() {}

    private static ModelLayerLocation layer(String name) {
        return new ModelLayerLocation(ResourceLocation.fromNamespaceAndPath(EngenderMod.MOD_ID, name), "main");
    }

    static void register(EntityRenderersEvent.RegisterLayerDefinitions event) {
        event.registerLayerDefinition(PORTAL, FriendlyLayers::portal);
        event.registerLayerDefinition(GHASTHER, FriendlyLayers::ghasther);
        event.registerLayerDefinition(COMMAND, FriendlyLayers::command);
        event.registerLayerDefinition(COMMAND_BODY, FriendlyLayers::commandBody);
        event.registerLayerDefinition(MATTER, FriendlyLayers::matter);
        event.registerLayerDefinition(BEAM, FriendlyLayers::beam);
        event.registerLayerDefinition(CREEDER, FriendlyLayers::creeder);
        event.registerLayerDefinition(ICE_GOLEM, FriendlyLayers::iceGolem);
        event.registerLayerDefinition(ICY_ENDER, FriendlyLayers::icyEnder);
    }

    private static CubeListBuilder uv(int u, int v) {
        return CubeListBuilder.create().texOffs(u, v);
    }

    private static LayerDefinition portal() {
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition root = mesh.getRoot();
        root.addOrReplaceChild("base", uv(0, 0).addBox(-8, -4, -8, 16, 4, 16), PartPose.ZERO);
        for (int i = 0; i < 4; i++) {
            float angle = i * Mth.HALF_PI;
            root.addOrReplaceChild("edge" + i, uv(0, 20).addBox(-12, -6, -8, 4, 4, 16),
                    PartPose.rotation(0, angle, 0));
            root.addOrReplaceChild("spike" + i, uv(0, 44).addBox(-2, -16, -2, 4, 16, 4),
                    PartPose.offsetAndRotation(i < 2 ? 9 : -9, -2, i == 0 || i == 3 ? 9 : -9,
                            -.4375F, angle + Mth.PI / 4, 0));
        }
        return LayerDefinition.create(mesh, 64, 64);
    }

    private static LayerDefinition creeder() {
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition root = mesh.getRoot();
        root.addOrReplaceChild("head", uv(32, 4).addBox(-4, -8, -4, 8, 8, 8), PartPose.offset(0, 4, 0));
        root.addOrReplaceChild("body", uv(0, 4).addBox(-4, -12, -2, 8, 12, 4), PartPose.offset(0, 16, 0));
        for (int side : new int[]{-1, 1}) for (int i = -1; i <= 1; i++) {
            String name = (side < 0 ? "right" : "left") + "_claw" + (i + 1);
            root.addOrReplaceChild(name, uv(18, 0).addBox(side < 0 ? -15 : -1, -1, -1, 16, 2, 2),
                    PartPose.offsetAndRotation(side * 4, 15, i, 0, -side * i * Mth.PI / 4,
                            side * (i == 0 ? .58119464F : Mth.PI / 4)));
        }
        return LayerDefinition.create(mesh, 64, 32);
    }

    private static LayerDefinition iceGolem() {
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition root = mesh.getRoot();
        root.addOrReplaceChild("head", uv(0, 0).addBox(-4, -8, -4, 8, 8, 8), PartPose.offset(0, -7, -3.5F));
        root.addOrReplaceChild("body", uv(0, 40).addBox(-9, -2, -6, 18, 12, 11)
                .texOffs(0, 70).addBox(-4.5F, 10, -3, 9, 5, 6, new CubeDeformation(.5F)), PartPose.offset(0, -7, 0));
        root.addOrReplaceChild("right_arm", uv(60, 21).addBox(-13, -2.5F, -3, 4, 30, 6), PartPose.offset(0, -7, 0));
        root.addOrReplaceChild("left_arm", uv(60, 58).addBox(9, -2.5F, -3, 4, 30, 6), PartPose.offset(0, -7, 0));
        root.addOrReplaceChild("left_leg", uv(37, 0).addBox(-3.5F, -3, -3, 6, 16, 5), PartPose.offset(-4, 11, 0));
        root.addOrReplaceChild("right_leg", uv(60, 0).mirror().addBox(-3.5F, -3, -3, 6, 16, 5), PartPose.offset(5, 11, 0));
        return LayerDefinition.create(mesh, 128, 128);
    }

    private static LayerDefinition icyEnder() {
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition root = mesh.getRoot();
        root.addOrReplaceChild("head", uv(0, 0).addBox(-4, -8, -4, 8, 8, 8)
                .texOffs(0, 16).addBox(-4, -8, -4, 8, 8, 8, new CubeDeformation(-.1F)), PartPose.offset(0, -16, 0));
        root.addOrReplaceChild("body", uv(32, 16).addBox(-4, 0, -2, 8, 12, 4), PartPose.offset(0, -14, 0));
        root.addOrReplaceChild("right_arm", uv(56, 0).addBox(-1, -2, -1, 2, 30, 2), PartPose.offset(-3, -12, 0));
        root.addOrReplaceChild("left_arm", uv(56, 0).mirror().addBox(-1, -2, -1, 2, 30, 2), PartPose.offset(5, -12, 0));
        root.addOrReplaceChild("right_leg", uv(56, 0).addBox(-1, 0, -1, 2, 30, 2), PartPose.offset(-2, -2, 0));
        root.addOrReplaceChild("left_leg", uv(56, 0).mirror().addBox(-1, 0, -1, 2, 30, 2), PartPose.offset(2, -2, 0));
        return LayerDefinition.create(mesh, 64, 32);
    }

    private static LayerDefinition ghasther() {
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition body = mesh.getRoot().addOrReplaceChild("body",
                uv(0, 0).addBox(-8, -8, -8, 16, 16, 16), PartPose.offset(0, 16, 0));
        body.addOrReplaceChild("right_face", uv(0, 0).addBox(-5, -11, -14, 16, 16, 16, new CubeDeformation(-4)),
                PartPose.rotation(0, Mth.HALF_PI, 0));
        body.addOrReplaceChild("left_face", uv(0, 0).addBox(-7, -9, -13, 16, 16, 16, new CubeDeformation(-2)),
                PartPose.rotation(0, -Mth.HALF_PI, 0));
        body.addOrReplaceChild("target", uv(42, 0).addBox(-3, -8.1F, -2, 6, 0, 6), PartPose.ZERO);
        Random random = new Random(1660);
        for (int i = 0; i < 9; i++) {
            float x = (i % 3 - i / 3 % 2 * .5F - .75F) * 5;
            body.addOrReplaceChild("tentacle" + i, uv(0, 0).addBox(-1, 0, -1, 2, random.nextInt(7) + 8, 2),
                    PartPose.offset(x, 7, (i / 3 - 1) * 5));
        }
        return LayerDefinition.create(mesh, 64, 32);
    }

    private static LayerDefinition command() {
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition root = mesh.getRoot();
        root.addOrReplaceChild("shoulders", uv(0, 16).addBox(-10, 3.9F, -.5F, 20, 3, 3), PartPose.offset(0, 1, 0));
        root.addOrReplaceChild("center_head", uv(0, 0).addBox(-4, -4, -4, 8, 8, 8), PartPose.offset(0, 1, 0));
        root.addOrReplaceChild("left_head", uv(32, 0).mirror().addBox(-3, -3, -3, 6, 6, 6), PartPose.offset(9, 4, 0));
        root.addOrReplaceChild("right_head", uv(32, 0).addBox(-3, -3, -3, 6, 6, 6), PartPose.offset(-9, 4, 0));
        PartDefinition spine = root.addOrReplaceChild("ribcage", uv(0, 22).addBox(-1.5F, 0, 0, 3, 10, 3),
                PartPose.offset(0, 7.9F, -.5F));
        // The core spans z=-7..1. Its face clears the rib tips at -6.5 and its back
        // sits against the mantle. Both command wither atlases contain the six faces.
        spine.addOrReplaceChild("command_block", uv(32, 48).addBox(-4, -4, -4, 8, 8, 8), PartPose.offset(0, 5, -3));
        for (int i = 0; i < 3; i++) {
            float y = 2.5F + i * 2.5F;
            spine.addOrReplaceChild("rib" + i, uv(24, 22).addBox(-5.5F, y - 1, .5F, 11, 2, 2), PartPose.ZERO);
            for (int side : new int[]{-1, 1})
                spine.addOrReplaceChild("rib" + i + "_" + side, uv(24, 22).addBox(0, -1, -1, 9, 2, 2),
                        PartPose.offsetAndRotation(4.5F * side, y, 2.5F, 0, Mth.HALF_PI, 0));
        }
        root.addOrReplaceChild("tail", uv(12, 22).addBox(-1.5F, 0, 0, 3, 6, 3), PartPose.offset(0, 17.9F, -.5F));
        return LayerDefinition.create(mesh, 64, 64);
    }

    // Local to the animated ribcage. The different UV grid needs a separate material pass.
    private static LayerDefinition commandBody() {
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition root = mesh.getRoot();
        CubeListBuilder cluster = matterCubes();
        root.addOrReplaceChild("mantle", uv(16, 4).addBox(-4, 1, 1, 8, 8, 8), PartPose.ZERO);
        root.addOrReplaceChild("upper", cluster, PartPose.offset(0, 9, 9.5F));
        PartDefinition shoulder = root.addOrReplaceChild("shoulder", cluster, PartPose.offset(0, 13, 14));
        // Embed the socket half a pixel inside the outer face of the first cube.
        shoulder.addOrReplaceChild("arm_socket", CubeListBuilder.create(),
                PartPose.offsetAndRotation(7.5F, 0, -4, -Mth.PI / 6, -Mth.HALF_PI, 0));
        root.addOrReplaceChild("lower", cluster, PartPose.offsetAndRotation(0, 24, 13, Mth.PI / 6, 0, 0));
        root.addOrReplaceChild("hull", cluster, PartPose.offsetAndRotation(0, 30, 35, 0, Mth.PI, 0));
        return LayerDefinition.create(mesh, 64, 32);
    }

    private static CubeListBuilder matterCubes() {
        Random random = new Random(1660);
        int[][] offsets = {{0,-4,-8},{4,2,0},{6,2,-4},{-4,-7,-2},{-4,8,-4},
                {2,4,-4},{-10,4,-4},{-8,-2,0},{-2,0,-2},{-12,1,-4}};
        CubeListBuilder matter = CubeListBuilder.create();
        for (int[] box : offsets) matter.texOffs(random.nextInt(16), random.nextInt(16))
                .addBox(box[0], box[1], box[2], 8, 8, 8);
        return matter;
    }

    private static LayerDefinition matter() {
        MeshDefinition mesh = new MeshDefinition();
        mesh.getRoot().addOrReplaceChild("matter", matterCubes(), PartPose.offset(0, 16, 0));
        return LayerDefinition.create(mesh, 64, 32);
    }

    private static LayerDefinition beam() {
        MeshDefinition mesh = new MeshDefinition();
        // ModelTractorBeam uses a 32x256 UV grid. The first eight pixels are the end caps.
        mesh.getRoot().addOrReplaceChild("beam", uv(0, -8).addBox(-4, -256, -4, 8, 256, 8), PartPose.ZERO);
        return LayerDefinition.create(mesh, 32, 256);
    }
}
