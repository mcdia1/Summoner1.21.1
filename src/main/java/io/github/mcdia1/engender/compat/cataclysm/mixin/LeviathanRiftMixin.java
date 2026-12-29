package io.github.mcdia1.engender.compat.cataclysm.mixin;

import io.github.mcdia1.engender.compat.cataclysm.LeviathanCompat;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Explosion;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.Redirect;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Pseudo
@Mixin(targets = "com.github.L_Ender.cataclysm.entity.AnimationMonster.BossMonsters.The_Leviathan.Dimensional_Rift_Entity", remap = false)
abstract class LeviathanRiftMixin {
    @Redirect(method = "tick", require = 2, at = @At(value = "INVOKE",
            target = "Lnet/minecraft/world/entity/Entity;setDeltaMovement(Lnet/minecraft/world/phys/Vec3;)V"))
    private void engender$checkPull(Entity target, Vec3 velocity) {
        if (!LeviathanCompat.blockPull((Entity) (Object) this, target)) target.setDeltaMovement(velocity);
    }

    @Inject(method = "damage", at = @At("HEAD"), cancellable = true, require = 1)
    private void engender$checkContact(LivingEntity target, CallbackInfo ci) {
        if (LeviathanCompat.protectedFrom((Entity) (Object) this, target)) ci.cancel();
    }

    @Inject(method = "<init>(Lnet/minecraft/world/level/Level;DDDLnet/minecraft/world/entity/LivingEntity;)V", at = @At("RETURN"))
    private void engender$rememberCaster(Level level, double x, double y, double z, LivingEntity caster, CallbackInfo ci) {
        LeviathanCompat.inherit(caster, (Entity) (Object) this);
    }

    @Inject(method = "tick", at = @At("HEAD"))
    private void engender$syncPull(CallbackInfo ci) {
        LeviathanCompat.updatePull((Entity) (Object) this);
    }

    @Redirect(method = {"tick"}, require = 1, at = @At(value = "INVOKE",
            target = "Lnet/minecraft/world/level/Level;explode(Lnet/minecraft/world/entity/Entity;DDDFZLnet/minecraft/world/level/Level$ExplosionInteraction;)Lnet/minecraft/world/level/Explosion;"))
    private Explosion engender$explode(Level level, Entity owner, double x, double y, double z,
                                       float power, boolean fire, Level.ExplosionInteraction mode) {
        return LeviathanCompat.explode((Entity) (Object) this, level, owner, x, y, z, power, fire, mode);
    }
}
