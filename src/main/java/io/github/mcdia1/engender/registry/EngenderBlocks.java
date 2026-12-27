package io.github.mcdia1.engender.registry;

import io.github.mcdia1.engender.block.FusionBlock;
import io.github.mcdia1.engender.block.FusionBlockEntity;
import io.github.mcdia1.engender.block.FusionMenu;
import io.github.mcdia1.engender.block.GuardBlock;
import io.github.mcdia1.engender.menu.StatusMenu;
import java.util.function.Supplier;
import net.minecraft.world.flag.FeatureFlags;
import net.minecraft.world.inventory.MenuType;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.block.entity.BlockEntityType;

public final class EngenderBlocks {
    public static final Supplier<FusionBlock> FUSION = EngenderRegistries.BLOCKS.register("mob_spawner_spc", FusionBlock::new);
    public static final Supplier<GuardBlock> GUARD = EngenderRegistries.BLOCKS.register("guard_block", GuardBlock::new);
    public static final Supplier<BlockEntityType<FusionBlockEntity>> MACHINE =
            EngenderRegistries.BLOCK_ENTITIES.register("mob_spawner_spc", () ->
                    BlockEntityType.Builder.of(FusionBlockEntity::new, FUSION.get()).build(null));

    public static final Supplier<MenuType<FusionMenu>> MENU = EngenderRegistries.MENUS.register("mob_spawner_spc",
            () -> new MenuType<>(FusionMenu::new, FeatureFlags.DEFAULT_FLAGS));

    public static final Supplier<MenuType<StatusMenu>> STATUS = EngenderRegistries.MENUS.register("status",
            () -> new MenuType<>(StatusMenu::new, FeatureFlags.DEFAULT_FLAGS));

    private EngenderBlocks() {}

    static void register() {
        EngenderRegistries.ITEMS.register("mob_spawner_spc", () -> new BlockItem(FUSION.get(), new Item.Properties()));
        EngenderRegistries.ITEMS.register("guard_block", () -> new BlockItem(GUARD.get(), new Item.Properties()));
    }
}
