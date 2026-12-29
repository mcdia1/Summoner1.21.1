package io.github.mcdia1.engender.compat.draconicevolution.mixin;

import io.github.mcdia1.engender.entity.tier6.GuardianDamage;
import net.neoforged.neoforge.event.entity.living.LivingDamageEvent;
import net.neoforged.neoforge.event.entity.living.LivingIncomingDamageEvent;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** DE attempts module absorption at both stages. The chaotic chestpiece's
 * reduction was already applied once, without bypassing creative immunity. */
@Pseudo
@Mixin(targets = "com.brandon3055.draconicevolution.handlers.ModularArmorEventHandler", remap = false)
abstract class DraconicVoidMixin {
    @Inject(method = "onEntityAttacked", at = @At("HEAD"), cancellable = true)
    private static void engender$voidIncoming(LivingIncomingDamageEvent event, CallbackInfo ci) {
        if (GuardianDamage.isVoid(event.getSource())) ci.cancel();
    }

    @Inject(method = "onEntityDamaged", at = @At("HEAD"), cancellable = true)
    private static void engender$voidAfterArmor(LivingDamageEvent.Pre event, CallbackInfo ci) {
        if (GuardianDamage.isVoid(event.getSource())) ci.cancel();
    }
}
