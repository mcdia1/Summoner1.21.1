package io.github.mcdia1.engender.block;

import io.github.mcdia1.engender.block.FusionMenu.Status;
import io.github.mcdia1.engender.compat.draconicevolution.DraconicCompat;
import io.github.mcdia1.engender.EngenderMod;
import io.github.mcdia1.engender.item.FusionItem;
import io.github.mcdia1.engender.item.SummonItem;
import io.github.mcdia1.engender.registry.EngenderItems;
import java.util.Map;
import javax.annotation.Nullable;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;

/** The legacy registry matches item identity (wildcard metadata), then copies its fixed output. */
final class FusionRecipes {
    private static final Map<String, String> RESULTS = Map.ofEntries(
            Map.entry("fusionbat", "bat"),
            Map.entry("fusionchicken", "chicken"),
            Map.entry("fusioncow", "cow"),
            Map.entry("fusionmooshroom", "mooshroom"),
            Map.entry("fusionparrot", "parrot"),
            Map.entry("fusionpig", "pig"),
            Map.entry("fusionrabbit", "rabbit"),
            Map.entry("fusionsheep", "sheep"),
            Map.entry("fusionozelot", "ozelot"),
            Map.entry("fusionsquid", "squid"),
            Map.entry("fusionvillager", "villager"),
            Map.entry("fusionsnowman", "snowman"),
            Map.entry("fusionsilverfish", "silverfish"),
            Map.entry("fusionendermite", "endermite"),
            Map.entry("fusionwolf", "wolf"),
            Map.entry("fusionspider", "spider"),
            Map.entry("fusionzombie", "zombie"),
            Map.entry("fusionskeleton", "skeleton"),
            Map.entry("fusioncreeper", "creeper"),
            Map.entry("fusionslime", "slime"),
            Map.entry("fusionmagmacube", "magmacube"),
            Map.entry("fusionspiderjockey", "spiderjockey"),
            Map.entry("fusionchickenjockey", "chickenjockey"),
            Map.entry("fusionblaze", "blaze"),
            Map.entry("fusionenderman", "enderman"),
            Map.entry("fusioncavespider", "cavespider"),
            Map.entry("fusionpigzombie", "pigzombie"),
            Map.entry("fusionguardian", "guardian"),
            Map.entry("fusionghast", "ghast"),
            Map.entry("fusionwitch", "witch"),
            Map.entry("fusionwitherskeleton", "witherskeleton"),
            Map.entry("fusionkillerbunny", "killerbunny"),
            Map.entry("fusionelderguardian", "elderguardian"),
            Map.entry("fusiongiant", "giant"),
            Map.entry("fusionirongolem", "irongolem"),
            Map.entry("fusionchaosguardian", "chaosguardian"),
            Map.entry("fusionenderdragon", "enderdragon"),
            Map.entry("fusionwither", "witherboss"),
            Map.entry("fusionshulker", "shulker"),
            Map.entry("fusionskeletontrap", "skeletontrap"),
            Map.entry("fusionstray", "stray"),
            Map.entry("fusionhusk", "husk"),
            Map.entry("fusionpolarbear", "polarbear"),
            Map.entry("fusionvex", "vex"),
            Map.entry("fusionvindicator", "vindicator"),
            Map.entry("fusionllama", "llama"),
            Map.entry("fusionevoker", "evoker"),
            Map.entry("fusionillusioner", "illusioner"),
            Map.entry("fusioneversource", "eversource"),
            Map.entry("fusionicespider", "icespider"),
            Map.entry("fusionprisonslime", "prisonslime"),
            Map.entry("fusionprisonzombie", "prisonzombie"),
            Map.entry("fusionprisonspider", "prisonspider"),
            Map.entry("fusioncreeder", "creeder"),
            Map.entry("fusionicyendercreeper", "icyendercreeper"),
            Map.entry("fusionicegolem", "icegolem"),
            Map.entry("fusionmagmagolem", "magmagolem"),
            Map.entry("fusionprisongolem", "prisongolem"),
            Map.entry("fusionghasther", "ghasther"),
            Map.entry("fusionabomniablesnowman", "abomniablesnowman"),
            Map.entry("fusionwitherstorm", "witherstorm"));

    private FusionRecipes() {}

    record Match(FusionItem input, SummonItem output) {
        int duration() { return 20 * output.seconds; }

        Status status(ItemStack existing, int mana, int entropy) {
            boolean room = existing.isEmpty() || existing.getCount() < existing.getMaxStackSize()
                    && ItemStack.isSameItemSameComponents(existing, new ItemStack(output));
            return checkResources(mana, entropy, input.mana, input.entropy, room);
        }
    }

    // The 20-minute guardian recipe used to leave the bar blank for the first 999 ticks.
    static int progressPixels(int ticks, int total) {
        return ticks <= 0 || total <= 0 ? 0 : Math.clamp(1 + ticks * 23 / total, 1, 24);
    }

    static Status checkResources(int mana, int entropy, int requiredMana, int requiredEntropy, boolean room) {
        if (!room) return Status.OUTPUT_BLOCKED;
        if (mana < requiredMana) return Status.NEED_MANA;
        if (entropy < requiredEntropy) return Status.NEED_ENTROPY;
        return Status.RUNNING;
    }

    @Nullable
    static String resultFor(String input, boolean draconicLoaded) {
        if (!draconicLoaded && input.equals("fusionchaosguardian")) return null;
        return RESULTS.get(input);
    }

    @Nullable
    static Match find(ItemStack stack) {
        if (stack.isEmpty() || !(stack.getItem() instanceof FusionItem material)) return null;
        ResourceLocation key = BuiltInRegistries.ITEM.getKey(material);
        if (!key.getNamespace().equals(EngenderMod.MOD_ID)) return null;
        String result = resultFor(key.getPath(), DraconicCompat.loaded());
        if (result == null || !(EngenderItems.get(result) instanceof SummonItem summon)) return null;
        return new Match(material, summon);
    }
}
