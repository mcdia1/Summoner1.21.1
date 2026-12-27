package io.github.mcdia1.engender.compat;

import io.github.mcdia1.engender.EngenderMod;
import io.github.mcdia1.engender.item.LearningBook;
import io.github.mcdia1.engender.item.ManaCollector;
import java.util.Set;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.CustomData;

/** Only for inventories owned by the mod. An empty result requires the caller to retain the input. */
public final class LegacyStacks {
    private static final Set<String> STAFFS = Set.of("commandingstaff", "convertingstaff", "portalstaff", "summoningstaff");
    private static final Set<String> GEAR = Set.of("bow", "shield", "elytra", "fishing_rod", "shears", "flint_and_steel",
            "carrot_on_a_stick", "totem_of_undying", "arrow", "stick", "blaze_rod", "bone", "feather");
    private static final Set<String> CROPS = Set.of("bread", "wheat", "wheat_seeds", "carrot", "potato", "beetroot",
            "beetroot_seeds", "melon_seeds", "pumpkin_seeds");

    private LegacyStacks() {}

    private static boolean vanillaItem(String name) {
        return CROPS.contains(name) || GEAR.contains(name)
                || name.matches("(leather|chainmail|iron|golden|diamond)_(helmet|chestplate|leggings|boots)")
                || name.matches("(wooden|stone|iron|golden|diamond)_(sword|axe|pickaxe|shovel|hoe)");
    }

    public static ItemStack read(HolderLookup.Provider lookup, CompoundTag entry) {
        if (!entry.contains("Count")) {
            if (entry.contains("Damage") || entry.contains("tag")) return ItemStack.EMPTY;
            return ItemStack.parse(lookup, entry).orElse(ItemStack.EMPTY);
        }
        if (entry.contains("components") || entry.contains("count") || entry.contains("ForgeCaps")
                || entry.contains("tag") && !entry.contains("tag", Tag.TAG_COMPOUND)) return ItemStack.EMPTY;
        ResourceLocation id = ResourceLocation.tryParse(entry.getString("id"));
        if (id == null || !id.getNamespace().equals(EngenderMod.MOD_ID)
                && !(id.getNamespace().equals("minecraft") && vanillaItem(id.getPath()))) return ItemStack.EMPTY;
        Item item = BuiltInRegistries.ITEM.getOptional(id).orElse(null);
        int count = entry.getInt("Count");
        int damage = entry.getInt("Damage");
        if (item == null || count <= 0 || damage < 0) return ItemStack.EMPTY;
        ItemStack stack = new ItemStack(item, count);
        if (count > stack.getMaxStackSize()) return ItemStack.EMPTY;
        CompoundTag data = entry.getCompound("tag").copy();
        if (id.getNamespace().equals("minecraft") && !data.isEmpty()) return ItemStack.EMPTY;
        if (item instanceof ManaCollector || STAFFS.contains(id.getPath())) {
            int max = item instanceof ManaCollector ? (id.getPath().equals("infinite_well_spring") ? 0 : 9) : 4;
            if (damage > max || data.contains("Rank") && data.getInt("Rank") != damage) return ItemStack.EMPTY;
            data.putInt("Rank", damage);
        } else if (stack.isDamageableItem()) {
            if (damage >= stack.getMaxDamage()) return ItemStack.EMPTY;
            stack.setDamageValue(damage);
        } else if (damage != 0) return ItemStack.EMPTY;
        if (!data.isEmpty()) stack.set(DataComponents.CUSTOM_DATA, CustomData.of(data));
        return stack;
    }

