package io.github.mcdia1.engender.entity.base;

import java.util.EnumSet;
import net.minecraft.core.BlockPos;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.control.FlyingMoveControl;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.ai.navigation.FlyingPathNavigation;
import net.minecraft.world.entity.ai.navigation.PathNavigation;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

public abstract class FriendlyFlyer extends FriendlyMount {
    protected FriendlyFlyer(EntityType<? extends FriendlyFlyer> type, Level level) {
        super(type, level);
        moveControl = new FlyingMoveControl(this, 20, true);
        getAttribute(Attributes.FLYING_SPEED).setBaseValue(.75);
        setNoGravity(true);
    }

    @Override protected PathNavigation createNavigation(Level world) {
        FlyingPathNavigation flight = new FlyingPathNavigation(this, world);
        flight.setCanFloat(true);
        flight.setCanPassDoors(true);
        return flight;
    }

    @Override protected boolean canRide(Player player) { return false; }
    @Override protected boolean advanceCorpseClock() { return true; }
    @Override protected double jumpStrength() { return 1; }
    @Override public boolean causeFallDamage(float d, float factor, DamageSource source) { return false; }
    @Override public void die(DamageSource source) {
        super.die(source);
        if (dead) setNoGravity(false);
    }

    protected boolean randomFlightAllowed() { return true; }
    protected boolean dampIdleFlight() { return true; }

    protected BlockPos flightOrigin() { return blockPosition(); }

    @Override protected void registerGoals() {
        super.registerGoals();
        goalSelector.addGoal(8, new Goal() {
            { setFlags(EnumSet.of(Flag.MOVE)); }
            @Override public boolean canUse() {
                return randomFlightAllowed() && !isVehicle() && getNavigation().isDone() && getTarget() == null && random.nextInt(15) == 0;
            }
            @Override public boolean canContinueToUse() {
                return !isVehicle() && getTarget() == null && !getNavigation().isDone();
            }
            @Override public void start() {
                BlockPos center = flightOrigin();
                for (int i = 0; i < 8; i++) {
                    BlockPos pos = center.offset(random.nextInt(15) - 7, random.nextInt(9) - 4, random.nextInt(15) - 7);
                    if (level().isOutsideBuildHeight(pos) || !level().hasChunkAt(pos) || !level().isEmptyBlock(pos)) continue;
                    if (!level().noCollision(FriendlyFlyer.this, getBoundingBox().move(Vec3.atBottomCenterOf(pos).subtract(position())))) continue;
                    if (getNavigation().moveTo(pos.getX() + .5, pos.getY(), pos.getZ() + .5, 1)) break;
                }
            }
            @Override public void stop() { getNavigation().stop(); }
        });
    }

    protected void pursueFromAir(double height, double distance) {
        goalSelector.addGoal(4, new Goal() {
            { setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK)); }
            @Override public boolean canUse() { return enemy() != null && !isVehicle(); }
            @Override public void tick() {
                LivingEntity target = enemy();
                if (target == null) return;
                getLookControl().setLookAt(target, 45, 45);
                if (distanceTo(target) < distance && hasLineOfSight(target)) getNavigation().stop();
                else if (getNavigation().isDone() || tickCount % 10 == 0) {
                    getNavigation().moveTo(target.getX(), target.getY() + height, target.getZ(), 1);
                }
            }
            @Override public void stop() { getNavigation().stop(); }
        });
    }

    @Override public void aiStep() {
        super.aiStep();
        if (dampIdleFlight() && isAlive() && !isVehicle() && getNavigation().isDone() && !getMoveControl().hasWanted()) {
            setDeltaMovement(getDeltaMovement().scale(.8));
        }
    }
}
