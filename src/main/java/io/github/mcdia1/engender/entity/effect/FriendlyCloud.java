package io.github.mcdia1.engender.entity.effect;

import io.github.mcdia1.engender.compat.LegacyEffects;
import io.github.mcdia1.engender.compat.LegacyUuid;
import io.github.mcdia1.engender.entity.base.EntityFriendlyCreature;
import io.github.mcdia1.engender.registry.EngenderProjectiles;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ColorParticleOption;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.resources.ResourceLocation;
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
    private static final EntityDataAccessor<Integer> COLOR = SynchedEntityData.defineId(FriendlyCloud.class, EntityDataSerializers.INT);
    private final Map<UUID, Integer> nextApplication = new HashMap<>();
    private final ListTag unknownEffects = new ListTag();
    private CompoundTag legacy = new CompoundTag();
    private UUID owner;
    private int reapplicationDelay = 5, durationOnUse;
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

    public void setPotionColor(int color) {
        if (!level().isClientSide()) entityData.set(COLOR, color & 0xffffff);
    }

    public boolean belongsTo(EntityFriendlyCreature mob) { return mob.getUUID().equals(owner); }

    @Override protected void defineSynchedData(SynchedEntityData.Builder builder) {
        builder.define(RADIUS, 3F);
        builder.define(STYLE, 0);
        builder.define(WAITING, false);
        builder.define(COLOR, -1);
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
                case POTION -> entityData.get(COLOR) < 0 ? ParticleTypes.EFFECT
                        : ColorParticleOption.create(ParticleTypes.ENTITY_EFFECT, 0xff000000 | entityData.get(COLOR));
            };
            if (entityData.get(WAITING)) radius = .5F;
            for (int i = 0; i < Math.min(128, Math.PI * radius * radius); i++) {
                double angle = random.nextDouble() * Math.PI * 2, r = Math.sqrt(random.nextDouble()) * radius;
                level().addParticle(particle, getX() + Math.cos(angle) * r, getY(), getZ() + Math.sin(angle) * r, 0, .03, 0);
            }
            return;
        }
        if (age == Integer.MAX_VALUE || ++age >= (long) wait + duration || radius < .5F || owner == null) {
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
        if (age % 20 != 0 || effects.isEmpty()) return;
        nextApplication.values().removeIf(until -> until <= age);
        if (!(world.getEntity(owner) instanceof EntityFriendlyCreature caster) || !caster.combatReady()) return;
        for (LivingEntity target : world.getEntitiesOfClass(LivingEntity.class, getBoundingBox().inflate(1))) {
            if (!target.isAlive() || target.isSpectator() || !target.isAffectedByPotions()
                    || target.getType().is(Tags.EntityTypes.BOSSES) || target == caster
                    || nextApplication.containsKey(target.getUUID())) continue;
            double dx = target.getX() - getX(), dz = target.getZ() - getZ();
            if (dx * dx + dz * dz > radius * radius) continue;
            boolean ally = caster.isAlliedTo(target);
            if (!ally && !caster.validTarget(target)) continue;
            if (reapplicationDelay > 20) {
                nextApplication.put(target.getUUID(), Math.clamp((long) age + reapplicationDelay, 0, Integer.MAX_VALUE));
            }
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
                radius = Math.min(32F, radius + onUse);
                if (radius < .5F) {
                    discard();
                    return;
                }
                entityData.set(RADIUS, radius);
            }
            if (durationOnUse != 0) {
                duration = Math.clamp((long) duration + durationOnUse, 0, Integer.MAX_VALUE);
                if (duration == 0) {
                    discard();
                    return;
                }
            }
        }
    }

    @Override protected void addAdditionalSaveData(CompoundTag tag) {
        tag.merge(legacy);
        if (owner != null) tag.putUUID("OwnerUUID", owner);
        tag.putInt("ReapplicationDelay", reapplicationDelay);
        tag.putInt("DurationOnUse", durationOnUse);
        if (entityData.get(COLOR) >= 0) tag.putInt("Color", entityData.get(COLOR));
        if (!nextApplication.isEmpty()) {
            ListTag cooldowns = new ListTag();
            nextApplication.forEach((target, until) -> {
                if (until <= age) return;
                CompoundTag entry = new CompoundTag();
                entry.putUUID("Target", target);
                entry.putInt("Until", until);
                cooldowns.add(entry);
            });
            tag.put("EngenderCooldowns", cooldowns);
        }
        tag.putInt("Age", age);
        tag.putInt("Duration", duration);
        tag.putInt("WaitTime", wait);
        tag.putInt("Style", entityData.get(STYLE));
        tag.putFloat("Radius", entityData.get(RADIUS));
        tag.putFloat("RadiusPerTick", change);
        tag.putFloat("RadiusOnUse", onUse);
        ListTag list = unknownEffects.copy();
        for (MobEffectInstance effect : effects) list.add(effect.save());
        tag.put("Effects", list);
    }

    @Override protected void readAdditionalSaveData(CompoundTag tag) {
        owner = LegacyUuid.read(tag, "OwnerUUID");
        legacy = new CompoundTag();
        for (String key : new String[]{"Particle", "ParticleParam1", "ParticleParam2"}) {
            if (tag.contains(key)) legacy.put(key, tag.get(key).copy());
        }
        reapplicationDelay = tag.contains("ReapplicationDelay", Tag.TAG_ANY_NUMERIC)
                ? Math.max(0, tag.getInt("ReapplicationDelay")) : 5;
        durationOnUse = tag.getInt("DurationOnUse");
        entityData.set(COLOR, tag.contains("Color", Tag.TAG_ANY_NUMERIC) ? tag.getInt("Color") & 0xffffff : -1);
        age = Math.max(0, tag.getInt("Age"));
        nextApplication.clear();
        ListTag cooldowns = tag.getList("EngenderCooldowns", Tag.TAG_COMPOUND);
        for (int i = 0; i < cooldowns.size(); i++) {
            CompoundTag entry = cooldowns.getCompound(i);
            int until = entry.getInt("Until");
            UUID target = LegacyUuid.read(entry, "Target");
            if (target != null && until > age) nextApplication.put(target, until);
        }
        duration = tag.contains("Duration") ? Math.max(0, tag.getInt("Duration")) : 600;
        wait = Math.clamp(tag.getInt("WaitTime"), 0, 12000);
        entityData.set(WAITING, age < wait);
        Kind particle = switch (tag.getString("Particle")) {
            case "smoke" -> Kind.SMOKE;
            case "slime" -> Kind.POISON;
            case "dragonbreath" -> Kind.BREATH;
            default -> Kind.POTION;
        };
        entityData.set(STYLE, tag.contains("Style") ? Math.clamp(tag.getInt("Style"), 0, Kind.values().length - 1)
                : particle.ordinal());
        entityData.set(RADIUS, Math.clamp(finite(tag.getFloat("Radius")), 0, 32));
        change = finite(tag.getFloat("RadiusPerTick"));
        onUse = finite(tag.getFloat("RadiusOnUse"));
        effects.clear();
        unknownEffects.clear();
        // The original cloud applied one quarter of base potion durations, but full custom effects.
        if (tag.contains("Potion")) {
            ResourceLocation id = ResourceLocation.tryParse(tag.getString("Potion"));
            var potion = id == null ? null : BuiltInRegistries.POTION.getOptional(id).orElse(null);
            if (potion == null) legacy.put("Potion", tag.get("Potion").copy());
            else for (var effect : potion.getEffects()) {
                effects.add(new MobEffectInstance(effect.getEffect(), effect.getDuration() / 4,
                        effect.getAmplifier(), effect.isAmbient(), effect.isVisible()));
            }
        }
        ListTag list = tag.getList("Effects", Tag.TAG_COMPOUND);
        for (int i = 0; i < list.size(); ++i) {
            MobEffectInstance effect = LegacyEffects.read(list.getCompound(i));
            if (effect != null) effects.add(effect);
            else unknownEffects.add(list.getCompound(i).copy());
        }
    }

    private static float finite(float value) {
        return Float.isFinite(value) ? value : 0;
    }
}
