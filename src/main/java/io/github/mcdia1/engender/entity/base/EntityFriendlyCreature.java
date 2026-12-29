package io.github.mcdia1.engender.entity.base;

import io.github.mcdia1.engender.entity.tier6.EntityChaosGuardian;
import io.github.mcdia1.engender.entity.tier6.GuardianDamage;
import io.github.mcdia1.engender.compat.draconicevolution.DraconicCompat;
import io.github.mcdia1.engender.compat.cataclysm.LeviathanCompat;
import com.mojang.logging.LogUtils;
import io.github.mcdia1.engender.EngenderMod;
import io.github.mcdia1.engender.combat.EngenderCombat;
import io.github.mcdia1.engender.combat.FriendlyDamage;
import io.github.mcdia1.engender.compat.LegacyStacks;
import io.github.mcdia1.engender.config.EngenderConfig;
import io.github.mcdia1.engender.dialogue.Dialogue;
import io.github.mcdia1.engender.entity.ai.FriendlyTargetGoal.Trigger;
import io.github.mcdia1.engender.entity.ai.FriendlyTargetGoal;
import io.github.mcdia1.engender.entity.ai.GuardGoal;
import io.github.mcdia1.engender.entity.ai.WildAdultGoal;
import io.github.mcdia1.engender.entity.tier6.StormPart;
import io.github.mcdia1.engender.item.LearningBook;
import io.github.mcdia1.engender.nexudium.EngenderTeam;
import io.github.mcdia1.engender.nexudium.Nexudium;
import io.github.mcdia1.engender.progression.FriendlyProgress;
import io.github.mcdia1.engender.progression.FriendlyStat;
import io.github.mcdia1.engender.progression.FriendlyTrigger;
import io.github.mcdia1.engender.registry.EngenderAttributes;
import io.github.mcdia1.engender.registry.EngenderBlocks;
import io.github.mcdia1.engender.registry.EngenderGameRules;
import io.github.mcdia1.engender.registry.EngenderSounds;
import java.util.Objects;
import java.util.Optional;
import java.util.UUID;
import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.players.OldUsersConverter;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.util.Mth;
import net.minecraft.world.DifficultyInstance;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageTypes;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityDimensions;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.ExperienceOrb;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.OwnableEntity;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.entity.Pose;
import net.minecraft.world.entity.SpawnGroupData;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.AvoidEntityGoal;
import net.minecraft.world.entity.ai.goal.OpenDoorGoal;
import net.minecraft.world.entity.ai.navigation.GroundPathNavigation;
import net.minecraft.world.entity.ambient.AmbientCreature;
import net.minecraft.world.entity.animal.Animal;
import net.minecraft.world.entity.animal.SnowGolem;
import net.minecraft.world.entity.animal.Squid;
import net.minecraft.world.entity.animal.WaterAnimal;
import net.minecraft.world.entity.boss.enderdragon.EnderDragon;
import net.minecraft.world.entity.boss.wither.WitherBoss;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.entity.npc.AbstractVillager;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.food.FoodProperties;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.GameRules;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.ServerLevelAccessor;
import net.minecraft.world.scores.PlayerTeam;
import org.slf4j.Logger;

/** Common state and server-side decisions for friendly ground mobs. */
public abstract class EntityFriendlyCreature extends PathfinderMob implements OwnableEntity {
    private static final Logger LOGGER = LogUtils.getLogger();
    private static final int DATA_VERSION = 1;
    private static final EntityDataAccessor<Optional<UUID>> OWNER_ID =
            SynchedEntityData.defineId(EntityFriendlyCreature.class, EntityDataSerializers.OPTIONAL_UUID);
    private static final EntityDataAccessor<Boolean> OWNER_UNRESOLVED =
            SynchedEntityData.defineId(EntityFriendlyCreature.class, EntityDataSerializers.BOOLEAN);

    private static final EntityDataAccessor<Float> TOTAL_EXP =
            SynchedEntityData.defineId(EntityFriendlyCreature.class, EntityDataSerializers.FLOAT);
    private static final EntityDataAccessor<Float> ENERGY =
            SynchedEntityData.defineId(EntityFriendlyCreature.class, EntityDataSerializers.FLOAT);

    public static AttributeSupplier.Builder friendlyAttributes() {
        return EngenderAttributes.addFriendlyStats(Mob.createMobAttributes()
                .add(Attributes.ATTACK_DAMAGE).add(Attributes.ATTACK_SPEED)
                .add(Attributes.FLYING_SPEED).add(Attributes.LUCK)
                .add(Attributes.FOLLOW_RANGE, 32).add(Attributes.KNOCKBACK_RESISTANCE, 0.09));
    }

    @Override
    @Nullable
    public SpawnGroupData finalizeSpawn(ServerLevelAccessor world, DifficultyInstance difficulty,
                                        MobSpawnType reason, @Nullable SpawnGroupData group) {
        SpawnGroupData result = super.finalizeSpawn(world, difficulty, reason, group);
        setGrowingAge(random.nextFloat() <= 0.05F ? -20000 : 4000);
        FriendlyStat.initialize(this);
        return result;
    }

    public final void masterLearning() {
        if (!level().isClientSide()) startingLevel(300);
    }

    protected final void startingLevel(int index) {
        if (!level().isClientSide()) entityData.set(TOTAL_EXP, FriendlyProgress.threshold(Math.clamp(index, 0, FriendlyProgress.maxIndex())));
    }

    public float getTotalEXP() {
        return entityData.get(TOTAL_EXP);
    }

    public int getLevelIndex() {
        return FriendlyProgress.index(getTotalEXP());
    }

    public float getEXP() {
        return Math.max(0, getTotalEXP() - FriendlyProgress.threshold(getLevelIndex()));
    }

    public float getNextLevelRequirement() {
        int index = getLevelIndex();
        return FriendlyProgress.threshold(index + 1) - FriendlyProgress.threshold(index);
    }

    public float getEnergy() {
        return entityData.get(ENERGY);
    }

    public void setEnergy(float value) {
        if (!level().isClientSide() && Float.isFinite(value)) {
            entityData.set(ENERGY, Math.clamp(value, 0F, 100F));
        }
    }

