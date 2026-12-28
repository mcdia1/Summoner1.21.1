package io.github.mcdia1.engender.compat.draconicevolution.mixin;

import net.minecraft.world.phys.Vec3;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.gen.Accessor;

@Pseudo
@Mixin(targets = "com.brandon3055.draconicevolution.entity.guardian.GuardianProjectileEntity", remap = false)
public interface DraconicShotAccess {
    @Accessor("target")
    Vec3 engender$target();
}
