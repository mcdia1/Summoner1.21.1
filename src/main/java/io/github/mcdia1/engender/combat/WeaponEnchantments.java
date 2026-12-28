package io.github.mcdia1.engender.combat;

import io.github.mcdia1.engender.compat.draconicevolution.DraconicCompat;
import io.github.mcdia1.engender.EngenderMod;
import io.github.mcdia1.engender.entity.tier6.StormPart;
import java.util.Map;
import java.util.WeakHashMap;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.tags.EntityTypeTags;
import net.minecraft.tags.TagKey;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageTypes;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.item.enchantment.EnchantmentHelper;
import net.minecraft.world.level.Level;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.common.Tags;
import net.neoforged.neoforge.event.entity.living.LivingDeathEvent;
import net.neoforged.neoforge.event.entity.living.LivingIncomingDamageEvent;
import net.neoforged.neoforge.event.tick.EntityTickEvent;

/** Legacy bonuses apply to direct melee only. The data files define costs, slots and exclusivity. */
@EventBusSubscriber(modid = EngenderMod.MOD_ID)
public final class WeaponEnchantments {
    private static final TagKey<EntityType<?>> CONSTRUCT = group("construct");
    private static final TagKey<EntityType<?>> ENDER = group("ender");
    private static final TagKey<EntityType<?>> STORM = group("storm");
    private static final ResourceKey<Enchantment> CRUSHER = key("crusher"), DISRUPTION = key("disruption"),
            CONVICTION = key("conviction"), DISINTEGRATE = key("disintigration"), NEGLECT = key("neglection"),
            OBLITERATE = key("obliteration"), SUPERWEAPON = key("superweapon");
    private static final Map<LivingEntity, Boolean> FINISHERS = new WeakHashMap<>();

    private WeaponEnchantments() {}

    private static TagKey<EntityType<?>> group(String path) {
        return TagKey.create(Registries.ENTITY_TYPE, ResourceLocation.fromNamespaceAndPath(EngenderMod.MOD_ID, path));
    }

    private static ResourceKey<Enchantment> key(String path) {
        return ResourceKey.create(Registries.ENCHANTMENT, ResourceLocation.fromNamespaceAndPath(EngenderMod.MOD_ID, path));
    }

    private static int level(LivingEntity wielder, ResourceKey<Enchantment> key) {
        var enchantment = wielder.registryAccess().registryOrThrow(Registries.ENCHANTMENT).getHolder(key);
        return enchantment.isEmpty() ? 0 : EnchantmentHelper.getItemEnchantmentLevel(enchantment.get(), wielder.getMainHandItem());
    }

    private static boolean melee(DamageSource source) {
        return source.is(DamageTypes.PLAYER_ATTACK) || source.is(DamageTypes.MOB_ATTACK)
                || source.is(DamageTypes.MOB_ATTACK_NO_AGGRO);
    }

    @SubscribeEvent(priority = EventPriority.HIGH)
    public static void hit(LivingIncomingDamageEvent event) {
        LivingEntity victim = event.getEntity();
        if (victim.level().isClientSide() || !melee(event.getSource())
                || !(event.getSource().getEntity() instanceof LivingEntity attacker)
                || !attacker.getMainHandItem().isEnchanted()) return;
        EntityType<?> type = victim.getType();
        float bonus = level(attacker, CRUSHER) * (type.is(CONSTRUCT) ? 10 : .5F);
        if (type.is(ENDER)) bonus += level(attacker, DISRUPTION) * 3.5F;
        if (type.is(EntityTypeTags.ILLAGER)) bonus += level(attacker, CONVICTION) * 3;
        if (level(attacker, DISINTEGRATE) > 0) bonus += type.is(EntityTypeTags.UNDEAD) ? 6 : 1;
        if (level(attacker, SUPERWEAPON) > 0) bonus += type.is(STORM) ? 25000 : 50;
        if (bonus > 0) event.setAmount(event.getAmount() + bonus);
        if (level(attacker, NEGLECT) > 0) event.setInvulnerabilityTicks(0);
    }

    @SubscribeEvent(priority = EventPriority.LOWEST)
    public static void death(LivingDeathEvent event) {
        LivingEntity target = event.getEntity();
        if (!(target.level() instanceof ServerLevel) || !melee(event.getSource())
                || target instanceof Player || target.getType().is(Tags.EntityTypes.BOSSES) || DraconicCompat.isDraconicEntity(target)
                || target instanceof StormPart || !(event.getSource().getEntity() instanceof LivingEntity killer)) return;
        boolean explode = level(killer, OBLITERATE) > 0;
        if (explode || target.getType().is(EntityTypeTags.UNDEAD) && level(killer, DISINTEGRATE) > 0)
            FINISHERS.put(target, explode);
    }

    // Wait until death, drops and any cancellation have finished. Consume before causing any secondary damage.
    @SubscribeEvent
    public static void finish(EntityTickEvent.Post event) {
        if (!(event.getEntity() instanceof LivingEntity target) || !(target.level() instanceof ServerLevel world)
                || FINISHERS.isEmpty()) return;
        Boolean explode = FINISHERS.remove(target);
        if (explode == null || target.isAlive() || target.isRemoved()) return;
        if (explode) {
            world.explode(target.getKillCredit(), target.getX(), target.getY(), target.getZ(),
                    target.getBbHeight() + target.getBbWidth(), Level.ExplosionInteraction.NONE);
        } else {
            target.playSound(SoundEvents.LAVA_EXTINGUISH, 2, 1.5F);
            world.sendParticles(ParticleTypes.POOF, target.getX(), target.getY(.5), target.getZ(), 24, .6, .6, .6, .03);
        }
        target.discard();
    }
}
