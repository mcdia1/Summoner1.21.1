package io.github.mcdia1.engender.entity.effect;

import io.github.mcdia1.engender.EngenderMod;
import io.github.mcdia1.engender.config.EngenderConfig;
import io.github.mcdia1.engender.item.ManaCollector;
import io.github.mcdia1.engender.registry.EngenderProjectiles;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.AgeableMob;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.ExperienceOrb;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.MoverType;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.ItemSupplier;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.GameRules;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.living.LivingDropsEvent;

@EventBusSubscriber(modid = EngenderMod.MOD_ID)
public final class ManaOrb extends Entity implements ManaCollector.Orb, ItemSupplier {
    private static final EntityDataAccessor<Integer> VALUE = SynchedEntityData.defineId(ManaOrb.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Boolean> ENTROPY = SynchedEntityData.defineId(ManaOrb.class, EntityDataSerializers.BOOLEAN);
    private Player player;
    private ItemStack magnet = ItemStack.EMPTY;
    private int age;

    public ManaOrb(EntityType<? extends ManaOrb> type, Level level) {
        super(type, level);
        setNoGravity(true);
    }

    public static boolean spawn(ServerLevel world, Vec3 at, int value, boolean entropy) {
        if (value <= 0) return false;
        ManaOrb orb = new ManaOrb(EngenderProjectiles.ORB.get(), world);
        orb.setPos(at);
        orb.entityData.set(VALUE, value);
        orb.entityData.set(ENTROPY, entropy);
        orb.setDeltaMovement(world.random.nextDouble() * .2 - .1, world.random.nextDouble() * .2,
                world.random.nextDouble() * .2 - .1);
        return world.addFreshEntity(orb);
    }

    @SubscribeEvent(priority = EventPriority.LOWEST)
    public static void onDrops(LivingDropsEvent event) {
        LivingEntity victim = event.getEntity();
        Entity attacker = event.getSource().getEntity();
        if (!(victim.level() instanceof ServerLevel world) || attacker == null || victim.isAlliedTo(attacker)
                || !world.getGameRules().getBoolean(GameRules.RULE_DOMOBLOOT)
                || !EngenderConfig.MANA.get() || world.getNearestPlayer(victim, EngenderConfig.MANA_RANGE.get()) == null) return;
        float health = victim.getMaxHealth();
        split(world, victim.getEyePosition(), (int)(victim instanceof AgeableMob ? health * .25F : health), false);
        if (health >= 100) split(world, victim.getEyePosition(), (int)(health * .1F), true);
    }

    private static void split(ServerLevel world, Vec3 at, int amount, boolean entropy) {
        while (amount > 0) {
            int portion = ExperienceOrb.getExperienceValue(amount);
            spawn(world, at, portion, entropy);
            amount -= portion;
        }
    }

    @Override protected void defineSynchedData(SynchedEntityData.Builder builder) {
        builder.define(VALUE, 0);
        builder.define(ENTROPY, false);
    }

    @Override public boolean isAttackable() { return false; }
    @Override public ItemStack getItem() { return new ItemStack(entropy() ? Items.FIRE_CHARGE : Items.HEART_OF_THE_SEA); }
    public int amount() { return entityData.get(VALUE); }
    @Override public boolean entropy() { return entityData.get(ENTROPY); }
    @Override public void attract(Player player, ItemStack stack) {
        this.player = player;
        magnet = stack;
    }

    private boolean bound() {
        if (player == null || player.level() != level() || player.isRemoved() || player.isSpectator() || !player.isAlive()
                || distanceToSqr(player) > 576 || !(magnet.getItem() instanceof ManaCollector collector)
                || collector.balance(magnet, entropy()) >= collector.capacity(magnet, entropy())) return false;
        for (int i = 0; i < player.getInventory().getContainerSize(); ++i) {
            if (player.getInventory().getItem(i) == magnet) return true;
        }
        return false;
    }

    @Override public void tick() {
        super.tick();
        if (level().isClientSide()) {
            if (tickCount % 5 == 0) level().addParticle(entropy() ? ParticleTypes.FLAME : ParticleTypes.ENCHANTED_HIT,
                    getX(), getY() + .125, getZ(), 0, 0, 0);
        } else {
            if (++age >= 6000 || entityData.get(VALUE) < 1) {
                discard();
                return;
            }
            if (!bound()) attract(null, ItemStack.EMPTY);
            else if (age > 20 && distanceToSqr(player) <= 256) {
                Vec3 delta = player.getEyePosition().subtract(position());
                double factor = 1 - delta.length() / 24;
                if (factor > 0) setDeltaMovement(getDeltaMovement().add(delta.normalize().scale(factor * factor * .1)));
            }
            if (age == 40) setDeltaMovement(Vec3.ZERO);
        }
        move(MoverType.SELF, getDeltaMovement());
        setDeltaMovement(getDeltaMovement().multiply(.95, onGround() ? -.9 : .95, .95));
    }

    @Override public void playerTouch(Player touching) {
        if (level().isClientSide() || isRemoved() || player != touching || !bound()) return;
        int value = entityData.get(VALUE);
        int accepted = ManaCollector.deposit(touching, magnet, entropy(), value);
        if (accepted > 0) {
            playSound(SoundEvents.EXPERIENCE_ORB_PICKUP, .2F, entropy() ? .6F : 1.2F);
            if (accepted == value) discard();
            else entityData.set(VALUE, value - accepted);
        }
        attract(null, ItemStack.EMPTY);
    }

    @Override protected void addAdditionalSaveData(CompoundTag tag) {
        tag.putInt("Age", age);
        tag.putInt("Value", entityData.get(VALUE));
        tag.putBoolean("Entropy", entropy());
    }

    @Override protected void readAdditionalSaveData(CompoundTag tag) {
        age = Math.clamp(tag.getInt("Age"), 0, 6000);
        entityData.set(VALUE, Math.max(0, tag.getInt("Value")));
        entityData.set(ENTROPY, tag.getBoolean("Entropy"));
        attract(null, ItemStack.EMPTY);
    }
}
