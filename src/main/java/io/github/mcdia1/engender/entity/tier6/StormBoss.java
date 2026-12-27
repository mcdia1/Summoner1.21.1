package io.github.mcdia1.engender.entity.tier6;

import io.github.mcdia1.engender.entity.base.FlyingBoss;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.util.Mth;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.level.Level;

/** Local overflow health for both sides of the command block transformation. */
public abstract class StormBoss extends FlyingBoss {
    protected float reserve;
    private boolean takingDamage, healing;

    protected StormBoss(EntityType<? extends StormBoss> type, Level world, int xp, double speed) {
        super(type, world, xp, speed);
        startingLevel(300);
        bar.setDarkenScreen(true);
    }

    public final int growth() { return variant(); }
    public final float totalHealth() { return getHealth() + reserve; }
    protected int healthLimit() { return growth(); }

    protected final void restoreHealth(CompoundTag tag) {
        float extra = tag.contains("GrowthHealth") ? tag.getFloat("GrowthHealth")
                : (tag.contains("Health") ? tag.getFloat("Health") : healthLimit()) - getMaxHealth();
        reserve = !dead && Float.isFinite(extra) ? Mth.clamp(extra, 0, Math.max(0, healthLimit() - getMaxHealth())) : 0;
    }

    @Override public void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        tag.putInt("Growth", growth());
        tag.putFloat("GrowthHealth", reserve);
    }

    // Keep the portion above the platform's effective MAX_HEALTH cap local to this boss.
    @Override protected float bossProgress() {
        return totalHealth() / Math.max(getMaxHealth(), healthLimit());
    }

    @Override protected void actuallyHurt(DamageSource source, float damage) {
        takingDamage = !source.is(DamageTypeTags.BYPASSES_INVULNERABILITY);
        try {
            super.actuallyHurt(source, damage);
        } finally {
            takingDamage = false;
        }
    }

    @Override public void heal(float amount) {
        healing = true;
        try {
            super.heal(amount);
        } finally {
            healing = false;
        }
    }

    @Override public void setHealth(float value) {
        if (takingDamage && reserve > 0 && value < getHealth()) {
            float used = Math.min(reserve, getHealth() - value);
            reserve -= used;
            value += used;
        } else if (healing && value > getMaxHealth()) {
            reserve = Math.min(Math.max(0, healthLimit() - getMaxHealth()), reserve + value - getMaxHealth());
        }
        super.setHealth(value);
    }
}
