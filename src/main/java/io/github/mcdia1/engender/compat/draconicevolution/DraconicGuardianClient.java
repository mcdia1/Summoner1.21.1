package io.github.mcdia1.engender.compat.draconicevolution;

import com.brandon3055.draconicevolution.DEConfig;
import com.brandon3055.draconicevolution.client.render.entity.DraconicGuardianRenderer;
import com.brandon3055.draconicevolution.client.render.entity.GuardianCrystalRenderer;
import com.brandon3055.draconicevolution.entity.GuardianCrystalEntity;
import com.brandon3055.draconicevolution.init.DEContent;
import com.mojang.blaze3d.vertex.PoseStack;
import io.github.mcdia1.engender.entity.tier6.EntityChaosGuardian;
import io.github.mcdia1.engender.entity.tier6.GuardianShieldCrystal;
import io.github.mcdia1.engender.registry.EngenderProjectiles;
import io.github.mcdia1.engender.registry.FriendlyEntities;
import java.lang.ref.WeakReference;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.culling.Frustum;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.client.event.EntityRenderersEvent;

/** Loaded only by the client renderer registration event when DE is installed. */
public final class DraconicGuardianClient extends EntityRenderer<EntityChaosGuardian> {
    private final DraconicGuardianRenderer renderer;

    public static void register(EntityRenderersEvent.RegisterRenderers event) {
        event.registerEntityRenderer(FriendlyEntities.CHAOS_GUARDIAN.get(), DraconicGuardianClient::new);
        event.registerEntityRenderer(EngenderProjectiles.GUARDIAN_CRYSTAL.get(), Crystal::new);
    }

    private DraconicGuardianClient(EntityRendererProvider.Context context) {
        super(context);
        shadowRadius = .5F;
        renderer = new DraconicGuardianRenderer(context);
    }

    @Override public ResourceLocation getTextureLocation(EntityChaosGuardian guardian) {
        return renderer.getTextureLocation((DraconicGuardianBody) guardian.body());
    }

    @Override public boolean shouldRender(EntityChaosGuardian guardian, Frustum view, double x, double y, double z) {
        return guardian.isCharging() || guardian.beamOwnerId() >= 0 || super.shouldRender(guardian, view, x, y, z);
    }

    @Override public void render(EntityChaosGuardian guardian, float yaw, float partial, PoseStack pose,
                                 MultiBufferSource buffers, int light) {
        if (guardian.isInvisible()) return;
        renderer.render((DraconicGuardianBody) guardian.body(), yaw + 180, partial, pose, buffers, light);
        if (guardian.isAlive() && !guardian.crystalBroken() && guardian.beamOwnerId() >= 0
                && guardian.level().getEntity(guardian.beamOwnerId()) instanceof Player owner && guardian.isOwner(owner)) {
            Vec3 beam = owner.getPosition(partial).add(0, owner.getBbHeight() + 1.7 - 2, 0)
                    .subtract(guardian.getPosition(partial));
            DraconicGuardianRenderer.renderBeam((float) beam.x, (float) beam.y, (float) beam.z, partial,
                    guardian.tickCount, pose, buffers, light);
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
            return renderer.getTextureLocation(model(crystal));
        }

        @Override public void render(GuardianShieldCrystal crystal, float yaw, float partial, PoseStack pose,
                                     MultiBufferSource buffers, int light) {
            renderer.render(model(crystal), yaw, partial, pose, buffers, light);
        }
    }
}
