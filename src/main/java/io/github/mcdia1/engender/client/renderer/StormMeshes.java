package io.github.mcdia1.engender.client.renderer;

import io.github.mcdia1.engender.EngenderMod;
import java.util.Random;
import net.minecraft.client.model.geom.ModelLayerLocation;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.client.model.geom.builders.PartDefinition;
import net.minecraft.resources.ResourceLocation;
import net.neoforged.neoforge.client.event.EntityRenderersEvent;

/** Static geometry from 5972042. The seeded UV sequence is evaluated in source order. */
final class StormMeshes {
    private static ModelLayerLocation layer(String name) {
        return new ModelLayerLocation(ResourceLocation.fromNamespaceAndPath(EngenderMod.MOD_ID, "storm_" + name), "main");
    }
    static final ModelLayerLocation CORE = layer("core");
    static final ModelLayerLocation BODY = layer("body");
    static final ModelLayerLocation HEAD = layer("head");
    static final ModelLayerLocation ARM = layer("arm");
    static final ModelLayerLocation MAW = layer("maw");

    static void register(EntityRenderersEvent.RegisterLayerDefinitions event) {
        event.registerLayerDefinition(CORE, StormMeshes::core);
        event.registerLayerDefinition(BODY, StormMeshes::body);
        event.registerLayerDefinition(HEAD, StormMeshes::head);
        event.registerLayerDefinition(ARM, StormMeshes::arm);
        event.registerLayerDefinition(MAW, StormMeshes::maw);
    }

