package io.github.mcdia1.engender.registry;

import io.github.mcdia1.engender.EngenderMod;
import io.github.mcdia1.engender.entity.EntityPortal;
import io.github.mcdia1.engender.entity.base.EntityFriendlyCreature;
import io.github.mcdia1.engender.entity.base.FriendlySpecies;
import io.github.mcdia1.engender.entity.cameos.darkness.EntityDarkness;
import io.github.mcdia1.engender.entity.tier1.EntityBat;
import io.github.mcdia1.engender.entity.tier1.EntityChicken;
import io.github.mcdia1.engender.entity.tier1.EntityCow;
import io.github.mcdia1.engender.entity.tier1.EntityMooshroom;
import io.github.mcdia1.engender.entity.tier1.EntityOcelot;
import io.github.mcdia1.engender.entity.tier1.EntityParrot;
import io.github.mcdia1.engender.entity.tier1.EntityPig;
import io.github.mcdia1.engender.entity.tier1.EntityRabbit;
import io.github.mcdia1.engender.entity.tier1.EntitySheep;
import io.github.mcdia1.engender.entity.tier2.EntityEndermite;
import io.github.mcdia1.engender.entity.tier2.EntityLlama;
import io.github.mcdia1.engender.entity.tier2.EntitySilverfish;
import io.github.mcdia1.engender.entity.tier2.EntitySnowman;
import io.github.mcdia1.engender.entity.tier2.EntitySquid;
import io.github.mcdia1.engender.entity.tier2.EntityVillager;
import io.github.mcdia1.engender.entity.tier2.EntityWolf;
import io.github.mcdia1.engender.entity.tier3.EntityCreeper;
import io.github.mcdia1.engender.entity.tier3.EntityMagmaCube;
import io.github.mcdia1.engender.entity.tier3.EntityPolarBear;
import io.github.mcdia1.engender.entity.tier3.EntityPrisonSlime;
import io.github.mcdia1.engender.entity.tier3.EntitySkeleton;
import io.github.mcdia1.engender.entity.tier3.EntitySlime;
import io.github.mcdia1.engender.entity.tier3.EntitySpider;
import io.github.mcdia1.engender.entity.tier3.EntityVex;
import io.github.mcdia1.engender.entity.tier3.EntityZombie;
import io.github.mcdia1.engender.entity.tier4.EntityBlaze;
import io.github.mcdia1.engender.entity.tier4.EntityCaveSpider;
import io.github.mcdia1.engender.entity.tier4.EntityCreeder;
import io.github.mcdia1.engender.entity.tier4.EntityEnderman;
import io.github.mcdia1.engender.entity.tier4.EntityGhast;
import io.github.mcdia1.engender.entity.tier4.EntityGuardian;
import io.github.mcdia1.engender.entity.tier4.EntityIceSpider;
import io.github.mcdia1.engender.entity.tier4.EntityIcyEnderCreeper;
import io.github.mcdia1.engender.entity.tier4.EntityPigZombie;
import io.github.mcdia1.engender.entity.tier4.EntityPrisonSpider;
import io.github.mcdia1.engender.entity.tier4.EntityShulker;
import io.github.mcdia1.engender.entity.tier4.EntityVindicator;
import io.github.mcdia1.engender.entity.tier4.EntityWitch;
import io.github.mcdia1.engender.entity.tier5.EntityAbomniableSnowman;
import io.github.mcdia1.engender.entity.tier5.EntityElderGuardian;
import io.github.mcdia1.engender.entity.tier5.EntityEnderDragon;
import io.github.mcdia1.engender.entity.tier5.EntityEversource;
import io.github.mcdia1.engender.entity.tier5.EntityEvoker;
import io.github.mcdia1.engender.entity.tier5.EntityGhasther;
import io.github.mcdia1.engender.entity.tier5.EntityGiant;
import io.github.mcdia1.engender.entity.tier5.EntityIceGolem;
import io.github.mcdia1.engender.entity.tier5.EntityIllusioner;
import io.github.mcdia1.engender.entity.tier5.EntityIronGolem;
import io.github.mcdia1.engender.entity.tier5.EntityMagmaGolem;
import io.github.mcdia1.engender.entity.tier5.EntityPrisonGolem;
import io.github.mcdia1.engender.entity.tier5.EntityWither;
import io.github.mcdia1.engender.entity.tier6.EntityChaosGuardian;
import io.github.mcdia1.engender.entity.tier6.EntityCommandBlockWither;
import io.github.mcdia1.engender.entity.tier6.EntityWitherStorm;
import io.github.mcdia1.engender.entity.tier6.GuardianWither;
import io.github.mcdia1.engender.entity.tier6.StormPart;
import io.github.mcdia1.engender.item.FriendlySpawnEgg;
import java.util.function.Supplier;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.item.CreativeModeTabs;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.event.BuildCreativeModeTabContentsEvent;
import net.neoforged.neoforge.registries.DeferredHolder;

