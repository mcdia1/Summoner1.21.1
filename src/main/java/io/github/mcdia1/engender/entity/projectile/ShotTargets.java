package io.github.mcdia1.engender.entity.projectile;

import io.github.mcdia1.engender.EngenderMod;
import io.github.mcdia1.engender.entity.base.EntityFriendlyCreature;
import io.github.mcdia1.engender.entity.tier2.EntityLlama;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.projectile.LlamaSpit;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.phys.EntityHitResult;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.common.Tags;
import net.neoforged.neoforge.entity.PartEntity;
import net.neoforged.neoforge.event.entity.ProjectileImpactEvent;

@EventBusSubscriber(modid = EngenderMod.MOD_ID)
public final class ShotTargets {
    private ShotTargets() {}

    static LivingEntity resolve(Entity hit) {
        Entity root = hit instanceof PartEntity<?> part ? part.getParent() : hit;
        return root instanceof LivingEntity living ? living : null;
    }

    static boolean eligible(Projectile shot, Entity hit) {
        LivingEntity target = resolve(hit);
        return shot.getOwner() instanceof EntityFriendlyCreature owner && owner.combatReady() && target != null
                && !owner.isOwner(target) && owner.validMeleeTarget(target);
    }

    static boolean expired(Projectile shot, int lifetime) {
        if (shot.level().isClientSide()) return false;
        if (shot.tickCount < lifetime && shot.getOwner() instanceof EntityFriendlyCreature owner
                && owner.isAlive() && owner.level() == shot.level()) return false;
        shot.discard();
        return true;
    }

    /** LlamaSpitOther has no old registry ID. Intercept only spit owned by a friendly llama. */
    @SubscribeEvent
    public static void impact(ProjectileImpactEvent event) {
        if (!(event.getProjectile() instanceof LlamaSpit spit) || !(spit.getOwner() instanceof EntityLlama llama)
                || !(event.getRayTraceResult() instanceof EntityHitResult hit)) return;
        event.setCanceled(true);
        if (spit.level().isClientSide() || spit.isRemoved() || !eligible(spit, hit.getEntity())) return;
        LivingEntity victim = resolve(hit.getEntity());
        spit.discard();
        if (victim.hurt(llama.damageSources().thrown(spit, llama), 1) && !victim.getType().is(Tags.EntityTypes.BOSSES)) {
            float angle = llama.getYHeadRot() * Mth.DEG_TO_RAD;
            victim.knockback(.75, Mth.sin(angle), -Mth.cos(angle));
        }
    }
}
