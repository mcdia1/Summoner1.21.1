package io.github.mcdia1.engender.entity.base;

import net.minecraft.util.Mth;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MoverType;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.control.MoveControl;
import net.minecraft.world.entity.ai.navigation.PathNavigation;
import net.minecraft.world.entity.ai.navigation.WaterBoundPathNavigation;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.pathfinder.PathType;
import net.minecraft.world.phys.Vec3;

public abstract class FriendlyAquatic extends FriendlyMount {
    private final PathNavigation land;
    private final WaterBoundPathNavigation water;
    private final MoveControl walking, swimming;

    protected FriendlyAquatic(EntityType<? extends FriendlyAquatic> type, Level level) {
        super(type, level);
        land = navigation;
        walking = moveControl;
        water = new WaterBoundPathNavigation(this, level);
        swimming = new MoveControl(this) {
            @Override public void tick() {
                if (!hasWanted() || water.isDone()) {
                    mob.setSpeed(0);
                    return;
                }
                Vec3 delta = new Vec3(getWantedX(), getWantedY(), getWantedZ()).subtract(position());
                if (delta.lengthSqr() < .01) return;
                float yaw = (float) (Mth.atan2(delta.z, delta.x) * Mth.RAD_TO_DEG) - 90;
                mob.setYRot(Mth.rotLerp(.2F, mob.getYRot(), yaw));
                mob.setYBodyRot(mob.getYRot());
                double speed = getSpeedModifier() * mob.getAttributeValue(Attributes.MOVEMENT_SPEED);
                mob.setDeltaMovement(mob.getDeltaMovement().add(delta.normalize().scale(.1 * speed)));
            }
        };
        setPathfindingMalus(PathType.WATER, 0);
    }

    @Override public boolean canJump() { return false; }
    @Override protected double jumpStrength() { return getJumpPower(); }
    @Override protected boolean advanceCorpseClock() { return isInWater() || onGround(); }
    @Override protected int decreaseAirSupply(int supply) { return getMaxAirSupply(); }

    @Override
    public void tick() {
        boolean submerged = isInWater();
        PathNavigation next = submerged ? water : land;
        if (next != navigation) {
            navigation.stop();
            navigation = next;
            navigation.stop();
            moveControl = submerged ? swimming : walking;
            setSpeed(0);
        }
        super.tick();
    }

    @Override
    public void travel(Vec3 input) {
        if (!isInWater() || !isAlive()) {
            super.travel(input);
            return;
        }
        if (isControlledByLocalInstance()) {
            if (getControllingPassenger() instanceof Player rider) {
                setDeltaMovement(getDeltaMovement().add(rider.getLookAngle().scale(.06 * rider.zza)));
            }
            move(MoverType.SELF, getDeltaMovement());
            setDeltaMovement(getDeltaMovement().scale(.9));
            if (navigation.isDone() && getTarget() == null && !isVehicle()) setDeltaMovement(getDeltaMovement().add(0, -.005, 0));
        }
    }
}