public final class FriendlyEntities {
    private FriendlyEntities() {}

    public static DeferredHolder<EntityType<?>, EntityType<EntityChicken>> CHICKEN;
    public static DeferredHolder<EntityType<?>, EntityType<EntityCow>> COW;
    public static DeferredHolder<EntityType<?>, EntityType<EntityMooshroom>> MOOSHROOM;
    public static DeferredHolder<EntityType<?>, EntityType<EntityPig>> PIG;
    public static DeferredHolder<EntityType<?>, EntityType<EntitySheep>> SHEEP;
    public static DeferredHolder<EntityType<?>, EntityType<EntityRabbit>> RABBIT;
    public static DeferredHolder<EntityType<?>, EntityType<EntityVillager>> VILLAGER;
    public static DeferredHolder<EntityType<?>, EntityType<EntitySilverfish>> SILVERFISH;
    public static DeferredHolder<EntityType<?>, EntityType<EntityEndermite>> ENDERMITE;
    public static DeferredHolder<EntityType<?>, EntityType<EntityWolf>> WOLF;
    public static DeferredHolder<EntityType<?>, EntityType<EntitySpider>> SPIDER;
    public static DeferredHolder<EntityType<?>, EntityType<EntityZombie>> ZOMBIE;
    public static DeferredHolder<EntityType<?>, EntityType<EntityPolarBear>> POLAR_BEAR;
    public static DeferredHolder<EntityType<?>, EntityType<EntityLlama>> LLAMA;
    public static DeferredHolder<EntityType<?>, EntityType<EntitySnowman>> SNOWMAN;
    public static DeferredHolder<EntityType<?>, EntityType<EntitySkeleton>> SKELETON;
    public static DeferredHolder<EntityType<?>, EntityType<EntityOcelot>> OCELOT;
    public static DeferredHolder<EntityType<?>, EntityType<EntityCreeper>> CREEPER;
    public static DeferredHolder<EntityType<?>, EntityType<EntitySlime>> SLIME;
    public static DeferredHolder<EntityType<?>, EntityType<EntityMagmaCube>> MAGMA_CUBE;
    public static DeferredHolder<EntityType<?>, EntityType<EntityPrisonSlime>> PRISON_SLIME;
    public static DeferredHolder<EntityType<?>, EntityType<EntitySquid>> SQUID;
    public static DeferredHolder<EntityType<?>, EntityType<EntityGuardian>> GUARDIAN;
    public static DeferredHolder<EntityType<?>, EntityType<EntityElderGuardian>> ELDER_GUARDIAN;
    public static DeferredHolder<EntityType<?>, EntityType<EntityBat>> BAT;
    public static DeferredHolder<EntityType<?>, EntityType<EntityParrot>> PARROT;
    public static DeferredHolder<EntityType<?>, EntityType<EntityVex>> VEX;
    public static DeferredHolder<EntityType<?>, EntityType<EntityBlaze>> BLAZE;
    public static DeferredHolder<EntityType<?>, EntityType<EntityGhast>> GHAST;
    public static DeferredHolder<EntityType<?>, EntityType<EntityCaveSpider>> CAVE_SPIDER;
    public static DeferredHolder<EntityType<?>, EntityType<EntityCreeder>> CREEDER;
    public static DeferredHolder<EntityType<?>, EntityType<EntityEnderman>> ENDERMAN;
    public static DeferredHolder<EntityType<?>, EntityType<EntityIceSpider>> ICE_SPIDER;
    public static DeferredHolder<EntityType<?>, EntityType<EntityIcyEnderCreeper>> ICY_ENDER_CREEPER;
    public static DeferredHolder<EntityType<?>, EntityType<EntityPigZombie>> PIG_ZOMBIE;
    public static DeferredHolder<EntityType<?>, EntityType<EntityPrisonSpider>> PRISON_SPIDER;
    public static DeferredHolder<EntityType<?>, EntityType<EntityShulker>> SHULKER;
    public static DeferredHolder<EntityType<?>, EntityType<EntityVindicator>> VINDICATOR;
    public static DeferredHolder<EntityType<?>, EntityType<EntityWitch>> WITCH;
    public static DeferredHolder<EntityType<?>, EntityType<EntityAbomniableSnowman>> ABOMNIABLE_SNOWMAN;
    public static DeferredHolder<EntityType<?>, EntityType<EntityEversource>> EVERSOURCE;
    public static DeferredHolder<EntityType<?>, EntityType<EntityEvoker>> EVOKER;
    public static DeferredHolder<EntityType<?>, EntityType<EntityGiant>> GIANT;
    public static DeferredHolder<EntityType<?>, EntityType<EntityIceGolem>> ICE_GOLEM;
    public static DeferredHolder<EntityType<?>, EntityType<EntityIllusioner>> ILLUSIONER;
    public static DeferredHolder<EntityType<?>, EntityType<EntityIronGolem>> IRON_GOLEM;
    public static DeferredHolder<EntityType<?>, EntityType<EntityMagmaGolem>> MAGMA_GOLEM;
    public static DeferredHolder<EntityType<?>, EntityType<EntityPrisonGolem>> PRISON_GOLEM;

