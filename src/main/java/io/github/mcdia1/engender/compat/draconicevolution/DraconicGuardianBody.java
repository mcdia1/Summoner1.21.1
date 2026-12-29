package io.github.mcdia1.engender.compat.draconicevolution;

import com.brandon3055.draconicevolution.DEConfig;
import com.brandon3055.draconicevolution.entity.guardian.DraconicGuardianEntity;
import com.brandon3055.draconicevolution.entity.guardian.control.ChargeUpPhase;
import com.brandon3055.draconicevolution.entity.guardian.control.IPhase;
import com.brandon3055.draconicevolution.entity.guardian.control.Phase;
import com.brandon3055.draconicevolution.entity.guardian.control.PhaseType;
import com.brandon3055.draconicevolution.init.DEContent;
import io.github.mcdia1.engender.compat.draconicevolution.mixin.DraconicPhaseAccess;
import io.github.mcdia1.engender.entity.tier6.EntityChaosGuardian;
import io.github.mcdia1.engender.entity.tier6.GuardianBody;
import io.github.mcdia1.engender.entity.tier6.GuardianPhase;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.MoverType;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/** Runs DE's aiStep, including wing cycle, latency trail and all eight part transforms.
 * Never added to a level, assigned a fight, saved, or used as a damage source. */
final class DraconicGuardianBody extends DraconicGuardianEntity implements GuardianBody {
    private final EntityChaosGuardian host;
    private final Flight flight = new Flight();
    private final Charge charge = new Charge();

    DraconicGuardianBody(EntityChaosGuardian host) {
        super(DEContent.ENTITY_DRACONIC_GUARDIAN.get(), host.level());
        this.host = host;
    }

    // The untracked body poses the parts. Only the parent integrates legacy flight.
    @Override public void move(MoverType type, Vec3 motion) {}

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
        if (distanceToSqr(host) > 32 * 32) ringBufferIndex = -1;
        setDeltaMovement(host.getDeltaMovement().scale(1 / 1.5));
        yRotA = 0;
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
        }
        ((DraconicPhaseAccess) getPhaseManager()).engender$setPhase(phase);
        super.aiStep();
        if (level().isClientSide() && host.isAlive()) updateWingbeat();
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
        @Override public Vec3 getTargetLocation() { return null; }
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