    private static LayerDefinition core() {
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition root = mesh.getRoot();
        PartDefinition BodyTop1 = root.addOrReplaceChild("BodyTop1", CubeListBuilder.create().texOffs(0, 0).addBox(-64.0F, -64.0F, -64.0F, 128, 128, 128),
                PartPose.offsetAndRotation(0.0F, -84.0F, 0.0F, 0, 0, 0));
        PartDefinition BodyTop3 = BodyTop1.addOrReplaceChild("BodyTop3", CubeListBuilder.create().texOffs(0, 0).addBox(-64.0F, -64.0F, -64.0F, 128, 128, 128),
                PartPose.offsetAndRotation(48.0F, -44.0F, 0.0F, 0.0F, 0.0F, 0.5235988F));
        root.addOrReplaceChild("Body7", CubeListBuilder.create().texOffs(0, 128).addBox(-32.0F, -100.0F, 0.0F, 64, 256, 64),
                PartPose.offsetAndRotation(-24.0F, 0.0F, 32.0F, 0, 0, 0));
        PartDefinition BodyRight5 = root.addOrReplaceChild("BodyRight5", CubeListBuilder.create().texOffs(0, 0).addBox(-64.0F, -64.0F, -64.0F, 128, 128, 128),
                PartPose.offsetAndRotation(-196.0F, -164.0F, 0.0F, 0.0F, 0.0F, -0.5235988F));
        BodyRight5.addOrReplaceChild("BodyRight6", CubeListBuilder.create().texOffs(0, 0).addBox(-64.0F, -64.0F, -64.0F, 128, 128, 128),
                PartPose.offsetAndRotation(0.0F, -112.0F, 0.0F, 0, 0, 0));
        PartDefinition BodyTop13 = root.addOrReplaceChild("BodyTop13", CubeListBuilder.create().texOffs(0, 0).addBox(-64.0F, -64.0F, -64.0F, 128, 128, 128),
                PartPose.offsetAndRotation(0.0F, -128.0F, -32.0F, 0.6981317F, 0.0F, 0.0F));
        PartDefinition BodyTop17 = BodyTop13.addOrReplaceChild("BodyTop17", CubeListBuilder.create().texOffs(0, 0).addBox(-64.0F, -64.0F, -64.0F, 128, 128, 128),
                PartPose.offsetAndRotation(-48.0F, -44.0F, 0.0F, 0.0F, 0.0F, -0.5235988F));
        BodyTop17.addOrReplaceChild("BodyTop18", CubeListBuilder.create().texOffs(0, 0).addBox(-64.0F, -64.0F, -64.0F, 128, 128, 128),
                PartPose.offsetAndRotation(0.0F, -112.0F, 0.0F, 0, 0, 0));
        PartDefinition BodyLeft1 = root.addOrReplaceChild("BodyLeft1", CubeListBuilder.create().texOffs(0, 0).addBox(-64.0F, -64.0F, -64.0F, 128, 128, 128),
                PartPose.offsetAndRotation(100.0F, -128.0F, 0.0F, 0.0F, 0.0F, 1.0471976F));
        PartDefinition BodyLeft3 = root.addOrReplaceChild("BodyLeft3", CubeListBuilder.create().texOffs(0, 0).addBox(-64.0F, -64.0F, -64.0F, 128, 128, 128),
                PartPose.offsetAndRotation(196.0F, -164.0F, 0.0F, 0.0F, 0.0F, 1.3089969F));
        BodyLeft3.addOrReplaceChild("BodyLeft4", CubeListBuilder.create().texOffs(0, 0).addBox(-64.0F, -64.0F, -64.0F, 128, 128, 128),
                PartPose.offsetAndRotation(0.0F, -112.0F, 0.0F, 0, 0, 0));
        root.addOrReplaceChild("CommandBlock", CubeListBuilder.create().texOffs(0, 0).addBox(-8.0F, -8.0F, -8.0F, 16, 16, 16),
                PartPose.offsetAndRotation(0.0F, 16.0F, 0.0F, 0.0F, 0.0F, 0.0017453292F));
        root.addOrReplaceChild("Body1", CubeListBuilder.create().texOffs(0, 128).addBox(-64.0F, -100.0F, -32.0F, 64, 200, 64),
                PartPose.offsetAndRotation(-24.0F, 0.0F, 0.0F, 0, 0, 0));
        root.addOrReplaceChild("Body6", CubeListBuilder.create().texOffs(0, 128).addBox(16.0F, -100.0F, 16.0F, 64, 256, 64),
                PartPose.offsetAndRotation(-16.0F, 0.0F, 8.0F, 0, 0, 0));
        root.addOrReplaceChild("Body4", CubeListBuilder.create().texOffs(0, 128).addBox(-32.0F, -100.0F, -32.0F, 64, 200, 64),
                PartPose.offsetAndRotation(0.0F, 124.0F, 0.0F, 0, 0, 0));
        BodyTop3.addOrReplaceChild("BodyTop4", CubeListBuilder.create().texOffs(0, 0).addBox(-64.0F, -64.0F, -64.0F, 128, 128, 128),
                PartPose.offsetAndRotation(0.0F, -112.0F, 0.0F, 0, 0, 0));
        root.addOrReplaceChild("Body5", CubeListBuilder.create().texOffs(256, 0).addBox(-24.0F, -100.0F, -24.0F, 48, 256, 48),
                PartPose.offsetAndRotation(-32.0F, 200.0F, -32.0F, 0, 0, 0));
        PartDefinition BodyRight3 = root.addOrReplaceChild("BodyRight3", CubeListBuilder.create().texOffs(0, 0).addBox(-64.0F, -64.0F, -64.0F, 128, 128, 128),
                PartPose.offsetAndRotation(-196.0F, -164.0F, 0.0F, 0.0F, 0.0F, -1.3089969F));
        PartDefinition BodyTop15 = BodyTop13.addOrReplaceChild("BodyTop15", CubeListBuilder.create().texOffs(0, 0).addBox(-64.0F, -64.0F, -64.0F, 128, 128, 128),
                PartPose.offsetAndRotation(48.0F, -44.0F, 0.0F, 0.0F, 0.0F, 0.5235988F));
        BodyTop15.addOrReplaceChild("BodyTop16", CubeListBuilder.create().texOffs(0, 0).addBox(-64.0F, -64.0F, -64.0F, 128, 128, 128),
                PartPose.offsetAndRotation(0.0F, -112.0F, 0.0F, 0, 0, 0));
        BodyRight3.addOrReplaceChild("BodyRight4", CubeListBuilder.create().texOffs(0, 0).addBox(-64.0F, -64.0F, -64.0F, 128, 128, 128),
                PartPose.offsetAndRotation(0.0F, -112.0F, 0.0F, 0, 0, 0));
        root.addOrReplaceChild("Body9", CubeListBuilder.create().texOffs(0, 128).addBox(0.0F, -64.0F, 0.0F, 64, 256, 64),
                PartPose.offsetAndRotation(24.0F, 0.0F, -8.0F, 0, 0, 0));
        PartDefinition BodyTop7 = root.addOrReplaceChild("BodyTop7", CubeListBuilder.create().texOffs(0, 0).addBox(-64.0F, -64.0F, -64.0F, 128, 128, 128),
                PartPose.offsetAndRotation(0.0F, -128.0F, 32.0F, -0.6981317F, 0.0F, 0.0F));
        PartDefinition BodyTop9 = BodyTop7.addOrReplaceChild("BodyTop9", CubeListBuilder.create().texOffs(0, 0).addBox(-64.0F, -64.0F, -64.0F, 128, 128, 128),
                PartPose.offsetAndRotation(48.0F, -44.0F, 0.0F, 0.0F, 0.0F, 0.5235988F));
        BodyTop9.addOrReplaceChild("BodyTop10", CubeListBuilder.create().texOffs(0, 0).addBox(-64.0F, -64.0F, -64.0F, 128, 128, 128),
                PartPose.offsetAndRotation(0.0F, -112.0F, 0.0F, 0, 0, 0));
        root.addOrReplaceChild("Body10", CubeListBuilder.create().texOffs(256, 0).addBox(-24.0F, -100.0F, -24.0F, 48, 256, 48),
                PartPose.offsetAndRotation(32.0F, 200.0F, 32.0F, 0, 0, 0));
        PartDefinition BodyTop5 = BodyTop1.addOrReplaceChild("BodyTop5", CubeListBuilder.create().texOffs(0, 0).addBox(-64.0F, -64.0F, -64.0F, 128, 128, 128),
                PartPose.offsetAndRotation(-48.0F, -44.0F, 0.0F, 0.0F, 0.0F, -0.5235988F));
        PartDefinition BodyRight1 = root.addOrReplaceChild("BodyRight1", CubeListBuilder.create().texOffs(0, 0).addBox(-64.0F, -64.0F, -64.0F, 128, 128, 128),
                PartPose.offsetAndRotation(-100.0F, -128.0F, 0.0F, 0.0F, 0.0F, -0.87266463F));
        BodyRight1.addOrReplaceChild("BodyRight2", CubeListBuilder.create().texOffs(0, 0).addBox(-64.0F, -64.0F, -64.0F, 128, 128, 128),
                PartPose.offsetAndRotation(0.0F, -112.0F, 0.0F, 0, 0, 0));
        root.addOrReplaceChild("Cavity", CubeListBuilder.create().texOffs(0, 0).addBox(-32.0F, -32.0F, -32.0F, 64, 64, 64),
                PartPose.offsetAndRotation(0.0F, -8.0F, 0.0F, 0, 0, 0));
        root.addOrReplaceChild("Body3", CubeListBuilder.create().texOffs(0, 128).addBox(-64.0F, -100.0F, -64.0F, 64, 240, 64),
                PartPose.offsetAndRotation(0.0F, 0.0F, -32.0F, 0, 0, 0));
        BodyTop7.addOrReplaceChild("BodyTop8", CubeListBuilder.create().texOffs(0, 0).addBox(-64.0F, -64.0F, -64.0F, 128, 128, 128),
                PartPose.offsetAndRotation(0.0F, -112.0F, 0.0F, 0, 0, 0));
        root.addOrReplaceChild("Body12", CubeListBuilder.create().texOffs(0, 128).addBox(0.0F, 0.0F, -64.0F, 64, 240, 64),
                PartPose.offsetAndRotation(48.0F, -24.0F, 0.0F, 0, 0, 0));
        BodyTop1.addOrReplaceChild("BodyTop2", CubeListBuilder.create().texOffs(0, 0).addBox(-64.0F, -64.0F, -64.0F, 128, 128, 128),
                PartPose.offsetAndRotation(0.0F, -112.0F, 0.0F, 0, 0, 0));
        root.addOrReplaceChild("Bottom2", CubeListBuilder.create().texOffs(256, 0).addBox(-32.0F, 148.0F, -32.0F, 32, 128, 32),
                PartPose.offsetAndRotation(0.0F, 200.0F, 0.0F, 0, 0, 0));
        PartDefinition BodyTop11 = BodyTop7.addOrReplaceChild("BodyTop11", CubeListBuilder.create().texOffs(0, 0).addBox(-64.0F, -64.0F, -64.0F, 128, 128, 128),
                PartPose.offsetAndRotation(-48.0F, -44.0F, 0.0F, 0.0F, 0.0F, -0.5235988F));
        BodyTop11.addOrReplaceChild("BodyTop12", CubeListBuilder.create().texOffs(0, 0).addBox(-64.0F, -64.0F, -64.0F, 128, 128, 128),
                PartPose.offsetAndRotation(0.0F, -112.0F, 0.0F, 0, 0, 0));
        root.addOrReplaceChild("Body11", CubeListBuilder.create().texOffs(0, 128).addBox(-64.0F, 0.0F, -64.0F, 64, 240, 64),
                PartPose.offsetAndRotation(48.0F, -24.0F, -32.0F, 0, 0, 0));
        PartDefinition BodyLeft5 = root.addOrReplaceChild("BodyLeft5", CubeListBuilder.create().texOffs(0, 0).addBox(-64.0F, -64.0F, -64.0F, 128, 128, 128),
                PartPose.offsetAndRotation(196.0F, -164.0F, 0.0F, 0.0F, 0.0F, 0.5235988F));
        BodyLeft5.addOrReplaceChild("BodyLeft6", CubeListBuilder.create().texOffs(0, 0).addBox(-64.0F, -64.0F, -64.0F, 128, 128, 128),
                PartPose.offsetAndRotation(0.0F, -112.0F, 0.0F, 0, 0, 0));
        root.addOrReplaceChild("Bottom1", CubeListBuilder.create().texOffs(256, 0).addBox(-24.0F, -100.0F, -24.0F, 48, 256, 48),
                PartPose.offsetAndRotation(0.0F, 250.0F, 0.0F, 0, 0, 0));
        BodyTop13.addOrReplaceChild("BodyTop14", CubeListBuilder.create().texOffs(0, 0).addBox(-64.0F, -64.0F, -64.0F, 128, 128, 128),
                PartPose.offsetAndRotation(0.0F, -112.0F, 0.0F, 0, 0, 0));
        root.addOrReplaceChild("Body2", CubeListBuilder.create().texOffs(0, 128).addBox(-32.0F, -100.0F, 0.0F, 64, 256, 64),
                PartPose.offsetAndRotation(-24.0F, 0.0F, 32.0F, 0, 0, 0));
        BodyTop5.addOrReplaceChild("BodyTop6", CubeListBuilder.create().texOffs(0, 0).addBox(-64.0F, -64.0F, -64.0F, 128, 128, 128),
                PartPose.offsetAndRotation(0.0F, -112.0F, 0.0F, 0, 0, 0));
        BodyLeft1.addOrReplaceChild("BodyLeft2", CubeListBuilder.create().texOffs(0, 0).addBox(-64.0F, -64.0F, -64.0F, 128, 128, 128),
                PartPose.offsetAndRotation(0.0F, -112.0F, 0.0F, 0, 0, 0));
        root.addOrReplaceChild("Bottom3", CubeListBuilder.create().texOffs(256, 0).addBox(0.0F, 96.0F, 0.0F, 32, 256, 32),
                PartPose.offsetAndRotation(0.0F, 200.0F, 0.0F, 0, 0, 0));
        return LayerDefinition.create(mesh, 512, 512);
    }