    public static DeferredHolder<EntityType<?>, EntityType<EntityPortal>> PORTAL;
    public static DeferredHolder<EntityType<?>, EntityType<EntityWither>> WITHER;
    public static DeferredHolder<EntityType<?>, EntityType<EntityEnderDragon>> DRAGON;
    public static DeferredHolder<EntityType<?>, EntityType<EntityChaosGuardian>> CHAOS_GUARDIAN;
    public static DeferredHolder<EntityType<?>, EntityType<GuardianWither>> GUARDIAN_WITHER;
    public static DeferredHolder<EntityType<?>, EntityType<EntityGhasther>> GHASTHER;
    public static DeferredHolder<EntityType<?>, EntityType<EntityCommandBlockWither>> COMMAND_WITHER;

    public static DeferredHolder<EntityType<?>, EntityType<EntityWitherStorm>> STORM;

    public static DeferredHolder<EntityType<?>, EntityType<StormPart>> STORM_HEAD, STORM_ARM, STORM_MAW;

    private static DeferredHolder<EntityType<?>, EntityType<StormPart>> part(IEventBus bus, String suffix,
            float width, double hp, double attack, double range) {
        String path = "witherstormboss" + suffix + "helpful";
        return EngenderRegistries.<StormPart>registerLiving(bus, path,
                () -> EntityType.Builder.of(StormPart::new, MobCategory.MISC).sized(width, width)
                        .noSave().noSummon().clientTrackingRange(128).updateInterval(1)
                        .setShouldReceiveVelocityUpdates(true).build(EngenderMod.MOD_ID + ":" + path),
                () -> FriendlySpecies.attributes(hp, 0, attack, 20, 1).add(Attributes.FOLLOW_RANGE, range).build());
    }

    public static DeferredHolder<EntityType<?>, EntityType<EntityDarkness>> DARKNESS;