    public void gainExperience(float amount) {
        if (!(level() instanceof ServerLevel server) || !Float.isFinite(amount) || amount <= 0) return;
        int previous = getLevelIndex();
        entityData.set(TOTAL_EXP, Math.min(Float.MAX_VALUE, getTotalEXP() + amount));
        int next = getLevelIndex();
        if (next <= previous || getOwnerUUID() == null) return;

        // One reward per increase of the total, even when a single award skips several levels.
        spawnAnim();
        removeAllEffects();
        addEffect(new MobEffectInstance(MobEffects.REGENERATION, 200));
        setEnergy(100);
        boolean maximum = next == FriendlyProgress.maxIndex();
        boolean challenge = next == FriendlyProgress.maxIndex() - 1;
        if (maximum || challenge) {
            ExperienceOrb.award(server, position(), 10 + random.nextInt(40));
        }
        if (!maximum && getOwner() instanceof ServerPlayer player) {
            player.sendSystemMessage(challenge
                    ? Component.translatable("message.ageofminecraft.max_level", getDisplayName())
                    : Component.translatable("message.ageofminecraft.level_up", getDisplayName(), next + 1));
        }
        playSound(maximum ? SoundEvents.ARROW_HIT_PLAYER : challenge
                ? SoundEvents.UI_TOAST_CHALLENGE_COMPLETE : SoundEvents.PLAYER_LEVELUP, challenge ? 1 : 0.5F, 1);
    }

