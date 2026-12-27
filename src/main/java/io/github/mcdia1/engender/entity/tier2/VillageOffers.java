package io.github.mcdia1.engender.entity.tier2;

import java.util.Optional;
import net.minecraft.core.registries.Registries;
import net.minecraft.util.RandomSource;
import net.minecraft.world.item.EnchantedBookItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.enchantment.EnchantmentInstance;
import net.minecraft.world.item.trading.ItemCost;
import net.minecraft.world.item.trading.MerchantOffer;
import net.minecraft.world.item.trading.MerchantOffers;
import net.minecraft.world.level.Level;

final class VillageOffers {
    private final MerchantOffers offers = new MerchantOffers();

    private void offer(Item cost, int count, Item result, int amount) {
        offers.add(new MerchantOffer(new ItemCost(cost, count), new ItemStack(result, amount), 7, 1, 0));
    }

    MerchantOffers create(Level level, RandomSource random) {
        offer(Items.WHEAT, random.nextInt(4, 9), Items.EMERALD, 1);
        offer(Items.POTATO, random.nextInt(4, 9), Items.EMERALD, 1);
        offer(Items.CARROT, random.nextInt(4, 9), Items.EMERALD, 1);
        offer(Items.BEETROOT, random.nextInt(4, 9), Items.EMERALD, 1);
        offer(Items.PUMPKIN, 1, Items.EMERALD, 1);
        offer(Items.MELON, 1, Items.EMERALD, 1);
        offer(Items.COAL, random.nextInt(4, 9), Items.EMERALD, 1);
        offer(Items.REDSTONE, random.nextInt(4, 9), Items.EMERALD, 1);
        offer(Items.IRON_INGOT, random.nextInt(2, 5), Items.EMERALD, 1);
        offer(Items.GOLD_INGOT, random.nextInt(1, 3), Items.EMERALD, 1);
        offer(Items.DIAMOND, 1, Items.EMERALD, 1);
        offer(Items.ROTTEN_FLESH, random.nextInt(8, 17), Items.EMERALD, 1);
        offer(Items.BONE, random.nextInt(8, 17), Items.EMERALD, 1);
        offer(Items.STRING, random.nextInt(8, 17), Items.EMERALD, 1);
        offer(Items.GUNPOWDER, random.nextInt(8, 17), Items.EMERALD, 1);
        offer(Items.SPIDER_EYE, random.nextInt(1, 5), Items.EMERALD, 1);
        offer(Items.ENDER_PEARL, 1, Items.EMERALD, random.nextInt(2, 5));
        offer(Items.BLAZE_ROD, 1, Items.EMERALD, random.nextInt(4, 9));
        offer(Items.GHAST_TEAR, 1, Items.EMERALD, 8);
        offer(Items.NETHER_STAR, 1, Items.EMERALD, 64);
        offer(Items.EMERALD, 1, Items.BREAD, random.nextInt(8, 17));
        offer(Items.EMERALD, 1, Items.APPLE, random.nextInt(16, 25));
        offer(Items.EMERALD, 4, Items.GOLDEN_APPLE, 1);
        offer(Items.EMERALD, 24, Items.ENCHANTED_GOLDEN_APPLE, 1);
        offer(Items.EMERALD, 4, Items.GOLDEN_CARROT, 1);
        offer(Items.EMERALD, 1, Items.COOKIE, 64);
        offer(Items.EMERALD, 1, Items.BAKED_POTATO, random.nextInt(16, 33));
        offer(Items.EMERALD, 1, Items.COOKED_CHICKEN, random.nextInt(8, 17));
        offer(Items.EMERALD, 1, Items.COOKED_MUTTON, random.nextInt(8, 17));
        offer(Items.EMERALD, 1, Items.COOKED_PORKCHOP, random.nextInt(8, 17));
        offer(Items.EMERALD, 1, Items.COOKED_BEEF, random.nextInt(8, 17));
        offer(Items.EMERALD, 1, Items.CAKE, 1);
        offer(Items.EMERALD, 2, Items.DIAMOND_HOE, 1);
        offer(Items.EMERALD, 3, Items.DIAMOND_AXE, 1);
        offer(Items.EMERALD, 2, Items.DIAMOND_SWORD, 1);
        offer(Items.EMERALD, 3, Items.SHIELD, 1);
        offer(Items.EMERALD, 5, Items.DIAMOND_HELMET, 1);
        offer(Items.EMERALD, 8, Items.DIAMOND_CHESTPLATE, 1);
        offer(Items.EMERALD, 7, Items.DIAMOND_LEGGINGS, 1);
        offer(Items.EMERALD, 4, Items.DIAMOND_BOOTS, 1);
        for (boolean wings : new boolean[]{true, false}) {
            offers.add(new MerchantOffer(new ItemCost(wings ? Items.CHORUS_FRUIT : Items.DARK_OAK_DOOR, 64),
                    Optional.of(new ItemCost(Items.EMERALD)), new ItemStack(wings ? Items.ELYTRA : Items.TOTEM_OF_UNDYING),
                    7, 1, 0));
        }
        level.registryAccess().registryOrThrow(Registries.ENCHANTMENT).getRandom(random).ifPresent(enchantment -> {
            int rank = random.nextInt(enchantment.value().getMinLevel(), enchantment.value().getMaxLevel() + 1);
            int price = Math.min(10, 1 + random.nextInt(rank + 1) + 2 * rank);
            offers.add(new MerchantOffer(new ItemCost(Items.BOOK), Optional.of(new ItemCost(Items.EMERALD, price)),
                    EnchantedBookItem.createForEnchantment(new EnchantmentInstance(enchantment, rank)), 7, 1, 0));
        });
        return offers;
    }
}
