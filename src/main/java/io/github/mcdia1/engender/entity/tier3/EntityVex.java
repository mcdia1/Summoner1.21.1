package io.github.mcdia1.engender.entity.tier3;

import io.github.mcdia1.engender.entity.ai.FollowLeaderGoal;
import io.github.mcdia1.engender.entity.base.FriendlyFlyer;
import java.util.EnumSet;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.FloatGoal;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.ai.goal.RandomLookAroundGoal;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;

public final class EntityVex extends FriendlyFlyer {
    public EntityVex(EntityType<? extends EntityVex> type, Level level) {
        super(type, level);
        getAttribute(Attributes.FOLLOW_RANGE).setBaseValue(16);
        xpReward = 3;
        setItemSlot(EquipmentSlot.MAINHAND, new ItemStack(Items.IRON_SWORD));
        setDropChance(EquipmentSlot.MAINHAND, 0);
    }

    @Override
    protected void registerGoals() {
        super.registerGoals();
        goalSelector.addGoal(0, new FloatGoal(this));
        goalSelector.addGoal(2, new FollowLeaderGoal(this, 1.0, 24.0F, 6.0F));
        goalSelector.addGoal(8, new RandomLookAroundGoal(this));
        goalSelector.addGoal(4, new Goal() {
            { setFlags(EnumSet.of(Flag.MOVE)); }
            @Override public boolean canUse() {
                LivingEntity target = enemy();
                return target != null && (getSpecialAttackTimer() > 600 || random.nextInt(7) == 0 && distanceToSqr(target) > 4);
            }
            @Override public boolean canContinueToUse() { return enemy() != null && variant() == 1; }
            @Override public void start() {
                getNavigation().stop();
                variant(1);
                playSound(SoundEvents.VEX_CHARGE, 1, 1);
                if (isHero() && getSpecialAttackTimer() == 0) setSpecialAttackTimer(900);
            }
            @Override public void tick() {
                LivingEntity target = enemy();
                if (target == null) return;
                getMoveControl().setWantedPosition(target.getX(), target.getEyeY(), target.getZ(), 1);
                if (distanceToSqr(target) <= meleeReachSquared(target) + 5) {
                    doHurtTarget(target);
                    variant(0);
                }
            }
            @Override public void stop() {
                variant(0);
                getMoveControl().setWantedPosition(getX(), getY(), getZ(), 0);
            }
        });
    }

    private BlockPos bound;

    public void bind(BlockPos pos, int ticks) {
        bound = pos.immutable();
        limitLife(ticks);
    }

    @Override protected BlockPos flightOrigin() { return bound == null ? blockPosition() : bound; }
    @Override public boolean fireImmune() { return true; }

    @Override public void tick() {
        noPhysics = isAlive() && variant() == 1;
        super.tick();
        noPhysics = false;
    }

    @Override
    public void aiStep() {
        super.aiStep();
        if (!(level() instanceof ServerLevel world) || !isAlive()) return;
        LivingEntity target = enemy();
        if (target != null) bound = target.blockPosition();
        else if (getOwner() != null) bound = getOwner().blockPosition().above();
        if (target == null && combatReady() && getSpecialAttackTimer() > 600) {
            List<LivingEntity> nearby = enemies(24);
            if (!nearby.isEmpty()) setTarget(nearby.get(random.nextInt(nearby.size())));
        }
    }

    @Override
    public void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        if (bound != null) {
            tag.putInt("BoundX", bound.getX());
            tag.putInt("BoundY", bound.getY());
            tag.putInt("BoundZ", bound.getZ());
        }
    }

    @Override
    public void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        bound = tag.contains("BoundX") ? new BlockPos(tag.getInt("BoundX"), tag.getInt("BoundY"), tag.getInt("BoundZ")) : null;
    }
}
