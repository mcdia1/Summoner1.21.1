package io.github.mcdia1.engender.registry;

import io.github.mcdia1.engender.item.CarrierItem;
import io.github.mcdia1.engender.item.CleaverItem;
import io.github.mcdia1.engender.item.FusionItem;
import io.github.mcdia1.engender.item.LearningBook;
import io.github.mcdia1.engender.item.ManaCollector;
import io.github.mcdia1.engender.item.OrderItem;
import io.github.mcdia1.engender.item.SummonItem;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.function.Supplier;
import net.minecraft.core.component.DataComponentType;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Tiers;
import net.minecraft.world.item.component.CustomData;

public final class EngenderItems {
    private static final Map<String, Supplier<? extends Item>> ENTRIES = new LinkedHashMap<>();

    public static final Supplier<DataComponentType<CustomData>> CAPTURED =
            EngenderRegistries.COMPONENTS.register("captured", () -> DataComponentType.<CustomData>builder()
                    .persistent(CustomData.CODEC).networkSynchronized(CustomData.STREAM_CODEC).build());

    private EngenderItems() {}

    public static Item get(String path) {
        return ENTRIES.get(path).get();
    }

    private static void add(String path, Supplier<Item> factory) {
        ENTRIES.put(path, EngenderRegistries.ITEMS.register(path, factory));
    }

    static void register() {
        materials();
        add("mana_collector", () -> new ManaCollector(ManaCollector.Channel.MANA));
        add("entropy_collector", () -> new ManaCollector(ManaCollector.Channel.ENTROPY));
        add("infinite_well_spring", () -> new ManaCollector(ManaCollector.Channel.BOTH));
        add("wooden_cleaver", () -> new CleaverItem(Tiers.WOOD));
        add("stone_cleaver", () -> new CleaverItem(Tiers.STONE));
        add("iron_cleaver", () -> new CleaverItem(Tiers.IRON));
        add("golden_cleaver", () -> new CleaverItem(Tiers.GOLD));
        add("diamond_cleaver", () -> new CleaverItem(Tiers.DIAMOND));
        summons();
        EngenderRegistries.TABS.register("engender", () -> CreativeModeTab.builder()
                .title(Component.translatable("itemGroup.ageofminecraft.engender"))
                .icon(() -> new ItemStack(get("withered_nether_star")))
                .displayItems((parameters, output) -> {
                    output.accept(EngenderBlocks.FUSION.get());
                    output.accept(EngenderBlocks.GUARD.get());
                    ENTRIES.values().forEach(item -> {
                        if (item.get() instanceof OrderItem order && order.ranked()) {
                            for (int rank = 0; rank <= 4; rank++) output.accept(OrderItem.rankedStack(order, rank));
                        } else if (item.get() instanceof ManaCollector collector) {
                            output.accept(collector.creativeStack(false));
                            output.accept(collector.creativeStack(true));
                        } else output.accept(item.get());
                    });
                }).build());
    }

