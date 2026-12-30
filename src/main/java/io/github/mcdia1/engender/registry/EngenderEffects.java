package io.github.mcdia1.engender.registry;

import io.github.mcdia1.engender.EngenderMod;
import io.github.mcdia1.engender.config.EngenderConfig;
import io.github.mcdia1.engender.entity.base.EntityFriendlyCreature;
import io.github.mcdia1.engender.entity.tier6.EntityChaosGuardian;
import io.github.mcdia1.engender.entity.tier6.GuardianDamage;
import java.util.Set;
import net.minecraft.core.Holder;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.tags.EntityTypeTags;
import net.minecraft.tags.FluidTags;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageType;
import net.minecraft.world.damagesource.DamageTypes;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectCategory;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.SpawnPlacementTypes;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.animal.AbstractGolem;
import net.minecraft.world.entity.monster.Slime;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.alchemy.Potion;
import net.minecraft.world.item.alchemy.Potions;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.levelgen.Heightmap;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.common.EffectCure;
import net.neoforged.neoforge.event.brewing.RegisterBrewingRecipesEvent;
import net.neoforged.neoforge.event.entity.RegisterSpawnPlacementsEvent;
import net.neoforged.neoforge.event.entity.living.LivingIncomingDamageEvent;
import net.neoforged.neoforge.event.entity.living.MobEffectEvent;
import net.neoforged.neoforge.registries.DeferredHolder;

@EventBusSubscriber(modid = EngenderMod.MOD_ID)
public final class EngenderEffects {
    public static final DeferredHolder<MobEffect, MobEffect> BREAKING =
            EngenderRegistries.EFFECTS.register("breaking", () -> new MobEffect(MobEffectCategory.HARMFUL, 13015637) {}
                    .addAttributeModifier(Attributes.ARMOR, id("breaking"), -2, AttributeModifier.Operation.ADD_VALUE));
    public static final DeferredHolder<MobEffect, MobEffect> BLEEDING =
            EngenderRegistries.EFFECTS.register("bleeding", Bleeding::new);
    private static final Holder<Potion> NORMAL = potion("breaking", 3600, 0);
    private static final Holder<Potion> LONG = potion("long_breaking", 9600, 0);
    private static final Holder<Potion> STRONG = potion("strong_breaking", 1800, 1);
    private static final ResourceKey<DamageType> BLEED = ResourceKey.create(Registries.DAMAGE_TYPE, id("bleed"));

    private EngenderEffects() {}

    private static ResourceLocation id(String key) {
        return ResourceLocation.fromNamespaceAndPath(EngenderMod.MOD_ID, key);
    }

    private static Holder<Potion> potion(String name, int duration, int amplifier) {
        return EngenderRegistries.POTIONS.register(name, () ->
                new Potion("breaking", new MobEffectInstance(BREAKING, duration, amplifier)));
    }

    @SubscribeEvent
    public static void brew(RegisterBrewingRecipesEvent event) {
        event.getBuilder().addMix(Potions.AWKWARD, Items.CLAY_BALL, NORMAL);
        event.getBuilder().addMix(NORMAL, Items.REDSTONE, LONG);
        event.getBuilder().addMix(NORMAL, Items.GLOWSTONE_DUST, STRONG);
    }

    static void register(net.neoforged.bus.api.IEventBus bus) {
        bus.addListener(EngenderEffects::placements);
    }

    private static void placements(RegisterSpawnPlacementsEvent event) {
        event.register(FriendlyEntities.SQUID.get(), SpawnPlacementTypes.IN_WATER,
                Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, (type, level, reason, pos, random) ->
                        level.getFluidState(pos).is(FluidTags.WATER), RegisterSpawnPlacementsEvent.Operation.REPLACE);
        event.register(FriendlyEntities.GUARDIAN.get(), SpawnPlacementTypes.IN_WATER,
                Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, (type, level, reason, pos, random) ->
                        level.getFluidState(pos).is(FluidTags.WATER), RegisterSpawnPlacementsEvent.Operation.REPLACE);
    }

