package io.github.mcdia1.engender.compat.draconicevolution.mixin;

import com.llamalad7.mixinextras.injector.v2.WrapWithCondition;
import io.github.mcdia1.engender.entity.tier6.GuardianBody;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.Level;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyVariable;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Only the untracked body uses the companion's crystal, damage and terrain policies. */
@Pseudo
@Mixin(targets = "com.brandon3055.draconicevolution.entity.guardian.DraconicGuardianEntity", remap = false)
abstract class DraconicBodyMixin {
    @Shadow private int hitCoolDown;

    // Only aiStep runs on the untracked body. DE normally counts down in tick() after aiStep.
    @Inject(method = "aiStep", at = @At("RETURN"))
    private void engender$advanceHitCooldown(CallbackInfo ci) {
        if ((Object) this instanceof GuardianBody && hitCoolDown > 0) hitCoolDown--;
    }

    // DE plays its island sound even on blocked hits. The host plays its own sound on shield loss.
    @WrapWithCondition(method = "attackEntityPartFrom", at = @At(value = "INVOKE",
            target = "Lcom/brandon3055/brandonscore/network/BCoreNetwork;sendSound(Lnet/minecraft/world/level/Level;Lnet/minecraft/core/BlockPos;Lnet/minecraft/sounds/SoundEvent;Lnet/minecraft/sounds/SoundSource;FFZ)V"))
    private boolean engender$islandSound(Level level, BlockPos pos, SoundEvent sound, SoundSource category,
                                         float volume, float pitch, boolean distanceDelay) {
        return !((Object) this instanceof GuardianBody);
    }

    @ModifyVariable(method = {"collideWithEntities", "attackEntitiesInList"}, at = @At("HEAD"),
            argsOnly = true, require = 2)
    private List<Entity> engender$enemies(List<Entity> nearby) {
        // The companion resolves its own head hit once, only while charging. Legacy wings do no damage.
        return (Object) this instanceof GuardianBody ? List.of() : nearby;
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
