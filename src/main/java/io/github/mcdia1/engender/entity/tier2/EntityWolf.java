package io.github.mcdia1.engender.entity.tier2;

import io.github.mcdia1.engender.entity.ai.FollowLeaderGoal;
import io.github.mcdia1.engender.entity.ai.FriendlyLeapGoal;
import io.github.mcdia1.engender.entity.ai.FriendlyMeleeGoal;
import io.github.mcdia1.engender.entity.base.FriendlyMount;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.tags.ItemTags;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.ai.goal.FloatGoal;
import net.minecraft.world.entity.ai.goal.RandomLookAroundGoal;
import net.minecraft.world.entity.ai.goal.RandomStrollGoal;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;

public final class EntityWolf extends FriendlyMount {
    public EntityWolf(EntityType<? extends EntityWolf> type, Level level) {
        super(type, level);
        xpReward = 3;
    }

    @Override
    protected void registerGoals() {
        super.registerGoals();
        goalSelector.addGoal(1, new FloatGoal(this));
        goalSelector.addGoal(2, new FollowLeaderGoal(this, 1.0, 15.0F, 4.0F));
        goalSelector.addGoal(3, new FriendlyLeapGoal(this, 0.4F, 0.75F, 0.8F, 0.5F, 4.0, 24.0));
        goalSelector.addGoal(4, new FriendlyMeleeGoal(this, 1.0));
        goalSelector.addGoal(5, new RandomStrollGoal(this, 1.0, 80));
        goalSelector.addGoal(9, new RandomLookAroundGoal(this));
    }

    @Override
    protected double jumpStrength() { return 0.6; }

    private boolean wet;

    @Override
    protected InteractionResult mobInteract(Player player, InteractionHand hand) {
        ItemStack meat = player.getItemInHand(hand);
        var food = meat.get(DataComponents.FOOD);
        if (meat.is(ItemTags.WOLF_FOOD) && food != null && getHealth() < getMaxHealth()) {
            if (!level().isClientSide()) {
                heal(food.nutrition());
                meat.consume(1, player);
            }
            return InteractionResult.sidedSuccess(level().isClientSide());
        }
        return super.mobInteract(player, hand);
    }

    @Override
    public void aiStep() {
        super.aiStep();
        if (!(level() instanceof ServerLevel world) || !isAlive()) return;
        variant(enemy() == null ? 0 : 1);
        if (isInWaterOrRain()) wet = true;
        else if (wet && onGround() && getNavigation().isDone()) {
            wet = false;
            action(40);
            playSound(SoundEvents.WOLF_SHAKE, 0.4F, 1);
        }
        if (action() > 0) {
            action(action() - 1);
            world.sendParticles(ParticleTypes.SPLASH, getX(), getY() + 0.5, getZ(), 3, .25, .1, .25, .02);
        }
    }

    @Override
    public void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        tag.putBoolean("Angry", variant() != 0);
    }

    @Override
    public void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        variant(tag.getBoolean("Angry") ? 1 : 0);
    }
}
