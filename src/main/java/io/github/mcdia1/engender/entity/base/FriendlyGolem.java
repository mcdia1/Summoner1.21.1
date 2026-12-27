package io.github.mcdia1.engender.entity.base;

import io.github.mcdia1.engender.EngenderMod;
import io.github.mcdia1.engender.registry.EngenderSounds;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.Mth;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.level.Level;

/** A hero leap spends cooldown on landing. Normal fall damage is suppressed. */
public abstract class FriendlyGolem extends FriendlyMount {
    private static final ResourceLocation RANDOM_DAMAGE = ResourceLocation.fromNamespaceAndPath(EngenderMod.MOD_ID, "golem_damage");
    private final double bonus, lift;
    private final boolean giant;

    protected FriendlyGolem(EntityType<? extends FriendlyGolem> type, Level level,
                            double bonus, double lift, double toughness, boolean giant) {
        super(type, level);
        this.bonus = bonus;
        this.lift = lift;
        this.giant = giant;
        getAttribute(Attributes.ARMOR_TOUGHNESS).setBaseValue(toughness);
        getAttribute(Attributes.FOLLOW_RANGE).setBaseValue(48);
        getAttribute(Attributes.STEP_HEIGHT).setBaseValue(giant ? 3 : 1);
    }

    @Override protected double jumpStrength() { return giant ? 2 : 1; }

    @Override
    public boolean doHurtTarget(Entity victim) {
        action(10);
        playSound(SoundEvents.IRON_GOLEM_ATTACK, 1, 1);
        var damage = getAttribute(Attributes.ATTACK_DAMAGE);
        AttributeModifier roll = new AttributeModifier(RANDOM_DAMAGE, random.nextDouble() * bonus,
                AttributeModifier.Operation.ADD_MULTIPLIED_BASE);
        if (bonus > 0) damage.addOrUpdateTransientModifier(roll);
        boolean hit;
        try {
            hit = super.doHurtTarget(victim);
        } finally {
            damage.removeModifier(RANDOM_DAMAGE);
        }
        if (hit && victim instanceof LivingEntity living && !isAlliedTo(living)) {
            double amount = lift * switch (level().getDifficulty()) {
                case EASY -> .75;
                case HARD -> 1.5;
                default -> 1;
            };
            living.push(0, amount, 0);
        }
        return hit;
    }

    protected boolean leaps() { return true; }

    @Override
    public void aiStep() {
        super.aiStep();
        if (level().isClientSide() || !isAlive()) return;
        if (action() > 0) action(action() - 1);
        LivingEntity target = enemy();
        if (leaps() && target != null && isHero() && getSpecialAttackTimer() == 0 && onGround()
                && distanceToSqr(target) < (giant ? 128 : 64)) {
            setDeltaMovement(getDeltaMovement().multiply(1, 0, 1).add(0, jumpStrength(), 0));
            hasImpulse = true;
            playSound(EngenderSounds.GOLEM_SPECIAL.value(), 10, giant ? .75F : 1F);
        }
    }

    @Override
    public boolean causeFallDamage(float distance, float multiplier, DamageSource source) {
        if (!(level() instanceof ServerLevel world) || !combatReady() || !isHero() || getSpecialAttackTimer() != 0) return false;
        setSpecialAttackTimer(giant ? 500 : 300);
        action(10);
        int radius = giant ? 48 : 24;
        playSound(EngenderSounds.GOLEM_SMASH.value(), 10, 1);
        world.explode(this, getX(), getY() - (giant ? 3 : 2), getZ(), giant ? 6 : 3, Level.ExplosionInteraction.NONE);
        for (LivingEntity victim : world.getEntitiesOfClass(LivingEntity.class,
                getBoundingBox().inflate(radius, 3, radius), this::validTarget)) {
            float yaw = getYRot() * Mth.DEG_TO_RAD;
            double y = giant ? random.nextInt(30) == 0 ? 30 : 3 : 1.5;
            victim.setDeltaMovement(victim.getDeltaMovement().multiply(.5, 1, .5).add(-Mth.sin(yaw), y, Mth.cos(yaw)));
            victim.hurtMarked = true;
            victim.hurt(damageSources().explosion(this, this), (giant ? 25 : 12) * (victim instanceof Enemy ? 2 : 1));
        }
        return false;
    }
}
