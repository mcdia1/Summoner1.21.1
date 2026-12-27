package io.github.mcdia1.engender.entity.tier5;

import io.github.mcdia1.engender.compat.LegacyUuid;
import io.github.mcdia1.engender.entity.ai.FollowLeaderGoal;
import io.github.mcdia1.engender.entity.ai.FriendlyBowGoal;
import io.github.mcdia1.engender.entity.ai.FriendlyMeleeGoal;
import io.github.mcdia1.engender.entity.ai.IllusionFear;
import io.github.mcdia1.engender.entity.base.EntityFriendlyCreature;
import io.github.mcdia1.engender.entity.base.FriendlySpellcaster;
import io.github.mcdia1.engender.entity.projectile.FriendlyArrow;
import io.github.mcdia1.engender.registry.EngenderAttributes;
import java.util.List;
import java.util.UUID;
import javax.annotation.Nullable;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.tags.EntityTypeTags;
import net.minecraft.world.DifficultyInstance;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.entity.SpawnGroupData;
import net.minecraft.world.entity.ai.goal.FloatGoal;
import net.minecraft.world.entity.ai.goal.MoveTowardsRestrictionGoal;
import net.minecraft.world.entity.ai.goal.RandomLookAroundGoal;
import net.minecraft.world.entity.ai.goal.RandomStrollGoal;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.ServerLevelAccessor;
import net.neoforged.neoforge.common.Tags;

public final class EntityIllusioner extends FriendlySpellcaster {
    private static final EntityDataAccessor<Integer> DISGUISE_TIME =
            SynchedEntityData.defineId(EntityIllusioner.class, EntityDataSerializers.INT);

    @Override protected void defineSynchedData(SynchedEntityData.Builder builder) {
        super.defineSynchedData(builder);
        builder.define(DISGUISE_TIME, 0);
    }

    public EntityIllusioner(EntityType<? extends EntityIllusioner> type, Level level) {
        super(type, level);
        xpReward = 50;
    }

    @Override
    protected void registerGoals() {
        super.registerGoals();
        goalSelector.addGoal(0, new FloatGoal(this));
        goalSelector.addGoal(1, new FollowLeaderGoal(this, 0.75, 32.0F, 6.0F));
        goalSelector.addGoal(5, new MoveTowardsRestrictionGoal(this, 0.5));
        goalSelector.addGoal(6, new RandomStrollGoal(this, 0.5, 80));
        goalSelector.addGoal(8, new RandomLookAroundGoal(this));
        goalSelector.addGoal(4, new FriendlyBowGoal(this, .5, 20, 15, this::shoot));
        goalSelector.addGoal(4, new FriendlyMeleeGoal(this, 1) {
            @Override public boolean canUse() { return !getMainHandItem().is(Items.BOW) && super.canUse(); }
        });
    }

    public int disguiseTicks() { return entityData.get(DISGUISE_TIME); }
    private UUID lastBlind;

    private void shoot(LivingEntity target, float power) {
        if (action() != 0) return;
        FriendlyArrow arrow = new FriendlyArrow(this, new ItemStack(Items.ARROW));
        double damage = power * (isPassenger() ? 3 : 1.5) + random.nextGaussian() * .25 + .5;
        arrow.setBaseDamage(damage * (isHero() ? 2 : 1) * (moraleTicks() > 200 ? 1.5 : 1));
        launch(arrow, target, target.getEyeY() - .5, distanceTo(target) * .013, 1.4F, 1);
        playSound(SoundEvents.SKELETON_SHOOT, 1, 1);
    }