    private static final EntityDataAccessor<Boolean> HERO =
            SynchedEntityData.defineId(EntityFriendlyCreature.class, EntityDataSerializers.BOOLEAN);
    private static final EntityDataAccessor<Integer> SPECIAL_TIMER =
            SynchedEntityData.defineId(EntityFriendlyCreature.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Float> TRAINING_HEALTH =
            SynchedEntityData.defineId(EntityFriendlyCreature.class, EntityDataSerializers.FLOAT);
    private static final AttributeModifier BABY_SPEED = halfBaseBonus("baby_speed");
    private static final AttributeModifier MORALE_SPEED = halfBaseBonus("morale_speed");
    private static final AttributeModifier MORALE_DAMAGE = halfBaseBonus("morale_damage");
    private static final EntityDataAccessor<Integer> MIRROR =
            SynchedEntityData.defineId(EntityFriendlyCreature.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Integer> ILLUSION =
            SynchedEntityData.defineId(EntityFriendlyCreature.class, EntityDataSerializers.INT);
    private int lifeTicks = -1;
    private int conversionSteps, conversionDelay;

    public final void convertStep(Player player, int threshold) {
        if (level().isClientSide() || !isWild() || hasLimitedLife() || player.level() != level()) return;
        setTarget(null);
        if (conversionSteps >= threshold) {
            conversionSteps = 0;
            setOwnerId(player.getUUID());
            if (player instanceof ServerPlayer serverPlayer) FriendlyTrigger.converted(serverPlayer, this);
            playSound(EngenderSounds.CONVERTED.value(), 3, 1);
        } else {
            conversionSteps++;
            conversionDelay = 200;
            playSound(EngenderSounds.CONVERTING.value(), 3, 1);
        }
    }

    public final void copyFormTraits(EntityFriendlyCreature original) {
        if (original.pendingOwner != null) applyOwner(new OwnerData(null, original.pendingOwner.unresolved().copy()));
        else setOwnerId(original.getOwnerUUID());
        setHero(original.isHero());
        entityData.set(LAST_CHANCE, original.hasLastChance());
        entityData.set(ANTI, original.isAntiMob());
        setSitResting(original.isSitResting());
        setGrowingAge(original.age);
        entityData.set(TOTAL_EXP, original.getTotalEXP());
        setCustomName(original.getCustomName());
    }
    private int morale;

    public final boolean hasLimitedLife() { return lifeTicks >= 0; }
    public final void limitLife(int ticks) { lifeTicks = Math.max(1, ticks); }
    public final int mirrorTicks() { return entityData.get(MIRROR); }
    public final int illusionTicks() { return entityData.get(ILLUSION); }
    public final void mirror(int ticks) { entityData.set(MIRROR, Math.max(0, ticks)); }
    public final void illusion(int ticks) { entityData.set(ILLUSION, Math.max(0, ticks)); }

    private void tickMagic() {
        if (conversionSteps > 0 && --conversionDelay <= 0) {
            conversionDelay = 40;
            conversionSteps--;
        }
        if (getPolymorphTime() > 0) setPolymorphTime(getPolymorphTime() - 1);
        if (mirrorTicks() > 0) mirror(mirrorTicks() - 1);
        if (illusionTicks() > 0) illusion(illusionTicks() - 1);
        if (!hasLimitedLife() || --lifeTicks > 0) return;
        lifeTicks = 5;
        AttributeInstance health = getAttribute(Attributes.MAX_HEALTH);
        if (health.getBaseValue() <= 1) {
            discard();
            return;
        }
        health.setBaseValue(health.getBaseValue() - 1);
        setHealth(Math.min(getHealth(), getMaxHealth()));
        if (health.getBaseValue() <= 4) setNoAi(true);
    }
    private int protection = 20;
    private int meleeDelay;
    private static final EntityDataAccessor<Boolean> LAST_CHANCE =
            SynchedEntityData.defineId(EntityFriendlyCreature.class, EntityDataSerializers.BOOLEAN);
    private static final EntityDataAccessor<Boolean> ANTI =
            SynchedEntityData.defineId(EntityFriendlyCreature.class, EntityDataSerializers.BOOLEAN);
    private static final EntityDataAccessor<Boolean> RESTING =
            SynchedEntityData.defineId(EntityFriendlyCreature.class, EntityDataSerializers.BOOLEAN);
    private static final EntityDataAccessor<Integer> MORPH_TIME =
            SynchedEntityData.defineId(EntityFriendlyCreature.class, EntityDataSerializers.INT);

    // Full caster data stays server-side, even for unsupported legacy forms.
    @Nullable private Tag morphOrigin;
    @Nullable private CompoundTag unreadBook;

    private void restoreReadingBook(CompoundTag tag) {
        unreadBook = null;
        Tag input = tag.get("CurrentBook");
        if (tag.getInt("BookID") == 0 && tag.getInt("BookDurability") == 0) {
            if (input == null) return;
            if (input instanceof ListTag list && (list.isEmpty()
                    || list.size() == 1 && list.get(0) instanceof CompoundTag item && item.isEmpty())) return;
        }
        // Reopening an unresolved save after the hand becomes empty must not mint another book.
        ItemStack book = tag.getBoolean("EngenderUnresolvedBook") ? ItemStack.EMPTY : LegacyStacks.book(registryAccess(), tag);
        if (!book.isEmpty() && getMainHandItem().isEmpty()) {
            setItemSlot(EquipmentSlot.MAINHAND, book);
            setGuaranteedDrop(EquipmentSlot.MAINHAND);
            return;
        }
        // Keep conflicting legacy data separate from live equipment. Never replace a held item.
        unreadBook = new CompoundTag();
        unreadBook.putBoolean("EngenderUnresolvedBook", true);
        for (String key : new String[]{"CurrentBook", "BookID", "BookDurability"}) {
            if (tag.contains(key)) unreadBook.put(key, tag.get(key).copy());
        }
    }

    public final boolean hasLastChance() { return entityData.get(LAST_CHANCE); }
    public final boolean isAntiMob() { return entityData.get(ANTI); }
    public final boolean isSitResting() { return entityData.get(RESTING); }
    public final int getPolymorphTime() { return entityData.get(MORPH_TIME); }

    protected final void setPolymorphTime(int ticks) {
        if (!level().isClientSide()) entityData.set(MORPH_TIME, Math.max(0, ticks));
    }

    @Nullable protected final CompoundTag morphOrigin() {
        return morphOrigin instanceof CompoundTag snapshot ? snapshot : null;
    }

    protected final void setMorphOrigin(CompoundTag snapshot) {
        morphOrigin = snapshot.copy();
    }

    public final void setSitResting(boolean resting) {
        if (level().isClientSide()) return;
        entityData.set(RESTING, resting);
        if (resting) getNavigation().stop();
    }

    public final boolean grantLastChance() {
        if (!isAlive() || hasLastChance() || hasLimitedLife()) return false;
        if (!level().isClientSide()) entityData.set(LAST_CHANCE, true);
        return true;
    }
    private boolean experiencePending;

    private static AttributeModifier halfBaseBonus(String path) {
        return new AttributeModifier(ResourceLocation.fromNamespaceAndPath(EngenderMod.MOD_ID, path),
                0.5, AttributeModifier.Operation.ADD_MULTIPLIED_BASE);
    }

    private static void toggleBonus(AttributeInstance attribute, AttributeModifier bonus, boolean active) {
        if (active) attribute.addOrUpdateTransientModifier(bonus);
        else attribute.removeModifier(bonus.id());
    }

    protected int moraleTicks() {
        return morale;
    }

    public final void setMorale(int ticks) {
        boolean changed = (morale > 0) != (ticks > 0);
        morale = Math.clamp(ticks, 0, 600);
        if (changed) {
            toggleBonus(getAttribute(Attributes.MOVEMENT_SPEED), MORALE_SPEED, morale > 0);
            toggleBonus(getAttribute(Attributes.ATTACK_DAMAGE), MORALE_DAMAGE, morale > 0);
        }
    }

    public float getFakeHealth() {
        return entityData.get(TRAINING_HEALTH);
    }

    public void setFakeHealth(float health) {
        if (!level().isClientSide() && Float.isFinite(health)) {
            entityData.set(TRAINING_HEALTH, Math.clamp(health, 0F, getMaxHealth() * 2));
        }
    }

    public boolean trainingWith(Entity other) {
        return getFakeHealth() > 0 && other instanceof EntityFriendlyCreature ally && ally != this
                && getOwnerUUID() != null && getOwnerUUID().equals(ally.getOwnerUUID());
    }

    public void train(EntityFriendlyCreature partner, float amount) {
        if (!trainingWith(partner) || amount <= 0) return;
        gainExperience(amount);
        setFakeHealth(getFakeHealth() - amount);
        heal(getMaxHealth());
        if (getFakeHealth() == 0) {
            protection = 100;
            removeAllEffects();
            partner.removeAllEffects();
            partner.heal(partner.getMaxHealth());
            addEffect(new MobEffectInstance(MobEffects.CONFUSION, 4));
            setTarget(null);
            partner.setTarget(null);
        }
    }

    public boolean isHero() {
        return entityData.get(HERO);
    }

    public void setHero(boolean hero) {
        if (!level().isClientSide()) entityData.set(HERO, hero);
    }

    public int getSpecialAttackTimer() {
        return entityData.get(SPECIAL_TIMER);
    }

    public void setSpecialAttackTimer(int ticks) {
        if (!level().isClientSide()) entityData.set(SPECIAL_TIMER, Math.max(0, ticks));
    }

    public float getFittness() {
        return (float) Math.min(Float.MAX_VALUE, getAttributeValue(EngenderAttributes.FITTNESS));
    }

    @Override
    public boolean isAlliedTo(Entity other) {
        if (other instanceof StormPart part) return part.parent() == null || isAlliedTo(part.parent());
        if (LeviathanCompat.bound(other)) return LeviathanCompat.alliedTo(this, other);
        if (other == this || !(other instanceof LivingEntity living) || isOwner(living)) return true;
        if (super.isAlliedTo(other)) return true;
        if (other instanceof EntityFriendlyCreature ally) {
            if (isWild() || ally.isWild()) return isWild() && ally.isWild();
            if (getOwnerUUID() != null && getOwnerUUID().equals(ally.getOwnerUUID())) return true;
            // Different owners' creatures remain neutral unless an owner is actually in combat.
            Player owner = getOwner();
            return owner == null || ally.getOwner() == null
                    || (owner.getLastHurtByMob() != ally && owner.getLastHurtMob() != ally);
        }
        if (isWild()) return other instanceof AbstractVillager || other instanceof Squid;
        if (other instanceof Enemy) return false;
        Player owner = getOwner();
        if (owner != null && (owner.getLastHurtByMob() == other || owner.getLastHurtMob() == other)) return false;
        return other instanceof Animal || other instanceof WaterAnimal || other instanceof AmbientCreature
                || other instanceof AbstractVillager || other instanceof SnowGolem
                || other instanceof Player player && player.getAbilities().invulnerable;
    }

    public boolean combatReady() {
        return isAlive() && !isNoAi() && !ownerUnavailable && tickCount > 20 && (isWild() || getOwner() != null);
    }

    public boolean validTarget(@Nullable LivingEntity target) {
        return target != null && target.level() == level() && target.isAlive() && !target.isSpectator()
                && !(target instanceof Player player && player.getAbilities().invulnerable)
                && !(target instanceof EntityFriendlyCreature other && !other.combatReady())
                && !hasEffect(MobEffects.BLINDNESS)
                && (!hasEffect(MobEffects.CONFUSION) || distanceTo(target) <= getBbWidth())
                && !isAlliedTo(target) && canAttack(target) && DraconicCompat.canAssistAgainst(target);
    }

    /** Only deliberate sparring bypasses ally filtering. Area effects still use validTarget. */
    public boolean validMeleeTarget(@Nullable LivingEntity target) {
        if (target instanceof EntityFriendlyCreature partner && partner.trainingWith(this)) {
            return partner.level() == level() && partner.combatReady() && !hasEffect(MobEffects.BLINDNESS)
                    && hasLineOfSight(partner);
        }
        return validTarget(target);
    }

    @Override
    public void setTarget(@Nullable LivingEntity target) {
        super.setTarget(target != null && combatReady() && validMeleeTarget(target) ? target : null);
    }

    public double meleeReachSquared(LivingEntity enemy) {
        return getBbWidth() * getBbWidth() + enemy.getBbWidth() * enemy.getBbWidth() + 4;
    }

    protected int attackInterval() {
        return Mth.ceil(20 - getAttributeBaseValue(EngenderAttributes.DEXTERITY) * 0.1);
    }

    public boolean tryMelee(LivingEntity enemy) {
        if (!combatReady() || meleeDelay > 0 || !validMeleeTarget(enemy)
                || distanceToSqr(enemy) > meleeReachSquared(enemy) || getBoundingBox().maxY <= enemy.getY()) return false;
        meleeDelay = attackInterval();
        swing(InteractionHand.MAIN_HAND);
        return doHurtTarget(enemy);
    }

    @Override
    public boolean doHurtTarget(Entity target) {
        if (level().isClientSide() || !isAlive() || !(target instanceof LivingEntity victim)
                || !victim.isAlive() || victim == this || victim.isSpectator() || !DraconicCompat.canAssistAgainst(victim)
                || (isAlliedTo(victim) && !FriendlyDamage.friendlyFire(this)
                && !(victim instanceof EntityFriendlyCreature ally && ally.trainingWith(this)))) return false;
        float damage = (float) (getAttributeValue(Attributes.ATTACK_DAMAGE)
                * (getAttributeValue(EngenderAttributes.STRENGTH) + 50) / 100);
        if ((isCrouching() || isInvisible() || !hasLineOfSight(victim))
                && victim instanceof Mob mob && mob.getTarget() != this) damage *= 3;
        if (isHero()) damage *= victim instanceof Enemy ? 3 : 1.5F;
        if (victim instanceof EntityFriendlyCreature partner && partner.trainingWith(this)) {
            return partner.hurt(damageSources().mobAttack(this), damage);
        }
        if (!DraconicCompat.isDraconicEntity(victim)) EngenderCombat.markRecentlyHit(victim);
        if (getAttributeBaseValue(EngenderAttributes.AGILITY) >= random.nextDouble() * 10000) {
            if (!DraconicCompat.isDraconicEntity(victim)) victim.invulnerableTime = 0;
            damage *= 10;
            playSound(SoundEvents.GENERIC_EXPLODE.value(), 5, 1);
        }
        boolean protectedTarget = DraconicCompat.protectedEquipment(victim) || DraconicCompat.isDraconicEntity(victim);
        float before = victim.getHealth() + victim.getAbsorptionAmount();
        float shieldBefore = DraconicCompat.hostileShield(victim);
        boolean hit = victim.hurt(damageSources().mobAttack(this), damage);
        if (protectedTarget) {
            // DE may return false when a hit empties exactly the remaining shield, or true with no loss.
            float lost = Math.max(0, before - (victim.getHealth() + victim.getAbsorptionAmount()));
            float drained = Math.max(0, shieldBefore - DraconicCompat.hostileShield(victim));
            if (drained <= 0 && (!hit || lost <= 0)) return false;
            if (drained > 0) {
                setLastHurtMob(victim);
                setEnergy(getEnergy() - .25F);
                gainExperience(Math.min(damage, drained));
                return true;
            }
            damage = Math.min(damage, lost);
        }
        if (hit) {
            setLastHurtMob(victim);
            victim.knockback(isCrouching() ? 2.3 : 0.3, getX() - victim.getX(), getZ() - victim.getZ());
        }
        setEnergy(getEnergy() - 0.25F);
        gainExperience(damage);
        if ((protectedTarget ? victim.dead : EngenderCombat.isInactiveBeforeDeathFlag(victim)) && getOwner() instanceof ServerPlayer player) {
            player.sendSystemMessage(Component.translatable("message.ageofminecraft.kill",
                    victim.getDisplayName(), getDisplayName()));
        }
        return hit;
    }

    @Override
    public boolean hurt(DamageSource source, float amount) {
        if (!isAlive() || level().isClientSide() || amount <= 0 || !Float.isFinite(amount)) return false;
        Entity attacker = source.getEntity();
        if (attacker == this || source.is(DamageTypes.CRAMMING)) return false;
        if (source.is(DamageTypeTags.IS_EXPLOSION)
                && (tickCount <= 20 || protection > 0 || isNoAi() || ownerUnavailable
                    || isHero() && !GuardianDamage.bypassesDefense(source))) return false;
        if (isHero() && (source.is(DamageTypes.WITHER) || source.is(DamageTypes.IN_FIRE)
                || source.is(DamageTypes.ON_FIRE) || source.is(DamageTypes.LAVA) || source.is(DamageTypes.HOT_FLOOR)
                || source.is(DamageTypes.MAGIC) || source.is(DamageTypes.INDIRECT_MAGIC))) return false;
        if (attacker instanceof LivingEntity living && isOwner(living)) {
            setMorale(morale + 40);
            setTarget(null);
            setLastHurtByMob(null);
            getNavigation().stop();
        }
        if (!trainingWith(attacker) && attacker instanceof LivingEntity && isAlliedTo(attacker)
                && (attacker instanceof EntityFriendlyCreature || !FriendlyDamage.friendlyFire(this))) return false;
        if (protection > 0 && !source.is(DamageTypeTags.BYPASSES_INVULNERABILITY)) return false;
        if (isInvulnerableTo(source)) return false;
        boolean protectedTarget = !trainingWith(attacker) && (this instanceof EntityChaosGuardian || DraconicCompat.protectedEquipment(this));
        float before = getHealth() + getAbsorptionAmount();
        if (!trainingWith(attacker)) {
            if (getTarget() == null && attacker instanceof LivingEntity enemy
                    && !source.is(DamageTypeTags.IS_EXPLOSION) && validTarget(enemy)) setTarget(enemy);
            if (!protectedTarget) gainExperience(amount);
        }
        boolean taken = super.hurt(source, amount);
        if (protectedTarget && taken) {
            float lost = before - (getHealth() + getAbsorptionAmount());
            if (lost > 0) gainExperience(Math.min(amount, lost));
        }
        if (taken && isSitResting()) setSitResting(false);
        if (taken && illusionTicks() > 0) {
            illusion(0);
            spawnAnim();
        }
        return taken;
    }

    @Override
    public boolean killedEntity(ServerLevel level, LivingEntity victim) {
        boolean result = super.killedEntity(level, victim);
        if (result) {
            gainExperience(victim.getMaxHealth() * (victim instanceof EnderDragon || victim instanceof WitherBoss ? 9F : 4.5F));
            if (getTarget() == victim) setTarget(null);
            getNavigation().stop();
        }
        return result;
    }

    @Override
    public void die(DamageSource source) {
        if (dead || isRemoved()) return;
        if (hasLastChance() && !level().isClientSide()) {
            entityData.set(LAST_CHANCE, false);
            protection = 200;
            setHealth(1);
            removeAllEffects();
            addEffect(new MobEffectInstance(MobEffects.GLOWING, 200, 1));
            setTarget(null);
            setLastHurtByMob(null);
            setEnergy(100);
            level().broadcastEntityEvent(this, (byte) 35);
            Player owner = getOwner();
            if (owner != null) {
                teleportTo(owner.getX(), owner.getY(), owner.getZ());
                setYRot(owner.getYRot());
                setXRot(owner.getXRot());
            }
            return;
        }
        super.die(source);
        if (dead && level() instanceof ServerLevel world) {
            stopGoals();
            if (EngenderConfig.MESSAGES.get() && (isHero() || isEngenderBoss())) {
                Player owner = getOwner();
                Component name = getName();
                for (ServerPlayer viewer : world.getServer().getPlayerList().getPlayers()) {
                    boolean own = isOwner(viewer);
                    Component text;
                    if (own) text = Component.translatable("message.ageofminecraft.own_fallen", name);
                    else if (owner == null) text = Component.translatable("message.ageofminecraft.fallen", name);
                    else text = Component.translatable("message.ageofminecraft.army_fallen", name, owner.getName());
                    new Dialogue(Component.empty(), text, false, own ? Dialogue.TEXT_ENEMY : Dialogue.TEXT_ALLY,
                            own ? Dialogue.BACKGROUND_ENEMY : Dialogue.BACKGROUND_ALLY).sendTo(viewer);
                }
            }
        }
        if (dead && EngenderConfig.MESSAGES.get() && getOwner() instanceof ServerPlayer player) {
            player.sendSystemMessage(getCombatTracker().getDeathMessage());
        }
    }

    @Override
    protected boolean shouldDropLoot() {
        return !hasLimitedLife() && super.shouldDropLoot();
    }

    @Override
    protected int getBaseExperienceReward() {
        int xp = super.getBaseExperienceReward();
        if (isBaby()) xp = (int) (xp * 2.5F);
        xp += getAttributeValue(EngenderAttributes.STRENGTH) / 10;
        xp += getAttributeValue(EngenderAttributes.STAMINA) / 10;
        xp += getAttributeValue(EngenderAttributes.AGILITY) / 10;
        xp += getAttributeValue(EngenderAttributes.INTELLIGENCE) / 10;
        xp += getAttributeValue(EngenderAttributes.DEXTERITY) / 10;
        return (int) (xp * getFittness());
    }

    @Override
    protected void dropExperience(@Nullable Entity killer) {
        // Vanilla calls this during die(). The original mob pays on the second grounded death tick.
        experiencePending = shouldDropLoot() && !wasExperienceConsumed()
                && level().getGameRules().getBoolean(GameRules.RULE_DOMOBLOOT);
    }

    @Override
    protected boolean isAlwaysExperienceDropper() {
        return level().getGameRules().getBoolean(GameRules.RULE_DOMOBLOOT);
    }

    protected int experienceTick() { return 2; }
    protected int corpseDuration() {
        return level().getGameRules().getBoolean(EngenderGameRules.DISABLE_CORPSES.key()) ? 20 : 600;
    }

    protected boolean advanceCorpseClock() { return onGround(); }

    @Override
    protected void tickDeath() {
        getNavigation().stop();
        clearFire();
        if (!advanceCorpseClock()) {
            deathTime = 0;
            return;
        }
        ++deathTime;
        if (level().isClientSide()) return;
        if (deathTime == 1) {
            setTarget(null);
            removeAllEffects();
        }
        if (deathTime >= experienceTick() && experiencePending) {
            experiencePending = false;
            if (level().getGameRules().getBoolean(GameRules.RULE_DOMOBLOOT)) super.dropExperience(getKillCredit());
        }
        if (deathTime >= corpseDuration()) {
            level().broadcastEntityEvent(this, (byte) 60);
            remove(RemovalReason.KILLED);
        }
    }

    private static final EntityDataAccessor<Boolean> BABY =
            SynchedEntityData.defineId(EntityFriendlyCreature.class, EntityDataSerializers.BOOLEAN);
    private float dimensionFitness = 1;
    private int age;
    private boolean ownerUnavailable;

    @Override
    public boolean isBaby() {
        return entityData.get(BABY);
    }

    @Override
    public void setBaby(boolean baby) {
        setGrowingAge(baby ? -24000 : 0);
    }

    public void setGrowingAge(int ticks) {
        if (level().isClientSide()) return;
        age = ticks;
        entityData.set(BABY, ticks < 0);
        toggleBonus(getAttribute(Attributes.MOVEMENT_SPEED), BABY_SPEED, ticks < 0);
    }

    @Override
    public float getAgeScale() {
        return isBaby() ? 0.5F : 1;
    }

    @Override
    protected EntityDimensions getDefaultDimensions(Pose pose) {
        // LivingEntity already applies getAgeScale. Model scaling is handled by the renderer.
        return super.getDefaultDimensions(pose).scale(dimensionFitness > 0 ? dimensionFitness : 1);
    }

    @Override
    public void onSyncedDataUpdated(EntityDataAccessor<?> key) {
        super.onSyncedDataUpdated(key);
        if (BABY.equals(key)) refreshDimensions();
    }

    @Override
    protected void registerGoals() {
        super.registerGoals();
        goalSelector.addGoal(3, new GuardGoal(this));
        if (getNavigation() instanceof GroundPathNavigation ground) {
            ground.setCanOpenDoors(true);
            goalSelector.addGoal(0, new OpenDoorGoal(this, true));
        }
        goalSelector.addGoal(0, new WildAdultGoal(this));
        goalSelector.addGoal(1, new AvoidEntityGoal<LivingEntity>(this, LivingEntity.class, this::shouldAvoid,
                16, 1.25, 1.25, other -> !other.isSpectator()) {
            @Override
            public boolean canContinueToUse() {
                return super.canContinueToUse() && shouldAvoid(toAvoid);
            }

            @Override
            public void stop() {
                super.stop();
                pathNav.stop();
                path = null;
            }
        });
        targetSelector.addGoal(0, new FriendlyTargetGoal(this, Trigger.RETALIATE));
        targetSelector.addGoal(0, new FriendlyTargetGoal(this, Trigger.DEFEND));
        targetSelector.addGoal(0, new FriendlyTargetGoal(this, Trigger.ASSIST));
        targetSelector.addGoal(2, new FriendlyTargetGoal(this, Trigger.NEAREST));
    }

    @Override
    protected float getEquipmentDropChance(EquipmentSlot slot) {
        return DraconicCompat.equipped(this, slot) ? 2F : super.getEquipmentDropChance(slot);
    }

    @Override
    protected InteractionResult mobInteract(Player player, InteractionHand hand) {
        if (!isAlive()) return InteractionResult.PASS;
        InteractionResult equipment = DraconicCompat.interact(this, player, hand);
        if (equipment != InteractionResult.PASS) return equipment;
        if (isBaby() || isPassenger()) {
            if (!isOwner(player)) return InteractionResult.PASS;
            if (!level().isClientSide()) {
                if (isPassenger()) stopRiding();
                else startRiding(player, true);
            }
            return InteractionResult.sidedSuccess(level().isClientSide());
        }
        ItemStack stack = player.getItemInHand(hand);
        if (isAlliedTo(player) && getMainHandItem().isEmpty() && stack.has(DataComponents.FOOD)) {
            if (!level().isClientSide()) {
                setItemSlot(EquipmentSlot.MAINHAND, player.hasInfiniteMaterials() ? stack.copy() : stack.split(stack.getCount()));
                setGuaranteedDrop(EquipmentSlot.MAINHAND);
                playSound(SoundEvents.PLAYER_BURP, 1, 1);
            }
            return InteractionResult.sidedSuccess(level().isClientSide());
        }
        return super.mobInteract(player, hand);
    }

    private void eatHeldFood() {
        if (isUsingItem() || (getEnergy() >= 90 && getHealth() > getMaxHealth() / 2)) return;
        if (getMainHandItem().has(DataComponents.FOOD)) startUsingItem(InteractionHand.MAIN_HAND);
        else if (getOffhandItem().has(DataComponents.FOOD)) startUsingItem(InteractionHand.OFF_HAND);
    }

    @Override
    protected void completeUsingItem() {
        FoodProperties food = getUseItem().get(DataComponents.FOOD);
        super.completeUsingItem();
        if (!level().isClientSide() && food != null) {
            heal(food.nutrition());
            setEnergy(getEnergy() + 5 * food.nutrition());
        }
    }

    @Override
    public void jumpFromGround() {
        if (getEnergy() > 5) super.jumpFromGround();
        setEnergy(getEnergy() - 0.05F);
    }

    private boolean shouldAvoid(@Nullable LivingEntity threat) {
        return shouldFlee() && getAttributeValue(EngenderAttributes.INTELLIGENCE) > 4 && validTarget(threat);
    }

    public boolean shouldFlee() {
        return getHealth() <= 4 && getHealth() < getMaxHealth();
    }

    @Override
    public boolean isEffectiveAi() {
        return super.isEffectiveAi() && !ownerUnavailable;
    }

    private void stopGoals() {
        targetSelector.getAvailableGoals().forEach(goal -> { if (goal.isRunning()) goal.stop(); });
        goalSelector.getAvailableGoals().forEach(goal -> { if (goal.isRunning()) goal.stop(); });
        setTarget(null);
        setLastHurtByMob(null);
        getNavigation().stop();
    }

    private static final EntityDataAccessor<Optional<BlockPos>> GUARD =
            SynchedEntityData.defineId(EntityFriendlyCreature.class, EntityDataSerializers.OPTIONAL_BLOCK_POS);
    @Nullable public final BlockPos guardPos() { return entityData.get(GUARD).orElse(null); }

    public final void guard(@Nullable BlockPos pos) {
        if (pos != null) restrictTo(pos, 16);
        else if (guardPos() != null) clearRestriction();
        entityData.set(GUARD, Optional.ofNullable(pos).map(BlockPos::immutable));
    }

    private void updateOrders() {
        BlockPos guard = guardPos();
        if (guard != null && tickCount % 20 == 0 && level().hasChunkAt(guard)
                && !level().getBlockState(guard).is(EngenderBlocks.GUARD.get())) guard(null);
        Player owner = getOwner();
        boolean unavailable = !isWild() && (owner == null || !owner.isAlive() || owner.isSpectator());
        if (unavailable && !ownerUnavailable) stopGoals();
        if (tickCount > 0 && tickCount % 300 == 0 && guard == null && getTarget() == null
                && !isPassenger() && !isVehicle() && onGround() && !getNavigation().isDone()
                && getDeltaMovement().horizontalDistanceSqr() == 0) setSitResting(true);
        if (isSitResting()) {
            if (guard != null || getTarget() != null || isVehicle() || isPassenger()
                    || owner != null && distanceToSqr(owner) > 100) setSitResting(false);
            else getNavigation().stop();
        }
        if (hasEffect(MobEffects.CONFUSION) && tickCount % 10 == 0) getNavigation().stop();
        ownerUnavailable = unavailable;
        LivingEntity target = getTarget();
        if (target != null && (!combatReady() || !validMeleeTarget(target)
                || distanceTo(target) > getAttributeValue(Attributes.FOLLOW_RANGE))) {
            setTarget(null);
            getNavigation().stop();
        }
    }

    // Only the server keeps legacy input. Tracking clients need the reservation, not the name.
    @Nullable
    private OwnerData pendingOwner;

    protected EntityFriendlyCreature(EntityType<? extends EntityFriendlyCreature> type, Level level) {
        super(type, level);
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        super.defineSynchedData(builder);
        builder.define(GUARD, Optional.empty());
        builder.define(BABY, false);
        builder.define(TRAINING_HEALTH, 0F);
        builder.define(HERO, false);
        builder.define(SPECIAL_TIMER, 0);
        builder.define(MIRROR, 0);
        builder.define(ILLUSION, 0);
        builder.define(TOTAL_EXP, 0F);
        builder.define(ENERGY, 100F);
        builder.define(OWNER_ID, Optional.empty());
        builder.define(OWNER_UNRESOLVED, false);
        builder.define(LAST_CHANCE, false);
        builder.define(ANTI, false);
        builder.define(RESTING, false);
        builder.define(MORPH_TIME, 0);
    }

    @Override
    @Nullable
    public UUID getOwnerUUID() {
        return entityData.get(OWNER_ID).orElse(null);
    }

    @Nullable
    public UUID getOwnerId() {
        return getOwnerUUID();
    }

    /** Explicit server-side assignment or release. Loading a save does not create teams. */
    public void setOwnerId(@Nullable UUID id) {
        if (level() instanceof ServerLevel serverLevel) {
            if (id != null) {
                Nexudium.get(serverLevel.getServer()).ensurePlayerTeam(id);
            }
            if (!Objects.equals(id, getOwnerUUID())) guard(null);
            applyOwner(new OwnerData(id, null));
        }
    }

    private void applyOwner(OwnerData owner) {
        if (!Objects.equals(getOwnerUUID(), owner.id())) stopGoals();
        pendingOwner = owner.unresolved() == null ? null : owner;
        entityData.set(OWNER_ID, Optional.ofNullable(owner.id()));
        entityData.set(OWNER_UNRESOLVED, pendingOwner != null);
    }

    public boolean isWild() {
        return getOwnerUUID() == null && !entityData.get(OWNER_UNRESOLVED);
    }

    public boolean isOwner(@Nullable LivingEntity candidate) {
        return candidate instanceof Player player && player.getUUID().equals(getOwnerUUID());
    }

    public boolean hasOwner(Player player) {
        return isOwner(player);
    }

    /** A local reference for interactions, never a source of persisted identity. */
    @Override
    @Nullable
    public Player getOwner() {
        UUID id = getOwnerUUID();
        return id == null ? null : level().getPlayerByUUID(id);
    }

    @Override
    @Nullable
    public PlayerTeam getTeam() {
        Player owner = getOwner();
        return owner == null ? super.getTeam() : owner.getTeam();
    }

    /** Server directory membership is distinct from the vanilla scoreboard team. */
    @Nullable
    public EngenderTeam getOwnerTeam() {
        UUID id = getOwnerUUID();
        if (id != null && level() instanceof ServerLevel serverLevel) {
            return Nexudium.get(serverLevel.getServer()).getTeamByLeader(id);
        }
        return null;
    }

    @Override
    public boolean requiresCustomPersistence() {
        return !isWild() || super.requiresCustomPersistence();
    }

    @Override
    public void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        OwnerData owner = pendingOwner != null ? pendingOwner : new OwnerData(getOwnerUUID(), null);
        owner.write(tag);
        BlockPos guard = guardPos();
        if (guard != null) {
            tag.putInt("GPX", guard.getX());
            tag.putInt("GPY", guard.getY());
            tag.putInt("GPZ", guard.getZ());
            tag.putString("GuardDimension", level().dimension().location().toString());
        }
        tag.putInt("EngenderDataVersion", DATA_VERSION);
        tag.remove("Level");
        tag.putFloat("TotalEXP", getTotalEXP());
        tag.putFloat("Energy", getEnergy());
        tag.putInt("Age", age);
        tag.putBoolean("IsBaby", isBaby());
        tag.putFloat("FakeHealth", getFakeHealth());
        tag.putBoolean("Hero", isHero());
        tag.putBoolean("LastChance", hasLastChance());
        tag.putBoolean("Anti", isAntiMob());
        tag.putBoolean("SitResting", isSitResting());
        tag.putInt("MorphTime", getPolymorphTime());
        if (unreadBook != null) tag.merge(unreadBook);
        if (morphOrigin != null) tag.put("PolymorpherData", morphOrigin.copy());
        tag.putInt("SAT", getSpecialAttackTimer());
        tag.putInt("MirrorTime", mirrorTicks());
        tag.putInt("IllusionTime", illusionTicks());
        if (hasLimitedLife()) tag.putInt("LifeTicks", lifeTicks);
        tag.putInt("EngenderProtection", protection);
        tag.putInt("EngenderMeleeDelay", meleeDelay);
        tag.putBoolean("EngenderDead", dead);
        tag.putBoolean("EngenderPendingXp", experiencePending);
        FriendlyStat.save(this, tag);
    }

    @Override
    public void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        if (level() instanceof ServerLevel serverLevel) {
            entityData.set(TOTAL_EXP, FriendlyProgress.read(tag));
            setEnergy(tag.contains("Energy", Tag.TAG_ANY_NUMERIC) ? tag.getFloat("Energy") : 100);
            setGrowingAge(tag.contains("Age", Tag.TAG_ANY_NUMERIC) ? tag.getInt("Age")
                    : tag.getBoolean("IsBaby") ? -24000 : 0);
            guard(tag.contains("GPX") && tag.contains("GPY") && tag.contains("GPZ")
                    && (!tag.contains("GuardDimension") || tag.getString("GuardDimension").equals(level().dimension().location().toString()))
                    ? new BlockPos(tag.getInt("GPX"), tag.getInt("GPY"), tag.getInt("GPZ")) : null);
            setHero(tag.getBoolean("Hero"));
            setFakeHealth(tag.getFloat("FakeHealth"));
            entityData.set(LAST_CHANCE, tag.getBoolean("LastChance"));
            entityData.set(ANTI, tag.getBoolean("Anti"));
            setSitResting(tag.getBoolean("SitResting"));
            setPolymorphTime(tag.getInt("MorphTime"));
            restoreReadingBook(tag);
            Tag snapshot = tag.get("PolymorpherData");
            morphOrigin = snapshot == null ? null : snapshot.copy();
            setSpecialAttackTimer(tag.getInt("SAT"));
            mirror(tag.getInt("MirrorTime"));
            illusion(tag.getInt("IllusionTime"));
            lifeTicks = tag.contains("LifeTicks") ? Math.max(-1, tag.getInt("LifeTicks")) : -1;
            protection = Math.clamp(tag.getInt("EngenderProtection"), 0, 200);
            meleeDelay = Math.clamp(tag.getInt("EngenderMeleeDelay"), 0, 20);
            // Legacy corpses have already run the old death callback. Never replay loot on import.
            boolean legacy = tag.getInt("EngenderDataVersion") < 1;
            dead = getHealth() <= 0 && (legacy || tag.getBoolean("EngenderDead"));
            experiencePending = !legacy && dead && tag.getBoolean("EngenderPendingXp");
            FriendlyStat.load(this, tag);
            applyOwner(resolveLegacyName(OwnerData.read(tag), serverLevel.getServer()));
        }
    }

