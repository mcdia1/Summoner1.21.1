package io.github.mcdia1.engender.entity.tier6;

import io.github.mcdia1.engender.compat.draconicevolution.DraconicCompat;
import io.github.mcdia1.engender.entity.base.EntityFriendlyCreature;
import io.github.mcdia1.engender.entity.projectile.StormSkull;
import io.github.mcdia1.engender.entity.tier4.EntityEnderman;
import io.github.mcdia1.engender.registry.EngenderSounds;
import io.github.mcdia1.engender.registry.FriendlyEntities;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.Mth;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.monster.EnderMan;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.common.Tags;

final class StormParts {
    // Local right, vertical, forward, yaw. The slot order is stable in NBT.
    private static final int[][] CORE = {
            {0,0,7,0}, {-20,10,4,30}, {20,10,4,-30}, {0,-12,0,-60}, {2,-8,0,60},
            {8,8,0,-120}, {-5,4,0,105}, {0,3,0,-180}, {12,10,0,-120}, {-12,10,0,120}};
    private static final int[][] SEVERED = {
            {0,0,7,0}, {-7,0,7,10}, {7,0,7,-10}, {0,-2,0,-30}, {4,-1,0,90},
            {2,4,0,-130}, {-5,3,0,120}, {0,2,0,-100}};
    private static final int[] THRESHOLD = {0,1000,2000,9000,7500,5000,4000,3000,11500,10000};
    private static final int[] DETACH = {300,200,180,80,100,150,150,180,110,180};
    private final StormPart[] parts = new StormPart[10];
    private final float[] health = new float[10];
    private final int[] cooldown = new int[3];
    private int deathMask;

    void beginDeath() {
        deathMask = 0;
        for (int i = 0; i < parts.length; i++) {
            if (parts[i] != null && parts[i].isAlive()) deathMask |= 1 << i;
        }
    }

    void unlink(int i, StormPart part) {
        if (parts[i] == part) {
            health[i] = part.getHealth();
            parts[i] = null;
        }
    }

    private void remove(int i) {
        StormPart part = parts[i];
        if (part != null) {
            unlink(i, part);
            part.discard();
        }
    }

    void clear() {
        for (int i = 0; i < parts.length; i++) remove(i);
    }

    void save(CompoundTag tag) {
        for (int i = 0; i < parts.length; i++)
            tag.putFloat("PartHealth" + i, parts[i] == null ? health[i] : parts[i].getHealth());
        tag.putIntArray("HeadCooldown", cooldown);
        tag.putInt("DeathParts", deathMask);
    }

    void load(CompoundTag tag) {
        clear();
        for (int i = 0; i < health.length; i++) health[i] = tag.getFloat("PartHealth" + i);
        deathMask = tag.getInt("DeathParts");
        int[] old = tag.getIntArray("HeadCooldown");
        for (int i = 0; i < cooldown.length; i++) cooldown[i] = i < old.length ? Mth.clamp(old[i], 0, 60) : 0;
    }

    // Use the networked entity yaw on both sides. LivingEntity.yBodyRot is simulated separately.
    static Vec3 anchor(Vec3 origin, float yaw, boolean severed, int slot) {
        int[][] layout = severed ? SEVERED : CORE;
        if (slot < 0 || slot >= layout.length) return origin;
        int[] offset = layout[slot];
        Vec3 forward = Vec3.directionFromRotation(0, yaw);
        Vec3 right = new Vec3(forward.z, 0, -forward.x);
        return origin.add(right.scale(offset[0])).add(0, offset[1], 0).add(forward.scale(offset[2]));
    }

