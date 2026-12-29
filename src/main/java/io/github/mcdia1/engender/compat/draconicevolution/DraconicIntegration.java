package io.github.mcdia1.engender.compat.draconicevolution;

import codechicken.lib.vec.Vector3;
import com.brandon3055.brandonscore.api.TechLevel;
import com.brandon3055.draconicevolution.DEConfig;
import com.brandon3055.draconicevolution.api.capability.DECapabilities;
import com.brandon3055.draconicevolution.api.capability.ModuleHost;
import com.brandon3055.draconicevolution.api.modules.ModuleTypes;
import com.brandon3055.draconicevolution.api.modules.entities.ShieldControlEntity;
import com.brandon3055.draconicevolution.entity.guardian.DraconicGuardianEntity;
import com.brandon3055.draconicevolution.entity.guardian.control.PhaseType;
import com.brandon3055.draconicevolution.init.DEContent;
import com.brandon3055.draconicevolution.init.DEDamage;
import com.brandon3055.draconicevolution.items.equipment.IModularArmor;
import com.brandon3055.draconicevolution.items.equipment.IModularItem;
import com.brandon3055.draconicevolution.network.DraconicNetwork;
import com.brandon3055.draconicevolution.world.ShieldedServerBossInfo;
import io.github.mcdia1.engender.entity.tier6.EntityChaosGuardian;
import io.github.mcdia1.engender.entity.tier6.GuardianBody;
import io.github.mcdia1.engender.entity.tier6.GuardianPhase;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerBossEvent;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.util.RandomSource;
import net.minecraft.world.BossEvent;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageTypes;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.common.NeoForge;

final class DraconicIntegration {
    private DraconicIntegration() {}

    static void register(IEventBus modBus) {
        modBus.addListener(DraconicEnergyInput::register);
        NeoForge.EVENT_BUS.addListener(DraconicEquipment::afterMelee);
    }

    static GuardianBody body(EntityChaosGuardian guardian) {
        return new DraconicGuardianBody(guardian);
    }

    static ServerBossEvent bossBar(Component name) {
        return new ShieldedServerBossInfo(name, BossEvent.BossBarColor.RED, BossEvent.BossBarOverlay.PROGRESS);
    }

    static void syncBar(ServerBossEvent bar, EntityChaosGuardian guardian, boolean crystal) {
        if (bar instanceof ShieldedServerBossInfo info) {
            info.setShieldPower(guardian.shieldRatio());
            info.setColor(guardian.shieldPower() > 0 ? BossEvent.BossBarColor.PURPLE : BossEvent.BossBarColor.RED);
            info.setCrystals(crystal ? 1 : 0);
            info.setImmune(guardian.isCharging());
        }
    }

    static boolean chaoticWeapon(DamageSource source) {
        if (!(source.getEntity() instanceof LivingEntity) || source.is(DamageTypeTags.IS_EXPLOSION)
                || source.is(DamageTypeTags.IS_FIRE)) return false;
        // Only an actual melee swing may infer its tier from the hand. Never upgrade an arrow in flight.
        boolean swing = source.getDirectEntity() == source.getEntity() && source.is(DamageTypes.PLAYER_ATTACK);
        boolean arrow = source.is(DEDamage.CHAOTIC_ARROW) || source.is(DEDamage.CHAOTIC_ARROW_SPOOF);
        return (swing || arrow) && DEDamage.getDamageLevel(source) == TechLevel.CHAOTIC;
    }

    static DamageSource melee(EntityChaosGuardian guardian) {
        return DEDamage.guardian(guardian.level(), guardian);
    }

    static boolean chaoticArmor(LivingEntity victim) {
        // DE 3.1.4 uses one modular chestpiece, including its equipment manager slots.
        return IModularArmor.getArmor(victim).is(DEContent.CHESTPIECE_CHAOTIC.get());
    }

    static void beam(EntityChaosGuardian guardian, Vec3 end, float power) {
        DraconicNetwork.sendGuardianBeam(guardian.level(), new Vector3(guardian.muzzle()), new Vector3(end), power);
    }

    static float fireballImpact(LivingEntity victim, DamageSource source, float base) {
        ItemStack armor = IModularArmor.getArmor(victim);
        if (armor.isEmpty()) return base;
        try (ModuleHost host = DECapabilities.getHost(armor)) {
            if (host == null) return base;
            var shield = host.getEntitiesByType(ModuleTypes.SHIELD_CONTROLLER)
                    .map(ShieldControlEntity.class::cast).findFirst().orElse(null);
            if (shield == null || !shield.isShieldEnabled()) return base;
            // Let DE's own shield handler consume the damage. A glance costs less than a direct hit.
            return GuardianPhase.fireballImpact(base, shield.getShieldPoints(), shield.getShieldCapacity(),
                    source.is(DamageTypeTags.BYPASSES_ARMOR));
        }
    }

    static GuardianPhase normalAttack(RandomSource random) {
        // Read the installed normal pool, but never enter a phase that targets players or owns an island.
        PhaseType<?> type = PhaseType.NORMAL_WEIGHTED.getRandomValue(random).orElse(PhaseType.BOMBARD_PLAYER);
        if (type == PhaseType.CHARGE_PLAYER) return GuardianPhase.CHARGE_PLAYER;
        if (type == PhaseType.LASER_BEAM) return GuardianPhase.LASER_BEAM;
        if (type == PhaseType.GROUND_EFFECTS) return GuardianPhase.GROUND_EFFECTS;
        if (type == PhaseType.ARIAL_BOMBARD) return GuardianPhase.ARIAL_BOMBARD;
        return GuardianPhase.BOMBARD_PLAYER;
    }

    static int guardianShieldCapacity() { return Math.max(0, DEConfig.guardianShield); }

    static float hostileShield(LivingEntity target) {
        return target instanceof DraconicGuardianEntity guardian ? guardian.getShieldPower() : 0;
    }

    static boolean canAssistAgainst(LivingEntity target) {
        if (!(target instanceof DraconicGuardianEntity guardian)) return true;
        var fight = guardian.getFightManager();
        var phase = guardian.getPhaseManager().getCurrentPhase();
        // DE owns all damage caps, crystals and the killing blow. Don't spend attacks on immunity.
        return (fight == null || fight.getNumAliveCrystals() == 0) && guardian.getShieldPower() > 0
                && phase.getType() != PhaseType.DYING && !phase.isInvulnerable();
    }

    static boolean protectedEquipment(LivingEntity target) {
        // getArmor also checks DE's optional equipment manager. Never open/tick a second module host.
        if (!IModularArmor.getArmor(target).isEmpty()) return true;
        for (ItemStack stack : target.getAllSlots()) {
            if (stack.getItem() instanceof IModularItem) return true;
        }
        return false;
    }
}
