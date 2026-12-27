package io.github.mcdia1.engender.item;

import io.github.mcdia1.engender.entity.base.EntityFriendlyCreature;
import io.github.mcdia1.engender.progression.FriendlyStat;
import io.github.mcdia1.engender.registry.EngenderAttributes;
import java.util.List;
import java.util.Locale;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;

public final class LearningBook extends Item {
    private static final List<FriendlyStat> STATS = List.of(FriendlyStat.STRENGTH, FriendlyStat.STAMINA,
            FriendlyStat.INTELLIGENCE, FriendlyStat.DEXTERITY, FriendlyStat.AGILITY);
    private final int tier;
    private final float[] increments;

    public LearningBook(int tier, int durability, int experience, float... increments) {
        super(new Properties().durability(durability));
        this.tier = tier;
        this.increments = increments;
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> lines, TooltipFlag flag) {
        lines.add(Component.translatable(getDescriptionId() + ".desc"));
        for (int i = 0; i < STATS.size(); i++) {
            if (increments[i] != 0) {
                String key = "engender." + STATS.get(i).name().toLowerCase(Locale.ROOT);
                lines.add(Component.translatable(key).append(" " + increments[i]));
            }
        }
    }

    @Override
    public InteractionResult interactLivingEntity(ItemStack stack, Player player, LivingEntity target, InteractionHand hand) {
        if (!(target instanceof EntityFriendlyCreature mob) || !mob.isAlive() || !mob.isOwner(player)
                || !mob.getMainHandItem().isEmpty()) return InteractionResult.FAIL;
        if (!player.level().isClientSide()) {
            mob.setItemSlot(EquipmentSlot.MAINHAND, player.hasInfiniteMaterials() ? stack.copyWithCount(1) : stack.split(1));
            mob.setGuaranteedDrop(EquipmentSlot.MAINHAND);
        }
        return InteractionResult.sidedSuccess(player.level().isClientSide());
    }

    public void read(EntityFriendlyCreature mob, ItemStack stack) {
        if (mob.getTarget() != null || mob.getLastHurtByMob() != null) {
            mob.setItemSlot(EquipmentSlot.MAINHAND, ItemStack.EMPTY);
            mob.spawnAtLocation(stack);
            return;
        }
        mob.getNavigation().stop();
        int interval = 80 - (int)(mob.getAttributeBaseValue(EngenderAttributes.INTELLIGENCE) * .2);
        if (mob.tickCount % Math.max(1, interval) != 0 || mob.getRandom().nextInt(80) != 1) return;
        for (int i = 0; i < STATS.size(); i++) {
            double change = tier >= 6 ? 100 : Math.round(mob.getRandom().nextFloat() * increments[i] * 100) / 100D;
            STATS.get(i).increase(mob, change);
        }
        if (isArtifact()) mob.masterLearning();
        stack.hurtAndBreak(1, mob, EquipmentSlot.MAINHAND);
        mob.playSound(SoundEvents.ARROW_HIT_PLAYER, .5F, 1);
    }

    public boolean isArtifact() { return tier >= 6; }
}
