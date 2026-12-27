package io.github.mcdia1.engender.entity.tier5;

import io.github.mcdia1.engender.EngenderMod;
import io.github.mcdia1.engender.entity.ai.FollowLeaderGoal;
import io.github.mcdia1.engender.entity.ai.FriendlyMeleeGoal;
import io.github.mcdia1.engender.entity.base.EntityFriendlyCreature;
import io.github.mcdia1.engender.entity.base.FriendlyMount;
import io.github.mcdia1.engender.entity.base.FriendlySpecies;
import io.github.mcdia1.engender.entity.base.FriendlySpellcaster;
import io.github.mcdia1.engender.entity.effect.EffectRay;
import io.github.mcdia1.engender.entity.projectile.GuidedShot;
import io.github.mcdia1.engender.entity.tier1.EntityPig;
import io.github.mcdia1.engender.entity.tier1.EntityRabbit;
import io.github.mcdia1.engender.entity.tier3.EntityCreeper;
import io.github.mcdia1.engender.entity.tier3.EntitySkeleton;
import io.github.mcdia1.engender.entity.tier3.EntitySlime;
import io.github.mcdia1.engender.entity.tier3.EntityVex;
import io.github.mcdia1.engender.progression.FriendlyProgress;
import io.github.mcdia1.engender.registry.EngenderAttributes;
import io.github.mcdia1.engender.registry.EngenderProjectiles;
import io.github.mcdia1.engender.registry.FriendlyEntities;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.Mth;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LightningBolt;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.FloatGoal;
import net.minecraft.world.entity.ai.goal.RandomLookAroundGoal;
import net.minecraft.world.entity.ai.goal.RandomStrollGoal;
import net.minecraft.world.entity.animal.Sheep;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.EvokerFangs;
import net.minecraft.world.entity.projectile.LargeFireball;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.entity.projectile.SmallFireball;
import net.minecraft.world.entity.projectile.Snowball;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.level.GameRules;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

public final class EntityEvoker extends FriendlySpellcaster {
    public EntityEvoker(EntityType<? extends EntityEvoker> type, Level level) {
        super(type, level);
        xpReward = 50;
        getAttribute(Attributes.FOLLOW_RANGE).setBaseValue(64);
    }

    @Override
    protected void registerGoals() {
        super.registerGoals();
        goalSelector.addGoal(0, new FloatGoal(this));
        goalSelector.addGoal(0, new FollowLeaderGoal(this, 1.2, 32.0F, 6.0F));
        goalSelector.addGoal(6, new FriendlyMeleeGoal(this, 1.0));
        goalSelector.addGoal(7, new RandomStrollGoal(this, 0.8, 80));
        goalSelector.addGoal(8, new RandomLookAroundGoal(this));
    }

    private int morphDelay;

    public void setMorphDelay(int ticks) {
        morphDelay = Math.max(0, ticks);
        delayMorph(morphDelay);
    }

    @Override
    public void aiStep() {
        if (morphDelay > 0 && !level().isClientSide()) --morphDelay;
        super.aiStep();
    }

    public static int threshold(EntityFriendlyCreature creature) {
        ResourceLocation id = BuiltInRegistries.ENTITY_TYPE.getKey(creature.getType());
        if (!id.getNamespace().equals(EngenderMod.MOD_ID)) return Integer.MAX_VALUE;
        if (creature instanceof EntitySlime slime) return 4 * slime.size();
        if (creature instanceof EntitySkeleton skeleton) return skeleton.variant() == 0 ? 13 : 27;
        return switch (id.getPath()) {
            case "bathelpful", "chickenhelpful", "cowhelpful", "mushroomcowhelpful",
                 "parrothelpful", "pighelpful", "rabbithelpful", "sheephelpful",
                 "ozelothelpful", "llamahelpful", "polarbearhelpful", "vexhelpful",
                 "vindicatorhelpful", "illusionerhelpful" -> 3;
            case "snowmanhelpful", "silverfishhelpful", "endermitehelpful" -> 3;
            case "squidhelpful", "villagerhelpful", "wolfhelpful" -> 5;
            case "spiderhelpful", "zombiehelpful" -> 11;
            case "creeperhelpful" -> 13;
            case "cavespiderhelpful" -> 17;
            case "endermanhelpful", "icyendercreeperhelpful" -> 27;
            case "blazehelpful", "creederhelpful", "ghasthelpful", "guardianhelpful", "icespiderhelpful",
                 "pigzombiehelpful", "prisonspiderhelpful", "shulkerhelpful", "witchhelpful" -> 23;
            case "abomniablesnowmanhelpful", "elderguardianhelpful", "eversourcehelpful", "evokerhelpful",
                 "gianthelpful", "icegolemhelpful", "villagergolemhelpful", "magmagolemhelpful",
                 "prisongolemhelpful" -> 79;
            default -> Integer.MAX_VALUE;
        };
    }

