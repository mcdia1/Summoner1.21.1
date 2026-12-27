package io.github.mcdia1.engender.entity.base;

import javax.annotation.Nullable;
import net.minecraft.core.Holder;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.storage.loot.LootTable;

/** Variant and animation state for species sharing the ground mob ownership and damage rules. */
public abstract class FriendlySpecies extends EntityFriendlyCreature {
    private static final EntityDataAccessor<Integer> VARIANT =
            SynchedEntityData.defineId(FriendlySpecies.class, EntityDataSerializers.INT);
    protected static final EntityDataAccessor<Integer> ACTION =
            SynchedEntityData.defineId(FriendlySpecies.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Integer> FOCUS =
            SynchedEntityData.defineId(FriendlySpecies.class, EntityDataSerializers.INT);

    protected FriendlySpecies(EntityType<? extends FriendlySpecies> type, Level level) {
        super(type, level);
    }

    // Until the original resources are available, use the same vanilla family as the model.
    private EntityType<?> vanillaFamily() {
        return switch (BuiltInRegistries.ENTITY_TYPE.getKey(getType()).getPath()) {
            case "rabbithelpful" -> EntityType.RABBIT;
            case "villagerhelpful" -> EntityType.VILLAGER;
            case "silverfishhelpful" -> EntityType.SILVERFISH;
            case "endermitehelpful" -> EntityType.ENDERMITE;
            case "wolfhelpful" -> EntityType.WOLF;
            case "spiderhelpful", "creederhelpful", "icespiderhelpful", "prisonspiderhelpful" -> EntityType.SPIDER;
            case "zombiehelpful" -> EntityType.ZOMBIE;
            case "polarbearhelpful" -> EntityType.POLAR_BEAR;
            case "llamahelpful" -> EntityType.LLAMA;
            case "snowmanhelpful" -> EntityType.SNOW_GOLEM;
            case "skeletonhelpful" -> EntityType.SKELETON;
            case "ozelothelpful" -> EntityType.OCELOT;
            case "creeperhelpful" -> EntityType.CREEPER;
            case "slimehelpful", "prisonslimehelpful" -> EntityType.SLIME;
            case "lavaslimehelpful" -> EntityType.MAGMA_CUBE;
            case "squidhelpful" -> EntityType.SQUID;
            case "guardianhelpful" -> EntityType.GUARDIAN;
            case "elderguardianhelpful" -> EntityType.ELDER_GUARDIAN;
            case "bathelpful" -> EntityType.BAT;
            case "parrothelpful" -> EntityType.PARROT;
            case "vexhelpful" -> EntityType.VEX;
            case "blazehelpful" -> EntityType.BLAZE;
            case "ghasthelpful", "ghastherhelpful" -> EntityType.GHAST;
            case "cavespiderhelpful" -> EntityType.CAVE_SPIDER;
            case "endermanhelpful", "icyendercreeperhelpful" -> EntityType.ENDERMAN;
            case "pigzombiehelpful" -> EntityType.ZOMBIFIED_PIGLIN;
            case "shulkerhelpful" -> EntityType.SHULKER;
            case "vindicatorhelpful" -> EntityType.VINDICATOR;
            case "witchhelpful" -> EntityType.WITCH;
            case "abomniablesnowmanhelpful", "icegolemhelpful", "villagergolemhelpful", "magmagolemhelpful", "prisongolemhelpful" -> EntityType.IRON_GOLEM;
            case "eversourcehelpful" -> EntityType.CHICKEN;
            case "witherbosshelpful" -> EntityType.WITHER;
            case "enderdragonhelpful" -> EntityType.ENDER_DRAGON;
            case "evokerhelpful" -> EntityType.EVOKER;
            case "gianthelpful" -> EntityType.GIANT;
            case "illusionerhelpful" -> EntityType.ILLUSIONER;
            default -> getType();
        };
    }

    @Override
    protected ResourceKey<LootTable> getDefaultLootTable() {
        return vanillaFamily().getDefaultLootTable();
    }

    @Nullable
    private SoundEvent sound(String event, @Nullable SoundEvent fallback) {
        String family = BuiltInRegistries.ENTITY_TYPE.getKey(vanillaFamily()).getPath();
        return BuiltInRegistries.SOUND_EVENT.getOptional(ResourceLocation.withDefaultNamespace(
                "entity." + family + "." + event)).orElse(fallback);
    }

    @Override protected SoundEvent getAmbientSound() { return sound("ambient", super.getAmbientSound()); }
    @Override protected SoundEvent getHurtSound(DamageSource source) { return sound("hurt", super.getHurtSound(source)); }
    @Override protected SoundEvent getDeathSound() { return sound("death", super.getDeathSound()); }

    public static AttributeSupplier.Builder attributes(double health, double speed, double attack,
                                                        double armor, double resistance) {
        return friendlyAttributes().add(Attributes.MAX_HEALTH, health).add(Attributes.MOVEMENT_SPEED, speed)
                .add(Attributes.ATTACK_DAMAGE, attack).add(Attributes.ARMOR, armor)
                .add(Attributes.KNOCKBACK_RESISTANCE, resistance);
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        super.defineSynchedData(builder);
        builder.define(VARIANT, 0);
        builder.define(ACTION, 0);
        builder.define(FOCUS, -1);
    }

    @Override
    public void onSyncedDataUpdated(EntityDataAccessor<?> key) {
        super.onSyncedDataUpdated(key);
        if (key == VARIANT && level().isClientSide()) refreshDimensions();
    }

    public final int variant() { return entityData.get(VARIANT); }
    public final int action() { return entityData.get(ACTION); }
    public final int focusId() { return entityData.get(FOCUS); }

    protected final void variant(int value) { entityData.set(VARIANT, value); }
    protected final void action(int value) { entityData.set(ACTION, value); }
    protected final void focus(@Nullable LivingEntity entity) { entityData.set(FOCUS, entity == null ? -1 : entity.getId()); }

    @Nullable
    protected final LivingEntity enemy() {
        LivingEntity target = getTarget();
        return combatReady() && validTarget(target) ? target : null;
    }

    public float modelScale() { return 1; }

    public final void launch(net.minecraft.world.entity.projectile.Projectile shot, LivingEntity target,
                             double aimY, double arc, float speed, float inaccuracy) {
        if (level().isClientSide() || !validTarget(target) || !combatReady()) return;
        shot.setOwner(this);
        double x = target.getX() - getX(), z = target.getZ() - getZ();
        shot.shoot(x, aimY - shot.getY() + Math.hypot(x, z) * arc, z, speed, inaccuracy);
        level().addFreshEntity(shot);
    }

    protected final void scaledEffect(LivingEntity victim, Holder<MobEffect> effect, int seconds, int power) {
        int difficulty = level().getDifficulty().getId();
        if (difficulty == 0 || !validTarget(victim)) return;
        int factor = difficulty == 3 ? 5 : difficulty;
        victim.addEffect(new MobEffectInstance(effect, seconds * factor * 20, power - 1 + difficulty));
    }

    protected final void freezeHorizontal() {
        getNavigation().stop();
        setDeltaMovement(0, getDeltaMovement().y, 0);
    }

    protected final java.util.List<LivingEntity> enemies(double radius) {
        return level().getEntitiesOfClass(LivingEntity.class, getBoundingBox().inflate(radius), this::validTarget);
    }

    protected final boolean addAlly(ServerLevel world, EntityFriendlyCreature ally) {
        if (!isWild() && getOwnerUUID() == null) return false;
        ally.setOwnerId(getOwnerUUID());
        return world.addFreshEntity(ally);
    }
}