    private static LayerDefinition body() {
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition root = mesh.getRoot();
        Random random = new Random(1660L);
        CubeListBuilder boxTopBody3 = CubeListBuilder.create().texOffs(random.nextInt(256), random.nextInt(256)).addBox(-128.0F, -256.0F, -128.0F, 256, 256, 256);
        CubeListBuilder boxTopBody15 = CubeListBuilder.create().texOffs(random.nextInt(256), random.nextInt(256)).addBox(-128.0F, -256.0F, -128.0F, 256, 256, 256);
        CubeListBuilder boxTopBody5 = CubeListBuilder.create().texOffs(random.nextInt(256), random.nextInt(256)).addBox(-128.0F, -256.0F, -128.0F, 256, 256, 256);
        CubeListBuilder boxTopBody11 = CubeListBuilder.create().texOffs(random.nextInt(256), random.nextInt(256)).addBox(-128.0F, -256.0F, -128.0F, 256, 256, 256);
        CubeListBuilder boxTopBody1 = CubeListBuilder.create().texOffs(random.nextInt(256), random.nextInt(256)).addBox(-128.0F, -256.0F, -128.0F, 256, 256, 256);
        CubeListBuilder boxTopBody6 = CubeListBuilder.create().texOffs(random.nextInt(256), random.nextInt(256)).addBox(-128.0F, -256.0F, -128.0F, 256, 256, 256);
        CubeListBuilder boxTopBody8 = CubeListBuilder.create().texOffs(random.nextInt(256), random.nextInt(256)).addBox(-128.0F, -256.0F, -128.0F, 256, 256, 256);
        CubeListBuilder boxTopBody9 = CubeListBuilder.create().texOffs(random.nextInt(256), random.nextInt(256)).addBox(-128.0F, -256.0F, -128.0F, 256, 256, 256);
        CubeListBuilder boxTopBody7 = CubeListBuilder.create().texOffs(random.nextInt(256), random.nextInt(256)).addBox(-128.0F, -256.0F, -128.0F, 256, 256, 256);
        CubeListBuilder boxMainBody = CubeListBuilder.create().texOffs(random.nextInt(256), random.nextInt(256)).addBox(-64.0F, -64.0F, -64.0F, 128, 128, 128);
        CubeListBuilder boxTopBody14 = CubeListBuilder.create().texOffs(random.nextInt(256), random.nextInt(256)).addBox(-128.0F, -256.0F, -128.0F, 256, 256, 256);
        CubeListBuilder boxTopBody2 = CubeListBuilder.create().texOffs(random.nextInt(256), random.nextInt(256)).addBox(-128.0F, -256.0F, -128.0F, 256, 256, 256);
        CubeListBuilder boxTopBody4 = CubeListBuilder.create().texOffs(random.nextInt(256), random.nextInt(256)).addBox(-128.0F, -256.0F, -128.0F, 256, 256, 256);
        CubeListBuilder boxTopBody10 = CubeListBuilder.create().texOffs(random.nextInt(256), random.nextInt(256)).addBox(-128.0F, -256.0F, -128.0F, 256, 256, 256);
        CubeListBuilder boxTopBody13 = CubeListBuilder.create().texOffs(random.nextInt(256), random.nextInt(256)).addBox(-128.0F, -256.0F, -128.0F, 256, 256, 256);
        CubeListBuilder boxTopBody12 = CubeListBuilder.create().texOffs(random.nextInt(256), random.nextInt(256)).addBox(-128.0F, -256.0F, -128.0F, 256, 256, 256);
        PartDefinition TopBody1 = root.addOrReplaceChild("TopBody1", boxTopBody1,
                PartPose.offsetAndRotation(0.0F, 0.0F, 0.0F, -0.34906584F, 0.0F, 0.0F));
        PartDefinition TopBody2 = TopBody1.addOrReplaceChild("TopBody2", boxTopBody2,
                PartPose.offsetAndRotation(0.0F, -200.0F, 0.0F, -0.17453292F, 0.0F, 0.0F));
        TopBody2.addOrReplaceChild("TopBody3", boxTopBody3,
                PartPose.offsetAndRotation(0.0F, -200.0F, 0.0F, -0.17453292F, 0.0F, 0.0F));
        PartDefinition TopBody14 = root.addOrReplaceChild("TopBody14", boxTopBody14,
                PartPose.offsetAndRotation(0.0F, -32.0F, 148.0F, -0.6981317F, 0.0F, 0.0F));
        TopBody14.addOrReplaceChild("TopBody15", boxTopBody15,
                PartPose.offsetAndRotation(0.0F, -200.0F, 0.0F, 0.5235988F, 0.0F, 0.0F));
        PartDefinition TopBody4 = root.addOrReplaceChild("TopBody4", boxTopBody4,
                PartPose.offsetAndRotation(-210.0F, 0.0F, 8.0F, -0.34906584F, 0.08726646F, 0.0F));
        PartDefinition TopBody5 = TopBody4.addOrReplaceChild("TopBody5", boxTopBody5,
                PartPose.offsetAndRotation(0.0F, -200.0F, 0.0F, -0.17453292F, 0.0F, 0.0F));
        PartDefinition TopBody10 = root.addOrReplaceChild("TopBody10", boxTopBody10,
                PartPose.offsetAndRotation(-100.0F, -32.0F, 64.0F, -0.6981317F, -0.17453292F, 0.0F));
        TopBody10.addOrReplaceChild("TopBody11", boxTopBody11,
                PartPose.offsetAndRotation(0.0F, -200.0F, 0.0F, 0.34906584F, 0.0F, 0.0F));
        TopBody5.addOrReplaceChild("TopBody6", boxTopBody6,
                PartPose.offsetAndRotation(0.0F, -200.0F, 0.0F, -0.17453292F, 0.0F, 0.0F));
        PartDefinition TopBody7 = root.addOrReplaceChild("TopBody7", boxTopBody7,
                PartPose.offsetAndRotation(210.0F, 0.0F, 8.0F, -0.34906584F, -0.08726646F, 0.0F));
        PartDefinition TopBody8 = TopBody7.addOrReplaceChild("TopBody8", boxTopBody8,
                PartPose.offsetAndRotation(0.0F, -200.0F, 0.0F, -0.17453292F, 0.0F, 0.0F));
        TopBody8.addOrReplaceChild("TopBody9", boxTopBody9,
                PartPose.offsetAndRotation(0.0F, -200.0F, 0.0F, -0.17453292F, 0.0F, 0.0F));
        root.addOrReplaceChild("MainBody", boxMainBody,
                PartPose.offsetAndRotation(0.0F, 0.0F, 0.0F, 0, 0, 0));
        PartDefinition TopBody12 = root.addOrReplaceChild("TopBody12", boxTopBody12,
                PartPose.offsetAndRotation(100.0F, -32.0F, 64.0F, -0.6981317F, 0.17453292F, 0.0F));
        TopBody12.addOrReplaceChild("TopBody13", boxTopBody13,
                PartPose.offsetAndRotation(0.0F, -200.0F, 0.0F, 0.34906584F, 0.0F, 0.0F));
        return LayerDefinition.create(mesh, 1024, 1024);
    }

