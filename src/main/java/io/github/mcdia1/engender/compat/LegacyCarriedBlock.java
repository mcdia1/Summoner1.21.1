package io.github.mcdia1.engender.compat;

import java.util.Map;
import java.util.Optional;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.Tag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;

/** Only vanilla IDs from EntityEnderman.carriableBlocks. Unknown states stay in their original NBT. */
public final class LegacyCarriedBlock {
    private static final Map<Integer, String> BLOCKS = Map.ofEntries(
            Map.entry(2, "grass"), Map.entry(3, "dirt"), Map.entry(5, "planks"),
            Map.entry(12, "sand"), Map.entry(13, "gravel"), Map.entry(14, "gold_ore"),
            Map.entry(15, "iron_ore"), Map.entry(16, "coal_ore"), Map.entry(17, "log"),
            Map.entry(18, "leaves"), Map.entry(20, "glass"), Map.entry(21, "lapis_ore"),
            Map.entry(24, "sandstone"), Map.entry(37, "yellow_flower"), Map.entry(38, "red_flower"),
            Map.entry(39, "brown_mushroom"), Map.entry(40, "red_mushroom"), Map.entry(46, "tnt"),
            Map.entry(56, "diamond_ore"), Map.entry(73, "redstone_ore"), Map.entry(79, "ice"),
            Map.entry(81, "cactus"), Map.entry(82, "clay"), Map.entry(86, "pumpkin"),
            Map.entry(87, "netherrack"), Map.entry(88, "soul_sand"), Map.entry(89, "glowstone"),
            Map.entry(102, "glass_pane"), Map.entry(103, "melon_block"), Map.entry(110, "mycelium"),
            Map.entry(112, "nether_brick"), Map.entry(129, "emerald_ore"), Map.entry(159, "stained_hardened_clay"),
            Map.entry(161, "leaves2"), Map.entry(162, "log2"), Map.entry(170, "hay_block"),
            Map.entry(171, "carpet"), Map.entry(172, "hardened_clay"), Map.entry(174, "packed_ice"),
            Map.entry(179, "red_sandstone"), Map.entry(199, "chorus_plant"), Map.entry(200, "chorus_flower"),
            Map.entry(212, "frosted_ice"), Map.entry(213, "magma"), Map.entry(214, "nether_wart_block"),
            Map.entry(215, "red_nether_brick"), Map.entry(216, "bone_block"));
    private static final String[] WOODS = {"oak", "spruce", "birch", "jungle", "acacia", "dark_oak"};
    private static final String[] FLOWERS = {"poppy", "blue_orchid", "allium", "azure_bluet", "red_tulip",
            "orange_tulip", "white_tulip", "pink_tulip", "oxeye_daisy"};

    private LegacyCarriedBlock() {}

    public static Optional<BlockState> read(CompoundTag tag) {
        int meta = tag.getShort("carriedData");
        if (meta < 0 || meta > 15) return Optional.empty();
        String name;
        if (tag.contains("carried", Tag.TAG_STRING)) {
            ResourceLocation id = ResourceLocation.tryParse(tag.getString("carried"));
            if (id == null) return Optional.empty();
            if (!id.getNamespace().equals("minecraft") || !BLOCKS.containsValue(id.getPath())) {
                return meta == 0 ? BuiltInRegistries.BLOCK.getOptional(id).map(Block::defaultBlockState) : Optional.empty();
            }
            name = id.getPath();
        } else {
            name = BLOCKS.get(tag.getInt("carried"));
            if (name == null) return Optional.empty();
        }
        String path = switch (name) {
            case "dirt" -> switch (meta) { case 0 -> "dirt"; case 1 -> "coarse_dirt"; case 2 -> "podzol"; default -> null; };
            case "sand" -> meta == 0 ? "sand" : meta == 1 ? "red_sand" : null;
            case "planks" -> meta < WOODS.length ? WOODS[meta] + "_planks" : null;
            case "log", "log2", "leaves", "leaves2" -> {
                int species = (meta & 3) + (name.endsWith("2") ? 4 : 0);
                if (species >= WOODS.length) yield null;
                yield WOODS[species] + (name.startsWith("leaves") ? "_leaves" : meta >= 12 ? "_wood" : "_log");
            }
            case "sandstone", "red_sandstone" -> switch (meta) {
                case 0 -> name;
                case 1 -> "chiseled_" + name;
                case 2 -> "cut_" + name;
                default -> null;
            };
            case "red_flower" -> meta < FLOWERS.length ? FLOWERS[meta] : null;
            case "carpet", "stained_hardened_clay" -> DyeColor.byId(meta).getName()
                    + (name.equals("carpet") ? "_carpet" : "_terracotta");
            case "pumpkin" -> meta <= 3 ? "carved_pumpkin" : null;
            case "hay_block", "bone_block" -> meta == 0 || meta == 4 || meta == 8 ? name : null;
            case "cactus" -> name;
            case "chorus_flower" -> meta <= 5 ? name : null;
            case "frosted_ice" -> meta <= 3 ? name : null;
            case "tnt" -> meta <= 1 ? name : null;
            default -> meta == 0 ? renamed(name) : null;
        };
        if (path == null) return Optional.empty();
        return BuiltInRegistries.BLOCK.getOptional(ResourceLocation.withDefaultNamespace(path))
                .map(Block::defaultBlockState).map(state -> properties(state, meta));
    }

    private static String renamed(String name) {
        return switch (name) {
            case "grass" -> "grass_block";
            case "yellow_flower" -> "dandelion";
            case "hardened_clay" -> "terracotta";
            case "melon_block" -> "melon";
            case "nether_brick", "red_nether_brick" -> name + "s";
            case "magma" -> "magma_block";
            default -> name;
        };
    }

    private static BlockState properties(BlockState state, int meta) {
        if (state.hasProperty(BlockStateProperties.AXIS)) {
            Direction.Axis axis = switch (meta & 12) { case 4 -> Direction.Axis.X; case 8 -> Direction.Axis.Z; default -> Direction.Axis.Y; };
            return state.setValue(BlockStateProperties.AXIS, axis);
        }
        if (state.hasProperty(BlockStateProperties.PERSISTENT))
            return state.setValue(BlockStateProperties.PERSISTENT, (meta & 4) != 0);
        if (state.hasProperty(BlockStateProperties.HORIZONTAL_FACING))
            return state.setValue(BlockStateProperties.HORIZONTAL_FACING, Direction.from2DDataValue(meta));
        if (state.hasProperty(BlockStateProperties.AGE_15)) return state.setValue(BlockStateProperties.AGE_15, meta);
        if (state.hasProperty(BlockStateProperties.AGE_5)) return state.setValue(BlockStateProperties.AGE_5, meta);
        if (state.hasProperty(BlockStateProperties.AGE_3)) return state.setValue(BlockStateProperties.AGE_3, meta);
        if (state.hasProperty(BlockStateProperties.UNSTABLE)) return state.setValue(BlockStateProperties.UNSTABLE, meta == 1);
        return state;
    }
}
