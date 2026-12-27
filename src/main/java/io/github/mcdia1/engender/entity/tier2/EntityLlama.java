package io.github.mcdia1.engender.entity.tier2;

import io.github.mcdia1.engender.entity.ai.FollowLeaderGoal;
import io.github.mcdia1.engender.entity.ai.FriendlyRangedGoal;
import io.github.mcdia1.engender.entity.base.FriendlyMount;
import javax.annotation.Nullable;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.DifficultyInstance;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.SpawnGroupData;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.FloatGoal;
import net.minecraft.world.entity.ai.goal.RandomLookAroundGoal;
import net.minecraft.world.entity.ai.goal.RandomStrollGoal;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.LlamaSpit;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.ServerLevelAccessor;

public final class EntityLlama extends FriendlyMount {
    public EntityLlama(EntityType<? extends EntityLlama> type, Level level) {
        super(type, level);
        getAttribute(Attributes.FOLLOW_RANGE).setBaseValue(40);
        xpReward = 3;
    }

    @Override
    protected void registerGoals() {
        super.registerGoals();
        goalSelector.addGoal(0, new FloatGoal(this));
        goalSelector.addGoal(2, new FollowLeaderGoal(this, 1.2, 32.0F, 6.0F));
        goalSelector.addGoal(5, new RandomStrollGoal(this, 0.8, 80));
        goalSelector.addGoal(8, new RandomLookAroundGoal(this));
        goalSelector.addGoal(3, new FriendlyRangedGoal(this, 1.2, 20, 50, 12, this::spit));
    }

    @Override
    protected double jumpStrength() { return getJumpPower(); }

    @Override public boolean canJump() { return false; }

    private void spit(LivingEntity target, float power) {
        if (distanceTo(target) <= target.getBbWidth() + getBbWidth()) {
            doHurtTarget(target);
            return;
        }
        LlamaSpit spit = new LlamaSpit(EntityType.LLAMA_SPIT, level());
        spit.setPos(getX(), getEyeY() - .1, getZ());
        launch(spit, target, target.getY() - 1.25, .25, 2, 4);
        playSound(SoundEvents.LLAMA_SPIT, 1, 1);
    }

    @Override
    protected InteractionResult mobInteract(Player player, InteractionHand hand) {
        ItemStack held = player.getItemInHand(hand);
        if (held.is(Items.WHEAT) && getHealth() < getMaxHealth()) {
            if (!level().isClientSide()) {
                held.consume(1, player);
                heal(2);
                playSound(SoundEvents.LLAMA_EAT, 1, 1);
            }
            return InteractionResult.sidedSuccess(level().isClientSide());
        }
        return super.mobInteract(player, hand);
    }

    @Override
    public SpawnGroupData finalizeSpawn(ServerLevelAccessor world, DifficultyInstance difficulty,
            MobSpawnType reason, @Nullable SpawnGroupData group) {
        SpawnGroupData data = super.finalizeSpawn(world, difficulty, reason, group);
        variant(random.nextInt(4));
        getAttribute(Attributes.MAX_HEALTH).setBaseValue(15 + random.nextInt(8) + random.nextInt(9));
        setHealth(getMaxHealth());
        return data;
    }

    @Override
    public void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        tag.putInt("Variant", variant());
    }

    @Override
    public void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        variant(Math.clamp(tag.getInt("Variant"), 0, 3));
    }
}
