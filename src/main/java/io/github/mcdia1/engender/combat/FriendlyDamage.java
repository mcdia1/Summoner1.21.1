package io.github.mcdia1.engender.combat;

import io.github.mcdia1.engender.EngenderMod;
import io.github.mcdia1.engender.entity.base.EntityFriendlyCreature;
import io.github.mcdia1.engender.entity.tier1.EntityCow;
import io.github.mcdia1.engender.entity.tier6.EntityChaosGuardian;
import io.github.mcdia1.engender.entity.tier6.GuardianDamage;
import io.github.mcdia1.engender.registry.EngenderGameRules;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.damagesource.DamageTypes;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.ExperienceOrb;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.entity.monster.Vex;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.common.damagesource.DamageContainer;
import net.neoforged.neoforge.event.entity.living.LivingDamageEvent;
import net.neoforged.neoforge.event.entity.living.LivingIncomingDamageEvent;

@EventBusSubscriber(modid = EngenderMod.MOD_ID)
public final class FriendlyDamage {
    private FriendlyDamage() {}

    public static boolean friendlyFire(Entity entity) {
        return entity.level().getGameRules().getBoolean(EngenderGameRules.FRIENDLY_FIRE.key());
    }

    /** Only the summoning items use this rule. Eggs and death rewards have separate paths. */
    public static void awardSummonExperience(ServerLevel level, Vec3 position, int amount) {
        if (amount > 0 && !level.getGameRules().getBoolean(EngenderGameRules.DISABLE_EXP_ITEM_DROPS.key())) {
            ExperienceOrb.award(level, position, amount);
        }
    }

    @SubscribeEvent
    public static void incoming(LivingIncomingDamageEvent event) {
        LivingEntity victim = event.getEntity();
        if (victim.level().isClientSide()) return;
        Entity source = event.getSource().getEntity();
        if (!(source instanceof EntityFriendlyCreature) && !(victim instanceof EntityFriendlyCreature)) return;
        boolean training = victim instanceof EntityFriendlyCreature receiver && receiver.trainingWith(source);
        if (!training && source instanceof EntityFriendlyCreature attacker) {
            if (attacker.isAlliedTo(victim) && !friendlyFire(victim)) {
                event.setCanceled(true);
                return;
            }
            // EngenderEventHandler:322 deliberately targets the attacker. The nested source is a player.
            Player owner = attacker.getOwner();
            if (owner != null && attacker != victim && attacker.isAlive()
                    && !(attacker instanceof EntityChaosGuardian)) {
                EngenderCombat.markRecentlyHit(attacker);
                attacker.hurt(attacker.damageSources().playerAttack(owner), 1);
            }
        }
        if (!training && GuardianDamage.bypassesDefense(event.getSource())) {
            event.addReductionModifier(DamageContainer.Reduction.ABSORPTION, (container, reduction) -> 0F);
            return;
        }
        // Native guardian hits use the same incoming amount on all difficulties.
        if (!training && victim instanceof EntityChaosGuardian guardian && guardian.body() != null) return;
        float amount = event.getAmount();
        if (!training && source instanceof LivingEntity living && living.isBaby()) amount *= 2;
        if (victim instanceof EntityFriendlyCreature friendly) {
            if (friendly.isHero() && event.getSource().is(DamageTypes.FALL)) amount = Math.min(4, amount);
            amount = switch (victim.level().getDifficulty()) {
                case PEACEFUL -> training ? 0 : amount;
                case EASY -> training ? amount * 0.75F : Math.min(amount, amount / 2 + 1);
                case HARD -> amount * 1.5F;
                default -> amount;
            };
            if (source instanceof Vex) amount *= 0.33F;
            if (friendly.isHero() && source != null) amount *= source instanceof Enemy ? 1F / 3 : 0.75F;
            if (victim.getClass() == EntityCow.class && "Bessy".equals(victim.getName().getString())) {
                amount *= 0.01F;
            }
        }
        // Very large special attacks may overflow during baby/difficulty multipliers.
        if (amount == Float.POSITIVE_INFINITY) amount = Float.MAX_VALUE;
        if (amount != event.getAmount()) event.setAmount(amount);
    }

    // Charge exactly once on the parent, after alliance checks and cancellable protection handlers.
    @SubscribeEvent(priority = EventPriority.LOWEST)
    public static void guardianShield(LivingIncomingDamageEvent event) {
        if (!(event.getEntity() instanceof EntityChaosGuardian guardian) || guardian.level().isClientSide()
                || event.isCanceled() || guardian.trainingWith(event.getSource().getEntity())
                || event.getSource().is(DamageTypes.GENERIC_KILL)) return;
        // Resolve even armor-piercing hits through the active crystal and DE's source filter.
        if (guardian.body() == null && (event.getSource().is(DamageTypeTags.BYPASSES_INVULNERABILITY)
                || GuardianDamage.bypassesDefense(event.getSource()))) return;
        float remaining = guardian.absorbHit(event.getSource(), event.getAmount());
        if (remaining <= 0) event.setCanceled(true);
        else event.setAmount(remaining);
    }

    @SubscribeEvent
    public static void afterArmor(LivingDamageEvent.Pre event) {
        if (event.getEntity() instanceof EntityFriendlyCreature victim && !victim.level().isClientSide()) {
            // NeoForge consumes absorption *after* Pre. Scale only the portion that reaches health.
            float damage = event.getNewDamage();
            float absorbed = Math.min(damage, victim.getAbsorptionAmount());
            if (event.getSource().getEntity() instanceof EntityFriendlyCreature partner && victim.trainingWith(partner)) {
                event.setNewDamage(absorbed);
                victim.train(partner, damage - absorbed);
            } else if (damage > absorbed && !GuardianDamage.bypassesDefense(event.getSource())
                    && !(victim instanceof EntityChaosGuardian guardian && guardian.body() != null)) {
                event.setNewDamage(absorbed + (damage - absorbed) / victim.getFittness());
                victim.setEnergy(victim.getEnergy() - 0.1F);
            }
        }
    }
}