    private static void summons() {
        add("bat", () -> new SummonItem("bathelpful", "bat", 5, 5));
        add("chicken", () -> new SummonItem("chickenhelpful", "chicken", 5, 5));
        add("cow", () -> new SummonItem("cowhelpful", "cow", 7, 5));
        add("mooshroom", () -> new SummonItem("mushroomcowhelpful", "mooshroom", 10, 5));
        add("ozelot", () -> new SummonItem("ozelothelpful", "ozelot", 6, 10));
        add("parrot", () -> new SummonItem("parrothelpful", "parrot", 10, 10));
        add("pig", () -> new SummonItem("pighelpful", "pig", 7, 7));
        add("rabbit", () -> new SummonItem("rabbithelpful", "rabbit", 6, 8));
        add("sheep", () -> new SummonItem("sheephelpful", "sheep", 7, 8));
        add("endermite", () -> new SummonItem("endermitehelpful", "endermite", 10, 15));
        add("llama", () -> new SummonItem("llamahelpful", "llama", 16, 20));
        add("silverfish", () -> new SummonItem("silverfishhelpful", "silverfish", 8, 15));
        add("snowman", () -> new SummonItem("snowmanhelpful", "snowman", 10, 12));
        add("squid", () -> new SummonItem("squidhelpful", "squid", 8, 12));
        add("villager", () -> new SummonItem("villagerhelpful", "villager", 60, 20));
        add("wolf", () -> new SummonItem("wolfhelpful", "wolf", 20, 12));
        add("chickenjockey", () -> new SummonItem("zombiehelpful", "chickenjockey", 22, 60));
        add("creeper", () -> new SummonItem("creeperhelpful", "creeper", 30, 50));
        add("magmacube", () -> new SummonItem("lavaslimehelpful", "magmacube", 30, 20));
        add("polarbear", () -> new SummonItem("polarbearhelpful", "polarbear", 32, 75));
        add("prisonslime", () -> new SummonItem("prisonslimehelpful", "prisonslime", 32, 20));
        add("skeleton", () -> new SummonItem("skeletonhelpful", "skeleton", 20, 30));
        add("slime", () -> new SummonItem("slimehelpful", "slime", 18, 20));
        add("spider", () -> new SummonItem("spiderhelpful", "spider", 20, 20));
        add("spiderjockey", () -> new SummonItem("spiderhelpful", "spiderjockey", 30, 80));
        add("vex", () -> new SummonItem("vexhelpful", "vex", 36, 15));
        add("zombie", () -> new SummonItem("zombiehelpful", "zombie", 25, 22));
        add("blaze", () -> new SummonItem("blazehelpful", "blaze", 34, 500));
        add("cavespider", () -> new SummonItem("cavespiderhelpful", "cavespider", 32, 100));
        add("creeder", () -> new SummonItem("creederhelpful", "creeder", 60, 100));
        add("enderman", () -> new SummonItem("endermanhelpful", "enderman", 60, 400));
        add("ghast", () -> new SummonItem("ghasthelpful", "ghast", 50, 700));
        add("guardian", () -> new SummonItem("guardianhelpful", "guardian", 30, 300));
        add("husk", () -> new SummonItem("zombiehelpful", "husk", 36, 150));
        add("icespider", () -> new SummonItem("icespiderhelpful", "icespider", 25, 100));
        add("icyendercreeper", () -> new SummonItem("icyendercreeperhelpful", "icyendercreeper", 45, 400));
        add("killerbunny", () -> new SummonItem("rabbithelpful", "killerbunny", 24, 1000));
        add("prisonspider", () -> new SummonItem("prisonspiderhelpful", "prisonspider", 35, 100));
        add("prisonzombie", () -> new SummonItem("zombiehelpful", "prisonzombie", 40, 150));
        add("shulker", () -> new SummonItem("shulkerhelpful", "shulker", 40, 1000));
        add("stray", () -> new SummonItem("skeletonhelpful", "stray", 28, 150));
        add("vindicator", () -> new SummonItem("vindicatorhelpful", "vindicator", 45, 600));
        add("witch", () -> new SummonItem("witchhelpful", "witch", 38, 600));
        add("witherskeleton", () -> new SummonItem("skeletonhelpful", "witherskeleton", 40, 180));
        add("pigzombie", () -> new SummonItem("pigzombiehelpful", "pigzombie", 28, 15));
        add("abomniablesnowman", () -> new SummonItem("abomniablesnowmanhelpful", "abomniablesnowman", 300, 12000));
        add("elderguardian", () -> new SummonItem("elderguardianhelpful", "elderguardian", 60, 10000));
        add("enderdragon", () -> new SummonItem("enderdragonhelpful", "enderdragon", 720, 360000));
        add("eversource", () -> new SummonItem("eversourcehelpful", "eversource", 240, 12000));
        add("evoker", () -> new SummonItem("evokerhelpful", "evoker", 300, 12000));
        add("ghasther", () -> new SummonItem("ghastherhelpful", "ghasther", 460, 16000));
        add("giant", () -> new SummonItem("gianthelpful", "giant", 300, 8000));
        add("icegolem", () -> new SummonItem("icegolemhelpful", "icegolem", 80, 12000));
        add("illusioner", () -> new SummonItem("illusionerhelpful", "illusioner", 160, 12000));
        add("irongolem", () -> new SummonItem("villagergolemhelpful", "irongolem", 140, 12000));
        add("magmagolem", () -> new SummonItem("magmagolemhelpful", "magmagolem", 140, 12000));
        add("prisongolem", () -> new SummonItem("prisongolemhelpful", "prisongolem", 180, 12000));
        add("skeletontrap", () -> new SummonItem("skeletonhelpful", "skeletontrap", 100, 12000));
        add("witherboss", () -> new SummonItem("witherbosshelpful", "witherboss", 540, 16000));
        add("witherstorm", () -> new SummonItem("witherbosscommandblockhelpful", "witherstorm", 1200, 1600000));
        add("statchecker", () -> new OrderItem(OrderItem.Action.STATCHECKER));
        add("carrier", CarrierItem::new);
        add("heromaker", () -> new OrderItem(OrderItem.Action.HEROMAKER));
        add("last_chance", () -> new OrderItem(OrderItem.Action.LAST_CHANCE));
        add("trainingstick", () -> new OrderItem(OrderItem.Action.TRAININGSTICK));
        add("moralhorn", () -> new OrderItem(OrderItem.Action.MORALHORN));
        add("enderdragonshorn", () -> new OrderItem(OrderItem.Action.ENDERDRAGONSHORN));
        add("convertingstaff", () -> new OrderItem(OrderItem.Action.CONVERTINGSTAFF));
        add("summoningstaff", () -> new OrderItem(OrderItem.Action.SUMMONINGSTAFF));
        add("commandingstaff", () -> new OrderItem(OrderItem.Action.COMMANDINGSTAFF));
        add("portalstaff", () -> new OrderItem(OrderItem.Action.PORTALSTAFF));
    }

