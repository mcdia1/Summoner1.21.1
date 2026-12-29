package io.github.mcdia1.engender.event;

import io.github.mcdia1.engender.compat.cataclysm.LeviathanHooks;
import io.github.mcdia1.engender.compat.draconicevolution.DraconicCompat;
import io.github.mcdia1.engender.EngenderMod;
import io.github.mcdia1.engender.config.EngenderConfig;
import io.github.mcdia1.engender.entity.base.EntityFriendlyCreature;
import io.github.mcdia1.engender.entity.cameos.darkness.EntityDarkness;
import io.github.mcdia1.engender.entity.tier3.EntitySkeleton;
import io.github.mcdia1.engender.entity.tier3.EntityZombie;
import io.github.mcdia1.engender.entity.tier5.EntityEnderDragon;
import io.github.mcdia1.engender.entity.tier6.StormPart;
import io.github.mcdia1.engender.item.FusionItem;
import io.github.mcdia1.engender.item.SummonItem;
import io.github.mcdia1.engender.registry.EngenderItems;
import io.github.mcdia1.engender.registry.EngenderSounds;
import io.github.mcdia1.engender.registry.FriendlyEntities;
import java.util.Collections;
import java.util.Set;
import java.util.WeakHashMap;
import net.minecraft.core.Holder;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.damagesource.DamageTypes;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.ai.goal.AvoidEntityGoal;
import net.minecraft.world.entity.ai.goal.target.NearestAttackableTargetGoal;
import net.minecraft.world.entity.animal.IronGolem;
import net.minecraft.world.entity.boss.enderdragon.EnderDragon;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.monster.AbstractSkeleton;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.entity.monster.MagmaCube;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.entity.npc.Villager;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.GameRules;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.common.Tags;
import net.neoforged.neoforge.event.entity.EntityJoinLevelEvent;
import net.neoforged.neoforge.event.entity.living.LivingDamageEvent;
import net.neoforged.neoforge.event.entity.living.LivingExperienceDropEvent;
import net.neoforged.neoforge.event.entity.living.LivingIncomingDamageEvent;
import net.neoforged.neoforge.event.tick.EntityTickEvent;

@EventBusSubscriber(modid = EngenderMod.MOD_ID)
public final class WorldEvents {
    private static final Set<Mob> TARGETS = Collections.newSetFromMap(new WeakHashMap<>());
    private static final Set<ServerLevel> DEFEATED = Collections.newSetFromMap(new WeakHashMap<>());

    private WorldEvents() {}

    @SubscribeEvent
    public static void join(EntityJoinLevelEvent event) {
        if (!(event.getLevel() instanceof ServerLevel)) return;
        Entity entity = event.getEntity();
        if (entity instanceof ItemEntity dropped) {
            Item item = dropped.getItem().getItem();
            if (item instanceof SummonItem || item instanceof FusionItem) dropped.setUnlimitedLifetime();
            if (item == EngenderItems.get("withered_nether_star") || item == EngenderItems.get("witherstorm")
                    || item == EngenderItems.get("fusionwitherstorm") || item == Items.DRAGON_EGG
                    || item == Items.COMMAND_BLOCK || item == Items.CHAIN_COMMAND_BLOCK || item == Items.REPEATING_COMMAND_BLOCK
                    || item == Items.STRUCTURE_VOID || item == Items.STRUCTURE_BLOCK || item == Items.BEDROCK || item == Items.BARRIER)
                dropped.setInvulnerable(true);
        }
        if (!(entity instanceof Mob mob) || mob instanceof EntityFriendlyCreature || mob instanceof StormPart
                || mob instanceof LeviathanHooks || !TARGETS.add(mob)) return;
        if (mob instanceof Monster monster) {
            monster.targetSelector.addGoal(3, new NearestAttackableTargetGoal<>(monster,
                    EntityFriendlyCreature.class, 0, false, false, target -> target.isAlive() && !monster.isAlliedTo(target)));
        }
        if (mob instanceof Enemy) {
            mob.targetSelector.addGoal(3, new NearestAttackableTargetGoal<>(mob, Villager.class, false));
        } else if (mob instanceof IronGolem golem) {
            golem.targetSelector.addGoal(3, new NearestAttackableTargetGoal<>(golem, LivingEntity.class,
                    0, false, false, target -> target instanceof Enemy));
        } else if (mob instanceof Villager villager) {
            villager.goalSelector.addGoal(1, new AvoidEntityGoal<>(villager, LivingEntity.class, 8, .6, .6,
                    target -> target instanceof Enemy && target.isAlive()));
        }
    }

    @SubscribeEvent
    public static void strike(LivingIncomingDamageEvent event) {
        if (event.getEntity().getType() == EntityType.CREEPER && event.getSource().is(DamageTypes.LIGHTNING_BOLT))
            event.setCanceled(true);
    }

