package io.github.mcdia1.engender.entity.tier4;

import io.github.mcdia1.engender.entity.ai.FollowLeaderGoal;
import io.github.mcdia1.engender.entity.ai.FriendlyMeleeGoal;
import io.github.mcdia1.engender.entity.base.FriendlySpecies;
import io.github.mcdia1.engender.registry.EngenderSounds;
import javax.annotation.Nullable;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.DifficultyInstance;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.SpawnGroupData;
import net.minecraft.world.entity.ai.goal.BreakDoorGoal;
import net.minecraft.world.entity.ai.goal.FloatGoal;
import net.minecraft.world.entity.ai.goal.MoveTowardsRestrictionGoal;
import net.minecraft.world.entity.ai.goal.RandomLookAroundGoal;
import net.minecraft.world.entity.ai.goal.RandomStrollGoal;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.AxeItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.ServerLevelAccessor;

public final class EntityVindicator extends FriendlySpecies {
    public EntityVindicator(EntityType<? extends EntityVindicator> type, Level level) {
        super(type, level);
        xpReward = 10;
    }

    @Override
    protected void registerGoals() {
        super.registerGoals();
        goalSelector.addGoal(0, new FloatGoal(this));
        goalSelector.addGoal(3, new FriendlyMeleeGoal(this, 1.0));
        goalSelector.addGoal(4, new MoveTowardsRestrictionGoal(this, 1.0));
        goalSelector.addGoal(5, new RandomStrollGoal(this, 0.6, 80));
        goalSelector.addGoal(2, new FollowLeaderGoal(this, 1.0, 32.0F, 6.0F));
        goalSelector.addGoal(8, new RandomLookAroundGoal(this));
        goalSelector.addGoal(1, new BreakDoorGoal(this, difficulty -> johnny && combatReady()));
    }

    private boolean johnny;

    @Override
    public void setCustomName(@Nullable Component name) {
        super.setCustomName(name);
        boolean enabled = name != null && "Johnny".equals(name.getString());
        if (!johnny && enabled && !level().isClientSide()) playSound(EngenderSounds.HERES_JOHNNY.value(), 2, 1);
        johnny = enabled;
    }

    @Override
    protected InteractionResult mobInteract(Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        if (isAlliedTo(player)) {
            if (getMainHandItem().isEmpty() && stack.getItem() instanceof AxeItem) {
                if (!level().isClientSide()) setItemSlot(EquipmentSlot.MAINHAND, stack.split(1));
                return InteractionResult.sidedSuccess(level().isClientSide());
            }
            if (stack.isEmpty() && player.isCrouching() && !getMainHandItem().isEmpty()) {
                if (!level().isClientSide() && spawnAtLocation(getMainHandItem().copy()) != null) {
                    setItemSlot(EquipmentSlot.MAINHAND, ItemStack.EMPTY);
                }
                return InteractionResult.sidedSuccess(level().isClientSide());
            }
        }
        return super.mobInteract(player, hand);
    }

    @Override
    public SpawnGroupData finalizeSpawn(ServerLevelAccessor world, DifficultyInstance difficulty,
            MobSpawnType reason, @Nullable SpawnGroupData group) {
        SpawnGroupData data = super.finalizeSpawn(world, difficulty, reason, group);
        setItemSlot(EquipmentSlot.MAINHAND, new ItemStack(Items.IRON_AXE));
        return data;
    }

    @Override
    public void aiStep() {
        super.aiStep();
        if (!(level() instanceof ServerLevel world) || !isAlive()) return;
        setSprinting(enemy() != null);
        setAggressive(johnny || enemy() != null);
        action(isAggressive() ? 1 : 0);
    }

    @Override
    public void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        tag.putBoolean("Johnny", johnny);
    }

    @Override
    public void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        johnny = tag.getBoolean("Johnny");
    }
}