    private static LayerDefinition head() {
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition root = mesh.getRoot();
        PartDefinition BackMouth = root.addOrReplaceChild("BackMouth", CubeListBuilder.create().texOffs(0, 0).addBox(-28.0F, -28.0F, -8.0F, 56, 54, 8),
                PartPose.offsetAndRotation(0.0F, 0.0F, -18.0F, 0, 0, 0));
        PartDefinition Head = BackMouth.addOrReplaceChild("Head", CubeListBuilder.create().texOffs(0, 0).addBox(-20.0F, -28.0F, -40.0F, 40, 32, 48),
                PartPose.offsetAndRotation(0.0F, 0.0F, -12.0F, 0, 0, 0));
        PartDefinition UpperJawTooth1 = Head.addOrReplaceChild("UpperJawTooth1", CubeListBuilder.create().texOffs(0, 88).addBox(-2.0F, 0.0F, -2.0F, 4, 4, 4),
                PartPose.offsetAndRotation(-24.0F, 4.0F, 0.0F, 0, 0, 0));
        PartDefinition UpperJawTooth2 = UpperJawTooth1.addOrReplaceChild("UpperJawTooth2", CubeListBuilder.create().texOffs(0, 88).addBox(-2.0F, 0.0F, -2.0F, 4, 4, 4),
                PartPose.offsetAndRotation(0.0F, 0.0F, -12.0F, 0, 0, 0));
        PartDefinition UpperJawTooth3 = UpperJawTooth2.addOrReplaceChild("UpperJawTooth3", CubeListBuilder.create().texOffs(0, 88).addBox(-2.0F, 0.0F, -2.0F, 4, 4, 4),
                PartPose.offsetAndRotation(0.0F, 0.0F, -12.0F, 0, 0, 0));
        UpperJawTooth3.addOrReplaceChild("UpperJawTooth4", CubeListBuilder.create().texOffs(0, 88).addBox(-2.0F, 0.0F, -2.0F, 4, 4, 4),
                PartPose.offsetAndRotation(0.0F, 0.0F, -12.0F, 0, 0, 0));
        PartDefinition Jaw = BackMouth.addOrReplaceChild("Jaw", CubeListBuilder.create().texOffs(0, 0).addBox(-20.0F, 0.0F, -48.0F, 40, 12, 48),
                PartPose.offsetAndRotation(0.0F, 14.0F, -4.0F, 0, 0, 0));
        PartDefinition JawFront = Jaw.addOrReplaceChild("JawFront", CubeListBuilder.create().texOffs(0, 0).addBox(-20.0F, 0.0F, -56.0F, 40, 12, 8),
                PartPose.offsetAndRotation(0.0F, 0.0F, 0.0F, 0, 0, 0));
        Head.addOrReplaceChild("HeadLeftSide", CubeListBuilder.create().texOffs(0, 0).addBox(20.0F, -28.0F, -40.0F, 8, 32, 48),
                PartPose.offsetAndRotation(0.0F, 0.0F, 0.0F, 0, 0, 0));
        PartDefinition UpperJawTooth5 = Head.addOrReplaceChild("UpperJawTooth5", CubeListBuilder.create().texOffs(0, 88).addBox(-2.0F, 0.0F, -2.0F, 4, 4, 4),
                PartPose.offsetAndRotation(24.0F, 4.0F, 0.0F, 0, 0, 0));
        Jaw.addOrReplaceChild("JawLeft", CubeListBuilder.create().texOffs(0, 0).addBox(20.0F, 0.0F, -48.0F, 8, 12, 48),
                PartPose.offsetAndRotation(0.0F, 0.0F, 0.0F, 0, 0, 0));
        Head.addOrReplaceChild("Face", CubeListBuilder.create().texOffs(0, 96).addBox(-20.0F, -28.0F, -48.0F, 40, 32, 8),
                PartPose.offsetAndRotation(0.0F, 0.0F, 0.0F, 0, 0, 0));
        PartDefinition UpperJawTooth9 = Head.addOrReplaceChild("UpperJawTooth9", CubeListBuilder.create().texOffs(0, 88).addBox(-2.0F, 0.0F, -2.0F, 4, 4, 4),
                PartPose.offsetAndRotation(16.0F, 4.0F, -44.0F, 0, 0, 0));
        PartDefinition UpperJawTooth10 = UpperJawTooth9.addOrReplaceChild("UpperJawTooth10", CubeListBuilder.create().texOffs(0, 88).addBox(-2.0F, 0.0F, -2.0F, 4, 4, 4),
                PartPose.offsetAndRotation(-10.0F, 0.0F, 0.0F, 0, 0, 0));
        PartDefinition BottomJawTooth9 = Jaw.addOrReplaceChild("BottomJawTooth9", CubeListBuilder.create().texOffs(0, 88).addBox(-2.0F, -4.0F, -2.0F, 4, 4, 4),
                PartPose.offsetAndRotation(16.0F, 0.0F, -52.0F, 0, 0, 0));
        JawFront.addOrReplaceChild("JawLeft_1", CubeListBuilder.create().texOffs(0, 0).addBox(20.0F, 0.0F, -48.0F, 8, 12, 48),
                PartPose.offsetAndRotation(0.0F, 0.0F, 0.0F, 0, 0, 0));
        PartDefinition BottomJawTooth5 = Jaw.addOrReplaceChild("BottomJawTooth5", CubeListBuilder.create().texOffs(0, 88).addBox(-2.0F, -4.0F, -2.0F, 4, 4, 4),
                PartPose.offsetAndRotation(24.0F, 0.0F, -8.0F, 0, 0, 0));
        PartDefinition BottomJawTooth6 = BottomJawTooth5.addOrReplaceChild("BottomJawTooth6", CubeListBuilder.create().texOffs(0, 88).addBox(-2.0F, -4.0F, -2.0F, 4, 4, 4),
                PartPose.offsetAndRotation(0.0F, 0.0F, -12.0F, 0, 0, 0));
        PartDefinition UpperJawTooth11 = UpperJawTooth10.addOrReplaceChild("UpperJawTooth11", CubeListBuilder.create().texOffs(0, 88).addBox(-2.0F, 0.0F, -2.0F, 4, 4, 4),
                PartPose.offsetAndRotation(-10.0F, 0.0F, 0.0F, 0, 0, 0));
        UpperJawTooth11.addOrReplaceChild("UpperJawTooth12", CubeListBuilder.create().texOffs(0, 88).addBox(-2.0F, 0.0F, -2.0F, 4, 4, 4),
                PartPose.offsetAndRotation(-10.0F, 0.0F, 0.0F, 0, 0, 0));
        PartDefinition BottomJawTooth1 = Jaw.addOrReplaceChild("BottomJawTooth1", CubeListBuilder.create().texOffs(0, 88).addBox(-2.0F, -4.0F, -2.0F, 4, 4, 4),
                PartPose.offsetAndRotation(-24.0F, 0.0F, -8.0F, 0, 0, 0));
        PartDefinition BottomJawTooth2 = BottomJawTooth1.addOrReplaceChild("BottomJawTooth2", CubeListBuilder.create().texOffs(0, 88).addBox(-2.0F, -4.0F, -2.0F, 4, 4, 4),
                PartPose.offsetAndRotation(0.0F, 0.0F, -12.0F, 0, 0, 0));
        Head.addOrReplaceChild("HeadRightSide", CubeListBuilder.create().texOffs(0, 0).addBox(-28.0F, -28.0F, -40.0F, 8, 32, 48),
                PartPose.offsetAndRotation(0.0F, 0.0F, 0.0F, 0, 0, 0));
        PartDefinition BottomJawTooth10 = BottomJawTooth9.addOrReplaceChild("BottomJawTooth10", CubeListBuilder.create().texOffs(0, 88).addBox(-2.0F, -4.0F, -2.0F, 4, 4, 4),
                PartPose.offsetAndRotation(-10.0F, 0.0F, 0.0F, 0, 0, 0));
        PartDefinition BottomJawTooth7 = BottomJawTooth6.addOrReplaceChild("BottomJawTooth7", CubeListBuilder.create().texOffs(0, 88).addBox(-2.0F, -4.0F, -2.0F, 4, 4, 4),
                PartPose.offsetAndRotation(0.0F, 0.0F, -12.0F, 0, 0, 0));
        Jaw.addOrReplaceChild("JawRight", CubeListBuilder.create().texOffs(0, 0).addBox(-28.0F, 0.0F, -48.0F, 8, 12, 48),
                PartPose.offsetAndRotation(0.0F, 0.0F, 0.0F, 0, 0, 0));
        BottomJawTooth7.addOrReplaceChild("BottomJawTooth8", CubeListBuilder.create().texOffs(0, 88).addBox(-2.0F, -4.0F, -2.0F, 4, 4, 4),
                PartPose.offsetAndRotation(0.0F, 0.0F, -12.0F, 0, 0, 0));
        PartDefinition BottomJawTooth3 = BottomJawTooth2.addOrReplaceChild("BottomJawTooth3", CubeListBuilder.create().texOffs(0, 88).addBox(-2.0F, -4.0F, -2.0F, 4, 4, 4),
                PartPose.offsetAndRotation(0.0F, 0.0F, -12.0F, 0, 0, 0));
        BottomJawTooth3.addOrReplaceChild("BottomJawTooth4", CubeListBuilder.create().texOffs(0, 88).addBox(-2.0F, -4.0F, -2.0F, 4, 4, 4),
                PartPose.offsetAndRotation(0.0F, 0.0F, -12.0F, 0, 0, 0));
        JawFront.addOrReplaceChild("JawRight_1", CubeListBuilder.create().texOffs(0, 0).addBox(-28.0F, 0.0F, -48.0F, 8, 12, 48),
                PartPose.offsetAndRotation(0.0F, 0.0F, 0.0F, 0, 0, 0));
        PartDefinition UpperJawTooth6 = UpperJawTooth5.addOrReplaceChild("UpperJawTooth6", CubeListBuilder.create().texOffs(0, 88).addBox(-2.0F, 0.0F, -2.0F, 4, 4, 4),
                PartPose.offsetAndRotation(0.0F, 0.0F, -12.0F, 0, 0, 0));
        PartDefinition UpperJawTooth7 = UpperJawTooth6.addOrReplaceChild("UpperJawTooth7", CubeListBuilder.create().texOffs(0, 88).addBox(-2.0F, 0.0F, -2.0F, 4, 4, 4),
                PartPose.offsetAndRotation(0.0F, 0.0F, -12.0F, 0, 0, 0));
        UpperJawTooth7.addOrReplaceChild("UpperJawTooth8", CubeListBuilder.create().texOffs(0, 88).addBox(-2.0F, 0.0F, -2.0F, 4, 4, 4),
                PartPose.offsetAndRotation(0.0F, 0.0F, -12.0F, 0, 0, 0));
        Head.addOrReplaceChild("HeadTop", CubeListBuilder.create().texOffs(0, 0).addBox(-20.0F, -36.0F, -40.0F, 40, 8, 48),
                PartPose.offsetAndRotation(0.0F, 0.0F, 0.0F, 0, 0, 0));
        PartDefinition BottomJawTooth11 = BottomJawTooth10.addOrReplaceChild("BottomJawTooth11", CubeListBuilder.create().texOffs(0, 88).addBox(-2.0F, -4.0F, -2.0F, 4, 4, 4),
                PartPose.offsetAndRotation(-10.0F, 0.0F, 0.0F, 0, 0, 0));
        BottomJawTooth11.addOrReplaceChild("BottomJawTooth12", CubeListBuilder.create().texOffs(0, 88).addBox(-2.0F, -4.0F, -2.0F, 4, 4, 4),
                PartPose.offsetAndRotation(-10.0F, 0.0F, 0.0F, 0, 0, 0));
        return LayerDefinition.create(mesh, 256, 256);
    }

