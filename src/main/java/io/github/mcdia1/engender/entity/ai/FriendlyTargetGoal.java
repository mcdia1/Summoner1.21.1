package io.github.mcdia1.engender.entity.ai;

import io.github.mcdia1.engender.entity.base.EntityFriendlyCreature;
import io.github.mcdia1.engender.entity.tier6.EntityChaosGuardian;
import java.util.Comparator;
import java.util.EnumSet;
import java.util.UUID;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.Goal;

/** Separate instances let the selector arbitrate retaliation, owner defence, assist and idle search. */
public final class FriendlyTargetGoal extends Goal {
    public enum Trigger { RETALIATE, DEFEND, ASSIST, NEAREST }

    private final EntityFriendlyCreature mob;
    private final Trigger trigger;
    private LivingEntity candidate;
    private UUID leader;
    private int observed = -1;
    private int timestamp;

    public FriendlyTargetGoal(EntityFriendlyCreature mob, Trigger trigger) {
        this.mob = mob;
        this.trigger = trigger;
        setFlags(EnumSet.of(Flag.TARGET));
    }

    @Override
    public boolean canUse() {
        if (!mob.combatReady()) return false;
        if (trigger == Trigger.NEAREST) {
            if (mob.getTarget() != null) return false;
            if (mob instanceof EntityChaosGuardian guardian) {
                candidate = guardian.nearestHostile();
                return candidate != null;
            }
            double range = mob.getAttributeValue(Attributes.FOLLOW_RANGE);
            candidate = mob.level().getEntitiesOfClass(LivingEntity.class, mob.getBoundingBox().inflate(range),
                    target -> !target.isInvisible() && mob.validTarget(target)
                            && mob.distanceTo(target) <= range * (target.isCrouching() ? 0.8 : 1)
                            && mob.hasLineOfSight(target))
                    .stream().min(Comparator.comparingDouble(mob::distanceToSqr)).orElse(null);
            if (candidate == null && mob.getOwnerUUID() != null) {
                var partners = mob.level().getEntitiesOfClass(EntityFriendlyCreature.class,
                        mob.getBoundingBox().inflate(range), partner -> partner.trainingWith(mob)
                                && mob.distanceTo(partner) <= range && mob.validMeleeTarget(partner));
                if (!partners.isEmpty()) candidate = partners.get(mob.getRandom().nextInt(partners.size()));
            }
            return candidate != null;
        }
        LivingEntity subject = trigger == Trigger.RETALIATE ? mob : mob.getOwner();
        if (subject == null || (subject != mob && mob.isBaby())) return false;
        boolean assist = trigger == Trigger.ASSIST;
        timestamp = assist ? subject.getLastHurtMobTimestamp() : subject.getLastHurtByMobTimestamp();
        if (subject.getUUID().equals(leader) && timestamp == observed) return false;
        leader = subject.getUUID();
        candidate = assist ? subject.getLastHurtMob() : subject.getLastHurtByMob();
        if (mob.validTarget(candidate)) return true;
        candidate = null;
        observed = timestamp;
        return false;
    }

    @Override
    public void start() {
        observed = timestamp;
        mob.setTarget(candidate);
    }

    @Override
    public boolean canContinueToUse() {
        return mob.combatReady() && mob.getTarget() == candidate && mob.validMeleeTarget(candidate)
                && (trigger == Trigger.NEAREST || trigger == Trigger.RETALIATE
                    || (!mob.isBaby() && leader.equals(mob.getOwnerUUID())))
                && mob.distanceTo(candidate) <= mob.getAttributeValue(Attributes.FOLLOW_RANGE);
    }

    @Override
    public void stop() {
        if (mob.getTarget() == candidate) {
            mob.setTarget(null);
            mob.getNavigation().stop();
        }
        candidate = null;
    }
}