    @SubscribeEvent
    public static void sound(LivingDamageEvent.Post event) {
        var victim = event.getEntity();
        var source = event.getSource();
        if (victim.level().isClientSide() || !EngenderConfig.HIT_SOUNDS.get() || event.getNewDamage() <= 0
                || "yell".equals(source.getMsgId())) return;
        EntityType<?> type = victim.getType();
        boolean wood = victim instanceof AbstractSkeleton || type == EntityType.WITHER || type == EntityType.SHULKER
                || type == EntityType.MOOSHROOM || type == FriendlyEntities.SKELETON.get()
                || type == FriendlyEntities.SHULKER.get() || type == FriendlyEntities.WITHER.get();
        boolean metal = type == EntityType.BLAZE || type == EntityType.IRON_GOLEM
                || type == FriendlyEntities.BLAZE.get() || type == FriendlyEntities.IRON_GOLEM.get();
        boolean pierce = source.is(DamageTypeTags.IS_PROJECTILE) && !source.is(DamageTypes.FIREBALL);
        boolean crush = event.getNewDamage() >= 6 || source.is(DamageTypeTags.IS_EXPLOSION)
                || source.is(DamageTypeTags.BYPASSES_ARMOR) || source.is(DamageTypes.LAVA) || source.is(DamageTypes.FALLING_ANVIL);
        Holder<SoundEvent> effect;
        if (wood) effect = pierce ? EngenderSounds.PIERCE_WOOD : crush ? EngenderSounds.CRUSH_WOOD : EngenderSounds.SLICE_WOOD;
        else if (metal) effect = pierce ? EngenderSounds.PIERCE_METAL : crush ? EngenderSounds.CRUSH_METAL : EngenderSounds.SLICE_METAL;
        else effect = pierce ? EngenderSounds.PIERCE_FLESH : !crush ? EngenderSounds.SLICE_FLESH
                : victim.getBbHeight() >= 5 ? EngenderSounds.CRUSH_FLESH_HEAVY : EngenderSounds.CRUSH_FLESH;
        victim.playSound(effect.value(), 2, 1);
    }

    @SubscribeEvent
    public static void update(EntityTickEvent.Post event) {
        Entity entity = event.getEntity();
        if (!(entity.level() instanceof ServerLevel world) || entity.isRemoved()) return;
        if (entity instanceof ServerPlayer player) player.takeXpDelay = 0;
        else if (entity instanceof MagmaCube cube && cube.isInWaterRainOrBubble()) cube.hurt(cube.damageSources().drown(), 1);
        else if (entity instanceof EntityDarkness dark && !dark.isAlive()) DEFEATED.add(world);
        else if (entity instanceof EnderDragon dragon && dragon.dragonDeathTime == 1) dragonDeath(world, dragon);
        if (entity instanceof Mob mob && mob.tickCount == 1 && mob.getSpawnType() == MobSpawnType.NATURAL
                && EngenderConfig.NATURAL.get() && !DraconicCompat.isDraconicEntity(mob) && !(mob instanceof EntityFriendlyCreature)
                && !mob.isPassenger() && !mob.isVehicle() && !mob.hasCustomName() && mob.isAlive()
                && mob.getRandom().nextInt(mob.getType().is(Tags.EntityTypes.BOSSES) ? 2 : 15) == 0) convert(world, mob);
    }

    private static void dragonDeath(ServerLevel world, EnderDragon dragon) {
        if (EngenderConfig.DRAGON_EGG.get() && dragon.getDragonFight() != null
                && dragon.getDragonFight().hasPreviouslyKilledDragon()) dragon.spawnAtLocation(Items.DRAGON_EGG);
        if (DEFEATED.contains(world)) return;
        for (Entity existing : world.getAllEntities()) {
            if ((existing instanceof EntityDarkness || existing instanceof EntityEnderDragon) && existing.isAlive()) return;
        }
        EntityDarkness spawned = FriendlyEntities.DARKNESS.get().create(world);
        if (spawned == null) return;
        spawned.moveTo(dragon.getX(), Math.min(250, world.getMaxBuildHeight() - 1), dragon.getZ() + 100, 0, 0);
        if (!world.getWorldBorder().isWithinBounds(spawned.getBoundingBox())) return;
        spawned.finalizeSpawn(world, world.getCurrentDifficultyAt(spawned.blockPosition()), MobSpawnType.EVENT, null);
        world.addFreshEntity(spawned);
    }

