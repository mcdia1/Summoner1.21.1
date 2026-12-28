package io.github.mcdia1.engender.compat.draconicevolution;

import com.brandon3055.draconicevolution.items.equipment.IModularArmor;
import com.brandon3055.draconicevolution.items.equipment.IModularItem;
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

    static boolean protectedEquipment(LivingEntity target) {
        // getArmor also checks DE's optional equipment manager. Never open/tick a second module host.
        if (!IModularArmor.getArmor(target).isEmpty()) return true;
        for (ItemStack stack : target.getAllSlots()) {
            if (stack.getItem() instanceof IModularItem) return true;
        }
        return false;
    }
}