    /** Work on a copy of a nested snapshot, before Mob.load can silently skip old equipment. */
    public static boolean prepareEquipment(HolderLookup.Provider lookup, CompoundTag snapshot) {
        for (String key : new String[]{"HandItems", "ArmorItems"}) {
            if (!snapshot.contains(key)) continue;
            if (!(snapshot.get(key) instanceof ListTag items) || items.size() > (key.equals("HandItems") ? 2 : 4))
                return false;
            for (int i = 0; i < items.size(); i++) {
                if (!(items.get(i) instanceof CompoundTag entry)) return false;
                if (entry.isEmpty()) continue;
                ItemStack decoded = read(lookup, entry);
                if (decoded.isEmpty()) return false;
                if (entry.contains("Count")) items.set(i, decoded.save(lookup));
            }
        }
        return true;
    }

    // EItem construction order in 5972042. Index zero also meant "no book" without CurrentBook.
    private static final String[] BOOKS = {
            "learningbook_basic", "learningbook_basic_combat", "learningbook_basic_cooking",
            "learningbook_basic_exercise", "learningbook_basic_knowledge", "learningbook_modern",
            "learningbook_modern_combat", "learningbook_modern_brute", "learningbook_modern_cooking",
            "learningbook_modern_eating", "learningbook_modern_exercise", "learningbook_modern_running",
            "learningbook_modern_knowledge", "learningbook_modern_pacifist", "learningbook_advanced",
            "learningbook_advanced_combat", "learningbook_advanced_brute", "learningbook_advanced_warrior",
            "learningbook_advanced_cooking", "learningbook_advanced_eating", "learningbook_advanced_dieting",
            "learningbook_advanced_exercise", "learningbook_advanced_running", "learningbook_advanced_lifting",
            "learningbook_advanced_knowledge", "learningbook_advanced_pacifist", "learningbook_advanced_wisdom",
            "learningbook_complex", "learningbook_complex_combat", "learningbook_complex_brute",
            "learningbook_complex_warrior", "learningbook_complex_cooking", "learningbook_complex_eating",
            "learningbook_complex_dieting", "learningbook_complex_exercise", "learningbook_complex_running",
            "learningbook_complex_lifting", "learningbook_complex_knowledge", "learningbook_complex_pacifist",
            "learningbook_complex_wisdom", "learningbook_master", "learningbook_master_combat",
            "learningbook_master_brute", "learningbook_master_warrior", "learningbook_master_cooking",
            "learningbook_master_eating", "learningbook_master_dieting", "learningbook_master_exercise",
            "learningbook_master_running", "learningbook_master_lifting", "learningbook_master_knowledge",
            "learningbook_master_pacifist", "learningbook_master_wisdom", "learningbook_artifact_strength",
            "learningbook_artifact_stamina", "learningbook_artifact_speed", "learningbook_artifact_intelegence",
            "learningbook_artifact"
    };

    public static ItemStack book(HolderLookup.Provider lookup, CompoundTag entity) {
        int index = entity.getInt("BookID");
        if (index < 0 || index >= BOOKS.length) return ItemStack.EMPTY;
        Tag bookList = entity.get("CurrentBook");
        CompoundTag entry = new CompoundTag();
        if (bookList != null) {
            if (!(bookList instanceof ListTag list) || list.size() > 1
                    || !list.isEmpty() && !(list.get(0) instanceof CompoundTag)) return ItemStack.EMPTY;
            if (!list.isEmpty()) entry = list.getCompound(0).copy();
        }
        if (entry.isEmpty()) {
            if (index == 0) return ItemStack.EMPTY;
            entry.putString("id", EngenderMod.MOD_ID + ":" + BOOKS[index]);
            entry.putByte("Count", (byte) 1);
        }
        if (entry.contains("Count") && entity.contains("BookDurability")) {
            entry.putInt("Damage", Math.max(entry.getInt("Damage"), entity.getInt("BookDurability")));
        }
        ItemStack stack = read(lookup, entry);
        if (!(stack.getItem() instanceof LearningBook) || stack.getCount() != 1) return ItemStack.EMPTY;
        if (index != 0 && !BuiltInRegistries.ITEM.getKey(stack.getItem()).getPath().equals(BOOKS[index]))
            return ItemStack.EMPTY;
        return stack;
    }
}
