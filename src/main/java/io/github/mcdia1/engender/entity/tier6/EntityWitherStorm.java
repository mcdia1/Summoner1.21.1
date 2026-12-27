package io.github.mcdia1.engender.entity.tier6;

import io.github.mcdia1.engender.compat.LegacyUuid;
import io.github.mcdia1.engender.music.BossTheme;
import io.github.mcdia1.engender.registry.EngenderItems;
import io.github.mcdia1.engender.registry.EngenderSounds;
import io.github.mcdia1.engender.registry.FriendlyEntities;
import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageTypes;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntityDimensions;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Pose;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.item.FallingBlockEntity;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.GameRules;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.neoforge.event.EventHooks;

public final class EntityWitherStorm extends StormBoss {
    public enum Phase { DESTROYER, DEVOURER, THUNDER_STORM }
    static final int MIN_GROWTH = 12_500;
    private final StormFlight flight = new StormFlight();
    private final StormIntake intake = new StormIntake();
    final StormParts parts = new StormParts();
    private UUID sourceStorm;
    private int splitClock;
    private boolean announced;

    public EntityWitherStorm(EntityType<? extends EntityWitherStorm> type, Level world) {
        super(type, world, MIN_GROWTH, .8);
        noPhysics = true;
        noCulling = true;
        initialize(MIN_GROWTH, false);
    }

    public Phase phase() {
        return growth() > 250_000 ? Phase.THUNDER_STORM : growth() > 50_000 ? Phase.DEVOURER : Phase.DESTROYER;
    }

    public boolean severed() { return action() != 0; }
    @Override public void onSyncedDataUpdated(EntityDataAccessor<?> key) {
        super.onSyncedDataUpdated(key);
        if (level().isClientSide() && key == ACTION) refreshDimensions();
    }

    @Override protected int healthLimit() { return severed() ? 1000 : growth(); }
    @Override protected BossTheme music(Player listener) { return BossTheme.storm(growth()); }
    @Override public boolean fireImmune() { return true; }
    @Override public boolean isPushable() { return false; }
    @Override public void setGrowingAge(int age) { super.setGrowingAge(Math.max(0, age)); }
    @Override protected SoundEvent getAmbientSound() { return EngenderSounds.WITHER_STORM_AMBIENT.value(); }
    @Override protected SoundEvent getHurtSound(DamageSource source) {
        return (severed() ? EngenderSounds.WITHER_STORM_HURT : EngenderSounds.WITHER_STORM_HURT_COMMAND_BLOCK).value();
    }
    @Override protected SoundEvent getDeathSound() {
        return (severed() ? EngenderSounds.WITHER_STORM_HURT : EngenderSounds.WITHER_STORM_DEATH).value();
    }

    @Override protected EntityDimensions getDefaultDimensions(Pose pose) {
        EntityDimensions base = super.getDefaultDimensions(pose);
        return severed() ? base.scale(12F / 9, 12F / 32).withEyeHeight(base.eyeHeight()) : base;
    }

    void initialize(int size, boolean detached) {
        action(detached ? 1 : 0);
        setGrowth(size);
        setHealth(getMaxHealth());
        reserve = Math.max(0, healthLimit() - getMaxHealth());
        refreshDimensions();
    }

    private void setGrowth(long size) {
        variant(severed() ? MIN_GROWTH : Math.clamp(size, MIN_GROWTH, Integer.MAX_VALUE));
        xpReward = growth();
        getAttribute(Attributes.MAX_HEALTH).setBaseValue(healthLimit());
        getAttribute(Attributes.ARMOR).setBaseValue(severed() ? 20 : 24);
        getAttribute(Attributes.ARMOR_TOUGHNESS).setBaseValue(severed() ? 10 : 20);
        reserve = Math.min(reserve, Math.max(0, healthLimit() - getMaxHealth()));
    }

    public void dislodgeObsidian() {
        if (level().isClientSide() || !isAlive()) return;
        setDeltaMovement(getDeltaMovement().multiply(1, 0, 1).add(0, -.1, 0));
        setGrowth(growth() - 2);
        invulnerableTime = 0;
    }

    public String intakeStats() { return intake.toString(); }

    void consume(int size, int health) {
        if (!isAlive()) return;
        if (!severed()) setGrowth((long) growth() + size);
        heal(health);
    }

    @Override public void onRemovedFromLevel() {
        intake.clear();
        parts.clear();
        bar.removeAllPlayers();
        super.onRemovedFromLevel();
    }

    private void split(ServerLevel world) {
        if (severed() || !isAlive() || growth() < 50_000 || !isWild() && getOwnerUUID() == null) return;
        EntityWitherStorm child = FriendlyEntities.STORM.get().create(world);
        if (child == null) return;
        child.moveTo(position(), getYRot(), getXRot());
        child.initialize(MIN_GROWTH, true);
        child.sourceStorm = getUUID();
        child.setNoAi(isNoAi());
        child.setDeltaMovement(random.nextDouble() - .5, 0, random.nextDouble() - .5);
        if (addAlly(world, child)) setGrowth(growth() - MIN_GROWTH);
    }

