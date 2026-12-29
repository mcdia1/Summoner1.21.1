package io.github.mcdia1.engender.compat.cataclysm.mixin;

import io.github.mcdia1.engender.compat.cataclysm.LeviathanCompat;
import io.github.mcdia1.engender.compat.cataclysm.LeviathanHooks;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyArg;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Pseudo
@Mixin(targets = "com.github.L_Ender.cataclysm.entity.AnimationMonster.BossMonsters.The_Leviathan.The_Leviathan_Entity", remap = false)
abstract class LeviathanBodyMixin implements LeviathanHooks {
    // The original bite, both tentacle attacks, charge, tail and darkness loops all
    // test this per victim before damage, shield breaking, impulses or mounting.
    @Inject(method = "isAlliedTo(Lnet/minecraft/world/entity/Entity;)Z", at = @At("RETURN"), cancellable = true)
    private void engender$includeSummonerAllies(Entity candidate, CallbackInfoReturnable<Boolean> cir) {
        if (!cir.getReturnValueZ() && LeviathanCompat.protectedFrom((Entity) (Object) this, candidate)) {
            cir.setReturnValue(true);
        }
    }

    // Before super.tick() advances the goal selectors, invalidate stale locks and
    // use the same release path as the end of the original tentacle hold.
    @Inject(method = "tick()V", at = @At("HEAD"))
    private void engender$recheckTargets(CallbackInfo ci) {
        Mob boss = (Mob) (Object) this;
        if (!LeviathanCompat.bound(boss)) return;

        LivingEntity target = boss.getTarget();
        if (target != null && !LeviathanCompat.enemy(boss, target)) {
            boss.setTarget(null);
        }
        for (Entity passenger : boss.getPassengers()) {
            if (boss.isAlliedTo(passenger)) passenger.stopRiding();
        }
    }

    @ModifyArg(method = {"shootAbyssOrb", "createPortal2"}, require = 3, at = @At(value = "INVOKE",
            target = "Lnet/minecraft/world/level/Level;addFreshEntity(Lnet/minecraft/world/entity/Entity;)Z"))
    private Entity engender$inheritSource(Entity child) {
        return LeviathanCompat.inherit((Entity) (Object) this, child);
    }
}
