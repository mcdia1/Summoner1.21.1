package io.github.mcdia1.engender.entity.cameos.darkness;

import io.github.mcdia1.engender.entity.tier6.EntityChaosGuardian;
import io.github.mcdia1.engender.compat.draconicevolution.DraconicCompat;
import io.github.mcdia1.engender.EngenderMod;
import io.github.mcdia1.engender.combat.EngenderCombat;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageType;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;

final class DarkDamage {
    private DarkDamage() {}

    static void hit(LivingEntity target, Entity direct, LivingEntity attacker, boolean erase,
                    float damage, float absolute, boolean reset) {
        if (!target.isAlive() || target.isSpectator() || target == attacker || attacker.isAlliedTo(target)) return;
        ResourceKey<DamageType> key = ResourceKey.create(Registries.DAMAGE_TYPE,
                ResourceLocation.fromNamespaceAndPath(EngenderMod.MOD_ID, erase ? "erasure" : "void"));
        DamageSource source = new DamageSource(target.registryAccess().registryOrThrow(Registries.DAMAGE_TYPE)
                .getHolderOrThrow(key), direct, attacker);
        // Island phases, both guardian shields and modular defences must see a normal hit.
        if (target instanceof EntityChaosGuardian || DraconicCompat.isDraconicEntity(target)
                || DraconicCompat.protectedEquipment(target)) {
            if (DraconicCompat.canAssistAgainst(target)) target.hurt(source, damage);
            return;
        }
        if (reset) target.invulnerableTime = 0;
        EngenderCombat.markRecentlyHit(target);
        target.setHealth(target.getHealth() - absolute);
        // A direct health debit may make hurt() return early without ever calling die().
        if (target.getHealth() <= 0) {
            if (!target.dead) target.die(source);
        } else target.hurt(source, damage);
    }
}
