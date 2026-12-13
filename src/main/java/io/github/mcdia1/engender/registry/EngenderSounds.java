package io.github.mcdia1.engender.registry;

import net.minecraft.core.Holder;
import net.minecraft.core.registries.Registries;
import net.minecraft.sounds.SoundEvent;
import net.neoforged.neoforge.registries.DeferredRegister;

import static io.github.mcdia1.engender.EngenderMod.MOD_ID;

/** Sound event IDs are independent of the client sound definitions and audio files. */
public final class EngenderSounds {
    static final DeferredRegister<SoundEvent> REGISTRY = DeferredRegister.create(Registries.SOUND_EVENT, MOD_ID);

    public static final Holder<SoundEvent> ALDUINTHEME = sound("alduintheme");
    public static final Holder<SoundEvent> AMALGAMATE = sound("amalgamate");
    public static final Holder<SoundEvent> BATTLEAGAINSTATRUEVAMPIRE = sound("battleagainstatruevampire");
    public static final Holder<SoundEvent> BATTLECRY = sound("battlecry");
    public static final Holder<SoundEvent> BLAST = sound("blast");
    public static final Holder<SoundEvent> BONETROUSLE = sound("bonetrousle");
    public static final Holder<SoundEvent> BOSS_BIRTH = sound("bossbirth");
    public static final Holder<SoundEvent> BTERTD = sound("btertd");
    public static final Holder<SoundEvent> BUG_SPECIAL = sound("bugspecial");
    public static final Holder<SoundEvent> BUILDING_DEATH = sound("buildingdeath");
    public static final Holder<SoundEvent> CHAOS = sound("chaos");
    public static final Holder<SoundEvent> CHAOSGUARDIANTHEME = sound("chaosguardiantheme");
    public static final Holder<SoundEvent> COMMAND_BLOCK_WITHER_GROW = sound("commandblockwithergrow");
    public static final Holder<SoundEvent> COMMAND_BLOCK_WITHER_HUM = sound("commandblockwitherhum");
    public static final Holder<SoundEvent> COMMAND_BLOCK_WITHER_IDLE = sound("commandblockwitheridle");
    public static final Holder<SoundEvent> COMMAND_BLOCK_WITHER_SPAWN = sound("commandblockwitherspawn");
    public static final Holder<SoundEvent> CONVERTED = sound("converted");
    public static final Holder<SoundEvent> CONVERTING = sound("converting");
    public static final Holder<SoundEvent> CRUSH_FLESH = sound("crushflesh");
    public static final Holder<SoundEvent> CRUSH_FLESH_HEAVY = sound("crushfleshheavy");
    public static final Holder<SoundEvent> CRUSH_METAL = sound("crushmetal");
    public static final Holder<SoundEvent> CRUSH_WOOD = sound("crushwood");
    public static final Holder<SoundEvent> DARKNESS = sound("darkness");
    public static final Holder<SoundEvent> DARKNESS_MAX = sound("darkness_max");
    public static final Holder<SoundEvent> DUNKSANDJUDGEMENT = sound("dunksandjudgement");
    public static final Holder<SoundEvent> GHASTHERTHEME = sound("ghasthertheme");
    public static final Holder<SoundEvent> GIANTMAGMAGOLEMTHEME = sound("giantmagmagolemtheme");
    public static final Holder<SoundEvent> GOLEM_SMASH = sound("golemsmash");
    public static final Holder<SoundEvent> GOLEM_SPECIAL = sound("golemspecial");
    public static final Holder<SoundEvent> HERES_JOHNNY = sound("heresjohnny");
    public static final Holder<SoundEvent> HERO_BIRTH = sound("herobirth");
    public static final Holder<SoundEvent> HORN_DRAGON = sound("horndragon");
    public static final Holder<SoundEvent> HORN_MORALLITY = sound("hornmorallity");
    public static final Holder<SoundEvent> JZAHARSHOUT = sound("jzaharshout");
    public static final Holder<SoundEvent> JZAHARTHEME = sound("jzahartheme");
    public static final Holder<SoundEvent> LIGHTNING_SHOT = sound("lightningshot");
    public static final Holder<SoundEvent> MAGIC_MISSILE_FIRE = sound("magicmissilefire");
    public static final Holder<SoundEvent> MEGALOVANIA = sound("megalovania");
    public static final Holder<SoundEvent> NYEHHEHHEH = sound("nyehhehheh");
    public static final Holder<SoundEvent> PEGUNFIRE = sound("pegunfire");
    public static final Holder<SoundEvent> PEGUNJAM = sound("pegunjam");
    public static final Holder<SoundEvent> PIERCE_FLESH = sound("pierceflesh");
    public static final Holder<SoundEvent> PIERCE_METAL = sound("piercemetal");
    public static final Holder<SoundEvent> PIERCE_WOOD = sound("piercewood");
    public static final Holder<SoundEvent> PIGMAN_SPECIAL = sound("pigmanspecial");
    public static final Holder<SoundEvent> PIG_SPECIAL = sound("pigspecial");
    public static final Holder<SoundEvent> PORTAL_AMBIENT = sound("portalambient");
    public static final Holder<SoundEvent> PORTAL_CREATION = sound("portalcreation");
    public static final Holder<SoundEvent> PORTAL_EXIST = sound("portalexist");
    public static final Holder<SoundEvent> SANS = sound("sans");
    public static final Holder<SoundEvent> SEPTETTEFORTHEDEADPRINCESS = sound("septetteforthedeadprincess");
    public static final Holder<SoundEvent> SKELETON_SPECIAL = sound("skeletonspecial");
    public static final Holder<SoundEvent> SLASHFLESH = sound("slashflesh");
    public static final Holder<SoundEvent> SLICE_FLESH = sound("sliceflesh");
    public static final Holder<SoundEvent> SLICE_METAL = sound("slicemetal");
    public static final Holder<SoundEvent> SLICE_WOOD = sound("slicewood");
    public static final Holder<SoundEvent> SOVNGARDE = sound("sovngarde");
    public static final Holder<SoundEvent> SPAWN_MOB = sound("spawnmob");
    public static final Holder<SoundEvent> TERRARIATHETWINS = sound("terrariathetwins");
    public static final Holder<SoundEvent> TSTMPWYF_SANS = sound("tstmpwyfsans");
    public static final Holder<SoundEvent> UNOWENWASHER = sound("unowenwasher");
    public static final Holder<SoundEvent> WITCH_SPECIAL = sound("witchspecial");
    public static final Holder<SoundEvent> WITHERSTORMTHEMEINITIAL = sound("witherstormthemeinitial");
    public static final Holder<SoundEvent> WITHERTHEME = sound("withertheme");
    public static final Holder<SoundEvent> WITHER_SPECIAL = sound("witherspecial");
    public static final Holder<SoundEvent> WITHER_STORM_AMBIENT = sound("witherstormambient");
    public static final Holder<SoundEvent> WITHER_STORM_DEATH = sound("witherstormdeath");
    public static final Holder<SoundEvent> WITHER_STORM_FALL = sound("witherstormfall");
    public static final Holder<SoundEvent> WITHER_STORM_FINISH = sound("witherstormfinish");
    public static final Holder<SoundEvent> WITHER_STORM_FIRST_ROAR = sound("witherstormfirstroar");
    public static final Holder<SoundEvent> WITHER_STORM_HURT = sound("witherstormhurt");
    public static final Holder<SoundEvent> WITHER_STORM_HURT_COMMAND_BLOCK = sound("witherstormhurtcommandblock");
    public static final Holder<SoundEvent> WITHER_STORM_ROAR = sound("witherstormroar");
    public static final Holder<SoundEvent> WITHER_STORM_TENTACLE_WHACK = sound("witherstormtentaclewhack");
    public static final Holder<SoundEvent> WITHER_STORM_THEME = sound("witherstormtheme");
    public static final Holder<SoundEvent> WITHER_STORM_THEME2 = sound("witherstormtheme2");
    public static final Holder<SoundEvent> WITHER_STORM_THEME3 = sound("witherstormtheme3");
    public static final Holder<SoundEvent> ZOMBIE_SPECIAL = sound("zombiespecial");

    private EngenderSounds() {}

    private static Holder<SoundEvent> sound(String path) {
        return REGISTRY.register(path, SoundEvent::createVariableRangeEvent);
    }
}