    void tick(ServerLevel level, EntityWitherStorm body, int deathAge) {
        int[][] layout = body.severed() ? SEVERED : CORE;
        Map<LivingEntity, Float> hits = new LinkedHashMap<>();
        boolean combat = deathAge == 0 && body.combatReady();
        List<LivingEntity> candidates = null;
        for (int i = 0; i < parts.length; i++) {
            if (i >= layout.length || i >= 8 && body.growth() < 50000
                    || (deathAge > 0 ? body.severed() || deathAge >= DETACH[i] || (deathMask & (1 << i)) == 0
                            : !body.severed() && body.totalHealth() <= THRESHOLD[i])) {
                remove(i);
                continue;
            }
            int[] offset = layout[i];
            Vec3 pos = anchor(body.position(), body.getYRot(), body.severed(), i);
            if (!level.hasChunkAt(BlockPos.containing(pos))) {
                remove(i);
                continue;
            }
            StormPart part = parts[i];
            if (part == null || part.isRemoved()) {
                EntityType<StormPart> type = (i < 3 ? FriendlyEntities.STORM_HEAD :
                        i < 8 ? FriendlyEntities.STORM_ARM : FriendlyEntities.STORM_MAW).get();
                part = type.create(level);
                if (part == null) continue;
                part.bind(body, i);
                part.moveTo(pos, body.getYRot() + offset[3], 0);
                if (Float.isFinite(health[i]) && health[i] > 0) part.setHealth(health[i]);
                if (!level.addFreshEntity(part)) continue;
                parts[i] = part;
            }
            part.setPos(pos);
            part.setYRot(body.getYRot() + offset[3]);
            part.yBodyRot = part.getYRot();
            part.setYHeadRot(part.getYRot());
            if (!combat) continue;
            LivingEntity target = body.getTarget();
            double range = part.getAttributeValue(Attributes.FOLLOW_RANGE);
            if (!body.validTarget(target) || part.distanceToSqr(target) > range * range) {
                if (candidates == null) candidates = level.getEntitiesOfClass(LivingEntity.class,
                        body.getBoundingBox().inflate(280), body::validTarget);
                target = candidates.stream().filter(t -> t.isAlive() && t.distanceToSqr(pos) <= range * range)
                        .min(Comparator.comparingDouble(t -> t.distanceToSqr(pos))).orElse(null);
            }
            if (i < 3) head(level, body, part, target, i, hits);
            else if (target != null && part.distanceToSqr(target) < 2916 && part.hasLineOfSight(target)
                    && (body.tickCount + part.getId()) % (30 + body.getRandom().nextInt(10)) == 0) {
                float damage = (float) part.getAttributeValue(Attributes.ATTACK_DAMAGE);
                for (LivingEntity victim : level.getEntitiesOfClass(LivingEntity.class,
                        target.getBoundingBox().inflate(i < 8 ? 3 : 6), body::validTarget))
                    hits.merge(victim, damage, Math::max);
                part.playSound(EngenderSounds.WITHER_STORM_TENTACLE_WHACK.value(), 4, 1);
            }
        }
        hits.forEach((target, damage) -> {
            if (body.validTarget(target)) target.hurt(body.damageSources().mobAttack(body), damage);
        });
    }

    private static boolean edible(Mob mob) {
        return !(mob instanceof EntityFriendlyCreature || mob instanceof StormPart)
                && mob.getType() != EntityType.ENDERMAN && !mob.getType().is(Tags.EntityTypes.BOSSES)
                && !DraconicCompat.isDraconicEntity(mob);
    }

    private void head(ServerLevel level, EntityWitherStorm body, StormPart head, LivingEntity target, int i,
                      Map<LivingEntity, Float> hits) {
        if (cooldown[i] > 0) --cooldown[i];
        if (target != null) {
            head.lookAt(target, 180, 90);
            Vec3 mouth = head.position().add(0, 2, 0).add(head.getLookAngle().scale(5));
            if (cooldown[i] == 0 && head.hasLineOfSight(target)) {
                level.addFreshEntity(StormSkull.aimed(body, mouth, target.getEyePosition().subtract(mouth), 50));
                head.open(5);
                cooldown[i] = 60;
            }
            if (head.distanceToSqr(target) < 512 && (body.tickCount + head.getId()) % 10 == 0) {
                hits.merge(target, 50F, Math::max);
                head.open(5);
            }
            boolean boss = target.getType().is(Tags.EntityTypes.BOSSES) || DraconicCompat.isDraconicEntity(target);
            if (!boss) target.addEffect(new MobEffectInstance(MobEffects.WITHER, MobEffectInstance.INFINITE_DURATION, 1), body);
            if (target instanceof EnderMan || target instanceof EntityEnderman) {
                ((Mob) target).setTarget(body);
                if (body.getRandom().nextInt(500) == 0) {
                    boolean stolen = false;
                    if (target instanceof EnderMan ender && ender.getCarriedBlock() == null) {
                        ender.setCarriedBlock(Blocks.OBSIDIAN.defaultBlockState());
                        stolen = true;
                    } else if (target instanceof EntityEnderman friend) stolen = friend.takeStormObsidian();
                    if (stolen) head.hurt(body.damageSources().mobAttack(target), 2500);
                }
            } else if (!boss && !(target instanceof EntityFriendlyCreature friend && friend.isHero())) {
                pull(target, mouth, .25);
            }
            double radius = Math.min(128, body.growth() / 25000D + 4);
            for (Mob mob : level.getEntitiesOfClass(Mob.class, target.getBoundingBox().inflate(radius),
                    m -> m != target && edible(m) && body.validTarget(m))) pull(mob, mouth, .5625);
        }
        for (Mob mob : level.getEntitiesOfClass(Mob.class, head.getBoundingBox().inflate(4),
                m -> edible(m) && body.validTarget(m) && head.distanceToSqr(m) <= 100)) {
            int h = (int) mob.getBbHeight(), w = (int) mob.getBbWidth();
            int food = 1 + (int) mob.getMaxHealth() + h * h + w * w;
            mob.discard();
            body.consume(food, food);
            head.open(2);
        }
    }

    private static void pull(LivingEntity victim, Vec3 mouth, double acceleration) {
        victim.setDeltaMovement(victim.getDeltaMovement().scale(.5)
                .add(mouth.subtract(victim.position()).normalize().scale(acceleration)));
        victim.hasImpulse = true;
    }
}
