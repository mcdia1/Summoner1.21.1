package io.github.mcdia1.engender.entity.projectile;

import io.github.mcdia1.engender.EngenderMod;
import io.github.mcdia1.engender.entity.base.EntityFriendlyCreature;
import io.github.mcdia1.engender.entity.base.FlyingBoss;
import io.github.mcdia1.engender.entity.effect.FriendlyCloud;
import io.github.mcdia1.engender.entity.tier4.EntityGhast;
import io.github.mcdia1.engender.entity.tier4.EntityShulker;
import io.github.mcdia1.engender.entity.tier4.EntityWitch;
import io.github.mcdia1.engender.entity.tier5.EntityEnderDragon;
import io.github.mcdia1.engender.entity.tier5.EntityEvoker;
import io.github.mcdia1.engender.entity.tier5.EntityGhasther;
import io.github.mcdia1.engender.entity.tier5.EntityWither;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.core.component.DataComponents;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.Tag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.tags.EntityTypeTags;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.projectile.DragonFireball;
import net.minecraft.world.entity.projectile.Fireball;
import net.minecraft.world.entity.projectile.LargeFireball;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.entity.projectile.ShulkerBullet;
import net.minecraft.world.entity.projectile.SmallFireball;
import net.minecraft.world.entity.projectile.Snowball;
import net.minecraft.world.entity.projectile.ThrownPotion;
import net.minecraft.world.entity.projectile.WitherSkull;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.alchemy.PotionContents;
import net.minecraft.world.item.component.CustomData;
import net.minecraft.world.level.GameRules;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.BaseFireBlock;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.ProjectileImpactEvent;
import net.neoforged.neoforge.event.level.ExplosionEvent;

/** These variants use vanilla network IDs. Keep vanilla projectiles from other shooters untouched. */
@EventBusSubscriber(modid = EngenderMod.MOD_ID)
public final class VanillaImpacts {
    private VanillaImpacts() {}

    @SubscribeEvent
    public static void impact(ProjectileImpactEvent event) {
        Projectile shot = event.getProjectile();
        if (!(shot.level() instanceof ServerLevel world) || shot.isRemoved()) return;
        if (!(shot.getOwner() instanceof EntityFriendlyCreature shooter)) {
            if ((shot.getOwner() == null && shot.getPersistentData().getBoolean("ageofminecraft:ghasther"))
                    || shot.getPersistentData().getBoolean("ageofminecraft:dragon")
                    || shot.getPersistentData().getBoolean("ageofminecraft:wither")) {
                event.setCanceled(true);
                shot.discard();
            }
            return;
        }
        HitResult hit = event.getRayTraceResult();
        LivingEntity direct = hit instanceof EntityHitResult entity ? ShotTargets.resolve(entity.getEntity()) : null;
        if (shot instanceof DragonFireball ball && shooter instanceof EntityEnderDragon dragon) {
            event.setCanceled(true);
            if (direct == shooter) return;
            if (dragon.combatReady()) dragon.impact(world, ball, hit.getLocation(), direct);
            ball.discard();
        } else if (shot instanceof WitherSkull skull && shooter instanceof EntityWither wither) {
            event.setCanceled(true);
            if (shooter.combatReady()) {
                if (hit instanceof EntityHitResult && !shooter.validTarget(direct)) return;
                wither.skullImpact(world, skull, hit.getLocation(), direct);
            }
            skull.discard();
        } else if (shot instanceof Fireball ball && (ball instanceof LargeFireball || ball instanceof SmallFireball)) {
            event.setCanceled(true);
            if (!shooter.combatReady()) {
                shot.discard();
                return;
            }
            if (hit instanceof EntityHitResult && !shooter.validMeleeTarget(direct)) return;
            if (ball instanceof SmallFireball && hit instanceof BlockHitResult block
                    && world.getGameRules().getBoolean(GameRules.RULE_MOBGRIEFING)) {
                BlockPos pos = block.getBlockPos().relative(block.getDirection());
                if (world.isEmptyBlock(pos) && BaseFireBlock.canBePlacedAt(world, pos, block.getDirection())) {
                    world.setBlockAndUpdate(pos, BaseFireBlock.getState(world, pos));
                }
            }
            fireball(world, ball, shooter, hit.getLocation(), direct);
        } else if (shot instanceof Snowball && shooter instanceof EntityEvoker) {
            event.setCanceled(true);
            if (direct != null && !shooter.validTarget(direct)) return;
            int ticks = switch (world.getDifficulty()) {
                case HARD -> 1200;
                case NORMAL -> 400;
                default -> 200;
            };
            if (shooter.combatReady()) {
                if (direct != null && shooter.doHurtTarget(direct)) direct.addEffect(new MobEffectInstance(MobEffects.POISON, ticks), shooter);
                FriendlyCloud.spawn(world, shooter, hit.getLocation(), FriendlyCloud.Kind.POISON, 2, 100, 0,
                        new MobEffectInstance(MobEffects.POISON, ticks));
            }
            shot.discard();
        } else if (shot instanceof ThrownPotion potion && shooter instanceof EntityWitch) {
            event.setCanceled(true);
            if (shooter.combatReady()) splash(world, potion, shooter, hit.getLocation());
            shot.discard();
        } else if (shot instanceof ShulkerBullet && shooter instanceof EntityShulker shulker && hit instanceof EntityHitResult) {
            event.setCanceled(true);
            CompoundTag lock = shot.getPersistentData();
            if (direct == null || !lock.hasUUID("ageofminecraft:target")
                    || !direct.getUUID().equals(lock.getUUID("ageofminecraft:target"))) return;
            if (shulker.combatReady() && direct.isAlive() && !direct.isSpectator()) {
                if (shulker.validTarget(direct)) {
                    direct.hurt(shooter.damageSources().thrown(shot, shooter),
                            (float)shooter.getAttributeBaseValue(Attributes.ATTACK_DAMAGE));
                    shulker.applyColor(direct);
                } else if (shulker.positive() && shulker.isAlliedTo(direct)) shulker.applyColor(direct);
                shot.playSound(SoundEvents.SHULKER_BULLET_HIT, 1, 1);
            }
            shot.discard();
        }
    }

