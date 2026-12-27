package io.github.mcdia1.engender.entity.cameos.darkness;

import io.github.mcdia1.engender.compat.LegacyUuid;
import io.github.mcdia1.engender.entity.BeamHitbox;
import io.github.mcdia1.engender.entity.DarkProjectileMotion;
import io.github.mcdia1.engender.entity.base.EntityFriendlyCreature;
import io.github.mcdia1.engender.registry.EngenderProjectiles;
import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.Mth;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.ItemSupplier;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

public final class EntityDarkProjectile extends Entity implements ItemSupplier {
    private static final EntityDataAccessor<Integer> KIND =
            SynchedEntityData.defineId(EntityDarkProjectile.class, EntityDataSerializers.INT);
    private final BeamHitbox path = new BeamHitbox("darkball", 2);
    private UUID shooter, target;
    private boolean chase;
    private float durability = 100;
    private int age;

    public EntityDarkProjectile(EntityType<? extends EntityDarkProjectile> type, Level level) {
        super(type, level);
        noPhysics = true;
    }

    public static void launch(ServerLevel world, EntityFriendlyCreature boss, Vec3 origin, LivingEntity enemy, int kind) {
        EntityDarkProjectile shot = new EntityDarkProjectile(EngenderProjectiles.DARK_BALL.get(), world);
        shot.shooter = boss.getUUID();
        shot.target = enemy.getUUID();
        shot.chase = true;
        shot.entityData.set(KIND, kind);
        shot.durability = kind > 1 ? 5 : 100;
        float spread = kind > 1 ? 20 : 0;
        shot.moveTo(origin, boss.getYRot() + 180 + (shot.random.nextFloat() - .5F) * spread,
                boss.getXRot() + (shot.random.nextFloat() - .5F) * spread);
        shot.setDeltaMovement(shot.getLookAngle().scale(15));
        if (world.addFreshEntity(shot)) shot.playSound(SoundEvents.ENDER_DRAGON_SHOOT, 15, kind > 1 ? .85F : .4F);
    }

    @Override protected void defineSynchedData(SynchedEntityData.Builder data) { data.define(KIND, 0); }
    public int kind() { return entityData.get(KIND); }
    public int radius() { return kind() == 0 ? 4 : kind() == 1 ? 8 : 2; }
    @Override public ItemStack getItem() { return new ItemStack(kind() == 1 ? Items.DRAGON_EGG : Items.ENDER_PEARL); }
    @Override public boolean isPickable() { return true; }
    @Override public float getPickRadius() { return 1; }

    @Override public void tick() {
        super.tick();
        if (level().isClientSide()) {
            level().addParticle(kind() == 1 ? ParticleTypes.DRAGON_BREATH : ParticleTypes.PORTAL,
                    getX(), getY() + radius() * .25, getZ(), 0, .02, 0);
            return;
        }
        if (!(level() instanceof ServerLevel world)) return;
        if (shooter == null || !(world.getEntity(shooter) instanceof EntityFriendlyCreature boss)
                || !boss.isAlive() || boss.isNoAi() || !boss.isWild() && boss.getOwner() == null) {
            discard();
            return;
        }
        if (!boss.combatReady()) return;
        age++;
        LivingEntity enemy = target != null && world.getEntity(target) instanceof LivingEntity living
                && boss.validTarget(living) ? living : null;
        if (enemy == null && age % 20 == 0) {
            double nearest = Double.MAX_VALUE;
            for (Entity candidate : world.getAllEntities()) {
                if (candidate instanceof LivingEntity mob && boss.validTarget(mob) && distanceToSqr(mob) < nearest) {
                    nearest = distanceToSqr(mob);
                    enemy = mob;
                }
            }
            target = enemy == null ? null : enemy.getUUID();
        }
        if (enemy != null && chase)
            setDeltaMovement(DarkProjectileMotion.chase(kind(), getDeltaMovement(), position(), enemy.position()));
        Vec3 next = position().add(getDeltaMovement());
        if (!world.hasChunkAt(BlockPos.containing(next))) {
            discard();
            return;
        }
        if (kind() == 2) {
            path.setPosition(position(), next);
            Vec3 impact = enemy != null && path.intersectsSegment(enemy.position())
                    ? path.closestPoint(enemy.position()) : null;
            if (position().distanceToSqr(next) > 0) {
                BlockHitResult wall = path.firstBlock(world);
                if (wall.getType() == HitResult.Type.BLOCK && (impact == null ||
                        position().distanceToSqr(wall.getLocation()) <= position().distanceToSqr(impact)))
                    impact = wall.getLocation();
            }
            if (age > 1200 || impact != null) {
                if (impact != null) setPos(impact);
                detonate(world, boss, 1, 6, 1, 1);
                return;
            }
        } else if (age % 2 == 0) {
            boolean erase = kind() == 1;
            pulse(world, boss, radius() + 3, erase ? 2 : 1, erase ? 5 : 1.5F);
            if (age > (erase ? 600 : 300)) {
                if (erase) detonate(world, boss, 10, 20, 60, 260);
                else detonate(world, boss, 5, 10, 20, 40);
                return;
            }
        }
        setPos(next);
        hasImpulse = true;
    }

    private void detonate(ServerLevel world, EntityFriendlyCreature boss, float power, double range, float damage, float absolute) {
        discard();
        world.explode(boss, getX(), getY(), getZ(), power, Level.ExplosionInteraction.MOB);
        pulse(world, boss, range, damage, absolute);
    }

    private void pulse(ServerLevel world, EntityFriendlyCreature boss, double range, float damage, float absolute) {
        for (LivingEntity victim : world.getEntitiesOfClass(LivingEntity.class, getBoundingBox().inflate(range), boss::validTarget)) {
            float factor = (float) Math.min(1, range / Math.max(1, distanceTo(victim)));
            if (victim instanceof Player) factor *= .05F;
            DarkDamage.hit(victim, this, boss, kind() == 1, damage * factor, absolute * factor, true);
        }
    }

    @Override public boolean hurt(DamageSource source, float amount) {
        if (!(level() instanceof ServerLevel world) || isRemoved() || amount <= 0 ||
                !(source.getEntity() instanceof LivingEntity || source.getDirectEntity() instanceof Projectile)) return false;
        durability -= amount;
        if (source.getDirectEntity() instanceof Projectile projectile) projectile.discard();
        if (durability <= 0) {
            discard();
            world.explode(this, getX(), getY(), getZ(), 10, Level.ExplosionInteraction.NONE);
        }
        return true;
    }

    @Override protected void addAdditionalSaveData(CompoundTag tag) {
        tag.putInt("Type", kind());
        tag.putBoolean("Chase", chase);
        if (shooter != null) tag.putUUID("Shooter", shooter);
        if (target != null) tag.putUUID("Target", target);
        tag.putFloat("Durability", durability);
        tag.putInt("FlightAge", age);
    }

    @Override protected void readAdditionalSaveData(CompoundTag tag) {
        entityData.set(KIND, Mth.clamp(tag.getInt("Type"), 0, 2));
        chase = tag.getBoolean("Chase");
        shooter = LegacyUuid.read(tag, "Shooter");
        target = LegacyUuid.read(tag, "Target");
        durability = tag.contains("Durability") ? tag.getFloat("Durability") : kind() == 2 ? 5 : 100;
        age = Mth.clamp(tag.getInt("FlightAge"), 0, 1201);
    }
}
