package io.github.mcdia1.engender.compat.cataclysm.mixin;

import io.github.mcdia1.engender.compat.cataclysm.LeviathanCompat;
import io.github.mcdia1.engender.compat.cataclysm.LeviathanHooks;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.entity.ai.goal.target.HurtByTargetGoal;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Pseudo
@Mixin(targets = "com.github.L_Ender.cataclysm.entity.AI.HurtByNearestTargetGoal", remap = false)
abstract class LeviathanRetaliationMixin extends HurtByTargetGoal {
    private LeviathanRetaliationMixin(PathfinderMob owner) {
        super(owner);
    }

    @Inject(method = "canUse()Z", at = @At("HEAD"), cancellable = true)
    private void engender$checkAttacker(CallbackInfoReturnable<Boolean> cir) {
        if (!(mob instanceof LeviathanHooks) || !LeviathanCompat.bound(mob)) return;
        // Vanilla records the causing living entity here, including projectile owners.
        LivingEntity attacker = mob.getLastHurtByMob();
        if (attacker != null && !LeviathanCompat.enemy(mob, attacker)) cir.setReturnValue(false);
    }

    @Inject(method = "canContinueToUse()Z", at = @At("HEAD"), cancellable = true)
    private void engender$checkRetaliationLock(CallbackInfoReturnable<Boolean> cir) {
        if (!(mob instanceof LeviathanHooks) || !LeviathanCompat.bound(mob)) return;
        // TargetGoal can restore its cached attacker even after the mob's lock was cleared.
        LivingEntity target = mob.getTarget();
        if (target == null) target = targetMob;
        if (target != null && !LeviathanCompat.enemy(mob, target)) {
            cir.setReturnValue(false);
        }
    }
}