    private static LayerDefinition arm() {
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition root = mesh.getRoot();
        PartDefinition TentecleBlock = root.addOrReplaceChild("TentecleBlock", CubeListBuilder.create().texOffs(0, 0).addBox(-32.0F, 0.0F, -32.0F, 64, 64, 64),
                PartPose.offsetAndRotation(0.0F, 0.0F, 0.0F, 0, 0, 0));
        PartDefinition TentecleBase1 = TentecleBlock.addOrReplaceChild("TentecleBase1", CubeListBuilder.create().texOffs(0, 0).addBox(-16.0F, -128.0F, -16.0F, 32, 128, 32),
                PartPose.offsetAndRotation(0.0F, 0.0F, 0.0F, 0, 0, 0));
        PartDefinition TentecleBase2 = TentecleBase1.addOrReplaceChild("TentecleBase2", CubeListBuilder.create().texOffs(0, 0).addBox(-24.0F, -64.0F, -24.0F, 48, 64, 48),
                PartPose.offsetAndRotation(0.0F, -128.0F, 0.0F, 0, 0, 0));
        PartDefinition TentecleBase3 = TentecleBase2.addOrReplaceChild("TentecleBase3", CubeListBuilder.create().texOffs(0, 0).addBox(-22.0F, -64.0F, -22.0F, 44, 64, 44),
                PartPose.offsetAndRotation(0.0F, -64.0F, 0.0F, 0, 0, 0));
        PartDefinition TentecleBase4 = TentecleBase3.addOrReplaceChild("TentecleBase4", CubeListBuilder.create().texOffs(0, 0).addBox(-20.0F, -96.0F, -20.0F, 40, 96, 40),
                PartPose.offsetAndRotation(0.0F, -64.0F, 0.0F, 0, 0, 0));
        PartDefinition TentecleMiddle1 = TentecleBase4.addOrReplaceChild("TentecleMiddle1", CubeListBuilder.create().texOffs(0, 0).addBox(-18.0F, -64.0F, -18.0F, 36, 64, 36),
                PartPose.offsetAndRotation(0.0F, -96.0F, 0.0F, 0, 0, 0));
        PartDefinition TentecleMiddle2 = TentecleMiddle1.addOrReplaceChild("TentecleMiddle2", CubeListBuilder.create().texOffs(0, 0).addBox(-16.0F, -128.0F, -16.0F, 32, 128, 32),
                PartPose.offsetAndRotation(0.0F, -64.0F, 0.0F, 0, 0, 0));
        PartDefinition TentecleMiddle3 = TentecleMiddle2.addOrReplaceChild("TentecleMiddle3", CubeListBuilder.create().texOffs(0, 0).addBox(-14.0F, -148.0F, -14.0F, 28, 148, 28),
                PartPose.offsetAndRotation(0.0F, -128.0F, 0.0F, 0, 0, 0));
        PartDefinition TentecleTip1 = TentecleMiddle3.addOrReplaceChild("TentecleTip1", CubeListBuilder.create().texOffs(0, 0).addBox(-10.0F, -164.0F, -10.0F, 20, 164, 20),
                PartPose.offsetAndRotation(0.0F, -148.0F, 0.0F, 0, 0, 0));
        PartDefinition TentecleTip2 = TentecleTip1.addOrReplaceChild("TentecleTip2", CubeListBuilder.create().texOffs(0, 0).addBox(-8.0F, -128.0F, -8.0F, 16, 128, 16),
                PartPose.offsetAndRotation(0.0F, -164.0F, 0.0F, 0, 0, 0));
        TentecleTip2.addOrReplaceChild("TentecleTip3", CubeListBuilder.create().texOffs(0, 0).addBox(-8.0F, -128.0F, -8.0F, 16, 128, 16),
                PartPose.offsetAndRotation(0.0F, -128.0F, 0.0F, 0, 0, 0));
        return LayerDefinition.create(mesh, 256, 256);
    }

