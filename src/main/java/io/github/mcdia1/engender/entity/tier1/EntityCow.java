package io.github.mcdia1.engender.entity.tier1;

import io.github.mcdia1.engender.entity.base.FriendlyMount;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceKey;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.RandomLookAroundGoal;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.ItemUtils;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.loot.LootTable;
import net.minecraft.world.phys.Vec3;

public class EntityCow extends FriendlyMount {
    public EntityCow(EntityType<? extends EntityCow> type, Level level) {
        super(type, level);
        xpReward = 2;
    }

    public static AttributeSupplier.Builder attributes() {
        return friendlyAttributes().add(Attributes.MAX_HEALTH, 10).add(Attributes.MOVEMENT_SPEED, 0.5)
                .add(Attributes.ATTACK_DAMAGE, 1);
    }

    @Override
    protected void registerGoals() {
        super.registerGoals();
        addHerdGoals(1, 15, 0.5);
        goalSelector.addGoal(7, new RandomLookAroundGoal(this));
    }

    protected InteractionResult fillContainer(Player player, InteractionHand hand, Item result) {
        if (!level().isClientSide()) {
            playSound(SoundEvents.COW_MILK, 1, 1);
            player.setItemInHand(hand, ItemUtils.createFilledResult(player.getItemInHand(hand), player, new ItemStack(result)));
        }
        return InteractionResult.sidedSuccess(level().isClientSide());
    }

    @Override
    protected InteractionResult mobInteract(Player player, InteractionHand hand) {
        if (!isBaby() && isOwner(player) && player.getItemInHand(hand).is(Items.BUCKET)) {
            return fillContainer(player, hand, Items.MILK_BUCKET);
        }
        return super.mobInteract(player, hand);
    }

    @Override
    protected void tickRidden(Player rider, Vec3 input) {
        super.tickRidden(rider, input);
        if (rider.getVehicle() != this) return;
        setXRot(90);
        if (!level().isClientSide() && isAlive() && rider.zza > 0) {
            charge(1, 3, 0.1);
            if (moraleTicks() > 100) charge(2, 3 * getFittness(), 0.15);
        }
    }

    private void charge(double vertical, double force, double lift) {
        for (LivingEntity enemy : level().getEntitiesOfClass(LivingEntity.class,
                getBoundingBox().inflate(2, vertical, 2), this::validTarget)) {
            if (hasPassenger(enemy)) continue;
            doHurtTarget(enemy);
            double x = enemy.getX() - getX();
            double z = enemy.getZ() - getZ();
            int pushes = distanceToSqr(enemy) < 9 || !enemy.isAlive() ? 2 : 1;
            double scale = force * pushes / Math.max(0.01, x * x + z * z);
            enemy.push(x * scale, lift * pushes, z * scale);
        }
    }

    @Override
    public Vec3 getPassengerRidingPosition(Entity rider) {
        return position().add(0, getBbHeight() * 0.825, 0);
    }

    @Override
    protected double jumpStrength() { return 0.8 * getFittness(); }

    @Override
    protected ResourceKey<LootTable> getDefaultLootTable() { return EntityType.COW.getDefaultLootTable(); }

    @Override
    protected float getSoundVolume() { return 0.4F; }

    @Override
    protected SoundEvent getAmbientSound() { return SoundEvents.COW_AMBIENT; }

    @Override
    protected SoundEvent getHurtSound(DamageSource source) { return SoundEvents.COW_HURT; }

    @Override
    protected SoundEvent getDeathSound() { return SoundEvents.COW_DEATH; }

    @Override
    protected void playStepSound(BlockPos pos, BlockState state) {
        playSound(SoundEvents.COW_STEP, 0.15F, 1 / getFittness());
    }
}
