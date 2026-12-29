package io.github.mcdia1.engender.compat.cataclysm.mixin;

import io.github.mcdia1.engender.compat.cataclysm.LeviathanCompat;
import io.github.mcdia1.engender.compat.cataclysm.LeviathanHooks;
import java.util.function.Predicate;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.goal.target.NearestAttackableTargetGoal;
import net.minecraft.world.entity.player.Player;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Pseudo
@Mixin(targets = "com.github.L_Ender.cataclysm.entity.AI.EntityAINearestTarget3D", remap = false)
abstract class LeviathanTargetMixin extends NearestAttackableTargetGoal<LivingEntity> {
    private LeviathanTargetMixin(Mob owner) {
        super(owner, LivingEntity.class, false);
    }

    // Mob constructs goals before binding or NBT load. Defer ownership checks
    // until the native search evaluates each candidate, before distance ranking.
    @Inject(method = "<init>(Lnet/minecraft/world/entity/Mob;Ljava/lang/Class;ZZ)V", at = @At("RETURN"))
    private void engender$playerCandidates(Mob owner, Class<?> type, boolean sight, boolean reach, CallbackInfo ci) {
        if (owner instanceof LeviathanHooks && type == Player.class) {
            targetConditions.selector(candidate -> !LeviathanCompat.bound(owner) || LeviathanCompat.enemy(owner, candidate));
        }
    }

    @Inject(method = "<init>(Lnet/minecraft/world/entity/Mob;Ljava/lang/Class;IZZLjava/util/function/Predicate;)V",
            at = @At("RETURN"))
    private void engender$mobCandidates(Mob owner, Class<?> type, int chance, boolean sight, boolean reach,
                                        Predicate<LivingEntity> original, CallbackInfo ci) {
        if (owner instanceof LeviathanHooks && type == LivingEntity.class) {
            targetConditions.selector(candidate -> LeviathanCompat.bound(owner)
                    ? LeviathanCompat.enemy(owner, candidate)
                    : original == null || original.test(candidate));
        }
    }
}
