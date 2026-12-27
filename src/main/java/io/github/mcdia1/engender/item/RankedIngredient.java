package io.github.mcdia1.engender.item;

import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import io.github.mcdia1.engender.registry.EngenderRegistries;
import java.util.stream.Stream;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.Tag;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.CustomData;
import net.neoforged.neoforge.common.crafting.ICustomIngredient;
import net.neoforged.neoforge.common.crafting.IngredientType;

/** Match the legacy metadata tier without comparing unrelated custom data. */
public record RankedIngredient(Item item, int rank) implements ICustomIngredient {
    public static final MapCodec<RankedIngredient> CODEC = RecordCodecBuilder.mapCodec(instance -> instance.group(
            BuiltInRegistries.ITEM.byNameCodec().fieldOf("item").forGetter(RankedIngredient::item),
            Codec.intRange(0, 9).fieldOf("rank").forGetter(RankedIngredient::rank)
    ).apply(instance, RankedIngredient::new));

    @Override public boolean test(ItemStack stack) {
        if (!stack.is(item)) return false;
        CompoundTag data = stack.getOrDefault(DataComponents.CUSTOM_DATA, CustomData.EMPTY).copyTag();
        // Unranked stacks are tier zero. A fixed crafting result cannot transfer stored energy.
        if (data.contains("Rank") && !data.contains("Rank", Tag.TAG_BYTE)
                && !data.contains("Rank", Tag.TAG_SHORT) && !data.contains("Rank", Tag.TAG_INT)) return false;
        return data.getInt("Rank") == rank && data.getInt("mana") == 0 && data.getInt("entropy") == 0;
    }

    @Override public Stream<ItemStack> getItems() {
        return Stream.of(OrderItem.rankedStack(item, rank));
    }

    @Override public boolean isSimple() { return false; }

    @Override public IngredientType<?> getType() { return EngenderRegistries.RANKED.get(); }
}
