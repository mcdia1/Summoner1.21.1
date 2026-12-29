package io.github.mcdia1.engender.compat.draconicevolution;

import com.brandon3055.draconicevolution.DEConfig;
import com.brandon3055.draconicevolution.entity.guardian.DraconicGuardianEntity;
import com.brandon3055.draconicevolution.entity.guardian.control.ChargeUpPhase;
import com.brandon3055.draconicevolution.entity.guardian.control.CoverFirePhase;
import com.brandon3055.draconicevolution.entity.guardian.control.GroundEffectPhase;
import com.brandon3055.draconicevolution.entity.guardian.control.IPhase;
import com.brandon3055.draconicevolution.entity.guardian.control.Phase;
import com.brandon3055.draconicevolution.entity.guardian.control.PhaseType;
import com.brandon3055.draconicevolution.init.DEContent;
import io.github.mcdia1.engender.compat.draconicevolution.mixin.DraconicBarrageAccess;
import io.github.mcdia1.engender.compat.draconicevolution.mixin.DraconicPhaseAccess;
import io.github.mcdia1.engender.compat.draconicevolution.mixin.DraconicShotAccess;
import io.github.mcdia1.engender.entity.projectile.ChaosBolt;
import io.github.mcdia1.engender.entity.tier6.EntityChaosGuardian;
import io.github.mcdia1.engender.entity.tier6.GuardianBody;
import io.github.mcdia1.engender.entity.tier6.GuardianPhase;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.MoverType;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/** Runs DE's aiStep, including steering, wing cycle, latency trail and all eight part transforms.
 * Never added to a level, assigned a fight, saved, or used as a damage source. */
final class DraconicGuardianBody extends DraconicGuardianEntity implements GuardianBody {
    private final EntityChaosGuardian host;
    private final Flight flight = new Flight();
    private final Charge charge = new Charge();
    private final Barrage barrage = new Barrage();
    private final Cover cover = new Cover();
    private Vec3 target, displacement;
    private double speed = 1.5;
    private boolean aggressive, agile;

    DraconicGuardianBody(EntityChaosGuardian host) {
        super(DEContent.ENTITY_DRACONIC_GUARDIAN.get(), host.level());
        this.host = host;
    }

    @Override public EntityChaosGuardian host() { return host; }

    @Override public void goal(Vec3 target, double speed, boolean aggressive, boolean agile) {
        this.target = target;
        this.speed = speed;
        this.aggressive = aggressive;
        this.agile = agile;
    }

    @Override public void move(MoverType type, Vec3 motion) {
        displacement = motion;
    }

    // Keep DE's flap crossing sounds in sync with the companion's visual wingbeat.
    private float wingRate = .04F;

    private void updateWingbeat() {
        float rate = switch (host.phase()) {
            case CHARGE_PLAYER -> .012F;
            case COVER_FIRE -> .09F;
            case BOMBARD_PLAYER, ARIAL_BOMBARD -> .064F;
            case LASER_BEAM, GROUND_EFFECTS -> .033F;
            default -> (float) Math.clamp(.055 - getDeltaMovement().horizontalDistance() * .016, .025, .055);
        };
        wingRate += (rate - wingRate) * .18F;
        flapTime = oFlapTime + wingRate;
    }

    @Override public void step() {
        if (distanceToSqr(host) > 32 * 32 || target == null) {
            if (distanceToSqr(host) > 32 * 32) ringBufferIndex = -1;
            setDeltaMovement(host.getDeltaMovement().scale(1 / Math.max(.5, speed)));
            yRotA = 0;
        }
        setPos(host.position());
        xo = xOld = host.xo;
        yo = yOld = host.yo;
        zo = zOld = host.zo;
        setYRot(host.getYRot() + 180);
        yRotO = host.yRotO + 180;
        tickCount = host.tickCount;
        deathTicks = host.deathTime;
        hurtTime = host.hurtTime;
        setSilent(host.isSilent());
        setShieldPower(host.shieldRatio() * DEConfig.guardianShield);
        var owner = host.getOwner();
        boolean charging = host.isCharging() && owner != null;
        setArenaOrigin(charging ? BlockPos.containing(host.crystalCenter(owner)) : null);
        IPhase phase = flight;
        if (charging) {
            charge.sync();
            phase = charge;
        } else if (host.phase() == GuardianPhase.COVER_FIRE) {
            if (getPhaseManager().getCurrentPhase() != cover) cover.initPhase();
            phase = cover;
        }
        ((DraconicPhaseAccess) getPhaseManager()).engender$setPhase(phase);
        displacement = null;
        super.aiStep();
        if (level().isClientSide() && host.isAlive()) updateWingbeat();
        if (target != null && displacement != null && !level().isClientSide()) {
            // DE's stock orbit has fixed nodes. Correct lateral drift around our moving centre.
            Vec3 delta = target.subtract(position());
            if (host.phase() == GuardianPhase.START || host.phase() == GuardianPhase.COVER_FIRE) {
                Vec3 leg = delta.normalize().scale(Math.min(speed, delta.length() * .18));
                displacement = displacement.lerp(leg, .25);
            } else if (host.phase() == GuardianPhase.APPROACH_POSITION || agile && delta.horizontalDistance() < 16) {
                displacement = displacement.lerp(host.getDeltaMovement(), .55);
            }
            host.applyFlight(getYRot() - 180, displacement);
        }
        target = null;
    }

