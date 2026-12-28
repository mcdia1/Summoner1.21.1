package io.github.mcdia1.engender.entity.tier4;

import io.github.mcdia1.engender.compat.draconicevolution.DraconicCompat;
import io.github.mcdia1.engender.entity.ai.FollowLeaderGoal;
import io.github.mcdia1.engender.entity.ai.FriendlyRangedGoal;
import io.github.mcdia1.engender.entity.base.EntityFriendlyCreature;
import io.github.mcdia1.engender.entity.base.FriendlySpecies;
import io.github.mcdia1.engender.registry.EngenderAttributes;
import io.github.mcdia1.engender.registry.EngenderSounds;
import javax.annotation.Nullable;
import net.minecraft.core.Holder;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.tags.EntityTypeTags;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageTypes;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.goal.FloatGoal;
import net.minecraft.world.entity.ai.goal.RandomLookAroundGoal;
import net.minecraft.world.entity.ai.goal.RandomStrollGoal;
import net.minecraft.world.entity.projectile.ThrownPotion;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.alchemy.Potion;
import net.minecraft.world.item.alchemy.PotionContents;
import net.minecraft.world.item.alchemy.Potions;
import net.minecraft.world.level.Level;
import net.neoforged.neoforge.common.Tags;

public final class EntityWitch extends FriendlySpecies {
    public EntityWitch(EntityType<? extends EntityWitch> type, Level level) {
        super(type, level);
        xpReward = 10;
    }

    @Override
    protected void registerGoals() {
        super.registerGoals();
        goalSelector.addGoal(0, new FloatGoal(this));
        goalSelector.addGoal(2, new FollowLeaderGoal(this, 1.2, 32.0F, 8.0F));
        goalSelector.addGoal(5, new RandomStrollGoal(this, 1.0, 80));
        goalSelector.addGoal(8, new RandomLookAroundGoal(this));
        goalSelector.addGoal(3, new FriendlyRangedGoal(this, 1, 40, 40, 10, this::shoot));
    }

    @Override
    public boolean canBeAffected(MobEffectInstance effect) {
        return !effect.is(MobEffects.POISON) && super.canBeAffected(effect);
    }

    @Override
    public boolean hurt(DamageSource source, float amount) {
        if (source.getEntity() == this) return false;
        return super.hurt(source, source.is(DamageTypes.MAGIC) || source.is(DamageTypes.INDIRECT_MAGIC) ? amount * .15F : amount);
    }

    @Override
    public void die(DamageSource source) {
        super.die(source);
        if (!isAlive()) {
            action(0);
            focus(null);
        }
    }

    @Nullable
    private Holder<Potion> selectDrink() {
        if (random.nextFloat() < .1F && !hasEffect(MobEffects.WATER_BREATHING)) return Potions.LONG_WATER_BREATHING;
        if (random.nextFloat() < .1F && !hasEffect(MobEffects.FIRE_RESISTANCE)) return Potions.LONG_FIRE_RESISTANCE;
        if (random.nextFloat() < .1F && !hasEffect(MobEffects.MOVEMENT_SPEED)) return Potions.STRONG_SWIFTNESS;
        if (random.nextFloat() < .1F && !hasEffect(MobEffects.REGENERATION)) return Potions.LONG_REGENERATION;
        if (random.nextFloat() < .1F && !hasEffect(MobEffects.NIGHT_VISION)) return Potions.LONG_NIGHT_VISION;
        if (random.nextFloat() < .1F && !hasEffect(MobEffects.JUMP)) return Potions.STRONG_LEAPING;
        if (random.nextFloat() < .1F && !hasEffect(MobEffects.DAMAGE_BOOST) && enemy() != null) return Potions.STRONG_STRENGTH;
        return random.nextFloat() < .1F && getHealth() < getMaxHealth() ? Potions.STRONG_HEALING : null;
    }

    private void shoot(LivingEntity target, float power) {
        if (action() != 0 || isUsingItem()) return;
        for (int i = 0; i < (isHero() ? 3 : 1) && validTarget(target); i++) {
            Holder<Potion> potion = Potions.STRONG_HARMING;
            if (target instanceof EntityWitch || target.getType() == EntityType.WITCH) {
                target.hurt(damageSources().inWall(), 5);
                target.addEffect(new MobEffectInstance(MobEffects.LEVITATION, 100, 4));
                potion = Potions.AWKWARD;
            } else if (target.getType().is(EntityTypeTags.UNDEAD)) potion = Potions.STRONG_HEALING;
            else if (!target.getType().is(Tags.EntityTypes.BOSSES) && !DraconicCompat.isDraconicEntity(target)) {
                if (!target.hasEffect(MobEffects.MOVEMENT_SLOWDOWN)) potion = Potions.LONG_SLOWNESS;
                else if (target.getHealth() >= 2 && !target.hasEffect(MobEffects.POISON)
                        && target.canBeAffected(new MobEffectInstance(MobEffects.POISON))) potion = Potions.STRONG_POISON;
                else if (!target.hasEffect(MobEffects.WEAKNESS)) potion = Potions.LONG_WEAKNESS;
            }
            ThrownPotion shot = new ThrownPotion(level(), this);
            shot.setItem(PotionContents.createItemStack(getAttributeValue(EngenderAttributes.INTELLIGENCE) > 40
                    ? Items.LINGERING_POTION : Items.SPLASH_POTION, potion));
            launch(shot, target, target.getY(), .2, 1, 9);
            swing(InteractionHand.MAIN_HAND);
            playSound(SoundEvents.WITCH_THROW, 1, 1);
        }
    }

    @Override
    public void aiStep() {
        super.aiStep();
        if (!(level() instanceof ServerLevel world) || !isAlive()) return;
        LivingEntity target = enemy();
        if (action() == 2) {
            if (target == null || target.getId() != focusId() || !isHero() || getSpecialAttackTimer() <= 1180) {
                if (isHero() && target != null && target.getId() == focusId() && getSpecialAttackTimer() == 1180) {
                    for (LivingEntity victim : enemies(24)) {
                        if (!(victim instanceof Mob) || victim instanceof EntityFriendlyCreature
                                || victim.getType().is(Tags.EntityTypes.BOSSES) || DraconicCompat.isDraconicEntity(victim)) continue;
                        var pig = EntityType.PIG.create(world);
                        if (pig == null) continue;
                        pig.moveTo(victim.position(), victim.getYRot(), victim.getXRot());
                        if (world.addFreshEntity(pig)) {
                            victim.discard();
                            pig.spawnAnim();
                        }
                    }
                }
                action(0);
                focus(null);
            }
            return;
        }
        if (isUsingItem()) {
            action(1);
            return;
        }
        action(0);
        if (!combatReady()) return;
        if (target != null && isHero() && getSpecialAttackTimer() == 0 && distanceToSqr(target) < 256) {
            setSpecialAttackTimer(1200);
            focus(target);
            action(2);
            playSound(EngenderSounds.WITCH_SPECIAL.value(), 10, 1);
        } else if (getMainHandItem().isEmpty() || getMainHandItem().is(Items.POTION)) {
            Holder<Potion> drink = selectDrink();
            if (getMainHandItem().isEmpty() && drink != null) {
                setItemSlot(EquipmentSlot.MAINHAND, PotionContents.createItemStack(Items.POTION, drink));
            }
            if (getMainHandItem().is(Items.POTION)) {
                startUsingItem(InteractionHand.MAIN_HAND);
                action(1);
            }
        } else if (getMainHandItem().is(Items.GLASS_BOTTLE)) setItemSlot(EquipmentSlot.MAINHAND, ItemStack.EMPTY);
    }
}
