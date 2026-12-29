package io.github.mcdia1.engender.compat.cataclysm.mixin;

import io.github.mcdia1.engender.compat.cataclysm.LeviathanCompat;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.Redirect;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Pseudo
@Mixin(targets = {
        "com.github.L_Ender.cataclysm.entity.AnimationMonster.BossMonsters.The_Leviathan.Abyss_Blast_Entity",
        "com.github.L_Ender.cataclysm.entity.AnimationMonster.BossMonsters.The_Leviathan.Portal_Abyss_Blast_Entity"
}, remap = false)
abstract class LeviathanBeamMixin {
    // Both beams make this check per hit, before damage and abyssal burn.
    @Redirect(method = "tick", require = 1, at = @At(value = "INVOKE",
            target = "Lnet/minecraft/world/entity/LivingEntity;isAlliedTo(Lnet/minecraft/world/entity/Entity;)Z"))
    private boolean engender$skipBeamHit(LivingEntity caster, Entity target) {
        return caster.isAlliedTo(target) || LeviathanCompat.protectedFrom((Entity) (Object) this, target);
    }

    @Inject(method = "<init>(Lnet/minecraft/world/entity/EntityType;Lnet/minecraft/world/level/Level;Lnet/minecraft/world/entity/LivingEntity;DDDFFIFFF)V", at = @At("RETURN"))
    private void engender$rememberCaster(EntityType<?> type, Level level, LivingEntity caster,
                                         double x, double y, double z, float yaw, float pitch,
                                         int duration, float direction, float damage, float hpDamage, CallbackInfo ci) {
        LeviathanCompat.inherit(caster, (Entity) (Object) this);
    }
}
