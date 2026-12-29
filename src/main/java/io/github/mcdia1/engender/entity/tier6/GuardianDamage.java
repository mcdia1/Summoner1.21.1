package io.github.mcdia1.engender.entity.tier6;

import io.github.mcdia1.engender.EngenderMod;
import io.github.mcdia1.engender.entity.projectile.ChaosBolt;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.tags.TagKey;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageType;
import net.minecraft.world.entity.Entity;

/** Separate types keep the companion's armour rules off wild guardians and Darkness. */
public final class GuardianDamage {
    private static final ResourceKey<DamageType> CHARGE = key("guardian_charge");
    private static final ResourceKey<DamageType> FIREBALL = key("guardian_fireball");
    private static final ResourceKey<DamageType> ENERGY = key("guardian_energy");
    private static final ResourceKey<DamageType> VOID = key("guardian_void");
    private static final ResourceKey<DamageType> MINI = key("guardian_mini_chaos");

    private GuardianDamage() {}

    private static ResourceKey<DamageType> key(String path) {
        return ResourceKey.create(Registries.DAMAGE_TYPE, ResourceLocation.fromNamespaceAndPath(EngenderMod.MOD_ID, path));
    }

    static float chargeAmount(boolean chaoticArmor) {
        return chaoticArmor ? 50F * .55F : 50F;
    }

    public static DamageSource charge(EntityChaosGuardian caster) {
        var types = caster.registryAccess().registryOrThrow(Registries.DAMAGE_TYPE);
        return new DamageSource(types.getHolderOrThrow(CHARGE), caster);
    }

    static ResourceKey<DamageType> projectileType(int type) {
        return switch (type) {
            case ChaosBolt.FIREBOMB, ChaosBolt.FIRE_CHASER -> FIREBALL;
            case ChaosBolt.ENERGY_CHASER -> ENERGY;
            case ChaosBolt.CHAOS_CHASER -> VOID;
            case ChaosBolt.MINI_CHAOS_CHASER -> MINI;
            default -> throw new IllegalArgumentException("No radius damage for guardian projectile " + type);
        };
    }

    public static DamageSource ranged(EntityChaosGuardian caster, Entity direct, int type) {
        var damage = caster.registryAccess().registryOrThrow(Registries.DAMAGE_TYPE).getHolderOrThrow(projectileType(type));
        if (type == ChaosBolt.MINI_CHAOS_CHASER) {
            // Vanilla includes #bypasses_armor in #bypasses_shield. Small fragments remain blockable.
            return new DamageSource(damage, direct, caster) {
                @Override public boolean is(TagKey<DamageType> tag) {
                    return !DamageTypeTags.BYPASSES_SHIELD.equals(tag) && super.is(tag);
                }
            };
        }
        return new DamageSource(damage, direct, caster);
    }

    public static boolean bypassesDefense(DamageSource source) {
        return source.getEntity() instanceof EntityChaosGuardian
                && (source.is(CHARGE) || source.is(FIREBALL) || source.is(ENERGY) || source.is(VOID));
    }

    public static boolean isGuardianAttack(DamageSource source) {
        return bypassesDefense(source) || source.getEntity() instanceof EntityChaosGuardian && source.is(MINI);
    }
}
