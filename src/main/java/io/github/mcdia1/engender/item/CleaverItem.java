package io.github.mcdia1.engender.item;

import io.github.mcdia1.engender.entity.base.EntityFriendlyCreature;
import io.github.mcdia1.engender.entity.tier1.EntityChicken;
import io.github.mcdia1.engender.entity.tier1.EntityCow;
import io.github.mcdia1.engender.entity.tier1.EntityPig;
import io.github.mcdia1.engender.entity.tier1.EntityRabbit;
import io.github.mcdia1.engender.entity.tier1.EntitySheep;
import io.github.mcdia1.engender.entity.tier2.EntityLlama;
import io.github.mcdia1.engender.entity.tier2.EntitySquid;
import io.github.mcdia1.engender.entity.tier3.EntityPolarBear;
import io.github.mcdia1.engender.registry.EngenderSounds;
import net.minecraft.core.registries.Registries;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.TamableAnimal;
import net.minecraft.world.entity.animal.Animal;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.SwordItem;
import net.minecraft.world.item.Tiers;
import net.minecraft.world.item.enchantment.EnchantmentHelper;
import net.minecraft.world.item.enchantment.Enchantments;
import net.minecraft.world.level.GameRules;
import net.minecraft.world.level.storage.loot.LootParams;
import net.minecraft.world.level.storage.loot.parameters.LootContextParamSets;
import net.minecraft.world.level.storage.loot.parameters.LootContextParams;

public final class CleaverItem extends SwordItem {
    private final int extraRolls;

    public CleaverItem(Tiers tier) {
        super(tier, new Properties().attributes(SwordItem.createAttributes(tier, 3, -2.4F)));
        extraRolls = 7 + (int)tier.getAttackDamageBonus();
    }

    private boolean eligible(Player player, LivingEntity target) {
        if (target.isBaby() || !target.isAlive() || player.isSpectator()) return false;
        if (target instanceof EntityFriendlyCreature mob) {
            return mob.isOwner(player) && !mob.hasLimitedLife() && (mob instanceof EntityChicken || mob instanceof EntityCow
                    || mob instanceof EntitySheep || mob instanceof EntityPig || mob instanceof EntityLlama
                    || mob instanceof EntitySquid || mob instanceof EntityPolarBear
                    || mob instanceof EntityRabbit rabbit && rabbit.variant() != 99);
        }
        return target instanceof Animal animal && !(animal instanceof TamableAnimal) && !animal.isInLove();
    }

    @Override
    public InteractionResult interactLivingEntity(ItemStack stack, Player player, LivingEntity target, InteractionHand hand) {
        if (!eligible(player, target)) return InteractionResult.FAIL;
        if (!(player.level() instanceof ServerLevel world)) return InteractionResult.SUCCESS;
        if (target instanceof Animal animal) {
            var child = animal.getBreedOffspring(world, animal);
            if (child == null || child.getType() != animal.getType()) return InteractionResult.FAIL;
        }
        int looting = EnchantmentHelper.getItemEnchantmentLevel(world.registryAccess()
                .registryOrThrow(Registries.ENCHANTMENT).getHolderOrThrow(Enchantments.LOOTING), stack);
        DamageSource source = target instanceof EntityFriendlyCreature ? player.damageSources().starve()
                : player.damageSources().playerAttack(player);
        if (!target.hurt(source, target.getMaxHealth() * 4)) return InteractionResult.FAIL;
        stack.hurtAndBreak(1, player, hand == InteractionHand.MAIN_HAND ? EquipmentSlot.MAINHAND : EquipmentSlot.OFFHAND);
        if (!target.isAlive() && world.getGameRules().getBoolean(GameRules.RULE_DOMOBLOOT)) {
            LootParams params = new LootParams.Builder(world)
                    .withParameter(LootContextParams.THIS_ENTITY, target)
                    .withParameter(LootContextParams.ORIGIN, target.position())
                    .withParameter(LootContextParams.DAMAGE_SOURCE, source)
                    .withParameter(LootContextParams.LAST_DAMAGE_PLAYER, player)
                    .withParameter(LootContextParams.ATTACKING_ENTITY, player)
                    .withParameter(LootContextParams.DIRECT_ATTACKING_ENTITY, player)
                    .create(LootContextParamSets.ENTITY);
            var loot = world.getServer().reloadableRegistries().getLootTable(target.getLootTable());
            for (int i = 0; i < extraRolls + looting * 3; ++i) loot.getRandomItems(params, drop -> target.spawnAtLocation(drop));
        }
        return InteractionResult.CONSUME;
    }

    @Override
    public boolean hurtEnemy(ItemStack stack, LivingEntity target, LivingEntity attacker) {
        target.playSound(EngenderSounds.SLASHFLESH.value(), 1, 1);
        EntityType<?> type = target.getType();
        if (!target.level().isClientSide() && !target.isAlive() && target.level().getGameRules().getBoolean(GameRules.RULE_DOMOBLOOT)) {
            Item head = type == EntityType.SKELETON ? Items.SKELETON_SKULL
                    : type == EntityType.WITHER_SKELETON || type == EntityType.WITHER ? Items.WITHER_SKELETON_SKULL
                    : type == EntityType.ZOMBIE ? Items.ZOMBIE_HEAD : type == EntityType.CREEPER ? Items.CREEPER_HEAD
                    : type == EntityType.PLAYER ? Items.PLAYER_HEAD : null;
            if (head != null) {
                ItemEntity drop = target.spawnAtLocation(new ItemStack(head, type == EntityType.WITHER ? 3 : 1));
                if (drop != null) drop.setUnlimitedLifetime();
            }
        }
        return super.hurtEnemy(stack, target, attacker);
    }
}