    private static boolean immune(LivingEntity mob) {
        return mob.getType().is(EntityTypeTags.UNDEAD) || mob instanceof Slime || mob instanceof AbstractGolem
                || mob.getType() == EntityType.BLAZE || mob.getType() == FriendlyEntities.BLAZE.get()
                || mob.getType() == FriendlyEntities.SLIME.get() || mob.getType() == FriendlyEntities.MAGMA_CUBE.get()
                || mob.getType() == FriendlyEntities.PRISON_SLIME.get();
    }

    @SubscribeEvent
    public static void applicable(MobEffectEvent.Applicable event) {
        if (event.getEffectInstance().is(BLEEDING) && immune(event.getEntity()))
            event.setResult(MobEffectEvent.Applicable.Result.DO_NOT_APPLY);
    }

    @SubscribeEvent(priority = EventPriority.LOWEST)
    public static void wound(LivingIncomingDamageEvent event) {
        LivingEntity target = event.getEntity();
        DamageSource source = event.getSource();
        if (target.level().isClientSide() || !EngenderConfig.BLEEDING.get() || immune(target)
                || target instanceof EntityChaosGuardian guardian && guardian.body() != null
                || source.is(BLEED) || source.is(DamageTypeTags.IS_FIRE) || source.is(DamageTypes.MAGIC)
                || source.is(DamageTypes.INDIRECT_MAGIC) || source.is(DamageTypeTags.BYPASSES_INVULNERABILITY)
                || target instanceof EntityFriendlyCreature mob && mob.trainingWith(source.getEntity())) return;
        boolean impact = source.is(DamageTypeTags.IS_PROJECTILE) || source.is(DamageTypeTags.IS_EXPLOSION);
        float amount = event.getAmount();
        if (amount <= 0 || !impact && amount <= 1.5F || target.getRandom().nextFloat() < .3F) return;
        int amp = amount > 10 ? 3 : amount > 6 ? 2 : amount > 4 ? 1 : 0;
        // Keep the existing blast bonus. Don't add a separate bonus to both energy halves
        // or alter the fixed damage of chaos fragments. Bleeding itself is unchanged.
        if (impact && (!GuardianDamage.isGuardianAttack(source) || source.is(DamageTypeTags.IS_EXPLOSION))) {
            amount += amount > 15 ? 3 : amount > 8 ? 2 : amount > 3 ? 1 : 0;
            event.setAmount(amount);
        }
        target.addEffect(new MobEffectInstance(BLEEDING, (int) (amount * (60 + amount * amp)), amp, false, false));
    }

    private static final class Bleeding extends MobEffect {
        Bleeding() { super(MobEffectCategory.HARMFUL, 16711680); }

        @Override public void fillEffectCures(Set<EffectCure> cures, MobEffectInstance instance) {
            cures.clear();
        }

        @Override public boolean shouldApplyEffectTickThisTick(int remaining, int amplifier) {
            return remaining % Math.max(1, 400 >> Math.min(9, amplifier)) == 0;
        }

        @Override public boolean applyEffectTick(LivingEntity target, int amplifier) {
            if (immune(target)) return false;
            if (target.level() instanceof ServerLevel world) {
                world.sendParticles(new BlockParticleOption(ParticleTypes.BLOCK, Blocks.REDSTONE_BLOCK.defaultBlockState()),
                        target.getX(), target.getY(.5), target.getZ(), 3, .2, .2, .2, .1);
                target.hurt(new DamageSource(world.registryAccess().registryOrThrow(Registries.DAMAGE_TYPE)
                        .getHolderOrThrow(BLEED)), 1);
                if (target instanceof Player player) player.causeFoodExhaustion(amplifier + 1);
                if (target instanceof EntityFriendlyCreature mob) mob.setEnergy(mob.getEnergy() - amplifier - 1);
            }
            return true;
        }
    }
}
