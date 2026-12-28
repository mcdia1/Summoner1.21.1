package io.github.mcdia1.engender.compat.draconicevolution.mixin;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.gen.Invoker;

@Pseudo
@Mixin(targets = "com.brandon3055.draconicevolution.entity.guardian.control.GroundEffectPhase", remap = false)
public interface DraconicBarrageAccess {
    @Invoker("updateRandomFire")
    void engender$randomFire();
}
