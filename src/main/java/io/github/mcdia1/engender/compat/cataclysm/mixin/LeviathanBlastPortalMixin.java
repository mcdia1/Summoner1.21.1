package io.github.mcdia1.engender.compat.cataclysm.mixin;

import io.github.mcdia1.engender.compat.cataclysm.LeviathanCompat;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyArg;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Pseudo
@Mixin(targets = "com.github.L_Ender.cataclysm.entity.AnimationMonster.BossMonsters.The_Leviathan.Abyss_Blast_Portal_Entity", remap = false)
abstract class LeviathanBlastPortalMixin {
    @Inject(method = "<init>(Lnet/minecraft/world/level/Level;DDDFIFFLnet/minecraft/world/entity/LivingEntity;)V", at = @At("RETURN"))
    private void engender$rememberCaster(Level level, double x, double y, double z, float angle, int delay,
                                         float damage, float hpDamage, LivingEntity caster, CallbackInfo ci) {
        LeviathanCompat.inherit(caster, (Entity) (Object) this);
    }

    @ModifyArg(method = {"tick"}, require = 2, at = @At(value = "INVOKE",
            target = "Lnet/minecraft/world/level/Level;addFreshEntity(Lnet/minecraft/world/entity/Entity;)Z"))
    private Entity engender$inheritSource(Entity child) {
        return LeviathanCompat.inherit((Entity) (Object) this, child);
    }
}
