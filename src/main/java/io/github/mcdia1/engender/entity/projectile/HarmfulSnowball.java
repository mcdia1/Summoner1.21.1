package io.github.mcdia1.engender.entity.projectile;

import io.github.mcdia1.engender.compat.draconicevolution.DraconicCompat;
import io.github.mcdia1.engender.entity.base.EntityFriendlyCreature;
import io.github.mcdia1.engender.registry.EngenderProjectiles;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.projectile.Snowball;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.EntityHitResult;

public final class HarmfulSnowball extends Snowball {
    private float damage;

    public HarmfulSnowball(EntityType<? extends HarmfulSnowball> type, Level level) {
        super(type, level);
    }

    public HarmfulSnowball(EntityFriendlyCreature shooter, float damage) {
        this(EngenderProjectiles.SNOWBALL.get(), shooter.level());
        setOwner(shooter);
        setPos(shooter.getX(), shooter.getEyeY() - .1, shooter.getZ());
        this.damage = damage;
    }

    @Override public void tick() {
        if (!ShotTargets.expired(this, 200)) super.tick();
    }

    @Override protected boolean canHitEntity(Entity target) {
        return super.canHitEntity(target) && ShotTargets.eligible(this, target);
    }

    @Override protected void onHitEntity(EntityHitResult hit) {
        if (level().isClientSide() || isRemoved() || damage <= 0 || !ShotTargets.eligible(this, hit.getEntity())) return;
        LivingEntity target = ShotTargets.resolve(hit.getEntity());
        if (!DraconicCompat.isDraconicEntity(target)) target.invulnerableTime = 0;
        hit.getEntity().hurt(damageSources().thrown(this, getOwner()), damage);
        // Snowball.onHit sends the particle event and discards once, including block impacts.
    }

    @Override public void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        tag.putFloat("Damage", damage);
    }

    @Override public void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        damage = Math.clamp(tag.getFloat("Damage"), 0, 8);
    }
}
