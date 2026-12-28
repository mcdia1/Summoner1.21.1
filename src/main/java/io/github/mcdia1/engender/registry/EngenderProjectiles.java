package io.github.mcdia1.engender.registry;

import io.github.mcdia1.engender.EngenderMod;
import io.github.mcdia1.engender.entity.cameos.darkness.EntityDarkProjectile;
import io.github.mcdia1.engender.entity.effect.EffectRay;
import io.github.mcdia1.engender.entity.effect.FriendlyCloud;
import io.github.mcdia1.engender.entity.effect.ManaOrb;
import io.github.mcdia1.engender.entity.projectile.ChaosBolt;
import io.github.mcdia1.engender.entity.projectile.FriendlyArrow;
import io.github.mcdia1.engender.entity.projectile.GuidedShot;
import io.github.mcdia1.engender.entity.projectile.HarmfulSnowball;
import io.github.mcdia1.engender.entity.projectile.StormSkull;
import io.github.mcdia1.engender.entity.tier6.GuardianShieldCrystal;
import java.util.function.Supplier;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;

public final class EngenderProjectiles {
    public static Supplier<EntityType<GuardianShieldCrystal>> GUARDIAN_CRYSTAL;
    public static Supplier<EntityType<ChaosBolt>> CHAOS_BOLT;
    public static Supplier<EntityType<GuidedShot>> MISSILE;
    public static Supplier<EntityType<StormSkull>> SKULL;
    public static Supplier<EntityType<HarmfulSnowball>> SNOWBALL;
    public static Supplier<EntityType<FriendlyArrow>> ARROW;
    public static Supplier<EntityType<GuidedShot>> FANGS;

    public static Supplier<EntityType<EffectRay>> LIGHTNING, FROST, DISINTEGRATE;
    public static Supplier<EntityType<FriendlyCloud>> CLOUD;
    public static Supplier<EntityType<ManaOrb>> ORB;

    private EngenderProjectiles() {}

    private static <T extends Entity> Supplier<EntityType<T>> shot(String path, EntityType.EntityFactory<T> factory,
                                                                      float size, int chunks) {
        return EngenderRegistries.ENTITIES.register(path, () -> EntityType.Builder.of(factory, MobCategory.MISC)
                .sized(size, size).clientTrackingRange(chunks).updateInterval(1)
                .setShouldReceiveVelocityUpdates(true).build(EngenderMod.MOD_ID + ":" + path));
    }

    public static Supplier<EntityType<EntityDarkProjectile>> DARK_BALL;

    static void register() {
        GUARDIAN_CRYSTAL = EngenderRegistries.ENTITIES.register("guardian_shield_crystal", () ->
                EntityType.Builder.of(GuardianShieldCrystal::new, MobCategory.MISC).sized(2, 2).noSave().noSummon()
                        .fireImmune().clientTrackingRange(16).updateInterval(1)
                        .build(EngenderMod.MOD_ID + ":guardian_shield_crystal"));
        CHAOS_BOLT = EngenderRegistries.ENTITIES.register("chaos_bolt", () ->
                EntityType.Builder.of(ChaosBolt::new, MobCategory.MISC).sized(.6F, .6F).noSave().noSummon()
                        .clientTrackingRange(8).updateInterval(1).build(EngenderMod.MOD_ID + ":chaos_bolt"));
        DARK_BALL = shot("darkball", EntityDarkProjectile::new, 2, 128);
        LIGHTNING = shot("portallightning", EffectRay::new, .25F, 16);
        FROST = shot("frostray", EffectRay::new, .25F, 4);
        DISINTEGRATE = shot("disintigrationray", EffectRay::new, .25F, 4);
        CLOUD = shot("areaeffectcloudother", FriendlyCloud::new, .5F, 4);
        ORB = shot("manaorb", ManaOrb::new, .25F, 4);
        MISSILE = shot("magicmissile", GuidedShot::new, .25F, 16);
        SKULL = shot("witherstormskull", StormSkull::new, 1, 128);
        SNOWBALL = shot("snowballharmful", HarmfulSnowball::new, .25F, 16);
        ARROW = shot("tippedarrowother", FriendlyArrow::new, .5F, 16);
        FANGS = shot("invisiblefangsprojectile", GuidedShot::new, .25F, 32);
    }
}
