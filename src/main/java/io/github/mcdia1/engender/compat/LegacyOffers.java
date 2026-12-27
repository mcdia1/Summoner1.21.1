package io.github.mcdia1.engender.compat;

import java.util.Map;
import java.util.Optional;
import java.util.Set;
import javax.annotation.Nullable;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.EnchantedBookItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.enchantment.EnchantmentInstance;
import net.minecraft.world.item.trading.ItemCost;
import net.minecraft.world.item.trading.MerchantOffer;
import net.minecraft.world.item.trading.MerchantOffers;
import net.minecraft.world.level.Level;

/** Import the original villager's trades as a unit. A partial list must never replace the save. */
public final class LegacyOffers {
    private static final Set<String> ITEMS = Set.of(
            "wheat", "potato", "carrot", "beetroot", "pumpkin", "melon_block", "coal", "redstone",
            "iron_ingot", "gold_ingot", "diamond", "rotten_flesh", "bone", "string", "gunpowder", "spider_eye",
            "ender_pearl", "blaze_rod", "ghast_tear", "nether_star", "emerald", "bread", "apple", "golden_apple",
            "golden_carrot", "cookie", "baked_potato", "cooked_chicken", "cooked_mutton", "cooked_porkchop",
            "cooked_beef", "cake", "diamond_hoe", "diamond_axe", "diamond_sword", "shield", "diamond_helmet",
            "diamond_chestplate", "diamond_leggings", "diamond_boots", "chorus_fruit", "dark_oak_door",
            "elytra", "totem_of_undying", "book", "enchanted_book");
    private static final Map<Integer, String> ENCHANTMENTS = Map.ofEntries(
            Map.entry(0, "protection"), Map.entry(1, "fire_protection"), Map.entry(2, "feather_falling"),
            Map.entry(3, "blast_protection"), Map.entry(4, "projectile_protection"), Map.entry(5, "respiration"),
            Map.entry(6, "aqua_affinity"), Map.entry(7, "thorns"), Map.entry(8, "depth_strider"),
            Map.entry(9, "frost_walker"), Map.entry(10, "binding_curse"), Map.entry(16, "sharpness"),
            Map.entry(17, "smite"), Map.entry(18, "bane_of_arthropods"), Map.entry(19, "knockback"),
            Map.entry(20, "fire_aspect"), Map.entry(21, "looting"), Map.entry(22, "sweeping_edge"),
            Map.entry(32, "efficiency"), Map.entry(33, "silk_touch"), Map.entry(34, "unbreaking"),
            Map.entry(35, "fortune"), Map.entry(48, "power"), Map.entry(49, "punch"),
            Map.entry(50, "flame"), Map.entry(51, "infinity"), Map.entry(61, "luck_of_the_sea"),
            Map.entry(62, "lure"), Map.entry(70, "mending"), Map.entry(71, "vanishing_curse"));

    private LegacyOffers() {}

    public static boolean matches(CompoundTag data) {
        if (!(data.get("Recipes") instanceof ListTag recipes)) return false;
        for (Tag entry : recipes) {
            if (entry instanceof CompoundTag offer && (offer.getCompound("buy").contains("Count")
                    || offer.getCompound("buyB").contains("Count") || offer.getCompound("sell").contains("Count")))
                return true;
        }
        return false;
    }

    @Nullable
    public static MerchantOffers read(Level level, CompoundTag data) {
        MerchantOffers offers = new MerchantOffers();
        ListTag recipes = data.getList("Recipes", Tag.TAG_COMPOUND);
        for (int i = 0; i < recipes.size(); i++) {
            CompoundTag recipe = recipes.getCompound(i);
            ItemStack first = stack(level, recipe.getCompound("buy"), false);
            ItemStack result = stack(level, recipe.getCompound("sell"), true);
            int uses = recipe.getInt("uses");
            int max = recipe.contains("maxUses") ? recipe.getInt("maxUses") : 7;
            if (first.isEmpty() || result.isEmpty() || uses < 0 || max < 1
                    || recipe.contains("rewardExp") && !recipe.getBoolean("rewardExp")) return null;
            Optional<ItemCost> second = Optional.empty();
            if (recipe.contains("buyB")) {
                ItemStack extra = stack(level, recipe.getCompound("buyB"), false);
                if (extra.isEmpty()) return null;
                second = Optional.of(new ItemCost(extra.getItem(), extra.getCount()));
            }
            offers.add(new MerchantOffer(new ItemCost(first.getItem(), first.getCount()), second, result, uses, max, 1, 0F));
        }
        return offers;
    }

    private static ItemStack stack(Level level, CompoundTag input, boolean output) {
        ResourceLocation id = ResourceLocation.tryParse(input.getString("id"));
        int count = input.getInt("Count");
        int damage = input.getInt("Damage");
        if (id == null || !id.getNamespace().equals("minecraft") || !ITEMS.contains(id.getPath())
                || count < 1 || input.contains("ForgeCaps") || input.contains("components")) return ItemStack.EMPTY;
        String name = id.getPath();
        if (name.equals("golden_apple") && damage == 1) name = "enchanted_golden_apple";
        else if (damage != 0) return ItemStack.EMPTY;
        if (name.equals("enchanted_book")) {
            CompoundTag book = input.getCompound("tag");
            ListTag entries = book.getList("StoredEnchantments", Tag.TAG_COMPOUND);
            if (!output || count != 1 || book.size() != 1 || entries.size() != 1) return ItemStack.EMPTY;
            CompoundTag entry = entries.getCompound(0);
            if (!entry.contains("id", Tag.TAG_ANY_NUMERIC)) return ItemStack.EMPTY;
            String path = ENCHANTMENTS.get(entry.getInt("id"));
            int rank = entry.getInt("lvl");
            if (path == null || rank < 1 || rank > 255) return ItemStack.EMPTY;
            var key = ResourceKey.create(Registries.ENCHANTMENT, ResourceLocation.withDefaultNamespace(path));
            var enchantment = level.registryAccess().registryOrThrow(Registries.ENCHANTMENT).getHolder(key);
            return enchantment.isEmpty() ? ItemStack.EMPTY
                    : EnchantedBookItem.createForEnchantment(new EnchantmentInstance(enchantment.get(), rank));
        }
        if (input.contains("tag")) return ItemStack.EMPTY;
        if (name.equals("melon_block")) name = "melon";
        var item = BuiltInRegistries.ITEM.getOptional(ResourceLocation.withDefaultNamespace(name));
        if (item.isEmpty()) return ItemStack.EMPTY;
        ItemStack stack = new ItemStack(item.get(), count);
        return count <= stack.getMaxStackSize() ? stack : ItemStack.EMPTY;
    }
}
