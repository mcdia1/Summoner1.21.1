package io.github.mcdia1.engender.compat.draconicevolution;

import com.brandon3055.draconicevolution.DEConfig;
import com.brandon3055.draconicevolution.client.render.entity.DraconicGuardianRenderer;
import com.brandon3055.draconicevolution.client.render.entity.GuardianCrystalRenderer;
import com.brandon3055.draconicevolution.entity.GuardianCrystalEntity;
import com.brandon3055.draconicevolution.entity.guardian.DraconicGuardianEntity;
import com.brandon3055.draconicevolution.init.DEContent;
import com.mojang.blaze3d.vertex.PoseStack;
import io.github.mcdia1.engender.client.renderer.GuardianCrystalSkin;
import io.github.mcdia1.engender.client.renderer.GuardianMesh;
import io.github.mcdia1.engender.entity.tier6.EntityChaosGuardian;
import io.github.mcdia1.engender.entity.tier6.GuardianShieldCrystal;
import io.github.mcdia1.engender.registry.EngenderProjectiles;
import io.github.mcdia1.engender.registry.FriendlyEntities;
import java.lang.ref.WeakReference;
import net.minecraft.client.model.geom.ModelLayerLocation;
import net.minecraft.client.model.geom.ModelLayers;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.culling.Frustum;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.client.event.EntityRenderersEvent;

/** Loaded only by the client renderer registration event when DE is installed. */
public final class DraconicGuardianClient extends EntityRenderer<EntityChaosGuardian> {
    private static final ResourceLocation SKIN = ResourceLocation.fromNamespaceAndPath(DraconicCompat.ID,
            "textures/entity/chaos_guardian.png");
    private static final RenderType STOCK_EYES = RenderType.eyes(
            ResourceLocation.withDefaultNamespace("textures/entity/enderdragon/dragon_eyes.png"));
    private static final RenderType STOCK_DECAY = RenderType.dragonExplosionAlpha(
            ResourceLocation.withDefaultNamespace("textures/entity/enderdragon/dragon_exploding.png"));
    private final DraconicGuardianRenderer renderer;
    private final ModelPart root;

    public static void register(EntityRenderersEvent.RegisterRenderers event) {
        event.registerEntityRenderer(FriendlyEntities.CHAOS_GUARDIAN.get(), DraconicGuardianClient::new);
        event.registerEntityRenderer(EngenderProjectiles.GUARDIAN_CRYSTAL.get(), Crystal::new);
    }

    private DraconicGuardianClient(EntityRendererProvider.Context context) {
        super(context);
        shadowRadius = .5F;
        root = context.bakeLayer(GuardianMesh.LAYER);
        // DE 3.1.4.633 asks the context for ENDER_DRAGON in its constructor. Scope the
        // substitution to this renderer so neither the island boss nor vanilla dragons change.
        var companionContext = new EntityRendererProvider.Context(context.getEntityRenderDispatcher(),
                context.getItemRenderer(), context.getBlockRenderDispatcher(), context.getItemInHandRenderer(),
                context.getResourceManager(), context.getModelSet(), context.getFont()) {
            @Override public ModelPart bakeLayer(ModelLayerLocation layer) {
                return ModelLayers.ENDER_DRAGON.equals(layer) ? root : context.bakeLayer(layer);
            }
        };
        renderer = new DraconicGuardianRenderer(companionContext) {
            @Override public ResourceLocation getTextureLocation(DraconicGuardianEntity entity) { return SKIN; }
        };
    }

    @Override public ResourceLocation getTextureLocation(EntityChaosGuardian guardian) {
        return SKIN;
    }

    @Override public boolean shouldRender(EntityChaosGuardian guardian, Frustum view, double x, double y, double z) {
        return guardian.isCharging() || guardian.beamOwnerId() >= 0 || super.shouldRender(guardian, view, x, y, z);
    }

    @Override public void render(EntityChaosGuardian guardian, float yaw, float partial, PoseStack pose,
                                 MultiBufferSource buffers, int light) {
        if (guardian.isInvisible()) return;
        DraconicGuardianBody body = (DraconicGuardianBody) guardian.body();
        float pulse = Mth.lerp(partial, body.oFlapTime, body.flapTime) * Mth.TWO_PI;
        GuardianMesh.animate(root, guardian.phase(), guardian.phaseTicks() + partial, guardian.chargeTicks(), pulse);
        renderer.render(body, yaw + 180, partial, pose, type -> {
            // The stock eye mask is laid out for a different head. Illuminate the crystal
            // details in the guardian skin itself, preserving its cutouts on every pass.
            if (type == STOCK_EYES) return GuardianMesh.glow(buffers, SKIN, guardian.isCharging());
            if (type == STOCK_DECAY) return buffers.getBuffer(RenderType.dragonExplosionAlpha(SKIN));
            return buffers.getBuffer(type);
        }, light);
        if (guardian.isAlive() && !guardian.isCharging() && !guardian.crystalBroken() && guardian.beamOwnerId() >= 0
                && guardian.level().getEntity(guardian.beamOwnerId()) instanceof Player owner && guardian.isOwner(owner)) {
            Vec3 beam = owner.getPosition(partial).add(0, owner.getBbHeight() + 1.7 - 2, 0)
                    .subtract(guardian.getPosition(partial));
            GuardianMesh.recoveryBeam(root, new Vec3(0, 2, 0), beam, guardian.tickCount + partial, pose,
                    buffers.getBuffer(RenderType.entityCutoutNoCull(SKIN)));
        }
        super.render(guardian, yaw, partial, pose, buffers, light);
    }

    private static final class Crystal extends EntityRenderer<GuardianShieldCrystal> {
        private final GuardianCrystalRenderer renderer;
        private WeakReference<GuardianCrystalEntity> model = new WeakReference<>(null);

        Crystal(EntityRendererProvider.Context context) {
            super(context);
            renderer = new GuardianCrystalRenderer(context);
        }

        private GuardianCrystalEntity model(GuardianShieldCrystal crystal) {
            GuardianCrystalEntity view = model.get();
            if (view == null || view.level() != crystal.level()) {
                view = new GuardianCrystalEntity(DEContent.ENTITY_GUARDIAN_CRYSTAL.get(), crystal.level());
                view.setShowBottom(false);
                view.setShieldPower(Math.max(20, DEConfig.guardianCrystalShield));
                model = new WeakReference<>(view);
            }
            view.time = crystal.tickCount;
            view.setPos(crystal.position());
            return view;
        }

        @Override public ResourceLocation getTextureLocation(GuardianShieldCrystal crystal) {
            return GuardianCrystalSkin.TEXTURE;
        }

        @Override public void render(GuardianShieldCrystal crystal, float yaw, float partial, PoseStack pose,
                                     MultiBufferSource buffers, int light) {
            GuardianCrystalEntity view = model(crystal);
            // DE requests a cached base layer directly. Redirect only that pass, preserving its shield shader.
            RenderType base = RenderType.entityCutoutNoCull(renderer.getTextureLocation(view));
            RenderType skin = RenderType.entityCutoutNoCull(getTextureLocation(crystal));
            renderer.render(view, yaw, partial, pose, type -> type == base
                    ? new GuardianCrystalSkin(buffers.getBuffer(skin)) : buffers.getBuffer(type), light);
        }
    }
}
