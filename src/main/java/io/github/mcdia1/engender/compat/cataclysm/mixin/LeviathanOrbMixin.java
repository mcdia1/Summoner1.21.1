package io.github.mcdia1.engender.compat.cataclysm.mixin;

import io.github.mcdia1.engender.compat.cataclysm.LeviathanCompat;
import java.util.UUID;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.Explosion;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.EntityHitResult;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.Redirect;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Pseudo
@Mixin(targets = "com.github.L_Ender.cataclysm.entity.AnimationMonster.BossMonsters.The_Leviathan.Abyss_Orb_Entity", remap = false)
abstract class LeviathanOrbMixin {
    @Shadow private Entity finalTarget;
    @Shadow private UUID targetId;

    // The third tracking check follows the server's UUID lookup, just before steering.
    @Inject(method = "tick", require = 1, at = @At(value = "INVOKE", ordinal = 2,
            target = "Lcom/github/L_Ender/cataclysm/entity/AnimationMonster/BossMonsters/The_Leviathan/Abyss_Orb_Entity;getTracking()Z"))
    private void engender$dropProtectedTarget(CallbackInfo ci) {
        if (finalTarget != null && LeviathanCompat.protectedFrom((Entity) (Object) this, finalTarget)) {
            finalTarget = null;
            targetId = null;
        }
    }

    @Inject(method = "canHitEntity", at = @At("RETURN"), cancellable = true, require = 1)
    private void engender$filterCollision(Entity target, CallbackInfoReturnable<Boolean> cir) {
        if (cir.getReturnValueZ() && LeviathanCompat.protectedFrom((Entity) (Object) this, target)) {
            cir.setReturnValue(false);
        }
    }

    @Inject(method = "onHitEntity", at = @At("HEAD"), cancellable = true, require = 1)
    private void engender$checkImpact(EntityHitResult hit, CallbackInfo ci) {
        if (LeviathanCompat.protectedFrom((Entity) (Object) this, hit.getEntity())) ci.cancel();
    }

    @Redirect(method = {"tick", "onHitEntity", "onHitBlock"}, require = 4, at = @At(value = "INVOKE",
            target = "Lnet/minecraft/world/level/Level;explode(Lnet/minecraft/world/entity/Entity;DDDFZLnet/minecraft/world/level/Level$ExplosionInteraction;)Lnet/minecraft/world/level/Explosion;"))
    private Explosion engender$explode(Level level, Entity owner, double x, double y, double z,
                                       float power, boolean fire, Level.ExplosionInteraction mode) {
        return LeviathanCompat.explode((Entity) (Object) this, level, owner, x, y, z, power, fire, mode);
    }
}
