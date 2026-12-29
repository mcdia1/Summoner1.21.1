package io.github.mcdia1.engender.compat.cataclysm.mixin;

import io.github.mcdia1.engender.compat.cataclysm.LeviathanCompat;
import java.util.UUID;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.Redirect;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Pseudo
@Mixin(targets = "com.github.L_Ender.cataclysm.entity.AnimationMonster.BossMonsters.The_Leviathan.The_Leviathan_Tongue_Entity", remap = false)
abstract class LeviathanTongueMixin {
    @Inject(method = "tick", at = @At("HEAD"), require = 1)
    private void engender$releaseAllies(CallbackInfo ci) {
        Entity tongue = (Entity) (Object) this;
        if (tongue.level().isClientSide) return;
        for (Entity passenger : tongue.getPassengers()) {
            if (LeviathanCompat.protectedFrom(tongue, passenger)) passenger.stopRiding();
        }
    }

    @Inject(method = "getTarget", at = @At("RETURN"), cancellable = true, require = 1)
    private void engender$checkTarget(CallbackInfoReturnable<Entity> cir) {
        Entity target = cir.getReturnValue();
        if (target != null && LeviathanCompat.protectedFrom((Entity) (Object) this, target)) cir.setReturnValue(null);
    }

    @Inject(method = "hurtEntity", at = @At("HEAD"), cancellable = true, require = 1)
    private void engender$checkBite(LivingEntity holder, Entity target, CallbackInfo ci) {
        if (LeviathanCompat.protectedFrom((Entity) (Object) this, target)) ci.cancel();
    }

    @Redirect(method = "hurtEntity", require = 1, at = @At(value = "INVOKE",
            target = "Lnet/minecraft/world/entity/Entity;startRiding(Lnet/minecraft/world/entity/Entity;)Z"))
    private boolean engender$checkGrab(Entity target, Entity tongue) {
        return !LeviathanCompat.protectedFrom(tongue, target) && target.startRiding(tongue);
    }

    @Inject(method = "setControllerUUID", at = @At("RETURN"))
    private void engender$controller(UUID id, CallbackInfo ci) {
        Entity tongue = (Entity) (Object) this;
        if (id != null && tongue.level() instanceof ServerLevel level) {
            LeviathanCompat.inherit(level.getEntity(id), tongue);
        }
    }
}
