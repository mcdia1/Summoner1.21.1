package io.github.mcdia1.engender.entity.tier4;

import io.github.mcdia1.engender.EngenderMod;
import io.github.mcdia1.engender.entity.base.FriendlySpecies;
import java.util.Optional;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.tags.EntityTypeTags;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.RandomLookAroundGoal;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.AbstractArrow;
import net.minecraft.world.entity.projectile.ShulkerBullet;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.item.DyeItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

public final class EntityShulker extends FriendlySpecies {
    private static final EntityDataAccessor<Optional<BlockPos>> ANCHOR =
            SynchedEntityData.defineId(EntityShulker.class, EntityDataSerializers.OPTIONAL_BLOCK_POS);

    public EntityShulker(EntityType<? extends EntityShulker> type, Level level) {
        super(type, level);
        xpReward = 10;
        variant(DyeColor.PURPLE.getId());
        peek(0);
    }

    @Override
    protected void registerGoals() {
        super.registerGoals();
        goalSelector.addGoal(8, new RandomLookAroundGoal(this));
    }

    private static final EntityDataAccessor<Direction> FACE =
            SynchedEntityData.defineId(EntityShulker.class, EntityDataSerializers.DIRECTION);
    private static final AttributeModifier SHELL = new AttributeModifier(
            ResourceLocation.fromNamespaceAndPath(EngenderMod.MOD_ID, "covered"), 20, AttributeModifier.Operation.ADD_VALUE);
    private int delay = 60;
    public Optional<BlockPos> attachment() { return entityData.get(ANCHOR); }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        super.defineSynchedData(builder);
        builder.define(ANCHOR, Optional.empty());
        builder.define(FACE, Direction.DOWN);
    }

    public Direction face() { return entityData.get(FACE); }

    private void peek(int amount) {
        action(amount);
        if (amount == 0) {
            if (!getAttribute(Attributes.ARMOR).hasModifier(SHELL.id())) getAttribute(Attributes.ARMOR).addTransientModifier(SHELL);
        } else getAttribute(Attributes.ARMOR).removeModifier(SHELL.id());
    }

    private boolean attach(ServerLevel world, BlockPos pos) {
        if (!world.hasChunkAt(pos) || !world.getWorldBorder().isWithinBounds(pos) || !world.getBlockState(pos).isAir()
                || !world.noCollision(this, new AABB(pos))) return false;
        for (Direction face : Direction.values()) {
            BlockPos base = pos.relative(face);
            if (world.hasChunkAt(base) && world.getBlockState(base).isFaceSturdy(world, base, face.getOpposite())) {
                entityData.set(FACE, face);
                entityData.set(ANCHOR, Optional.of(pos.immutable()));
                setPos(pos.getX() + .5, pos.getY(), pos.getZ() + .5);
                setNoGravity(true);
                return true;
            }
        }
        return false;
    }

    private void relocate(ServerLevel world, BlockPos center) {
        for (int i = 0; i < 5; ++i) {
            if (attach(world, center.offset(random.nextInt(17) - 8, random.nextInt(17) - 8, random.nextInt(17) - 8))) {
                playSound(SoundEvents.SHULKER_TELEPORT, 1, 1);
                return;
            }
        }
    }

    @Override
    public boolean hurt(DamageSource source, float amount) {
        if (action() == 0 && source.getDirectEntity() instanceof AbstractArrow) return false;
        if (!super.hurt(source, amount)) return false;
        if (isAlive() && level() instanceof ServerLevel world && random.nextInt(3) == 0) {
            peek(0);
            if (getHealth() < getMaxHealth() / 2) relocate(world, blockPosition());
        }
        return true;
    }

    @Override
    protected InteractionResult mobInteract(Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        if (isOwner(player) && stack.getItem() instanceof DyeItem dye && dye.getDyeColor().getId() != variant()) {
            if (!level().isClientSide()) {
                spawnAtLocation(DyeItem.byColor(DyeColor.byId(variant())));
                variant(dye.getDyeColor().getId());
                stack.consume(1, player);
            }
            return InteractionResult.sidedSuccess(level().isClientSide());
        }
        return super.mobInteract(player, hand);
    }

    public boolean positive() {
        return switch (DyeColor.byId(variant())) {
            case WHITE, LIGHT_BLUE, YELLOW, LIME, PINK, CYAN, BLUE, RED -> true;
            default -> false;
        };
    }

    public void applyColor(LivingEntity target) {
        switch (DyeColor.byId(variant())) {
            case WHITE -> target.addEffect(new MobEffectInstance(MobEffects.INVISIBILITY, 2400), this);
            case ORANGE -> target.igniteForSeconds(15);
            case MAGENTA -> {
                target.addEffect(new MobEffectInstance(MobEffects.CONFUSION, 400), this);
                boolean undead = target.getType().is(EntityTypeTags.UNDEAD);
                target.addEffect(new MobEffectInstance(undead ? MobEffects.HEAL : MobEffects.HARM, 1, undead ? 0 : 1), this);
            }
            case LIGHT_BLUE -> {
                target.addEffect(new MobEffectInstance(MobEffects.LUCK, 2400), this);
                target.addEffect(new MobEffectInstance(MobEffects.DAMAGE_BOOST, 1200, 1), this);
            }
            case YELLOW -> {
                target.addEffect(new MobEffectInstance(MobEffects.FIRE_RESISTANCE, 2400), this);
                target.addEffect(new MobEffectInstance(MobEffects.DIG_SPEED, 1200), this);
            }
            case LIME -> target.addEffect(new MobEffectInstance(MobEffects.JUMP, 2400, 1), this);
            case PINK -> {
                target.addEffect(new MobEffectInstance(MobEffects.DAMAGE_RESISTANCE, 2400), this);
                target.addEffect(new MobEffectInstance(MobEffects.REGENERATION, 600, 1), this);
            }
            case GRAY -> target.addEffect(new MobEffectInstance(MobEffects.BLINDNESS, 400), this);
            case LIGHT_GRAY -> target.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 200, 1), this);
            case CYAN -> {
                target.addEffect(new MobEffectInstance(MobEffects.NIGHT_VISION, 2400), this);
                target.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SPEED, 2400, 1), this);
            }
            case BLUE -> target.addEffect(new MobEffectInstance(MobEffects.WATER_BREATHING, 2400), this);
            case BROWN -> {
                target.addEffect(new MobEffectInstance(MobEffects.DIG_SLOWDOWN, 200, 1), this);
                target.addEffect(new MobEffectInstance(MobEffects.WEAKNESS, 200), this);
            }
            case GREEN -> {
                target.addEffect(new MobEffectInstance(MobEffects.POISON, 200, 1), this);
                target.addEffect(new MobEffectInstance(MobEffects.HUNGER, 200), this);
            }
            case RED -> {
                target.addEffect(new MobEffectInstance(MobEffects.SATURATION, 1, 1), this);
                target.addEffect(new MobEffectInstance(target.getType().is(EntityTypeTags.UNDEAD)
                        ? MobEffects.HARM : MobEffects.HEAL, 1, 1), this);
            }
            case BLACK -> target.addEffect(new MobEffectInstance(MobEffects.WITHER, 200, 1), this);
            case PURPLE -> target.addEffect(new MobEffectInstance(MobEffects.LEVITATION, 200), this);
        }
    }

    private void fire(ServerLevel world, LivingEntity target) {
        if (!validTarget(target) && !(positive() && isAlliedTo(target))) return;
        ShulkerBullet shot = new ShulkerBullet(world, this, target, face().getAxis());
        shot.getPersistentData().putUUID("ageofminecraft:target", target.getUUID());
        world.addFreshEntity(shot);
        playSound(SoundEvents.SHULKER_SHOOT, 1, 1);
    }

    @Override protected boolean advanceCorpseClock() { return true; }

    @Override
    public void aiStep() {
        super.aiStep();
        if (!(level() instanceof ServerLevel world) || !isAlive()) return;
        if (!isPassenger()) {
            BlockPos anchor = attachment().orElse(null);
            if (anchor == null || !anchor.equals(blockPosition()) || !world.getBlockState(anchor.relative(face()))
                    .isFaceSturdy(world, anchor.relative(face()), face().getOpposite())) {
                if (!attach(world, blockPosition())) {
                    entityData.set(ANCHOR, Optional.empty());
                    setNoGravity(false);
                }
            }
            if (attachment().isPresent()) setDeltaMovement(Vec3.ZERO);
            Player owner = getOwner();
            if (owner != null && combatReady() && distanceToSqr(owner) > 1024 && tickCount % 20 == 0) {
                relocate(world, owner.blockPosition());
            }
        }
        if (combatReady() && positive() && tickCount % 60 == 0) {
            for (LivingEntity ally : world.getEntitiesOfClass(LivingEntity.class, getBoundingBox().inflate(32),
                    e -> e != this && e.isAlive() && !e.isSpectator() && isAlliedTo(e) && !(e instanceof Enemy))) {
                if (random.nextInt(60) == 0) {
                    fire(world, ally);
                    break;
                }
            }
        }
        LivingEntity target = enemy();
        if (target == null || distanceToSqr(target) >= 2000) {
            focus(null);
            peek(0);
            delay = 60;
            return;
        }
        if (target.getId() != focusId()) delay = 60;
        focus(target);
        peek(100);
        getLookControl().setLookAt(target, 180, 180);
        if (isHero() && getSpecialAttackTimer() == 0 && distanceToSqr(target) < 512) {
            setSpecialAttackTimer(800);
            for (LivingEntity victim : enemies(48)) fire(world, victim);
        } else if (--delay <= 0 && hasLineOfSight(target)) {
            delay = moraleTicks() > 200 ? 5 : 20 + random.nextInt(10) * 10;
            if (distanceToSqr(target) < 16) {
                doHurtTarget(target);
                if (distanceToSqr(target) < 12) relocate(world, blockPosition());
            } else fire(world, target);
        }
    }

    @Override
    public void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        tag.putByte("Color", (byte)variant());
        tag.putByte("Peek", (byte)action());
        tag.putByte("AttachFace", (byte)face().get3DDataValue());
        BlockPos anchor = attachment().orElse(null);
        if (anchor != null) {
            tag.putInt("APX", anchor.getX());
            tag.putInt("APY", anchor.getY());
            tag.putInt("APZ", anchor.getZ());
        }
    }

    @Override
    public void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        variant(tag.contains("Color") ? tag.getByte("Color") & 15 : DyeColor.PURPLE.getId());
        peek(Math.clamp(tag.getByte("Peek"), 0, 100));
        entityData.set(FACE, Direction.from3DDataValue(tag.getByte("AttachFace")));
        boolean attached = tag.contains("APX") && tag.contains("APY") && tag.contains("APZ");
        entityData.set(ANCHOR, attached ? Optional.of(new BlockPos(tag.getInt("APX"), tag.getInt("APY"), tag.getInt("APZ")))
                : Optional.empty());
        setNoGravity(attached);
    }
}
