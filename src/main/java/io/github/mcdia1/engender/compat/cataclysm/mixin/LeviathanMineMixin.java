package io.github.mcdia1.engender.compat.cataclysm.mixin;

import io.github.mcdia1.engender.compat.cataclysm.LeviathanCompat;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Pseudo
@Mixin(targets = "com.github.L_Ender.cataclysm.entity.AnimationMonster.BossMonsters.The_Leviathan.Abyss_Mine_Entity", remap = false)
abstract class LeviathanMineMixin {
    @Inject(method = "explode", at = @At("HEAD"), cancellable = true, require = 1)
    private void engender$checkTrigger(LivingEntity target, CallbackInfo ci) {
        if (LeviathanCompat.protectedFrom((Entity) (Object) this, target)) ci.cancel();
    }

    @Inject(method = "<init>(Lnet/minecraft/world/level/Level;DDDFILnet/minecraft/world/entity/LivingEntity;)V", at = @At("RETURN"))
    private void engender$rememberCaster(Level level, double x, double y, double z,
                                         float angle, int delay, LivingEntity caster, CallbackInfo ci) {
        LeviathanCompat.inherit(caster, (Entity) (Object) this);
    }
}