    private static LayerDefinition maw() {
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition root = mesh.getRoot();
        PartDefinition TentecleBlock = root.addOrReplaceChild("TentecleBlock", CubeListBuilder.create().texOffs(0, 0).addBox(-32.0F, 0.0F, -32.0F, 64, 64, 64),
                PartPose.offsetAndRotation(0.0F, 0.0F, 0.0F, 0, 0, 0));
        PartDefinition TentecleBase1 = TentecleBlock.addOrReplaceChild("TentecleBase1", CubeListBuilder.create().texOffs(0, 0).addBox(-16.0F, -128.0F, -16.0F, 32, 128, 32),
                PartPose.offsetAndRotation(0.0F, 0.0F, 0.0F, 0, 0, 0));
        PartDefinition TentecleBase2 = TentecleBase1.addOrReplaceChild("TentecleBase2", CubeListBuilder.create().texOffs(0, 0).addBox(-24.0F, -64.0F, -24.0F, 48, 64, 48),
                PartPose.offsetAndRotation(0.0F, -128.0F, 0.0F, 0, 0, 0));
        PartDefinition TentecleBase3 = TentecleBase2.addOrReplaceChild("TentecleBase3", CubeListBuilder.create().texOffs(0, 0).addBox(-22.0F, -64.0F, -22.0F, 44, 64, 44),
                PartPose.offsetAndRotation(0.0F, -64.0F, 0.0F, 0, 0, 0));
        PartDefinition TentecleBase4 = TentecleBase3.addOrReplaceChild("TentecleBase4", CubeListBuilder.create().texOffs(0, 0).addBox(-20.0F, -96.0F, -20.0F, 40, 96, 40),
                PartPose.offsetAndRotation(0.0F, -64.0F, 0.0F, 0, 0, 0));
        PartDefinition TentecleMiddle1 = TentecleBase4.addOrReplaceChild("TentecleMiddle1", CubeListBuilder.create().texOffs(0, 0).addBox(-18.0F, -64.0F, -18.0F, 36, 64, 36),
                PartPose.offsetAndRotation(0.0F, -96.0F, 0.0F, 0, 0, 0));
        PartDefinition TentecleMiddle2 = TentecleMiddle1.addOrReplaceChild("TentecleMiddle2", CubeListBuilder.create().texOffs(0, 0).addBox(-16.0F, -128.0F, -16.0F, 32, 128, 32),
                PartPose.offsetAndRotation(0.0F, -64.0F, 0.0F, 0, 0, 0));
        PartDefinition TentecleMiddle3 = TentecleMiddle2.addOrReplaceChild("TentecleMiddle3", CubeListBuilder.create().texOffs(0, 0).addBox(-14.0F, -148.0F, -14.0F, 28, 148, 28),
                PartPose.offsetAndRotation(0.0F, -128.0F, 0.0F, 0, 0, 0));
        PartDefinition TentecleTip1 = TentecleMiddle3.addOrReplaceChild("TentecleTip1", CubeListBuilder.create().texOffs(0, 0).addBox(-10.0F, -164.0F, -10.0F, 20, 164, 20),
                PartPose.offsetAndRotation(0.0F, -148.0F, 0.0F, 0, 0, 0));
        PartDefinition TentecleTip2 = TentecleTip1.addOrReplaceChild("TentecleTip2", CubeListBuilder.create().texOffs(0, 0).addBox(-8.0F, -128.0F, -8.0F, 16, 128, 16),
                PartPose.offsetAndRotation(0.0F, -164.0F, 0.0F, 0, 0, 0));
        TentecleTip2.addOrReplaceChild("TentecleTip3", CubeListBuilder.create().texOffs(0, 0).addBox(-6.0F, -128.0F, -6.0F, 12, 128, 12),
                PartPose.offsetAndRotation(0.0F, -128.0F, 0.0F, 0, 0, 0));
        return LayerDefinition.create(mesh, 256, 256);
    }
}
