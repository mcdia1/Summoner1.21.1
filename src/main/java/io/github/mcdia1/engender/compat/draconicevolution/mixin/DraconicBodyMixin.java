package io.github.mcdia1.engender.compat.draconicevolution.mixin;

import io.github.mcdia1.engender.entity.tier6.GuardianBody;
import java.util.List;
import net.minecraft.world.entity.Entity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyArg;
import org.spongepowered.asm.mixin.injection.ModifyVariable;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Only the untracked body uses the companion's crystal, damage and terrain policies. */
@Pseudo
@Mixin(targets = "com.brandon3055.draconicevolution.entity.guardian.DraconicGuardianEntity", remap = false)
abstract class DraconicBodyMixin {
    @ModifyVariable(method = {"collideWithEntities", "attackEntitiesInList"}, at = @At("HEAD"),
            argsOnly = true, require = 2)
    private List<Entity> engender$enemies(List<Entity> nearby) {
        return (Object) this instanceof GuardianBody body ? body.enemies(nearby) : nearby;
    }

    @ModifyArg(method = {"collideWithEntities", "attackEntitiesInList"}, index = 1, require = 2,
            at = @At(value = "INVOKE", target = "Lcom/brandon3055/draconicevolution/init/DEDamage;guardian(Lnet/minecraft/world/level/Level;Lnet/minecraft/world/entity/Entity;)Lnet/minecraft/world/damagesource/DamageSource;"))
    private Entity engender$source(Entity source) {
        return source instanceof GuardianBody body ? body.host() : source;
    }

    @Inject(method = "updateDragonEnderCrystal", at = @At("HEAD"), cancellable = true)
    private void engender$skipHostileEffects(CallbackInfo ci) {
        if ((Object) this instanceof GuardianBody) ci.cancel();
    }

    @Inject(method = "destroyBlocksInAABB", at = @At("HEAD"), cancellable = true)
    private void engender$companionTerrain(CallbackInfoReturnable<Boolean> ci) {
        if ((Object) this instanceof GuardianBody) ci.setReturnValue(false);
    }
}