    @Override public boolean hurt(DamageSource source, float amount) {
        if (source.is(DamageTypeTags.BYPASSES_INVULNERABILITY)) return super.hurt(source, amount);
        if (phase() == Phase.THUNDER_STORM && amount < 20 || source.is(DamageTypeTags.IS_PROJECTILE)
                || source.is(DamageTypeTags.IS_FIRE) || source.is(DamageTypes.MAGIC) || source.is(DamageTypes.INDIRECT_MAGIC)
                || source.is(DamageTypes.IN_WALL) || source.is(DamageTypes.DROWN) || source.is(DamageTypes.FALL)) return false;
        boolean blast = source.is(DamageTypeTags.IS_EXPLOSION);
        if ("chaosImplosion".equals(source.getMsgId())) amount *= .2F;
        if (blast) amount *= 5;
        boolean taken = super.hurt(source, amount);
        if (taken && blast && amount > 5000 && level() instanceof ServerLevel world) split(world);
        return taken;
    }

    @Override protected boolean randomFlightAllowed() { return false; }

    @Override public void aiStep() {
        super.aiStep();
        if (!(level() instanceof ServerLevel world) || !isAlive()) return;
        if (!announced) {
            announced = true;
            playSound(EngenderSounds.WITHER_STORM_FINISH.value(), 10, 1);
        }
        if (++splitClock >= 1000) {
            splitClock = 0;
            if (growth() >= 300_000) split(world);
        }
        if (growth() >= 250_000 && world.dimension() == Level.OVERWORLD && tickCount % 100 == 1)
            world.setWeatherParameters(0, 200, true, true);
        heal(severed() ? 1 : 2);
        Player owner = getOwner();
        if (combatReady() && owner != null && owner.position().subtract(position()).horizontalDistanceSqr() >= 48400) {
            intake.clear();
            teleportTo(owner.getX(), getY(), owner.getZ());
            flight.resetSurface();
        }
        if (!combatReady() || severed()) intake.clear();
        else intake.tick(world, this);
        if (!isAlive()) return;
        parts.tick(world, this, 0);
        if (!combatReady()) {
            focus(null);
            return;
        }
        if (owner != null) owner.removeEffect(MobEffects.WITHER);
        LivingEntity target = enemy();
        focus(target);
        if (!isPassenger() && !isVehicle()) {
            getNavigation().stop();
            flight.tick(world, this, target != null ? target : owner);
        }
    }

    @Override public void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        parts.save(tag);
        flight.save(tag);
        if (sourceStorm != null) tag.putUUID("SourceStorm", sourceStorm);
        tag.putBoolean("NoCommandBlock", severed());
        tag.putInt("SplitClock", splitClock);
        tag.putBoolean("Announced", announced);
    }

    @Override public void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        intake.clear();
        parts.load(tag);
        flight.load(tag);
        sourceStorm = LegacyUuid.read(tag, "SourceStorm");
        action(tag.getBoolean("NoCommandBlock") ? 1 : 0);
        if (!tag.contains("TotalEXP") && !tag.contains("Level")) startingLevel(300);
        setGrowth(tag.getInt("Growth"));
        restoreHealth(tag);
        splitClock = Math.clamp(tag.getInt("SplitClock"), 0, 999);
        announced = tag.getBoolean("Announced");
        refreshDimensions();
    }

    void breakPart(int index, DamageSource cause) {
        if (!isAlive()) return;
        int penalty = index < 3 ? 1000 : index < 8 ? 100 : 200;
        float fromReserve = Math.min(reserve, penalty);
        reserve -= fromReserve;
        setHealth(getHealth() - (penalty - fromReserve));
        if (getHealth() <= 0) die(cause);
    }

    @Override public void die(DamageSource source) {
        super.die(source);
        if (dead) {
            intake.clear();
            if (severed()) parts.clear();
            else parts.beginDeath();
        }
    }

    @Override protected int corpseDuration() { return severed() ? super.corpseDuration() : 300; }
    @Override protected int experienceTick() { return severed() ? super.experienceTick() : 300; }
    @Override protected int getBaseExperienceReward() { return growth(); }

    @Override protected void tickDeath() {
        if (!severed() && level() instanceof ServerLevel world) {
            int age = deathTime + 1;
            parts.tick(world, this, age);
            if (growth() > MIN_GROWTH && EventHooks.canEntityGrief(world, this)) {
                int count = growth() > 50000 ? 20 : 10;
                for (int i = 0; i < count && growth() > MIN_GROWTH; i++) {
                    BlockPos pos = blockPosition().above(i);
                    if (!world.hasChunkAt(pos) || world.isOutsideBuildHeight(pos) || !world.isEmptyBlock(pos)) continue;
                    BlockState obsidian = Blocks.OBSIDIAN.defaultBlockState();
                    if (!world.setBlockAndUpdate(pos, obsidian)) continue;
                    FallingBlockEntity block = FallingBlockEntity.fall(world, pos, obsidian);
                    block.setDeltaMovement(random.nextDouble() * 4 - 2, -random.nextDouble(), random.nextDouble() * 4 - 2);
                    block.setHurtsEntities(2, 40);
                    setGrowth(growth() - 3);
                }
            }
            if (age == 300) {
                parts.clear();
                if (shouldDropLoot() && world.getGameRules().getBoolean(GameRules.RULE_DOMOBLOOT)) {
                    ItemEntity star = spawnAtLocation(EngenderItems.get("withered_nether_star"));
                    if (star != null) star.setUnlimitedLifetime();
                    for (int i = 0; i < growth() / 10000; i++) spawnAtLocation(new ItemStack(Blocks.OBSIDIAN, 64));
                }
                for (EntityWitherStorm child : world.getEntitiesOfClass(EntityWitherStorm.class, getBoundingBox().inflate(256),
                        s -> s.severed() && getUUID().equals(s.sourceStorm))) child.discard();
            }
        }
        super.tickDeath();
    }
}