    private static final List<Holder<MobEffect>> CURABLE = List.of(MobEffects.LEVITATION, MobEffects.WEAKNESS,
            MobEffects.BLINDNESS, MobEffects.CONFUSION, MobEffects.MOVEMENT_SLOWDOWN, MobEffects.POISON, MobEffects.WITHER);

    @Override
    protected void selectSpell(ServerLevel world, LivingEntity target) {
        int rank = getLevelIndex();
        boolean support = !isWild() && (ready(Spell.CONVERT) || ready(Spell.REINFORCE));
        boolean summoning = target != null && ready(Spell.SUMMON);
        List<EntityFriendlyCreature> nearby = support || summoning
                ? world.getEntitiesOfClass(EntityFriendlyCreature.class, getBoundingBox().inflate(32), Entity::isAlive)
                : List.of();
        if (support) {
            for (EntityFriendlyCreature ally : nearby) {
                if (ally.isWild() && threshold(ally) != Integer.MAX_VALUE && prepare(Spell.CONVERT, ally)) return;
                if (!ally.hasLimitedLife() && (ally.isOnFire() || CURABLE.stream().anyMatch(ally::hasEffect))
                        && prepare(Spell.REINFORCE, ally)) return;
            }
        }
        if (target == null) {
            if (ready(Spell.WOLOLO) && world.getGameRules().getBoolean(GameRules.RULE_MOBGRIEFING)) {
                for (Sheep sheep : world.getEntitiesOfClass(Sheep.class, getBoundingBox().inflate(16, 4, 16))) {
                    if (prepare(Spell.WOLOLO, sheep)) return;
                }
            }
            return;
        }
        if (!hasLimitedLife() && rank >= 50 && morphDelay == 0 && prepare(Spell.CHANGE, target)) return;
        if (summoning && nearby.stream().filter(EntityFriendlyCreature::hasLimitedLife).count() <= 10 && prepare(Spell.SUMMON, target)) return;
        if (rank >= 50 && prepare(Spell.METEOR, target)) return;
        double distance = distanceTo(target);
        if (rank >= 20 && distance <= 18.288 && prepare(Spell.DISINTEGRATE, target)) return;
        if (rank >= 15 && distance <= 18.288 && prepare(Spell.FROST, target)) return;
        if (rank >= 2 && distance <= 9.144 && prepare(Spell.SPRAY, target)) return;
        if (rank >= 10 && distance <= (isHero() && getSpecialAttackTimer() == 0 ? 64 : 30.48)
                && prepare(Spell.LIGHTNING, target)) return;
        if (rank >= 5 && distance <= 36.576 && prepare(Spell.MISSILE, target)) return;
        if (rank >= 1 && distance <= 36.576 && prepare(Spell.BOLT, target)) return;
        if (rank >= 3 && prepare(Spell.FIREBALL, target)) return;
        prepare(Spell.FANGS, target);
    }

    private void cleanse(LivingEntity ally) {
        ally.clearFire();
        CURABLE.forEach(ally::removeEffect);
        ally.removeEffect(MobEffects.HUNGER);
        int duration = 1000 * getLevelIndex();
        if (duration > 0) {
            ally.addEffect(new MobEffectInstance(MobEffects.DAMAGE_RESISTANCE, duration));
            ally.addEffect(new MobEffectInstance(MobEffects.FIRE_RESISTANCE, duration));
        }
    }

