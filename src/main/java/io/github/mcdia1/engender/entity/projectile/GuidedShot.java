package io.github.mcdia1.engender.entity.projectile;

import io.github.mcdia1.engender.compat.draconicevolution.DraconicCompat;
import io.github.mcdia1.engender.compat.LegacyUuid;
import io.github.mcdia1.engender.entity.base.EntityFriendlyCreature;
import io.github.mcdia1.engender.registry.EngenderProjectiles;
import io.github.mcdia1.engender.registry.EngenderSounds;
import java.util.UUID;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.projectile.AbstractHurtingProjectile;
import net.minecraft.world.entity.projectile.EvokerFangs;
import net.minecraft.world.entity.projectile.ItemSupplier;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

/** Two old fireball-derived trackers share steering and the vanilla projectile owner record. */
public final class GuidedShot extends AbstractHurtingProjectile implements ItemSupplier {
    private UUID targetId;
    private int age;

    public GuidedShot(EntityType<? extends GuidedShot> type, Level level) {
        super(type, level);
        accelerationPower = 0;
    }

    public static void cast(ServerLevel world, EntityFriendlyCreature caster, LivingEntity target, boolean fangs) {
        cast(world, caster, target, fangs, caster.position().add(0, fangs ? 0 : 2, 0));
    }

    public static void cast(ServerLevel world, EntityFriendlyCreature caster, LivingEntity target, boolean fangs, Vec3 origin) {
        if (caster.level() != world || !caster.combatReady() || !caster.validTarget(target)) return;
        GuidedShot shot = new GuidedShot((fangs ? EngenderProjectiles.FANGS : EngenderProjectiles.MISSILE).get(), world);
        shot.setOwner(caster);
        shot.targetId = target.getUUID();
        shot.setPos(origin);
        if (!fangs) {
            shot.setDeltaMovement(world.random.nextDouble() * 2 - 1, world.random.nextDouble() * 2,
                    world.random.nextDouble() * 2 - 1);
        }
        if (world.addFreshEntity(shot) && !fangs) shot.playSound(EngenderSounds.MAGIC_MISSILE_FIRE.value(), 1, 1);
    }

    private boolean fangs() { return getType() == EngenderProjectiles.FANGS.get(); }
    @Override public ItemStack getItem() { return new ItemStack(Items.END_CRYSTAL); }
    @Override protected boolean shouldBurn() { return false; }
    @Override protected float getInertia() { return 1; }
    @Override protected ParticleOptions getTrailParticle() { return fangs() ? null : ParticleTypes.END_ROD; }
    @Override public boolean isPickable() { return false; }

    @Override public void tick() {
        if (level() instanceof ServerLevel world) {
            if (ShotTargets.expired(this, 240) || ++age > 240) {
                discard();
                return;
            }
            EntityFriendlyCreature shooter = (EntityFriendlyCreature)getOwner();
            if (!shooter.combatReady()) {
                discard();
                return;
            }
            Entity current = targetId == null ? null : world.getEntity(targetId);
            LivingEntity target = current instanceof LivingEntity living && shooter.validTarget(living) ? living : null;
            if (target == null && !fangs() && age > 20) {
                var candidates = world.getEntitiesOfClass(LivingEntity.class, getBoundingBox().inflate(100), shooter::validTarget);
                if (!candidates.isEmpty()) {
                    target = candidates.get(random.nextInt(candidates.size()));
                    targetId = target.getUUID();
                }
            }
            if (target == null) {
                if (fangs() || age > 20) {
                    discard();
                    return;
                }
            } else {
                if (fangs() && age > 2) {
                    float yaw = (float)Math.atan2(target.getZ() - getZ(), target.getX() - getX());
                    world.addFreshEntity(new EvokerFangs(world, getX(), getY(), getZ(), yaw, 5, shooter));
                }
                double factor = fangs() ? .85 : Math.min(.9, age / 100D);
                Vec3 motion = getDeltaMovement();
                motion = new Vec3(Mth.clamp(motion.x, -factor, factor), Mth.clamp(motion.y, -factor, factor),
                        Mth.clamp(motion.z, -factor, factor));
                if (fangs() || age > 20) {
                    Vec3 destination = fangs() ? target.position() : target.getBoundingBox().getCenter();
                    double squared = factor * factor;
                    motion = destination.subtract(position()).normalize().scale(squared * squared).add(motion.scale(squared));
                }
                setDeltaMovement(motion);
                if (fangs() && distanceToSqr(target) < .1) {
                    discard();
                    return;
                }
                if (!fangs() && age > 40 && getBoundingBox().inflate(.5).intersects(target.getBoundingBox())) {
                    strike(target);
                    return;
                }
            }
        }
        super.tick();
    }

    @Override protected boolean canHitEntity(Entity entity) {
        return age > 40 && super.canHitEntity(entity) && ShotTargets.eligible(this, entity)
                && ShotTargets.resolve(entity).getUUID().equals(targetId);
    }

    @Override protected void onHit(HitResult result) {
        if (result instanceof EntityHitResult hit && canHitEntity(hit.getEntity())) strike(ShotTargets.resolve(hit.getEntity()));
        // Both legacy trackers pass through terrain. Only their designated target can end the flight.
    }

    private void strike(LivingEntity target) {
        if (!(level() instanceof ServerLevel world) || isRemoved() || !ShotTargets.eligible(this, target)) return;
        EntityFriendlyCreature caster = (EntityFriendlyCreature)getOwner();
        if (fangs()) caster.doHurtTarget(target);
        else {
            if (!DraconicCompat.isDraconicEntity(target)) target.invulnerableTime = 0;
            target.hurt(damageSources().indirectMagic(this, caster), 2);
            world.sendParticles(ParticleTypes.EXPLOSION, getX(), getY(), getZ(), 1, 0, 0, 0, 0);
            playSound(SoundEvents.ENCHANTMENT_TABLE_USE, 1, 1.5F);
        }
        discard();
    }

    @Override public void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        if (targetId != null) tag.putUUID("Target", targetId);
        tag.putInt("Flight", age);
    }

    @Override public void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        targetId = LegacyUuid.read(tag, "Target");
        age = Math.clamp(tag.getInt("Flight"), 0, 240);
        accelerationPower = 0;
    }
}