    private static void convert(ServerLevel world, Mob original) {
        EntityType<?> type = original.getType();
        EntityType<? extends EntityFriendlyCreature> target;
        if (type == EntityType.BAT) target = FriendlyEntities.BAT.get();
        else if (type == EntityType.CHICKEN) target = FriendlyEntities.CHICKEN.get();
        else if (type == EntityType.MOOSHROOM) target = FriendlyEntities.MOOSHROOM.get();
        else if (type == EntityType.COW) target = FriendlyEntities.COW.get();
        else if (type == EntityType.OCELOT) target = FriendlyEntities.OCELOT.get();
        else if (type == EntityType.RABBIT) target = FriendlyEntities.RABBIT.get();
        else if (type == EntityType.SHEEP) target = FriendlyEntities.SHEEP.get();
        else if (type == EntityType.ENDERMITE) target = FriendlyEntities.ENDERMITE.get();
        else if (type == EntityType.LLAMA) target = FriendlyEntities.LLAMA.get();
        else if (type == EntityType.SILVERFISH) target = FriendlyEntities.SILVERFISH.get();
        else if (type == EntityType.SNOW_GOLEM) target = FriendlyEntities.SNOWMAN.get();
        else if (type == EntityType.SQUID) target = FriendlyEntities.SQUID.get();
        else if (type == EntityType.VILLAGER) target = FriendlyEntities.VILLAGER.get();
        else if (type == EntityType.WOLF) target = FriendlyEntities.WOLF.get();
        else if (type == EntityType.CREEPER) target = FriendlyEntities.CREEPER.get();
        else if (type == EntityType.MAGMA_CUBE) target = FriendlyEntities.MAGMA_CUBE.get();
        else if (type == EntityType.SLIME) target = FriendlyEntities.SLIME.get();
        else if (type == EntityType.SKELETON) target = FriendlyEntities.SKELETON.get();
        else if (type == EntityType.CAVE_SPIDER) target = FriendlyEntities.CAVE_SPIDER.get();
        else if (type == EntityType.SPIDER) target = FriendlyEntities.SPIDER.get();
        else if (type == EntityType.VEX) target = FriendlyEntities.VEX.get();
        else if (type == EntityType.ZOMBIFIED_PIGLIN) target = FriendlyEntities.PIG_ZOMBIE.get();
        else if (type == EntityType.ZOMBIE) target = FriendlyEntities.ZOMBIE.get();
        else if (type == EntityType.BLAZE) target = FriendlyEntities.BLAZE.get();
        else if (type == EntityType.ENDERMAN) target = FriendlyEntities.ENDERMAN.get();
        else if (type == EntityType.GHAST) target = FriendlyEntities.GHAST.get();
        else if (type == EntityType.GUARDIAN) target = FriendlyEntities.GUARDIAN.get();
        else if (type == EntityType.SHULKER) target = FriendlyEntities.SHULKER.get();
        else if (type == EntityType.VINDICATOR) target = FriendlyEntities.VINDICATOR.get();
        else if (type == EntityType.WITCH) target = FriendlyEntities.WITCH.get();
        else if (type == EntityType.ELDER_GUARDIAN) target = FriendlyEntities.ELDER_GUARDIAN.get();
        else if (type == EntityType.EVOKER) target = FriendlyEntities.EVOKER.get();
        else if (type == EntityType.GIANT) target = FriendlyEntities.GIANT.get();
        else if (type == EntityType.IRON_GOLEM) target = FriendlyEntities.IRON_GOLEM.get();
        else if (type == EntityType.WITHER) target = FriendlyEntities.WITHER.get();
        else if (type == EntityType.STRAY) target = FriendlyEntities.SKELETON.get();
        else if (type == EntityType.WITHER_SKELETON) target = FriendlyEntities.SKELETON.get();
        else if (type == EntityType.ZOMBIE_VILLAGER) target = FriendlyEntities.ZOMBIE.get();
        else return;
        EntityFriendlyCreature mob = target.create(world);
        if (mob == null) return;
        mob.moveTo(original.position(), original.getYRot(), original.getXRot());
        mob.finalizeSpawn(world, world.getCurrentDifficultyAt(original.blockPosition()), MobSpawnType.CONVERSION, null);
        mob.setBaby(original.isBaby());
        if (mob instanceof EntitySkeleton skeleton)
            skeleton.configureVariant(type == EntityType.STRAY ? 2 : type == EntityType.WITHER_SKELETON ? 1 : 0);
        if (mob instanceof EntityZombie zombie && type == EntityType.ZOMBIE_VILLAGER) zombie.configureVariant(3);
        if (!world.getWorldBorder().isWithinBounds(mob.getBoundingBox()) || !world.addFreshEntity(mob)) return;
        original.discard();
        world.levelEvent(1027, mob.blockPosition(), 0);
    }

    @SubscribeEvent
    public static void witherExperience(LivingExperienceDropEvent event) {
        if (event.getEntity().getType() == EntityType.WITHER
                && event.getEntity().level().getGameRules().getBoolean(GameRules.RULE_DOMOBLOOT)) {
            event.setDroppedExperience(event.getDroppedExperience() + 200);
        }
    }
}
