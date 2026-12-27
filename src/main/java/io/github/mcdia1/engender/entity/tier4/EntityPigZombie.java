package io.github.mcdia1.engender.entity.tier4;

import io.github.mcdia1.engender.EngenderMod;
import io.github.mcdia1.engender.entity.tier3.EntityZombie;
import io.github.mcdia1.engender.registry.EngenderSounds;
import javax.annotation.Nullable;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.DifficultyInstance;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.SpawnGroupData;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.ServerLevelAccessor;

public final class EntityPigZombie extends EntityZombie {
    private static final EntityDataAccessor<Boolean> OLD_SKIN =
            SynchedEntityData.defineId(EntityPigZombie.class, EntityDataSerializers.BOOLEAN);

    @Override protected void defineSynchedData(SynchedEntityData.Builder builder) {
        super.defineSynchedData(builder);
        builder.define(OLD_SKIN, false);
    }

    public EntityPigZombie(EntityType<? extends EntityPigZombie> type, Level level) {
        super(type, level);
        xpReward = 5;
    }

    private int anger, soundDelay;
    public boolean hasOldSkin() { return entityData.get(OLD_SKIN); }
    private static final AttributeModifier RAGE = new AttributeModifier(
            ResourceLocation.fromNamespaceAndPath(EngenderMod.MOD_ID, "pigman_rage"), .075, AttributeModifier.Operation.ADD_VALUE);

    @Override protected boolean canRide(Player player) {
        return getOwnerUUID() != null && isAlliedTo(player) && (hasPassenger(player) || player.isHolding(Items.SADDLE));
    }

    @Override
    protected InteractionResult mobInteract(Player player, InteractionHand hand) {
        if (player.getItemInHand(hand).is(Items.SADDLE) && !isPassenger() && !isVehicle() && canRide(player)) {
            if (!level().isClientSide() && player.startRiding(this)) playSound(SoundEvents.PIG_SADDLE, .5F, 1);
            return InteractionResult.sidedSuccess(level().isClientSide());
        }
        return super.mobInteract(player, hand);
    }

    @Override public boolean fireImmune() { return true; }

    @Override
    public boolean hurt(DamageSource source, float amount) {
        if (!super.hurt(source, amount)) return false;
        if (source.getEntity() instanceof LivingEntity attacker && validTarget(attacker)) {
            anger = 600;
            soundDelay = random.nextInt(150);
            setTarget(attacker);
        }
        return true;
    }

    @Override
    protected void rally(ServerLevel world, LivingEntity target) {
        if (moraleTicks() > 200 && combatReady()) {
            anger = 600;
            invulnerableTime = 0;
            addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SPEED, 20, 9));
            if (target != null && distanceToSqr(target) < 4) doHurtTarget(target);
        }
        if (soundDelay > 0 && --soundDelay == 0) playSound(SoundEvents.ZOMBIFIED_PIGLIN_ANGRY, 1, 1.8F);
        if (anger > 0) {
            if (!getAttribute(Attributes.MOVEMENT_SPEED).hasModifier(RAGE.id())) {
                getAttribute(Attributes.MOVEMENT_SPEED).addTransientModifier(RAGE);
            }
            --anger;
        } else getAttribute(Attributes.MOVEMENT_SPEED).removeModifier(RAGE.id());
        setSprinting(anger > 0);
        if (action() > 0) action(action() - 1);
        if (isHero() && getSpecialAttackTimer() == 0 && validTarget(target) && distanceToSqr(target) < target.getBbWidth() + 9) {
            setSpecialAttackTimer(500);
            action(10);
            jumpFromGround();
            target.push(0, 2, 0);
            playSound(EngenderSounds.PIGMAN_SPECIAL.value(), 1, 1);
            target.hurt(damageSources().mobAttack(this), (float)getAttributeValue(Attributes.ATTACK_DAMAGE) * 5);
        }
    }

    @Override
    public SpawnGroupData finalizeSpawn(ServerLevelAccessor world, DifficultyInstance difficulty,
            MobSpawnType reason, @Nullable SpawnGroupData group) {
        SpawnGroupData data = super.finalizeSpawn(world, difficulty, reason, group);
        setItemSlot(EquipmentSlot.MAINHAND, new ItemStack(Items.GOLDEN_SWORD));
        return data;
    }

    @Override
    public void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        tag.putShort("Anger", (short)anger);
        tag.putBoolean("OldPEPigman", hasOldSkin());
    }

    @Override
    public void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        anger = Math.max(0, tag.getShort("Anger"));
        entityData.set(OLD_SKIN, tag.getBoolean("OldPEPigman"));
    }
}