    private static OwnerData resolveLegacyName(OwnerData owner, MinecraftServer server) {
        String name = owner.legacyName();
        if (name == null || !server.isSameThread()) {
            return owner;
        }
        try {
            UUID converted = OldUsersConverter.convertMobOwnerIfNecessary(server, name);
            return converted == null ? owner : new OwnerData(converted, null);
        } catch (RuntimeException failure) {
            LOGGER.warn("Could not convert legacy owner {}. Keeping the original owner data.", name, failure);
            return owner;
        }
    }

    @Override
    public void tick() {
        // Attribute packets may arrive after the initial baby flag on a tracking client.
        float fitness = getFittness();
        if (fitness != dimensionFitness) {
            dimensionFitness = fitness;
            refreshDimensions();
        }
        if (!level().isClientSide()) {
            if (isAlive()) {
                if (getMainHandItem().getItem() instanceof LearningBook book) {
                    book.read(this, getMainHandItem());
                }
                tickMagic();
                if (isRemoved()) return;
                updateOrders();
                if (morale > 0) {
                    if (morale == 600) {
                        addEffect(new MobEffectInstance(MobEffects.DIG_SPEED, 400));
                        if (onGround()) jumpFromGround();
                    }
                    setMorale(morale - 1);
                    setSprinting(morale > 0 && !getNavigation().isDone());
                }
                if (!ownerUnavailable) eatHeldFood();
                if (!ownerUnavailable && age < Integer.MAX_VALUE) {
                    if (++age == 0) {
                        setGrowingAge(0);
                        playSound(EngenderSounds.HERO_BIRTH.value(), 1, 1.5F);
                    }
                }
            }
            if (protection > 0) --protection;
            if (meleeDelay > 0) --meleeDelay;
            if (getSpecialAttackTimer() > 0) setSpecialAttackTimer(getSpecialAttackTimer() - 1);
        }
        super.tick();
        // Retry only against the online list. Never repeat profile lookups every tick.
        if (pendingOwner != null && tickCount % 20 == 0 && level() instanceof ServerLevel serverLevel) {
            String name = pendingOwner.legacyName();
            if (name != null) {
                Player player = serverLevel.getServer().getPlayerList().getPlayerByName(name);
                if (player != null) {
                    setOwnerId(player.getUUID());
                }
            }
        }
    }

    public static boolean isBossType(String id) {
        return switch (id) {
            case "ageofminecraft:abomniablesnowmanhelpful", "ageofminecraft:enderdragonhelpful", "ageofminecraft:chaosguardianhelpful",
                    "ageofminecraft:ghastherhelpful", "ageofminecraft:witherbosshelpful",
                    "ageofminecraft:witherbosscommandblockhelpful", "ageofminecraft:witherstormbosshelpful",
                    "ageofminecraft:darkness" -> true;
            default -> false;
        };
    }

    public final boolean isEngenderBoss() {
        return isBossType(BuiltInRegistries.ENTITY_TYPE.getKey(getType()).toString());
    }
}
