package io.github.mcdia1.engender.compat.draconicevolution.mixin;

import io.github.mcdia1.engender.entity.tier6.GuardianBody;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.Level;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.Redirect;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Pseudo
@Mixin(targets = "com.brandon3055.draconicevolution.entity.guardian.control.CoverFirePhase", remap = false)
abstract class DraconicCoverMixin {
    @Redirect(method = "serverTick", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/world/level/Level;addFreshEntity(Lnet/minecraft/world/entity/Entity;)Z"))
    private boolean engender$cover(Level world, Entity shot) {
        if ((Object) this instanceof GuardianBody.FriendlyPattern pattern) return pattern.fire(shot);
        return world.addFreshEntity(shot);
    }

    @Inject(method = "updatePathing", at = @At("HEAD"), cancellable = true)
    private void engender$ownerPath(CallbackInfo ci) {
        if ((Object) this instanceof GuardianBody.FriendlyPattern) ci.cancel();
    }
}