    private static void materials() {
        add("withered_nether_star", () -> new Item(new Item.Properties().component(DataComponents.ENCHANTMENT_GLINT_OVERRIDE, true)));
        add("learningbook_basic", () -> new LearningBook(0, "Teach your mobs the basics of themselves.", 150, 10, 0.1f, 0.1f, 0.1f, 0.1f, 0.1f));
        add("learningbook_basic_combat", () -> new LearningBook(0, "Teach your mobs the basics of combat.", 100, 1, 0.5f, 0.0f, 0.1f, 0.1f, 0.0f));
        add("learningbook_basic_cooking", () -> new LearningBook(0, "Teach your mobs the basics of cooking.", 100, 1, 0.0f, 0.5f, 0.1f, 0.0f, 0.0f));
        add("learningbook_basic_exercise", () -> new LearningBook(0, "Teach your mobs the basics of exercise.", 100, 1, 0.0f, 0.0f, 0.1f, 0.1f, 0.5f));
        add("learningbook_basic_knowledge", () -> new LearningBook(0, "Teach your mobs simple knowledge.", 100, 15, 0.0f, 0.0f, 0.5f, 0.0f, 0.0f));
        add("learningbook_modern", () -> new LearningBook(1, "The history of all engendered mobs as we know it.", 75, 25, 0.2f, 0.2f, 0.2f, 0.2f, 0.2f));
        add("learningbook_modern_combat", () -> new LearningBook(1, "How to properly wield your sword", 70, 10, 0.75f, 0.0f, 0.0f, 0.1f, 0.0f));
        add("learningbook_modern_brute", () -> new LearningBook(1, "Learn about the history of Barbarians.", 50, 7, 1.25f, 0.1f, -0.1f, 0.0f, 0.0f));
        add("learningbook_modern_cooking", () -> new LearningBook(1, "A guide to never burning your food again", 70, 10, 0.1f, 0.75f, 0.1f, 0.0f, 0.0f));
        add("learningbook_modern_eating", () -> new LearningBook(1, "Create good eating habbits", 50, 7, 0.0f, 0.75f, 0.1f, -0.1f, -0.1f));
        add("learningbook_modern_exercise", () -> new LearningBook(1, "Go outside and exercise.", 70, 10, 0.0f, 0.1f, 0.0f, 0.3f, 0.75f));
        add("learningbook_modern_running", () -> new LearningBook(1, "You can't win a battle if you can't escape from bad decisions.", 50, 7, -0.3f, 0.1f, 0.0f, 0.0f, 0.1f));
        add("learningbook_modern_knowledge", () -> new LearningBook(1, "Learn how to calculate your opponent's next move.", 70, 50, 0.0f, 0.0f, 0.75f, 0.0f, 0.0f));
        add("learningbook_modern_pacifist", () -> new LearningBook(1, "Learn about the gigantic entity that rules the void.", 50, 20, -0.5f, 0.0f, 2.25f, -0.5f, -0.3f));
        add("learningbook_advanced", () -> new LearningBook(2, "It's time to look into the future of Engender!", 50, 50, 0.5f, 0.5f, 0.5f, 0.5f, 0.5f));
        add("learningbook_advanced_combat", () -> new LearningBook(2, "Knight armor and weaponry", 30, 30, 2.5f, 0.1f, 0.1f, 0.1f, -1.0f));
        add("learningbook_advanced_brute", () -> new LearningBook(2, "The history of Spartans", 20, 20, 8.0f, -0.75f, -1.0f, -5.0f, -5.0f));
        add("learningbook_advanced_warrior", () -> new LearningBook(2, "The legend of an unknown warrior...", 15, 20, -4.0f, 0.0f, 1.0f, 1.5f, 0.0f));
        add("learningbook_advanced_cooking", () -> new LearningBook(2, "Now things are heating up!", 30, 30, -0.2f, 2.5f, 0.1f, 0.1f, -0.2f));
        add("learningbook_advanced_eating", () -> new LearningBook(2, "Learn how to eat three times a day", 20, 20, 0.1f, 4.0f, 0.1f, -5.0f, -3.0f));
        add("learningbook_advanced_dieting", () -> new LearningBook(2, "When you get too fat, lose weight!", 15, 20, -7.5f, 7.5f, -0.75f, 0.5f, -0.25f));
        add("learningbook_advanced_exercise", () -> new LearningBook(2, "Time to get into motion!", 30, 30, 0.0f, 0.5f, -0.1f, 0.5f, 2.0f));
        add("learningbook_advanced_running", () -> new LearningBook(2, "Running faster is key to run faster!Wait wha?...", 20, 20, -0.5f, -0.5f, 0.0f, 0.0f, 4.0f));
        add("learningbook_advanced_lifting", () -> new LearningBook(2, "Time to use those arms for something!", 15, 20, 0.1f, -0.5f, -1.0f, 2.5f, 0.0f));
        add("learningbook_advanced_knowledge", () -> new LearningBook(2, "Learn how to form tactics.", 30, 100, -0.2f, 0.0f, 2.0f, -0.1f, -0.1f));
        add("learningbook_advanced_pacifist", () -> new LearningBook(2, "Learn how to protest against an evil society.", 20, 30, -3.0f, 0.0f, 5.0f, -5.0f, -0.2f));
        add("learningbook_advanced_wisdom", () -> new LearningBook(2, "\"Being wise takes a man to learn how to grow...\"", 15, 200, -0.2f, -0.5f, -2.0f, 0.0f, 0.0f));
        add("learningbook_complex", () -> new LearningBook(3, "Staying together as one army.", 35, 100, 1.0f, 1.0f, 1.5f, 1.0f, 1.0f));
        add("learningbook_complex_combat", () -> new LearningBook(3, "How to keep yourself on guard", 15, 50, 8.5f, 0.5f, 1.0f, -0.5f, -4.0f));
        add("learningbook_complex_brute", () -> new LearningBook(3, "Heavy armor and weaponry", 10, 25, 15.5f, -10.0f, -10.0f, -1.0f, -1.0f));
        add("learningbook_complex_warrior", () -> new LearningBook(3, "The historical ultimate blade...", 5, 25, -10.5f, 0.0f, 2.0f, 8.0f, 5.0f));
        add("learningbook_complex_cooking", () -> new LearningBook(3, "Chef Ramsay has joined the chapter.", 15, 50, 2.5f, 10.0f, 1.0f, -2.0f, -5.0f));
        add("learningbook_complex_eating", () -> new LearningBook(3, "Eating healthy foods come a long way!", 10, 25, -15.0f, 15.0f, 0.2f, 2.0f, 1.0f));
        add("learningbook_complex_dieting", () -> new LearningBook(3, "Learn how to lose weight to feel better!", 5, 25, -10.0f, 20.5f, -1.0f, -2.0f, 1.0f));
        add("learningbook_complex_exercise", () -> new LearningBook(3, "Outpreforming your dog", 15, 50, -5.5f, 0.0f, -1.0f, 2.0f, 10.5f));
        add("learningbook_complex_running", () -> new LearningBook(3, "Running faster than the speed of the wind", 10, 25, -10.0f, 0.1f, -8.0f, -0.2f, 15.0f));
        add("learningbook_complex_lifting", () -> new LearningBook(3, "A guide to perfect hand-eye coordination", 5, 25, -5.5f, -5.5f, 0.5f, 15.5f, -0.5f));
        add("learningbook_complex_knowledge", () -> new LearningBook(3, "Learn about the world as a whole.", 15, 350, -2.0f, -2.0f, 20.0f, -2.0f, -2.0f));
        add("learningbook_complex_pacifist", () -> new LearningBook(3, "How to run a peaceful society", 10, 175, -10.0f, 0.0f, 30.0f, -10.0f, 0.0f));
        add("learningbook_complex_wisdom", () -> new LearningBook(3, "\"Never bring a sword to a ranged fight.\"", 5, 1000, -10.0f, -10.0f, 0.5f, -10.0f, 0.0f));
        add("learningbook_master", () -> new LearningBook(4, "Now that everything is together, let's begin Engender!", 15, 250, 5.0f, 5.0f, 10.0f, 5.0f, 5.0f));
        add("learningbook_master_combat", () -> new LearningBook(4, "A master's guide to combat", 120, 1, 30.0f, -15.0f, 5.0f, -5.0f, -5.0f));
        add("learningbook_master_brute", () -> new LearningBook(4, "The legends of Gundyr", 7, 75, 50.0f, -30.0f, -5.0f, -5.0f, -5.0f));
        add("learningbook_master_warrior", () -> new LearningBook(4, "Mastery of swordcraft", 5, 75, -20.0f, 10.0f, 5.0f, 10.0f, -5.0f));
        add("learningbook_master_cooking", () -> new LearningBook(4, "Never make anything raw again!", 10, 120, 0.0f, 30.0f, 1.0f, -5.0f, -5.0f));
        add("learningbook_master_eating", () -> new LearningBook(4, "Making the perfect meal!", 7, 75, -10.0f, 45.0f, 2.0f, -10.0f, -5.0f));
        add("learningbook_master_dieting", () -> new LearningBook(4, "Best ways to lose unnecissary weight", 5, 75, -25.5f, 40.0f, -5.0f, 5.0f, 5.0f));
        add("learningbook_master_exercise", () -> new LearningBook(4, "Mastering Ultra-Instinct", 10, 120, -10.0f, -5.0f, 1f, 15.5f, 15.0f));
        add("learningbook_master_running", () -> new LearningBook(4, "Go faster than the speed of sound!", 7, 75, -5.0f, -10.0f, -2.0f, 1.0f, 30.0f));
        add("learningbook_master_lifting", () -> new LearningBook(4, "Win the match with faster blows!", 5, 75, -5.0f, 0.0f, 2.0f, 20.0f, -5.0f));
        add("learningbook_master_knowledge", () -> new LearningBook(4, "Know your opponent", 10, 3000, -5.0f, -5.0f, 35.0f, 0.0f, 0.0f));
        add("learningbook_master_pacifist", () -> new LearningBook(4, "How to end world hunger", 7, 500, -15.5f, -5.0f, 45.0f, -15.5f, 0.5f));
        add("learningbook_master_wisdom", () -> new LearningBook(4, "\"In war, everybody loses something...\"", 5, 25000, -10.0f, -5.0f, -30.1f, -5.0f, -1.0f));
        add("learningbook_artifact_strength", () -> new LearningBook(5, "Learn how to wield a real weapon crafted by the gods.", 2, 100000, 100.0f, 0.0f, 0.0f, 0.0f, 0.0f));
        add("learningbook_artifact_stamina", () -> new LearningBook(5, "There is a way to never feel exhausted.The power is yours.", 2, 100000, 0.0f, 100.0f, 0.0f, 0.0f, 0.0f));
        add("learningbook_artifact_speed", () -> new LearningBook(5, "Let's see if you can use your instincts...", 2, 100000, 0.0f, 0.0f, 0.0f, 100.0f, 100.0f));
        add("learningbook_artifact_intelegence", () -> new LearningBook(5, "A god can never go without knowledge of the universe.", 2, 250000, 0.0f, 0.0f, 100.0f, 0.0f, 0.0f));
        add("learningbook_artifact", () -> new LearningBook(6, "Gain the knowledge of a god with a glance.", 1, 1000000, 100.0f, 100.0f, 100.0f, 100.0f, 100.0f));
        add("fusionbat", () -> new FusionItem(1, 0));
        add("fusionchicken", () -> new FusionItem(1, 0));
        add("fusioncow", () -> new FusionItem(2, 0));
        add("fusionmooshroom", () -> new FusionItem(4, 0));
        add("fusionozelot", () -> new FusionItem(2, 0));
        add("fusionparrot", () -> new FusionItem(1, 0));
        add("fusionpig", () -> new FusionItem(2, 0));
        add("fusionrabbit", () -> new FusionItem(1, 0));
        add("fusionsheep", () -> new FusionItem(3, 0));
        add("fusionendermite", () -> new FusionItem(5, 0));
        add("fusionllama", () -> new FusionItem(4, 0));
        add("fusionsilverfish", () -> new FusionItem(5, 0));
        add("fusionsnowman", () -> new FusionItem(4, 0));
        add("fusionsquid", () -> new FusionItem(6, 0));
        add("fusionvillager", () -> new FusionItem(15, 0));
        add("fusionwolf", () -> new FusionItem(6, 0));
        add("fusionchickenjockey", () -> new FusionItem(25, 0));
        add("fusioncreeper", () -> new FusionItem(25, 0));
        add("fusionmagmacube", () -> new FusionItem(10, 0));
        add("fusionpolarbear", () -> new FusionItem(30, 0));
        add("fusionprisonslime", () -> new FusionItem(12, 0));
        add("fusionskeleton", () -> new FusionItem(20, 0));
        add("fusionslime", () -> new FusionItem(8, 0));
        add("fusionspider", () -> new FusionItem(8, 0));
        add("fusionspiderjockey", () -> new FusionItem(32, 0));
        add("fusionvex", () -> new FusionItem(15, 0));
        add("fusionzombie", () -> new FusionItem(20, 0));
        add("fusionblaze", () -> new FusionItem(75, 0));
        add("fusioncavespider", () -> new FusionItem(40, 0));
        add("fusioncreeder", () -> new FusionItem(100, 0));
        add("fusionenderman", () -> new FusionItem(150, 0));
        add("fusionghast", () -> new FusionItem(250, 0));
        add("fusionguardian", () -> new FusionItem(120, 0));
        add("fusionhusk", () -> new FusionItem(40, 0));
        add("fusionicespider", () -> new FusionItem(30, 0));
        add("fusionicyendercreeper", () -> new FusionItem(100, 0));
        add("fusionkillerbunny", () -> new FusionItem(200, 0));
        add("fusionprisonspider", () -> new FusionItem(50, 0));
        add("fusionprisonzombie", () -> new FusionItem(60, 0));
        add("fusionshulker", () -> new FusionItem(200, 0));
        add("fusionstray", () -> new FusionItem(80, 0));
        add("fusionvindicator", () -> new FusionItem(150, 0));
        add("fusionwitch", () -> new FusionItem(100, 0));
        add("fusionwitherskeleton", () -> new FusionItem(125, 0));
        add("fusionpigzombie", () -> new FusionItem(80, 0));
        add("fusionabomniablesnowman", () -> new FusionItem(2500, 50));
        add("fusionelderguardian", () -> new FusionItem(1500, 20));
        add("fusionenderdragon", () -> new FusionItem(24000, 500));
        add("fusioneversource", () -> new FusionItem(5000, 1000));
        add("fusionevoker", () -> new FusionItem(6000, 350));
        add("fusionghasther", () -> new FusionItem(4000, 150));
        add("fusiongiant", () -> new FusionItem(2000, 30));
        add("fusionicegolem", () -> new FusionItem(800, 10));
        add("fusionillusioner", () -> new FusionItem(6000, 350));
        add("fusionirongolem", () -> new FusionItem(1500, 20));
        add("fusionmagmagolem", () -> new FusionItem(1000, 10));
        add("fusionprisongolem", () -> new FusionItem(1600, 20));
        add("fusionskeletontrap", () -> new FusionItem(2400, 80));
        add("fusionwither", () -> new FusionItem(12000, 750));
        add("fusionwitherstorm", () -> new FusionItem(100000, 5000));
    }
}
