package io.github.mcdia1.engender.compat.cataclysm.mixin;

import io.github.mcdia1.engender.compat.cataclysm.LeviathanCompat;
import net.minecraft.world.entity.Entity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyArg;
import org.spongepowered.asm.mixin.injection.Redirect;

@Pseudo
@Mixin(targets = "com.github.L_Ender.cataclysm.entity.AnimationMonster.BossMonsters.The_Leviathan.Abyss_Portal_Entity", remap = false)
abstract class LeviathanPortalMixin {
    // Skip the whole transfer (including cooldown) while preserving the caster's own travel.
    @Redirect(method = "tick", require = 1, at = @At(value = "INVOKE",
            target = "Lnet/minecraft/world/entity/Entity;isOnPortalCooldown()Z"))
    private boolean engender$skipTransfer(Entity target) {
        Entity portal = (Entity) (Object) this;
        return target.isOnPortalCooldown()
                || (!LeviathanCompat.isCaster(portal, target) && LeviathanCompat.protectedFrom(portal, target));
    }

    @ModifyArg(method = {"createAndSetSister"}, require = 1, at = @At(value = "INVOKE",
            target = "Lnet/minecraft/world/level/Level;addFreshEntity(Lnet/minecraft/world/entity/Entity;)Z"))
    private Entity engender$inheritSource(Entity child) {
        return LeviathanCompat.inherit((Entity) (Object) this, child);
    }
}
