package io.github.mcdia1.engender.compat.cataclysm.mixin;

import io.github.mcdia1.engender.compat.cataclysm.LeviathanCompat;
import io.github.mcdia1.engender.compat.cataclysm.LeviathanHooks;
import io.github.mcdia1.engender.compat.cataclysm.LeviathanRiding;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.phys.Vec3;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyArg;
import org.spongepowered.asm.mixin.injection.ModifyVariable;
import org.spongepowered.asm.mixin.injection.Redirect;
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
            if (LeviathanCompat.isPilot(boss, passenger)) {
                if (!passenger.isAlive() || passenger.isSpectator()) passenger.stopRiding();
            } else if (boss.isAlliedTo(passenger)) passenger.stopRiding();
        }
    }

    // Apply the rider's axes after native look control and before travel rotates local input.
    @ModifyVariable(method = "travel(Lnet/minecraft/world/phys/Vec3;)V", at = @At("HEAD"), argsOnly = true)
    private Vec3 engender$pilotInput(Vec3 input) {
        return LeviathanRiding.steer((Mob) (Object) this, input);
    }

    // Cataclysm normally puts every passenger in the jaws and releases them on
    // animation tick 169. Only the owner rides on the back, even mid-grab.
    @Inject(method = "positionRider", at = @At("HEAD"), cancellable = true)
    private void engender$seat(Entity passenger, Entity.MoveFunction move, CallbackInfo ci) {
        Entity boss = (Entity) (Object) this;
        if (!LeviathanCompat.isPilot(boss, passenger) || !boss.hasPassenger(passenger)) return;
        move.accept(passenger, boss.getX(), boss.getBoundingBox().maxY, boss.getZ());
        ci.cancel();
    }

    @Redirect(method = "tick", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/world/entity/Entity;isShiftKeyDown()Z"))
    private boolean engender$allowDismount(Entity passenger) {
        return !LeviathanCompat.isPilot((Entity) (Object) this, passenger) && passenger.isShiftKeyDown();
    }

    @ModifyArg(method = {"shootAbyssOrb", "createPortal2"}, require = 3, at = @At(value = "INVOKE",
            target = "Lnet/minecraft/world/level/Level;addFreshEntity(Lnet/minecraft/world/entity/Entity;)Z"))
    private Entity engender$inheritSource(Entity child) {
        return LeviathanCompat.inherit((Entity) (Object) this, child);
    }
}
