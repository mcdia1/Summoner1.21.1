package io.github.mcdia1.engender.compat.draconicevolution;

import com.brandon3055.draconicevolution.DEConfig;
import com.brandon3055.draconicevolution.entity.guardian.DraconicGuardianEntity;
import com.brandon3055.draconicevolution.entity.guardian.control.PhaseType;
import com.brandon3055.draconicevolution.items.equipment.IModularArmor;
import com.brandon3055.draconicevolution.items.equipment.IModularItem;
import io.github.mcdia1.engender.entity.tier6.GuardianPhase;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.common.NeoForge;

final class DraconicIntegration {
    private DraconicIntegration() {}

    static void register(IEventBus modBus) {
        modBus.addListener(DraconicEnergyInput::register);
        NeoForge.EVENT_BUS.addListener(DraconicEquipment::afterMelee);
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
