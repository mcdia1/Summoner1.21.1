package io.github.mcdia1.engender.entity.effect;

import io.github.mcdia1.engender.entity.base.EntityFriendlyCreature;
import io.github.mcdia1.engender.registry.EngenderProjectiles;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.tags.EntityTypeTags;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityDimensions;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Pose;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.ItemUtils;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.common.Tags;

/** Radius, particles and ownership are independent of the vanilla dragon fight. */
public final class FriendlyCloud extends Entity {
    public enum Kind { POTION, POISON, SMOKE, BREATH }
    private static final EntityDataAccessor<Float> RADIUS = SynchedEntityData.defineId(FriendlyCloud.class, EntityDataSerializers.FLOAT);
    private static final EntityDataAccessor<Integer> STYLE = SynchedEntityData.defineId(FriendlyCloud.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Boolean> WAITING = SynchedEntityData.defineId(FriendlyCloud.class, EntityDataSerializers.BOOLEAN);
    private final List<MobEffectInstance> effects = new ArrayList<>();
    private UUID owner;
    private int age, duration = 600, wait;
    private float change, onUse;

    public FriendlyCloud(EntityType<? extends FriendlyCloud> type, Level level) {
        super(type, level);
        noPhysics = true;
    }

    public static FriendlyCloud spawn(ServerLevel world, EntityFriendlyCreature owner, Vec3 pos,
            Kind kind, float radius, int duration, float change, MobEffectInstance... effects) {
        FriendlyCloud cloud = new FriendlyCloud(EngenderProjectiles.CLOUD.get(), world);
        cloud.owner = owner.getUUID();
        cloud.setPos(pos);
        cloud.duration = duration;
        cloud.change = change;
        cloud.entityData.set(STYLE, kind.ordinal());
        cloud.entityData.set(RADIUS, radius);
        if (kind == Kind.POTION) {
            cloud.wait = 10;
            cloud.onUse = -.5F;
            cloud.entityData.set(WAITING, true);
        }
        for (MobEffectInstance effect : effects) cloud.effects.add(new MobEffectInstance(effect));
        world.addFreshEntity(cloud);
        return cloud;
    }

    public boolean belongsTo(EntityFriendlyCreature mob) { return mob.getUUID().equals(owner); }

    @Override protected void defineSynchedData(SynchedEntityData.Builder builder) {
        builder.define(RADIUS, 3F);
        builder.define(STYLE, 0);
        builder.define(WAITING, false);
    }

    @Override public boolean isAttackable() { return false; }
    @Override public boolean isPickable() { return !isRemoved(); }
    @Override public EntityDimensions getDimensions(Pose pose) {
        return EntityDimensions.fixed(Math.max(.1F, entityData.get(RADIUS) * 2), .5F);
    }
    @Override public void onSyncedDataUpdated(EntityDataAccessor<?> key) {
        super.onSyncedDataUpdated(key);
        if (key.equals(RADIUS)) refreshDimensions();
    }

    @Override public InteractionResult interact(Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        if (!stack.is(Items.GLASS_BOTTLE) || isRemoved() || player.isSpectator()) return InteractionResult.PASS;
        if (!level().isClientSide()) {
            float radius = entityData.get(RADIUS) - .5F;
            if (radius < .5F) discard();
            else entityData.set(RADIUS, radius);
            player.setItemInHand(hand, ItemUtils.createFilledResult(stack, player, new ItemStack(Items.DRAGON_BREATH)));
            playSound(SoundEvents.BOTTLE_FILL_DRAGONBREATH, 1, 1);
        }
        return InteractionResult.sidedSuccess(level().isClientSide());
    }

    @Override public void tick() {
        super.tick();
        float radius = entityData.get(RADIUS);
        if (!(level() instanceof ServerLevel world)) {
            ParticleOptions particle = switch (Kind.values()[entityData.get(STYLE)]) {
                case SMOKE -> ParticleTypes.SMOKE;
                case BREATH -> ParticleTypes.DRAGON_BREATH;
                case POISON -> ParticleTypes.ITEM_SLIME;
                case POTION -> ParticleTypes.EFFECT;
            };
            if (entityData.get(WAITING)) radius = .5F;
            for (int i = 0; i < Math.min(128, Math.PI * radius * radius); i++) {
                double angle = random.nextDouble() * Math.PI * 2, r = Math.sqrt(random.nextDouble()) * radius;
                level().addParticle(particle, getX() + Math.cos(angle) * r, getY(), getZ() + Math.sin(angle) * r, 0, .03, 0);
            }
            return;
        }
        if (++age >= wait + duration || radius < .5F || owner == null) {
            discard();
            return;
        }
        if (!world.getBlockState(BlockPos.containing(getX(), getY() - .1, getZ())).isSolid()) {
            setPos(getX(), getY() - .2, getZ());
        }
        if (age < wait) return;
        entityData.set(WAITING, false);
        radius = Math.min(32, radius + change);
        if (radius < .5F) {
            discard();
            return;
        }
        entityData.set(RADIUS, radius);
        // The five-tick reapplication delay has already elapsed at each twenty-tick scan.
        if (age % 20 != 0 || !(world.getEntity(owner) instanceof EntityFriendlyCreature caster) || !caster.combatReady()) return;
        for (LivingEntity target : world.getEntitiesOfClass(LivingEntity.class, getBoundingBox().inflate(1))) {
            if (!target.isAlive() || target.isSpectator() || !target.isAffectedByPotions()
                    || target.getType().is(Tags.EntityTypes.BOSSES) || target == caster) continue;
            double dx = target.getX() - getX(), dz = target.getZ() - getZ();
            if (dx * dx + dz * dz > radius * radius) continue;
            boolean ally = caster.isAlliedTo(target);
            if (!ally && !caster.validTarget(target)) continue;
            boolean damage = false;
            for (MobEffectInstance effect : effects) {
                var type = effect.getEffect().value();
                if (type.isInstantenous()) {
                    if (!ally) damage = true;
                    else if (effect.is(MobEffects.HEAL) && !target.getType().is(EntityTypeTags.UNDEAD)
                            || effect.is(MobEffects.HARM) && target.getType().is(EntityTypeTags.UNDEAD)) {
                        type.applyInstantenousEffect(this, caster, target, effect.getAmplifier(), .5);
                    }
                } else if (type.isBeneficial() == ally && target.canBeAffected(effect)) {
                    target.addEffect(new MobEffectInstance(effect), caster);
                } else if (!ally) damage = true;
            }
            if (damage) target.hurt(damageSources().indirectMagic(this, caster), 8);
            if (onUse != 0) {
                radius += onUse;
                if (radius < .5F) {
                    discard();
                    return;
                }
                entityData.set(RADIUS, radius);
            }
        }
    }

    @Override protected void addAdditionalSaveData(CompoundTag tag) {
        if (owner != null) tag.putUUID("OwnerUUID", owner);
        tag.putInt("Age", age);
        tag.putInt("Duration", duration);
        tag.putInt("WaitTime", wait);
        tag.putInt("Style", entityData.get(STYLE));
        tag.putFloat("Radius", entityData.get(RADIUS));
        tag.putFloat("RadiusPerTick", change);
        tag.putFloat("RadiusOnUse", onUse);
        ListTag list = new ListTag();
        for (MobEffectInstance effect : effects) list.add(effect.save());
        tag.put("Effects", list);
    }

    @Override protected void readAdditionalSaveData(CompoundTag tag) {
        owner = tag.hasUUID("OwnerUUID") ? tag.getUUID("OwnerUUID") : null;
        age = Math.max(0, tag.getInt("Age"));
        duration = Math.clamp(tag.getInt("Duration"), 0, 12000);
        wait = Math.clamp(tag.getInt("WaitTime"), 0, 12000);
        entityData.set(WAITING, age < wait);
        entityData.set(STYLE, Math.clamp(tag.getInt("Style"), 0, Kind.values().length - 1));
        entityData.set(RADIUS, Math.clamp(tag.getFloat("Radius"), 0, 32));
        change = tag.getFloat("RadiusPerTick");
        onUse = tag.getFloat("RadiusOnUse");
        effects.clear();
        ListTag list = tag.getList("Effects", Tag.TAG_COMPOUND);
        for (int i = 0; i < list.size(); ++i) {
            MobEffectInstance effect = MobEffectInstance.load(list.getCompound(i));
            if (effect != null) effects.add(effect);
        }
    }
}
