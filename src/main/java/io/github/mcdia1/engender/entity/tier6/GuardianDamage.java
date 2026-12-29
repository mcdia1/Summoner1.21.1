package io.github.mcdia1.engender.entity.tier6;

import io.github.mcdia1.engender.EngenderMod;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageType;
import net.minecraft.world.entity.Entity;

/** Separate types keep the companion's armour rules off wild guardians and Darkness. */
public final class GuardianDamage {
    private static final ResourceKey<DamageType> FIREBALL = key("guardian_fireball");
    private static final ResourceKey<DamageType> VOID = key("guardian_void");

    private GuardianDamage() {}

    private static ResourceKey<DamageType> key(String path) {
        return ResourceKey.create(Registries.DAMAGE_TYPE, ResourceLocation.fromNamespaceAndPath(EngenderMod.MOD_ID, path));
    }

    public static DamageSource ranged(EntityChaosGuardian caster, Entity direct, boolean charged) {
        var types = caster.registryAccess().registryOrThrow(Registries.DAMAGE_TYPE);
        return new DamageSource(types.getHolderOrThrow(charged ? VOID : FIREBALL), direct, caster);
    }

    public static boolean isVoid(DamageSource source) {
        return source.is(VOID) && source.getEntity() instanceof EntityChaosGuardian;
    }
}