    @Override public void barrage(BlockPos center) {
        setArenaOrigin(center);
        yRotO = host.yRotO + 180;
        setYRot(host.getYRot() + 180);
        ((DraconicBarrageAccess) (Object) barrage).engender$randomFire();
        host.applyFlight(getYRot() - 180, Vec3.ZERO);
    }

    private final class Cover extends CoverFirePhase implements FriendlyPattern {
        Cover() { super(DraconicGuardianBody.this); }
        @Override public Vec3 getTargetLocation() { return target; }
        @Override public boolean fire(Entity shot) {
            Vec3 point = ((DraconicShotAccess) shot).engender$target();
            if (point == null || !(level() instanceof ServerLevel world)) return false;
            ChaosBolt.fire(world, host, shot.position(), point);
            return true;
        }
    }

    private final class Barrage extends GroundEffectPhase implements FriendlyPattern {
        Barrage() { super(DraconicGuardianBody.this); }

        @Override public boolean fire(Entity shot) {
            // Keep DE's exact muzzle and sampled ray. Its unrestricted explosion must never enter the level.
            Vec3 direction = shot.getDeltaMovement().normalize();
            if (!(level() instanceof ServerLevel world) || direction.lengthSqr() < .5) return false;
            ChaosBolt.fire(world, host, shot.position(), shot.position().add(direction.scale(180)));
            return true;
        }
    }

    @Override public Vec3 point(int slot) { return getDragonParts()[slot].position(); }
    @Override public AABB bounds(int slot) { return getDragonParts()[slot].getBoundingBox(); }

    private PhaseType<?> activeType() {
        return switch (host.phase()) {
            case IDLE -> PhaseType.HOVER;
            case START -> PhaseType.START;
            case COVER_FIRE -> PhaseType.COVER_FIRE;
            case APPROACH_POSITION -> PhaseType.APPROACH_POSITION;
            case CHARGE_PLAYER -> PhaseType.CHARGE_PLAYER;
            case BOMBARD_PLAYER -> PhaseType.BOMBARD_PLAYER;
            case LASER_BEAM -> PhaseType.LASER_BEAM;
            case GROUND_EFFECTS -> PhaseType.GROUND_EFFECTS;
            case ARIAL_BOMBARD -> PhaseType.ARIAL_BOMBARD;
        };
    }

    private final class Flight extends Phase {
        Flight() { super(DraconicGuardianBody.this); }
        @Override public PhaseType<?> getType() { return activeType(); }
        @Override public boolean getIsStationary() { return host.phase().needsApproach(); }
        @Override public Vec3 getTargetLocation() { return target; }
        @Override public double getGuardianSpeed() { return speed; }
        @Override public float getMaxRiseOrFall() { return agile ? 3 : .6F; }
        @Override public boolean highVerticalAgility() { return agile; }
        @Override public float getYawFactor() { return super.getYawFactor() * (aggressive ? 2 : 1); }
    }

    private final class Charge extends ChargeUpPhase {
        Charge() { super(DraconicGuardianBody.this, 1); }
        void sync() {
            if (getPhaseManager().getCurrentPhase() != this || host.phaseTicks() == 0) initPhase();
            requiredChargeTime = host.chargeTicks();
            chargeTime = Math.max(0, host.phaseTicks() - 1);
        }
        @Override public PhaseType<?> getType() { return activeType(); }
        @Override public boolean isInvulnerable() { return host.isCharging(); }
    }
}
