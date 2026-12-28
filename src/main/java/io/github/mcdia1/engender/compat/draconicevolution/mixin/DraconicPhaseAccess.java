package io.github.mcdia1.engender.compat.draconicevolution.mixin;

import com.brandon3055.draconicevolution.entity.guardian.control.IPhase;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.gen.Accessor;

@Pseudo
@Mixin(targets = "com.brandon3055.draconicevolution.entity.guardian.control.PhaseManager", remap = false)
public interface DraconicPhaseAccess {
    @Accessor("phase")
    void engender$setPhase(IPhase phase);
}
