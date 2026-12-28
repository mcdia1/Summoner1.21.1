package io.github.mcdia1.engender.compat.draconicevolution;

import com.brandon3055.brandonscore.api.power.IOPStorage;
import com.brandon3055.brandonscore.capability.CapabilityOP;
import io.github.mcdia1.engender.block.FusionBlockEntity;
import io.github.mcdia1.engender.registry.EngenderBlocks;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.capabilities.RegisterCapabilitiesEvent;

record DraconicEnergyInput(FusionBlockEntity machine) implements IOPStorage {
    static void register(RegisterCapabilitiesEvent event) {
        event.registerBlockEntity(CapabilityOP.BLOCK, EngenderBlocks.MACHINE.get(),
                (machine, side) -> new DraconicEnergyInput(machine));
        // IOPStorage implements IEnergyStorage, delegating the int API to receiveOP.
        event.registerBlockEntity(Capabilities.EnergyStorage.BLOCK, EngenderBlocks.MACHINE.get(),
                (machine, side) -> new DraconicEnergyInput(machine));
    }

    @Override public boolean canReceive() { return machine.canAcceptPower(); }
    @Override public long getOPStored() { return machine.storedPower(); }
    @Override public long getMaxOPStored() { return FusionBlockEntity.POWER_CAPACITY; }
    @Override public long maxReceive() { return FusionBlockEntity.POWER_INPUT_LIMIT; }
    @Override public long receiveOP(long amount, boolean simulate) { return machine.receivePower(amount, simulate); }
    @Override public long modifyEnergyStored(long amount) { return receiveOP(amount, false); }
    @Override public boolean canExtract() { return false; }
    @Override public long maxExtract() { return 0; }
    @Override public long extractOP(long requested, boolean simulate) { return 0; }
}