    @Override
    protected void selectSpell(ServerLevel world, LivingEntity target) {
        if (target == null) {
            if (ready(Spell.ILLUSION)) {
                for (EntityFriendlyCreature ally : allies(world)) {
                    if (!(ally instanceof EntityIllusioner) && !ally.getType().is(Tags.EntityTypes.BOSSES)
                            && prepare(Spell.ILLUSION, ally)) return;
                }
            }
            if (disguiseTicks() == 0) prepare(Spell.DISGUISE, this);
            return;
        }
        if (mirrorTicks() == 0 && prepare(Spell.MIRROR, target)) return;
        if (target instanceof PathfinderMob && !target.getType().is(EntityTypeTags.UNDEAD)
                && !target.getType().is(Tags.EntityTypes.BOSSES)
                && (!(target instanceof EntityFriendlyCreature) || target.getAttributeValue(EngenderAttributes.INTELLIGENCE) < 24)
                && prepare(Spell.FEAR, target)) return;
        if (!target.getUUID().equals(lastBlind) && (target instanceof Player || target instanceof EntityFriendlyCreature)
                && prepare(Spell.BLIND, target)) return;
        if (ready(Spell.ALLY_MIRROR)) {
            for (EntityFriendlyCreature ally : allies(world)) if (prepare(Spell.ALLY_MIRROR, ally)) return;
        }
    }

    private List<EntityFriendlyCreature> allies(ServerLevel world) {
        return world.getEntitiesOfClass(EntityFriendlyCreature.class, getBoundingBox().inflate(32),
                ally -> ally != this && ally.isAlive() && !ally.isWild() && isAlliedTo(ally));
    }

    @Override
    protected void release(ServerLevel world, Spell spell, LivingEntity target) {
        switch (spell) {
            case ILLUSION -> ((EntityFriendlyCreature)target).illusion(12000);
            case DISGUISE -> {
                mirror(0);
                entityData.set(DISGUISE_TIME, 12000);
                variant(world.isDay() && world.canSeeSky(blockPosition()) ? 1 : getLevelIndex() < 50 ? 2 : 3);
            }
            case MIRROR -> mirror(1200);
            case FEAR -> {
                target.playSound(SoundEvents.WITHER_AMBIENT, 2, 1);
                for (PathfinderMob mob : world.getEntitiesOfClass(PathfinderMob.class,
                        target.getBoundingBox().inflate(8), this::validTarget)) IllusionFear.start(mob);
            }
            case BLIND -> {
                target.addEffect(new MobEffectInstance(MobEffects.BLINDNESS, 400));
                lastBlind = target.getUUID();
            }
            case ALLY_MIRROR -> ((EntityFriendlyCreature)target).mirror(1200);
            default -> throw new IllegalStateException("Unexpected illusioner spell " + spell);
        }
        spawnAnim();
    }

    @Override
    public void aiStep() {
        super.aiStep();
        if (!(level() instanceof ServerLevel world) || !isAlive()) return;
        if (disguiseTicks() > 0) entityData.set(DISGUISE_TIME, disguiseTicks() - 1);
        if (variant() != 0 && (disguiseTicks() == 0 || invulnerableTime > 0)) {
            entityData.set(DISGUISE_TIME, 0);
            variant(0);
        }
    }

    @Override
    public SpawnGroupData finalizeSpawn(ServerLevelAccessor world, DifficultyInstance difficulty,
            MobSpawnType reason, @Nullable SpawnGroupData group) {
        SpawnGroupData data = super.finalizeSpawn(world, difficulty, reason, group);
        setItemSlot(EquipmentSlot.MAINHAND, new ItemStack(Items.BOW));
        return data;
    }

    @Override
    public void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        tag.putInt("DiguiseID", variant());
        tag.putInt("DiguiseTime", disguiseTicks());
        if (lastBlind != null) tag.putUUID("LastBlind", lastBlind);
    }

    @Override
    public void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        entityData.set(DISGUISE_TIME, Math.max(0, tag.getInt("DiguiseTime")));
        variant(disguiseTicks() == 0 ? 0 : Math.clamp(tag.getInt("DiguiseID"), 0, 3));
        lastBlind = LegacyUuid.read(tag, "LastBlind");
    }
}
