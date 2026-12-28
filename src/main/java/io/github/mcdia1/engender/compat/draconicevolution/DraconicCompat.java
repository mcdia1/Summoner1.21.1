package io.github.mcdia1.engender.compat.draconicevolution;

import io.github.mcdia1.engender.entity.base.EntityFriendlyCreature;
import io.github.mcdia1.engender.entity.tier3.EntitySkeleton;
import io.github.mcdia1.engender.entity.tier6.EntityChaosGuardian;
import io.github.mcdia1.engender.entity.tier6.GuardianBody;
import io.github.mcdia1.engender.entity.tier6.GuardianPhase;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerBossEvent;
import net.minecraft.util.RandomSource;
import net.minecraft.world.BossEvent;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.ModList;

/** The optional implementation is resolved only after FML has found the dependency. */
public final class DraconicCompat {
    public static final String ID = "draconicevolution";
    private static boolean loaded;

    private DraconicCompat() {}

    public static void initialize(IEventBus modBus) {
        loaded = ModList.get().isLoaded(ID);
        if (loaded) DraconicIntegration.register(modBus);
    }

    public static boolean loaded() {
        return loaded;
    }

    public static GuardianBody body(EntityChaosGuardian guardian) {
        return loaded ? DraconicIntegration.body(guardian) : null;
    }

    public static ServerBossEvent bossBar(Component name) {
        return loaded ? DraconicIntegration.bossBar(name)
                : new ServerBossEvent(name, BossEvent.BossBarColor.PURPLE, BossEvent.BossBarOverlay.PROGRESS);
    }

    public static void syncBar(ServerBossEvent bar, EntityChaosGuardian guardian, boolean crystal) {
        if (loaded) DraconicIntegration.syncBar(bar, guardian, crystal);
    }

    public static boolean chaoticWeapon(DamageSource source) {
        return loaded && DraconicIntegration.chaoticWeapon(source);
    }

    public static DamageSource strike(EntityChaosGuardian guardian, Entity projectile, boolean laser) {
        if (loaded) return DraconicIntegration.strike(guardian, projectile, laser);
        return projectile == null && !laser ? guardian.damageSources().mobAttack(guardian)
                : guardian.damageSources().indirectMagic(projectile == null ? guardian : projectile, guardian);
    }

    public static float impact(LivingEntity victim, DamageSource source, float base, boolean laser) {
        return loaded ? DraconicIntegration.impact(victim, source, base, laser) : base;
    }

    public static void beam(EntityChaosGuardian guardian, Vec3 end, float power) {
        if (loaded) DraconicIntegration.beam(guardian, end, power);
    }

    public static boolean isDraconicEntity(LivingEntity target) {
        return loaded && ID.equals(BuiltInRegistries.ENTITY_TYPE.getKey(target.getType()).getNamespace());
    }

    public static boolean canAssistAgainst(LivingEntity target) {
        return !loaded || DraconicIntegration.canAssistAgainst(target);
    }

    public static float hostileShield(LivingEntity target) {
        return loaded ? DraconicIntegration.hostileShield(target) : 0;
    }

    public static GuardianPhase normalAttack(RandomSource random) {
        return loaded ? DraconicIntegration.normalAttack(random) : GuardianPhase.fallback(random.nextInt(480));
    }

    public static int guardianShieldCapacity() {
        return loaded ? DraconicIntegration.guardianShieldCapacity() : 16000;
    }

    public static boolean protectedEquipment(LivingEntity target) {
        return loaded && DraconicIntegration.protectedEquipment(target);
    }

    public static InteractionResult interact(EntityFriendlyCreature mob, Player player, InteractionHand hand) {
        return loaded ? DraconicEquipment.interact(mob, player, hand) : InteractionResult.PASS;
    }

    public static boolean equipped(EntityFriendlyCreature mob, EquipmentSlot slot) {
        return loaded && DraconicEquipment.equipped(mob, slot);
    }

    public static boolean canShoot(EntitySkeleton skeleton) {
        return loaded && DraconicEquipment.canShoot(skeleton);
    }

    public static float fireBow(EntitySkeleton skeleton) {
        return loaded ? DraconicEquipment.fireBow(skeleton) : 0;
    }
}
