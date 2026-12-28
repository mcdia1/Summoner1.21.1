package io.github.mcdia1.engender.entity.effect;

import io.github.mcdia1.engender.compat.draconicevolution.DraconicCompat;
import io.github.mcdia1.engender.compat.LegacyUuid;
import io.github.mcdia1.engender.entity.base.EntityFriendlyCreature;
import io.github.mcdia1.engender.registry.EngenderProjectiles;
import io.github.mcdia1.engender.registry.EngenderSounds;
import java.util.UUID;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.Mth;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LightningBolt;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.common.Tags;

/** A delayed single-target effect. BeamHitbox is only used by the separate line weapons. */
public final class EffectRay extends Entity {
    private static final EntityDataAccessor<Integer> TARGET =
            SynchedEntityData.defineId(EffectRay.class, EntityDataSerializers.INT);
    private UUID sourceId, targetId;
    private int age;

    public EffectRay(EntityType<? extends EffectRay> type, Level level) {
        super(type, level);
        noPhysics = true;
    }

    public static void cast(EntityType<EffectRay> type, EntityFriendlyCreature shooter, LivingEntity target, Vec3 origin) {
        if (!(shooter.level() instanceof ServerLevel world) || !shooter.combatReady() || !shooter.validTarget(target)) return;
        EffectRay ray = new EffectRay(type, world);
        ray.setPos(origin);
        ray.sourceId = shooter.getUUID();
        ray.targetId = target.getUUID();
        ray.entityData.set(TARGET, target.getId());
        world.addFreshEntity(ray);
    }

    @Override public boolean isAttackable() { return false; }
    @Override protected void defineSynchedData(SynchedEntityData.Builder builder) { builder.define(TARGET, -1); }

    @Override public void tick() {
        super.tick();
        boolean lightning = getType() == EngenderProjectiles.LIGHTNING.get();
        boolean frost = getType() == EngenderProjectiles.FROST.get();
        if (!(level() instanceof ServerLevel world)) {
            if (!(level().getEntity(entityData.get(TARGET)) instanceof LivingEntity target)) return;
            Vec3 end = target.position().add(0, target.getEyeHeight() * .2, 0);
            int count = Math.min(160, Mth.ceil(position().distanceTo(end) * 3));
            for (int i = 0; i < count; ++i) {
                Vec3 point = position().lerp(end, (i + random.nextDouble()) / count);
                level().addParticle(lightning ? ParticleTypes.END_ROD : frost ? ParticleTypes.ITEM_SNOWBALL
                        : ParticleTypes.HAPPY_VILLAGER, point.x, point.y, point.z, 0, .01, 0);
            }
            return;
        }
        if (++age > 20 || sourceId == null || targetId == null
                || !(world.getEntity(sourceId) instanceof EntityFriendlyCreature shooter) || !shooter.combatReady()
                || !(world.getEntity(targetId) instanceof LivingEntity target) || !shooter.validTarget(target)) {
            discard();
            return;
        }
        entityData.set(TARGET, target.getId());
        if (age < (lightning ? 6 : 5)) return;
        boolean draconic = DraconicCompat.isDraconicEntity(target);
        boolean boss = target.getType().is(Tags.EntityTypes.BOSSES) || draconic;
        if (lightning) {
            playSound(EngenderSounds.LIGHTNING_SHOT.value(), 5, .8F + random.nextFloat() * .2F);
            LightningBolt bolt = EntityType.LIGHTNING_BOLT.create(world);
            if (bolt != null) {
                bolt.setVisualOnly(true);
                bolt.moveTo(position());
                world.addFreshEntity(bolt);
                target.thunderHit(world, bolt);
            }
        }
        boolean protectedTarget = DraconicCompat.protectedEquipment(target);
        if (!protectedTarget && !draconic) target.invulnerableTime = 0;
        target.hurt(damageSources().indirectMagic(this, shooter), lightning ? 10 : frost && !boss ? 80 : 20);
        if (lightning && shooter.validTarget(target)) {
            shooter.doHurtTarget(target);
            target.push(0, 1, 0);
            if (!(target instanceof EntityFriendlyCreature)) target.igniteForSeconds(100);
        } else if (frost) {
            target.addEffect(new MobEffectInstance(MobEffects.WITHER, 100, 1), shooter);
        } else if (!lightning && !boss && !protectedTarget && target instanceof Mob && !(target instanceof EntityFriendlyCreature)
                && target.isAlive() && target.getHealth() <= 80) {
            target.playSound(SoundEvents.LAVA_EXTINGUISH, 2, 2);
            world.sendParticles(ParticleTypes.POOF, target.getX(), target.getY(), target.getZ(), 20, .5, .5, .5, .02);
            target.discard();
        }
        discard();
    }

    @Override protected void addAdditionalSaveData(CompoundTag tag) {
        if (sourceId != null) tag.putUUID("Shooter", sourceId);
        if (targetId != null) tag.putUUID("Target", targetId);
        tag.putInt("Age", age);
    }

    @Override protected void readAdditionalSaveData(CompoundTag tag) {
        sourceId = LegacyUuid.read(tag, "Shooter");
        targetId = LegacyUuid.read(tag, "Target");
        age = Math.clamp(tag.getInt("Age"), 0, 20);
    }
}