    @Override
    protected void release(ServerLevel world, Spell spell, LivingEntity target) {
        switch (spell) {
            case CONVERT -> {
                EntityFriendlyCreature wild = (EntityFriendlyCreature) target;
                Player player = getOwner();
                if (player == null) return;
                wild.getNavigation().moveTo(this, 1.2);
                for (int i = 0; i < 2 + getLevelIndex() / 10 && wild.isWild(); i++) wild.convertStep(player, threshold(wild));
            }
            case REINFORCE -> {
                cleanse(target);
                Player player = getOwner();
                if (player != null) {
                    cleanse(player);
                    player.addEffect(new MobEffectInstance(MobEffects.REGENERATION, 100, 1));
                    player.addEffect(new MobEffectInstance(MobEffects.SATURATION, 20));
                }
                if (target instanceof EntityRabbit rabbit) rabbit.makeKiller();
                if (target instanceof EntitySlime slime && slime.size() <= 1) slime.enlarge();
                if (target instanceof EntityPig pig && !pig.isSaddled() || target instanceof EntityCreeper creeper && creeper.variant() == 0) {
                    LightningBolt bolt = EntityType.LIGHTNING_BOLT.create(world);
                    if (bolt != null) target.thunderHit(world, bolt);
                }
            }
            case WOLOLO -> ((Sheep)target).setColor(isWild() ? DyeColor.RED : DyeColor.BLUE);
            case CHANGE -> {
                FriendlyMount form = getTotalEXP() >= FriendlyProgress.threshold(300) ? FriendlyEntities.DRAGON.get().create(world)
                        : getLevelIndex() >= 200 ? FriendlyEntities.WITHER.get().create(world)
                        : getLevelIndex() >= 100 ? FriendlyEntities.GIANT.get().create(world)
                        : FriendlyEntities.IRON_GOLEM.get().create(world);
                if (form == null) return;
                form.moveTo(position(), getYRot(), getXRot());
                form.transformFrom(this);
                if (world.noCollision(form) && addAlly(world, form)) discard();
            }
            case SUMMON -> summon(world);
            case METEOR -> {
                for (LivingEntity victim : enemies(64)) {
                    Vec3 start = victim.position().add(random.nextDouble() * 50 - 25, 75 + random.nextDouble() * 50,
                            random.nextDouble() * 50 - 25);
                    fireball(world, victim, start, 8);
                }
            }
            case LIGHTNING -> {
                if (isHero() && getSpecialAttackTimer() == 0) {
                    setSpecialAttackTimer(1800);
                    for (LivingEntity victim : enemies(64)) strike(world, victim);
                } else strike(world, target);
            }
            case BOLT, FIREBALL -> fireball(world, target, getEyePosition(), spell == Spell.BOLT ? 0 : 4);
            case DISINTEGRATE, FROST -> {
                float yaw = yBodyRot * Mth.DEG_TO_RAD;
                EffectRay.cast((spell == Spell.FROST ? EngenderProjectiles.FROST : EngenderProjectiles.DISINTEGRATE).get(),
                        this, target, position().add(-Mth.sin(yaw) * .4, 1.25, Mth.cos(yaw) * .4));
            }
            case SPRAY -> {
                Snowball spray = new Snowball(world, this);
                spray.setPos(getEyePosition().add(getLookAngle().scale(1.25)));
                Vec3 delta = target.getEyePosition().add(0, -1.1, 0).subtract(spray.position());
                spray.shoot(delta.x, delta.y + delta.horizontalDistance() * .1, delta.z, 1.2F, 1);
                world.addFreshEntity(spray);
            }
            case MISSILE -> {
                for (int i = 0; i < (isHero() ? 18 : 9); ++i) GuidedShot.cast(world, this, target, false);
            }
            case FANGS -> {
                if (distanceTo(target) >= 4 || target.getY() > getY() + 1) {
                    GuidedShot.cast(world, this, target, true);
                    return;
                }
                double heading = Math.atan2(target.getZ() - getZ(), target.getX() - getX());
                int rings = Math.min(8, 2 + getLevelIndex() / 5);
                for (int ring = 1; ring <= rings; ++ring) {
                    for (int i = 0; i < ring * 5; ++i) {
                        float angle = (float)(heading + i * Math.PI * 2 / (ring * 5));
                        world.addFreshEntity(new EvokerFangs(world, getX() + Mth.cos(angle) * ring, getY(),
                                getZ() + Mth.sin(angle) * ring, angle, (ring - 1) * 10, this));
                    }
                }
            }
            default -> throw new IllegalStateException("Unexpected evoker spell " + spell);
        }
    }

