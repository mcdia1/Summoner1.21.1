package io.github.mcdia1.engender.entity.base;

import io.github.mcdia1.engender.EngenderMod;
import io.github.mcdia1.engender.entity.tier1.EntitySheep;
import io.github.mcdia1.engender.entity.tier3.EntityMagmaCube;
import io.github.mcdia1.engender.entity.tier3.EntitySlime;
import io.github.mcdia1.engender.entity.tier3.EntityZombie;
import io.github.mcdia1.engender.entity.tier6.EntityWitherStorm;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.level.storage.loot.BuiltInLootTables;
import net.minecraft.world.level.storage.loot.LootTable;

/** Legacy ELoot paths differ from the registered entity IDs and from the vanilla sound families. */
final class FriendlyLoot {
    private FriendlyLoot() {}

    static ResourceKey<LootTable> forMob(FriendlySpecies mob) {
        if (mob instanceof EntitySlime slime && (slime.size() <= 1) == (mob instanceof EntityMagmaCube))
            return BuiltInLootTables.EMPTY;

        String id = BuiltInRegistries.ENTITY_TYPE.getKey(mob.getType()).getPath();
        // Both entities explicitly bypassed their packaged tables in the original code.
        if (id.equals("parrothelpful")) return EntityType.PARROT.getDefaultLootTable();
        if (id.equals("illusionerhelpful") || id.equals("darkness")) return BuiltInLootTables.EMPTY;

        String table = switch (id) {
            case "sheephelpful" -> mob instanceof EntitySheep sheep && !sheep.isSheared()
                    ? "sheep/" + sheep.color().getName() : "sheep";
            case "shulkerhelpful" -> "shulker/" + DyeColor.byId(mob.variant()).getName();
            case "zombiehelpful" -> switch (mob.variant()) {
                case 1 -> "husk";
                case 2 -> "prison_zombie";
                default -> mob instanceof EntityZombie zombie && zombie.villagerProfession() >= 0
                        ? "zombie_villager" : "zombie";
            };
            case "skeletonhelpful" -> switch (mob.variant()) {
                case 1 -> "wither_skeleton";
                case 2 -> "stray";
                default -> "skeleton";
            };
            case "witherstormbosshelpful" -> mob instanceof EntityWitherStorm storm && storm.severed()
                    ? "wither_storm_mulagen" : "wither_storm";
            case "abomniablesnowmanhelpful", "villagergolemhelpful" -> "iron_golem";
            case "bathelpful" -> "bat";
            case "blazehelpful" -> "blaze";
            case "cavespiderhelpful" -> "cave_spider";
            case "chickenhelpful", "eversourcehelpful" -> "chicken";
            case "cowhelpful" -> "cow";
            case "creederhelpful" -> "creeder";
            case "creeperhelpful" -> "creeper";
            case "elderguardianhelpful" -> "elder_guardian";
            case "enderdragonhelpful" -> "ender_dragon";
            case "endermanhelpful" -> "enderman";
            case "endermitehelpful" -> "endermite";
            case "evokerhelpful" -> "evocation_illager";
            case "ghasthelpful" -> "ghast";
            case "ghastherhelpful" -> "ghasther";
            case "gianthelpful" -> "giant";
            case "guardianhelpful" -> "guardian";
            case "icegolemhelpful" -> "ice_golem";
            case "icespiderhelpful" -> "ice_spider";
            case "icyendercreeperhelpful" -> "icy_ender_creeper";
            case "lavaslimehelpful" -> "magma_cube";
            case "llamahelpful" -> "llama";
            case "magmagolemhelpful" -> "magma_golem";
            case "mushroomcowhelpful" -> "mushroom_cow";
            case "ozelothelpful" -> "ocelot";
            case "pighelpful" -> "pig";
            case "pigzombiehelpful" -> "zombie_pigman";
            case "polarbearhelpful" -> "polar_bear";
            case "portal" -> "portal";
            case "prisongolemhelpful" -> "prison_golem";
            case "prisonslimehelpful" -> "prison_slime";
            case "prisonspiderhelpful" -> "prison_spider";
            case "rabbithelpful" -> "rabbit";
            case "silverfishhelpful" -> "silverfish";
            case "slimehelpful" -> "slime";
            case "snowmanhelpful" -> "snowman";
            case "spiderhelpful" -> "spider";
            case "squidhelpful" -> "squid";
            case "vexhelpful" -> "vex";
            case "villagerhelpful" -> "villager";
            case "vindicatorhelpful" -> "vindication_illager";
            case "witchhelpful" -> "witch";
            case "witherbosscommandblockhelpful" -> "command_block_wither";
            case "witherbosshelpful" -> "wither";
            case "wolfhelpful" -> "wolf";
            default -> null;
        };
        if (table == null) return mob.getType().getDefaultLootTable();
        return ResourceKey.create(Registries.LOOT_TABLE,
                ResourceLocation.fromNamespaceAndPath(EngenderMod.MOD_ID, "entities/" + table));
    }
}