    private static void fireball(ServerLevel world, Fireball ball, EntityFriendlyCreature shooter, Vec3 point, LivingEntity target) {
        boolean large = ball instanceof LargeFireball;
        if (target != null) {
            float damage = shooter instanceof EntityGhast || shooter instanceof EntityGhasther ? (float)shooter.getAttributeValue(Attributes.ATTACK_DAMAGE)
                    : large ? 17 : 6;
            if (ball.getPersistentData().getBoolean("ageofminecraft:ridden")) {
                damage = .6F * (float)shooter.getAttributeValue(Attributes.ATTACK_DAMAGE);
            }
            if (large && !shooter.isWild() && target.getType() == EntityType.GHAST) damage = 1000;
            ball.getPersistentData().putUUID("ageofminecraft:direct", target.getUUID());
            target.hurt(shooter.damageSources().fireball(ball, shooter), damage);
            if (!target.fireImmune() && !shooter.isAlliedTo(target)) target.igniteForSeconds(large ? 30 : 10);
        }
        if (!large && target == null && !shooter.isHero()) {
            ball.discard();
            return;
        }
        boolean grief = world.getGameRules().getBoolean(GameRules.RULE_MOBGRIEFING);
        int power = large ? Math.clamp(ball.getPersistentData().getInt("ageofminecraft:power"), 1, 127) : 1;
        world.explode(ball, point.x, point.y, point.z, power, grief && (!large || target != null),
                large && target != null && grief ? Level.ExplosionInteraction.MOB : Level.ExplosionInteraction.NONE);
        ball.discard();
    }

    @SubscribeEvent
    public static void filterBlast(ExplosionEvent.Detonate event) {
        if (event.getExplosion().getDirectSourceEntity() instanceof FlyingBoss boss) {
            event.getAffectedEntities().removeIf(e -> {
                LivingEntity target = ShotTargets.resolve(e);
                return target != null && !boss.validTarget(target);
            });
            return;
        }
        if (!(event.getExplosion().getDirectSourceEntity() instanceof Projectile shot)
                || !(shot.getOwner() instanceof EntityFriendlyCreature owner)) return;
        if (shot instanceof StormSkull || shot instanceof WitherSkull) {
            event.getAffectedEntities().removeIf(e -> ShotTargets.resolve(e) != null);
        } else if (shot instanceof Fireball || shot instanceof DragonFireball) {
            CompoundTag tag = shot.getPersistentData();
            UUID direct = tag.hasUUID("ageofminecraft:direct") ? tag.getUUID("ageofminecraft:direct") : null;
            event.getAffectedEntities().removeIf(entity -> {
                LivingEntity living = ShotTargets.resolve(entity);
                return living != null && (living.getUUID().equals(direct) || !owner.validTarget(living));
            });
        }
    }

    private static void splash(ServerLevel world, ThrownPotion shot, EntityFriendlyCreature witch, Vec3 point) {
        PotionContents potion = shot.getItem().getOrDefault(DataComponents.POTION_CONTENTS, PotionContents.EMPTY);
        CompoundTag legacy = shot.getItem().getOrDefault(DataComponents.CUSTOM_DATA, CustomData.EMPTY).copyTag();
        int color = potion.customColor().orElseGet(() -> legacy.contains("CustomPotionColor", Tag.TAG_ANY_NUMERIC)
                ? legacy.getInt("CustomPotionColor") : potion.getColor()) & 0xffffff;
        world.levelEvent(2002, BlockPos.containing(point), color);
        if (shot.getItem().is(Items.LINGERING_POTION)) {
            List<MobEffectInstance> effects = new ArrayList<>();
            for (MobEffectInstance effect : potion.getAllEffects()) {
                effects.add(new MobEffectInstance(effect.getEffect(), Math.max(1, effect.getDuration() / 4), effect.getAmplifier()));
            }
            FriendlyCloud cloud = FriendlyCloud.spawn(world, witch, point, FriendlyCloud.Kind.POTION, 3, 600, -.005F,
                    effects.toArray(MobEffectInstance[]::new));
            cloud.setPotionColor(color);
            return;
        }
        for (LivingEntity target : world.getEntitiesOfClass(LivingEntity.class, new AABB(point, point).inflate(4, 2, 4),
                e -> e.isAlive() && !e.isSpectator() && e.isAffectedByPotions() && e.distanceToSqr(point) < 16)) {
            boolean ally = witch.isAlliedTo(target);
            if (!ally && !witch.validTarget(target)) continue;
            boolean damage = false;
            for (MobEffectInstance effect : potion.getAllEffects()) {
                var type = effect.getEffect().value();
                if (type.isInstantenous()) {
                    if (!ally) damage = true;
                    else if (effect.is(MobEffects.HEAL) != target.getType().is(EntityTypeTags.UNDEAD)) {
                        type.applyInstantenousEffect(shot, witch, target, effect.getAmplifier(), .5);
                    }
                } else if (type.isBeneficial() == ally && target.canBeAffected(effect)) {
                    target.addEffect(new MobEffectInstance(effect), witch);
                } else if (!ally) damage = true;
            }
            if (damage) target.hurt(witch.damageSources().indirectMagic(shot, witch), 8);
        }
    }
}
