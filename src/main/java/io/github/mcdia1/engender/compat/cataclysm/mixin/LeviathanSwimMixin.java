package io.github.mcdia1.engender.compat.cataclysm.mixin;

import io.github.mcdia1.engender.compat.cataclysm.LeviathanCompat;
import io.github.mcdia1.engender.compat.cataclysm.LeviathanRiding;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.control.MoveControl;
import net.minecraft.world.entity.player.Player;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Pseudo
@Mixin(targets = "com.github.L_Ender.cataclysm.entity.AnimationMonster.BossMonsters.The_Leviathan.The_Leviathan_Entity$LeviathanMoveController", remap = false)
abstract class LeviathanSwimMixin extends MoveControl {
    private LeviathanSwimMixin(Mob mob) {
        super(mob);
    }

    // This first position check is inside the native in-water, NO_ANIMATION branch.
    // Keep server movement authority, the original travel physics and all attack motions.
    @Inject(method = "tick", at = @At(value = "INVOKE", ordinal = 0,
            target = "Lcom/github/L_Ender/cataclysm/entity/AnimationMonster/BossMonsters/The_Leviathan/The_Leviathan_Entity;getX()D"),
            cancellable = true)
    private void engender$steer(CallbackInfo ci) {
        if (!mob.isVehicle() || !LeviathanCompat.bound(mob)) return;
        for (var passenger : mob.getPassengers()) {
            if (passenger instanceof Player pilot && LeviathanCompat.isPilot(mob, pilot)
                    && LeviathanRiding.steer(mob, pilot)) {
                ci.cancel();
                return;
            }
        }
    }
}
