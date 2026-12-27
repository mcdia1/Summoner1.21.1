package io.github.mcdia1.engender.entity.projectile;

import io.github.mcdia1.engender.entity.base.EntityFriendlyCreature;
import io.github.mcdia1.engender.entity.effect.FriendlyCloud;
import io.github.mcdia1.engender.entity.tier6.EntityWitherStorm;
import io.github.mcdia1.engender.registry.EngenderProjectiles;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.projectile.WitherSkull;
import net.minecraft.world.level.GameRules;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

public final class StormSkull extends WitherSkull {
    private float damage = 20;

    public StormSkull(EntityType<? extends StormSkull> type, Level level) {
        super(type, level);
    }

    public static StormSkull aimed(EntityFriendlyCreature owner, Vec3 origin, Vec3 direction, float damage) {
        StormSkull skull = new StormSkull(EngenderProjectiles.SKULL.get(), owner.level());
        skull.setOwner(owner);
        skull.setPos(origin);
        skull.setDeltaMovement(direction.normalize().scale(.1));
        if (Float.isFinite(damage) && damage > 0) skull.damage = damage;
        return skull;
    }

    @Override protected float getInertia() { return .95F; }
    @Override protected boolean canHitEntity(Entity entity) {
        return super.canHitEntity(entity) && ShotTargets.eligible(this, entity);
    }
    @Override public void tick() {
        if (!ShotTargets.expired(this, 400)) super.tick();
    }

    @Override protected void onHit(HitResult result) {
        if (!(level() instanceof ServerLevel world) || isRemoved()) return;
        if (!(getOwner() instanceof EntityFriendlyCreature shooter) || !shooter.combatReady()) {
            discard();
            return;
        }
        LivingEntity direct = result instanceof EntityHitResult hit ? ShotTargets.resolve(hit.getEntity()) : null;
        boolean head = shooter instanceof EntityWitherStorm;
        Vec3 center = result.getLocation();
        int power = world.getDifficulty().getId();
        int ticks = power == 3 ? 1600 : power == 2 ? 800 : 400;
        AABB area = new AABB(center, center).inflate(head ? 9 : 6);
        // One pass over living parents. Do not run the vanilla skull explosion on top of this pass.
        for (LivingEntity target : world.getEntitiesOfClass(LivingEntity.class, area, shooter::validTarget)) {
            if (!target.hurt(damageSources().mobProjectile(this, shooter), damage)) continue;
            if (target == direct && !target.isAlive()) shooter.heal(25);
            if (!target.isAlive()) continue;
            target.addEffect(new MobEffectInstance(MobEffects.CONFUSION, ticks), shooter);
            target.addEffect(new MobEffectInstance(MobEffects.DIG_SLOWDOWN, ticks, power), shooter);
            target.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, ticks, power), shooter);
            target.addEffect(new MobEffectInstance(MobEffects.WITHER, MobEffectInstance.INFINITE_DURATION, 3), shooter);
        }
        FriendlyCloud.spawn(world, shooter, center, FriendlyCloud.Kind.SMOKE, 4, 120, 0,
                new MobEffectInstance(MobEffects.WITHER, ticks * 2, 1 + power),
                new MobEffectInstance(MobEffects.BLINDNESS, ticks));
        boolean grief = world.getGameRules().getBoolean(GameRules.RULE_MOBGRIEFING);
        world.explode(this, center.x, center.y, center.z, head ? 6 : 2, grief,
                grief ? Level.ExplosionInteraction.MOB : Level.ExplosionInteraction.NONE);
        discard();
    }

    @Override public void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        tag.putFloat("StormDamage", damage);
    }
    @Override public void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        float saved = tag.getFloat("StormDamage");
        damage = Float.isFinite(saved) && saved > 0 ? saved : 20;
    }
}