    private void fireball(ServerLevel world, LivingEntity target, Vec3 start, int power) {
        Vec3 aim = target.getBoundingBox().getCenter().subtract(start).normalize();
        Projectile shot = power == 0 ? new SmallFireball(world, this, aim) : new LargeFireball(world, this, aim, power);
        shot.setPos(start);
        shot.getPersistentData().putInt("ageofminecraft:power", power);
        world.addFreshEntity(shot);
    }

    private void strike(ServerLevel world, LivingEntity target) {
        LightningBolt bolt = EntityType.LIGHTNING_BOLT.create(world);
        if (bolt == null || !validTarget(target)) return;
        bolt.setVisualOnly(true);
        bolt.moveTo(target.position());
        world.addFreshEntity(bolt);
        target.thunderHit(world, bolt);
    }

    private void summon(ServerLevel world) {
        int rank = getLevelIndex();
        int choice = random.nextInt(10);
        EntityType<? extends FriendlySpecies> kind;
        int count;
        if (choice == 1 && rank >= 10) {
            kind = FriendlyEntities.ZOMBIE.get();
            count = 4 + random.nextInt(6);
        } else if (choice == 2 && rank >= 20) {
            kind = FriendlyEntities.SKELETON.get();
            count = 2 + random.nextInt(6);
        } else if (choice == 3 && rank >= 50) {
            kind = FriendlyEntities.BLAZE.get();
            count = 2 + random.nextInt(4);
        } else if (choice == 4 && rank >= 100) {
            kind = FriendlyEntities.ENDERMAN.get();
            count = 2 + random.nextInt(2);
        } else if (choice == 5 && rank >= 150) {
            kind = FriendlyEntities.ICE_GOLEM.get();
            count = 2;
        } else if (choice == 6 && rank >= 200) {
            kind = FriendlyEntities.MAGMA_GOLEM.get();
            count = 2;
        } else if (choice == 7 && getTotalEXP() >= FriendlyProgress.threshold(300)) {
            kind = FriendlyEntities.WITHER.get();
            count = 1;
        } else {
            kind = FriendlyEntities.VEX.get();
            count = 4 + random.nextInt(8);
        }
        int lifetime = (int)(getAttributeValue(EngenderAttributes.INTELLIGENCE) * Math.max(10, rank));
        for (int i = 0; i < count * (isHero() && kind != FriendlyEntities.WITHER.get() ? 2 : 1); ++i) {
            BlockPos pos = blockPosition().offset(random.nextInt(6) - 3, random.nextInt(4), random.nextInt(6) - 3);
            if (!world.hasChunkAt(pos) || !world.getWorldBorder().isWithinBounds(pos)) continue;
            FriendlySpecies ally = kind.create(world);
            if (ally == null) continue;
            ally.moveTo(pos, 0, 0);
            if (!world.noCollision(ally)) continue;
            ally.finalizeSpawn(world, world.getCurrentDifficultyAt(pos), MobSpawnType.MOB_SUMMONED, null);
            if (ally instanceof EntityVex vex) vex.bind(pos, lifetime);
            else ally.limitLife(lifetime);
            ally.addEffect(new MobEffectInstance(MobEffects.DAMAGE_RESISTANCE, 4000));
            ally.addEffect(new MobEffectInstance(MobEffects.FIRE_RESISTANCE, 4000));
            addAlly(world, ally);
        }
    }

    @Override
    public void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        tag.putInt("MorphTime", morphDelay);
    }

    @Override
    public void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        morphDelay = Math.max(0, tag.getInt("MorphTime"));
    }
}