    public static void register(IEventBus bus) {
        DARKNESS = animal(bus, "darkness", EntityDarkness::new,
                () -> FriendlySpecies.attributes(800, 1.25, 10, 20, 1).add(Attributes.FOLLOW_RANGE, 300).add(Attributes.ARMOR_TOUGHNESS, 5),
                32F, 9F, 7.65F, 2048, 0x171717, 0xcc00fa);
        STORM_HEAD = part(bus, "head", 9, 300, 50, 128);
        STORM_ARM = part(bus, "tentacle", 6, 100, 75, 256);
        STORM_MAW = part(bus, "tentacledevourer", 12, 200, 150, 256);
        STORM = animal(bus, "witherstormbosshelpful", EntityWitherStorm::new,
                () -> FriendlySpecies.attributes(12500, .8, 100, 24, 1).add(Attributes.FOLLOW_RANGE, 128)
                        .add(Attributes.ARMOR_TOUGHNESS, 20),
                9, 32, .5F, 2048, 986135, 1838892);
        COMMAND_WITHER = animal(bus, "witherbosscommandblockhelpful", EntityCommandBlockWither::new,
                () -> FriendlySpecies.attributes(300, .25, 20, 30, 1).add(Attributes.FOLLOW_RANGE, 64)
                        .add(Attributes.ARMOR_TOUGHNESS, 20),
                1, 3.3F, 2.75F, 2048, 0x1a1a1a, 0x545454);
        GHASTHER = animal(bus, "ghastherhelpful", EntityGhasther::new,
                () -> FriendlySpecies.attributes(200, .25, 35, 20, 1).add(Attributes.FOLLOW_RANGE, 100)
                        .add(Attributes.ATTACK_SPEED, 40).add(Attributes.ARMOR_TOUGHNESS, 10),
                9, 9, 5.94F, 256, 0x32231f, 0x251512);
        // Stable registry identity even when DE is removed. No egg or command bypass for this summon.
        CHAOS_GUARDIAN = EngenderRegistries.<EntityChaosGuardian>registerLiving(bus, "chaosguardianhelpful",
                () -> EntityType.Builder.of(EntityChaosGuardian::new, MobCategory.CREATURE).noSummon()
                        .sized(16, 3.6F).eyeHeight(2.325F).clientTrackingRange(16).updateInterval(1)
                        .setShouldReceiveVelocityUpdates(true).build(EngenderMod.MOD_ID + ":chaosguardianhelpful"),
                () -> FriendlySpecies.attributes(1000, .25, 32, 24, 1).add(Attributes.FOLLOW_RANGE, 200)
                        .add(Attributes.ARMOR_TOUGHNESS, 12).build());
        GUARDIAN_WITHER = EngenderRegistries.<GuardianWither>registerLiving(bus, "guardian_wither",
                () -> EntityType.Builder.of(GuardianWither::new, MobCategory.CREATURE).noSummon().noSave()
                        .sized(.9F, 3.3F).eyeHeight(2.739F).clientTrackingRange(12).updateInterval(2)
                        .build(EngenderMod.MOD_ID + ":guardian_wither"),
                () -> FriendlySpecies.attributes(100, .25, 8, 4, 1).build());
        DRAGON = animal(bus, "enderdragonhelpful", EntityEnderDragon::new,
                () -> FriendlySpecies.attributes(200, .25, 10, 27, 1).add(Attributes.FOLLOW_RANGE, 128)
                        .add(Attributes.ATTACK_SPEED, 10).add(Attributes.ARMOR_TOUGHNESS, 15),
                16, 3.6F, 2.325F, 2048, 0x171717, 0xcc00fa);
        WITHER = animal(bus, "witherbosshelpful", EntityWither::new,
                () -> FriendlySpecies.attributes(300, .25, 8, 30, 1).add(Attributes.FOLLOW_RANGE, 64).add(Attributes.ARMOR_TOUGHNESS, 15),
                .9F, 3.3F, 2.739F, 2048, 0x1a1a1a, 0x545454);
        CHICKEN = animal(bus, "chickenhelpful", EntityChicken::new, EntityChicken::attributes,
                0.4F, 0.7F, 0.665F, 64, 10592673, 16711680);
        COW = animal(bus, "cowhelpful", EntityCow::new, EntityCow::attributes,
                0.9F, 1.4F, 1.4F, 64, 4470310, 10592673);
        MOOSHROOM = animal(bus, "mushroomcowhelpful", EntityMooshroom::new, EntityCow::attributes,
                0.9F, 1.4F, 1.4F, 64, 10489616, 12040119);
        PIG = animal(bus, "pighelpful", EntityPig::new, EntityPig::attributes,
                0.9F, 0.9F, 0.765F, 64, 15771042, 14377823);
        SHEEP = animal(bus, "sheephelpful", EntitySheep::new, EntitySheep::attributes,
                0.9F, 1.3F, 1.235F, 64, 15198183, 16758197);
        RABBIT = animal(bus, "rabbithelpful", EntityRabbit::new,
                () -> FriendlySpecies.attributes(10, 0.3, 1, 0, .09),
                0.4F, 0.5F, 0.425F, 64, 10051392, 7555121);
        VILLAGER = animal(bus, "villagerhelpful", EntityVillager::new,
                () -> FriendlySpecies.attributes(20, 0.25, 1, 0, .09),
                0.5F, 1.9F, 1.634F, 64, 5651507, 12422002);
        SILVERFISH = animal(bus, "silverfishhelpful", EntitySilverfish::new,
                () -> FriendlySpecies.attributes(8, .25, 1, 0, .09),
                0.4F, 0.3F, 0.1F, 64, 7237230, 3158064);
        ENDERMITE = animal(bus, "endermitehelpful", EntityEndermite::new,
                () -> FriendlySpecies.attributes(8, .25, 2, 0, .09),
                0.4F, 0.3F, 0.1F, 64, 1447446, 7237230);
        WOLF = animal(bus, "wolfhelpful", EntityWolf::new,
                () -> FriendlySpecies.attributes(20, .3, 4, 0, .09),
                0.6F, 0.8F, 0.64F, 64, 14144467, 13545366);
        SPIDER = animal(bus, "spiderhelpful", EntitySpider::new,
                () -> FriendlySpecies.attributes(16, .3, 2, 0, .09),
                1.5F, 0.78F, 0.5772F, 64, 3419431, 11013646);
        ZOMBIE = animal(bus, "zombiehelpful", EntityZombie::new,
                () -> FriendlySpecies.attributes(20, .23, 3, 2, .09),
                0.5F, 1.95F, 1.74F, 64, 44975, 7969893);
        POLAR_BEAR = animal(bus, "polarbearhelpful", EntityPolarBear::new,
                () -> FriendlySpecies.attributes(30, .25, 6, 0, .09),
                1.3F, 1.4F, 1.19F, 64, 15921906, 9803152);
        LLAMA = animal(bus, "llamahelpful", EntityLlama::new,
                () -> FriendlySpecies.attributes(15, .25, 1, 0, .09),
                0.9F, 1.87F, 1.59F, 64, 12623485, 10051392);
        SNOWMAN = animal(bus, "snowmanhelpful", EntitySnowman::new,
                () -> FriendlySpecies.attributes(4, .2, 1, 0, .09),
                0.7F, 1.9F, 1.615F, 64, 16382457, 14543594);
        SKELETON = animal(bus, "skeletonhelpful", EntitySkeleton::new,
                () -> FriendlySpecies.attributes(20, .25, 6, 0, .09),
                0.5F, 1.95F, 1.74F, 64, 12698049, 4802889);
        OCELOT = animal(bus, "ozelothelpful", EntityOcelot::new,
                () -> FriendlySpecies.attributes(10, .3, 3, 0, .09),
                0.6F, 0.7F, 0.595F, 64, 15720061, 5653556);
        CREEPER = animal(bus, "creeperhelpful", EntityCreeper::new,
                () -> FriendlySpecies.attributes(20, .25, 2, 0, .09),
                0.5F, 1.625F, 1.38F, 64, 894731, 0);
        SLIME = animal(bus, "slimehelpful", EntitySlime::new,
                () -> FriendlySpecies.attributes(1, .5, 1, 0, .09),
                0.5F, 0.5F, 0.325F, 64, 5349438, 8306542);
        MAGMA_CUBE = animal(bus, "lavaslimehelpful", EntityMagmaCube::new,
                () -> FriendlySpecies.attributes(1, .5, 3, 2, .09),
                0.5F, 0.5F, 0.325F, 64, 3407872, 16579584);
        PRISON_SLIME = animal(bus, "prisonslimehelpful", EntityPrisonSlime::new,
                () -> FriendlySpecies.attributes(1, .5, 2, 1, .09),
                0.5F, 0.5F, 0.325F, 64, 0xb5301c, 0);
        SQUID = animal(bus, "squidhelpful", EntitySquid::new,
                () -> FriendlySpecies.attributes(10, .7, 1, 0, .09),
                0.9F, 0.9F, 0.45F, 64, 2243405, 7375001);
        GUARDIAN = animal(bus, "guardianhelpful", EntityGuardian::new,
                () -> FriendlySpecies.attributes(30, .4, 6, 0, .09),
                1.0F, 1.0F, 0.5F, 64, 5931634, 15826224);
        ELDER_GUARDIAN = animal(bus, "elderguardianhelpful", EntityElderGuardian::new,
                () -> FriendlySpecies.attributes(80, .3, 8, 20, 1),
                2.35F, 2.35F, 1.175F, 256, 13552826, 7632531);
        BAT = animal(bus, "bathelpful", EntityBat::new,
                () -> FriendlySpecies.attributes(6, .7, 1, 0, .09),
                0.5F, 0.9F, 0.45F, 64, 4996656, 986895);
        PARROT = animal(bus, "parrothelpful", EntityParrot::new,
                () -> FriendlySpecies.attributes(6, .25, 2, 0, .09),
                0.3F, 0.7F, 0.42F, 64, 894731, 16711680);
        VEX = animal(bus, "vexhelpful", EntityVex::new,
                () -> FriendlySpecies.attributes(14, .7, 2, 0, .09),
                0.4F, 0.8F, 0.68F, 64, 8032420, 15265265);
        BLAZE = animal(bus, "blazehelpful", EntityBlaze::new,
                () -> FriendlySpecies.attributes(20, .25, 6, 0, .09),
                0.6F, 1.8F, 1.53F, 64, 16167425, 16775294);
        GHAST = animal(bus, "ghasthelpful", EntityGhast::new,
                () -> FriendlySpecies.attributes(10, .25, 17, 0, .09),
                4.5F, 4.5F, 2.6F, 64, 16382457, 12369084);
        CAVE_SPIDER = animal(bus, "cavespiderhelpful", EntityCaveSpider::new,
                () -> FriendlySpecies.attributes(12, .3, 2, 0, .09),
                0.8F, 0.475F, 0.3515F, 64, 803406, 11013646);
        CREEDER = animal(bus, "creederhelpful", EntityCreeder::new,
                () -> FriendlySpecies.attributes(20, .33, 4, 0, .09),
                0.5F, 1.85F, 1.628F, 64, 0x4b3534, 0x2c2120);
        ENDERMAN = animal(bus, "endermanhelpful", EntityEnderman::new,
                () -> FriendlySpecies.attributes(40, .25, 7, 20, .09),
                0.5F, 2.875F, 2.55875F, 64, 1447446, 0);
        ICE_SPIDER = animal(bus, "icespiderhelpful", EntityIceSpider::new,
                () -> FriendlySpecies.attributes(18, .3, 2, 0, .09),
                1.5F, 0.78F, 0.5772F, 64, 1433817, 57591);
        ICY_ENDER_CREEPER = animal(bus, "icyendercreeperhelpful", EntityIcyEnderCreeper::new,
                () -> FriendlySpecies.attributes(30, .2, 4, 10, .09),
                0.5F, 2.875F, 2.55875F, 64, 16382457, 0);
        PIG_ZOMBIE = animal(bus, "pigzombiehelpful", EntityPigZombie::new,
                () -> FriendlySpecies.attributes(20, .25, 5, 2, .09),
                0.5F, 1.95F, 1.74F, 64, 15373203, 5009705);
        PRISON_SPIDER = animal(bus, "prisonspiderhelpful", EntityPrisonSpider::new,
                () -> FriendlySpecies.attributes(20, .3, 2, 0, .09),
                1.5F, 0.78F, 0.5772F, 64, 3419431, 11013646);
        SHULKER = animal(bus, "shulkerhelpful", EntityShulker::new,
                () -> FriendlySpecies.attributes(30, 0, 4, 0, .09),
                1.0F, 1.0F, 0.5F, 64, 9725844, 5060690);
        VINDICATOR = animal(bus, "vindicatorhelpful", EntityVindicator::new,
                () -> FriendlySpecies.attributes(24, .35, 5, 15, .09),
                0.5F, 1.9F, 1.615F, 64, 9804699, 2580065);
        WITCH = animal(bus, "witchhelpful", EntityWitch::new,
                () -> FriendlySpecies.attributes(26, .25, 2, 0, .09),
                0.5F, 1.95F, 1.638F, 64, 3407872, 5349438);
        ABOMNIABLE_SNOWMAN = animal(bus, "abomniablesnowmanhelpful", EntityAbomniableSnowman::new,
                () -> FriendlySpecies.attributes(200, .25, 10, 25, 1),
                2.5F, 5.36F, 4.556F, 256, 16382457, 14543594);
        EVERSOURCE = animal(bus, "eversourcehelpful", EntityEversource::new,
                () -> FriendlySpecies.attributes(12, .25, 2, 20, 1),
                0.4F, 0.7F, 0.644F, 256, 10592673, 10489616);
        EVOKER = animal(bus, "evokerhelpful", EntityEvoker::new,
                () -> FriendlySpecies.attributes(24, .25, 8, 20, 1),
                0.5F, 1.9F, 1.615F, 256, 9804699, 1973274);
        GIANT = animal(bus, "gianthelpful", EntityGiant::new,
                () -> FriendlySpecies.attributes(100, .25, 50, 24, 1),
                3.0F, 12.0F, 10.44F, 256, 44975, 7969893);
        ICE_GOLEM = animal(bus, "icegolemhelpful", EntityIceGolem::new,
                () -> FriendlySpecies.attributes(60, .255, 5, 20, 1),
                1.25F, 2.58F, 2.193F, 256, 14144467, 14543594);
        ILLUSIONER = animal(bus, "illusionerhelpful", EntityIllusioner::new,
                () -> FriendlySpecies.attributes(32, .5, 8, 20, 1),
                0.5F, 1.9F, 1.615F, 256, 1267859, 9804699);
        IRON_GOLEM = animal(bus, "villagergolemhelpful", EntityIronGolem::new,
                () -> FriendlySpecies.attributes(100, .25, 7, 20, 1),
                1.25F, 2.68F, 2.278F, 256, 14144467, 14377823);
        MAGMA_GOLEM = animal(bus, "magmagolemhelpful", EntityMagmaGolem::new,
                () -> FriendlySpecies.attributes(80, .25, 7, 20, 1),
                1.25F, 2.68F, 2.278F, 256, 3407872, 16167425);
        PRISON_GOLEM = animal(bus, "prisongolemhelpful", EntityPrisonGolem::new,
                () -> FriendlySpecies.attributes(100, .3, 7, 20, 1),
                1.25F, 2.68F, 2.278F, 256, 0x292828, 0x060606);
        PORTAL = animal(bus, "portal", EntityPortal::new,
                () -> FriendlySpecies.attributes(1000, 0, 20, 30, 1)
                        .add(Attributes.ARMOR_TOUGHNESS, 20).add(Attributes.FOLLOW_RANGE, 96),
                4F, 1F, .85F, 2048, 0x575757, 0x463a60);
    }

    private static <T extends EntityFriendlyCreature> DeferredHolder<EntityType<?>, EntityType<T>> animal(
            IEventBus bus, String path, EntityType.EntityFactory<T> factory, Supplier<AttributeSupplier.Builder> stats,
            float width, float height, float eyeHeight, int trackingBlocks, int primary, int secondary) {
        // EEntity supplied blocks. EntityType expects chunks. Convert exactly once.
        int chunks = Math.ceilDiv(trackingBlocks, 16);
        var type = EngenderRegistries.<T>registerLiving(bus, path,
                () -> EntityType.Builder.of(factory, MobCategory.CREATURE)
                        .sized(width, height).eyeHeight(eyeHeight).clientTrackingRange(chunks).updateInterval(1)
                        .setShouldReceiveVelocityUpdates(true).build(EngenderMod.MOD_ID + ":" + path),
                () -> stats.get().build());
        var egg = EngenderRegistries.ITEMS.register(path + "_spawn_egg",
                () -> new FriendlySpawnEgg(type, primary, secondary));
        bus.addListener(BuildCreativeModeTabContentsEvent.class, event -> {
            if (event.getTabKey() == CreativeModeTabs.SPAWN_EGGS) event.accept(egg.get());
        });
        return type;
    }
}
