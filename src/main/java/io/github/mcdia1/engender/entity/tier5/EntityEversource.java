package io.github.mcdia1.engender.entity.tier5;

import io.github.mcdia1.engender.EngenderMod;
import io.github.mcdia1.engender.entity.ai.FollowLeaderGoal;
import io.github.mcdia1.engender.entity.base.FriendlyMount;
import io.github.mcdia1.engender.entity.tier3.EntityZombie;
import io.github.mcdia1.engender.registry.EngenderSounds;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.FloatGoal;
import net.minecraft.world.entity.ai.goal.RandomLookAroundGoal;
import net.minecraft.world.entity.ai.goal.RandomStrollGoal;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.Level;

public final class EntityEversource extends FriendlyMount {
    public EntityEversource(EntityType<? extends EntityEversource> type, Level level) {
        super(type, level);
        xpReward = 20;
        getAttribute(Attributes.ARMOR_TOUGHNESS).setBaseValue(10);
    }

    @Override
    protected void registerGoals() {
        super.registerGoals();
        goalSelector.addGoal(0, new FloatGoal(this));
        goalSelector.addGoal(1, new FollowLeaderGoal(this, 1.0, 16F, 8F));
        goalSelector.addGoal(5, new RandomStrollGoal(this, 0.5, 80));
        goalSelector.addGoal(7, new RandomLookAroundGoal(this));
    }

    private static final String[] OUTPUTS = {
        "chicken", "bat", "cow", "mooshroom", "pig", "rabbit", "sheep", "ozelot", "squid", "llama",
        "villager", "snowman", "silverfish", "endermite", "wolf", "spider", "zombie", "skeleton",
        "polarbear", "slime", "magmacube", "vex", "spiderjockey", "chickenjockey", "blaze", "enderman",
        "cavespider", "pigzombie", "guardian", "ghast", "husk", "shulker", "stray", "witch", "vindicator",
        "witherskeleton", "killerbunny", "elderguardian", "skeletontrap", "evoker", "giant", "irongolem"
    };
    private int eggTime = 200 + random.nextInt(600);
    private int pending = -1;

    @Override protected double jumpStrength() { return getFittness(); }

    @Override protected int getBaseExperienceReward() {
        return action() == 1 ? 10 : super.getBaseExperienceReward();
    }

    @Override public boolean causeFallDamage(float distance, float multiplier, DamageSource source) { return false; }

    @Override
    public void aiStep() {
        super.aiStep();
        if (!isAlive()) return;
        if (!onGround() && getDeltaMovement().y < 0) setDeltaMovement(getDeltaMovement().multiply(1, .6, 1));
        if (level().isClientSide()) return;
        LivingEntity target = enemy();
        if (target != null && distanceToSqr(target) < getBbWidth() * getBbWidth() + target.getBbWidth() * target.getBbWidth() + 9) {
            doHurtTarget(target);
        }
        if (getFirstPassenger() instanceof EntityZombie rider && validTarget(rider.getTarget())) {
            getNavigation().moveTo(rider.getTarget(), 1);
        }
        if (isBaby() || action() != 0 || --eggTime > 0) return;
        if (pending < 0) pending = random.nextInt(OUTPUTS.length);
        ResourceLocation id = ResourceLocation.fromNamespaceAndPath(EngenderMod.MOD_ID, OUTPUTS[pending]);
        Item item = BuiltInRegistries.ITEM.getOptional(id).orElse(null);
        if (item == null || spawnAtLocation(item) == null) {
            eggTime = 20;
            return;
        }
        pending = -1;
        eggTime = isHero() ? 100 + random.nextInt(100) : 200 + random.nextInt(600);
        playSound(SoundEvents.CHICKEN_EGG, 1, 1);
        playSound(EngenderSounds.SPAWN_MOB.value(), 1, 1);
    }

    @Override
    public void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        tag.putInt("EggLayTime", eggTime);
        tag.putInt("PendingOutput", pending);
        tag.putBoolean("IsChickenJockey", action() == 1);
    }

    @Override
    public void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        if (tag.contains("EggLayTime")) eggTime = Math.max(0, tag.getInt("EggLayTime"));
        pending = tag.contains("PendingOutput") ? tag.getInt("PendingOutput") : -1;
        if (pending < -1 || pending >= OUTPUTS.length) pending = -1;
        action(tag.getBoolean("IsChickenJockey") ? 1 : 0);
    }
}
