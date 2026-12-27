package io.github.mcdia1.engender.entity.tier5;

import io.github.mcdia1.engender.compat.LegacyUuid;
import io.github.mcdia1.engender.entity.base.EntityFriendlyCreature;
import io.github.mcdia1.engender.entity.base.FlyingBoss;
import io.github.mcdia1.engender.item.LearningBook;
import io.github.mcdia1.engender.music.BossTheme;
import io.github.mcdia1.engender.registry.FriendlyEntities;
import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.LargeFireball;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.Vec3;

public final class EntityGhasther extends FlyingBoss {
    private enum Attack {
        REGULAR(20, 40), SPREAD(40, 40), BOMBARD(140, 60), CATCH(80, 40),
        MACHINEGUN(80, 80), PEPPER(80, 40), TRISHOT(60, 40), GHASTCALL(80, 80), RANDOM(140, 60);

        final int duration, cooldown;
        Attack(int duration, int cooldown) { this.duration = duration; this.cooldown = cooldown; }
    }

    private Attack attack = Attack.REGULAR;
    private int timer, damageTaken, courseDelay, power = 5;
    private Vec3 destination;
    private UUID tracked;
    private boolean resume;

    public EntityGhasther(EntityType<? extends EntityGhasther> type, Level level) {
        super(type, level, 100, .75);
    }

    @Override protected BossTheme music(Player listener) { return BossTheme.ghasther(isAlliedTo(listener)); }
    @Override protected boolean canRide(Player player) { return !isBaby() && !isWild() && isAlliedTo(player); }
    @Override public boolean fireImmune() { return true; }
    @Override public float modelScale() { return 9; }
    @Override protected int corpseDuration() { return 340; }
    @Override protected int experienceTick() { return 340; }
    @Override protected int getBaseExperienceReward() { return super.getBaseExperienceReward() * 5; }

    @Override public boolean hurt(DamageSource source, float amount) {
        boolean reflected = source.getDirectEntity() instanceof LargeFireball && source.getEntity() instanceof Player;
        float before = getHealth();
        boolean hit = super.hurt(source, reflected ? 1000 : amount);
        if (hit && !reflected) damageTaken += Math.max(0, (int)(before - getHealth()));
        return hit;
    }

    private void choose() {
        if (damageTaken > 20) attack = getHealth() <= getMaxHealth() / 3 ? Attack.RANDOM : Attack.GHASTCALL;
        else attack = switch (random.nextInt(15)) {
            case 1, 2, 3 -> Attack.SPREAD;
            case 4, 5, 6 -> Attack.PEPPER;
            case 7, 8 -> Attack.TRISHOT;
            case 9 -> Attack.BOMBARD;
            case 10 -> Attack.MACHINEGUN;
            default -> Attack.REGULAR;
        };
    }

    private Vec3 scatter(double extent) {
        return new Vec3(random.nextDouble() * 2 - 1, random.nextDouble() * 2 - 1, random.nextDouble() * 2 - 1).scale(extent);
    }

    private void fly(ServerLevel world, LivingEntity target) {
        getNavigation().stop();
        if (getControllingPassenger() instanceof Player player && canRide(player)) {
            setYRot(player.getYRot());
            yBodyRot = yHeadRot = getYRot();
            setDeltaMovement(player.getLookAngle().scale(player.zza * (moraleTicks() > 200 ? .8 : .4)));
            destination = null;
            return;
        }
        if (target != null) {
            getLookControl().setLookAt(target, 30, 30);
            Vec3 diff = target.position().subtract(position());
            yBodyRot = yHeadRot = (float)Math.toDegrees(Math.atan2(-diff.x, diff.z));
            setYRot(yBodyRot);
        }
        if (--courseDelay > 0) return;
        courseDelay = 2 + random.nextInt(5);
        Player owner = getOwner();
        if (destination == null || distanceToSqr(destination) < 1 || distanceToSqr(destination) > 4096) {
            if (owner == null) destination = position().add(random.nextGaussian() * 32, random.nextGaussian() * 32, random.nextGaussian() * 32);
            else if (owner.isCrouching()) destination = owner.position().add(0, 8, 0).add(scatter(4));
            else if (getMainHandItem().getItem() instanceof LearningBook) destination = owner.position().add(0, 8, 0);
            else destination = owner.position().add(0, isBaby() ? 16 : 32, 0).add(scatter(16));
        }
        Vec3 diff = destination.subtract(position());
        Vec3 dir = diff.normalize();
        for (int i = 1; i <= Math.min(64, Math.ceil(diff.length())); ++i) {
            Vec3 step = dir.scale(i);
            BlockPos pos = BlockPos.containing(position().add(step));
            if (!world.hasChunkAt(pos) || world.isOutsideBuildHeight(pos) || !world.noCollision(this, getBoundingBox().move(step))) {
                destination = null;
                return;
            }
        }
        setDeltaMovement(getDeltaMovement().add(dir.scale(moraleTicks() > 200 ? .15 : .075)));
    }

    private void volley(ServerLevel world, LivingEntity target, int count, double spread) {
        Vec3 aim = target.getBoundingBox().getCenter();
        Vec3 mark = position().add(0, 1, 0).add(aim.subtract(position()).normalize().scale(isBaby() ? 1.5 : 3));
        for (int i = 0; i < count; ++i) {
            Vec3 direction = attack == Attack.RANDOM ? scatter(32)
                    : aim.subtract(mark).add(i == 1 ? Vec3.ZERO : scatter(spread));
            if (direction.lengthSqr() < 1e-6) continue;
            LargeFireball shot = new LargeFireball(world, this, direction.normalize(), power);
            shot.getPersistentData().putInt("ageofminecraft:power", power);
            shot.getPersistentData().putBoolean("ageofminecraft:ghasther", true);
            shot.setPos(mark);
            world.addFreshEntity(shot);
        }
        playSound(SoundEvents.GHAST_SHOOT, 10, .875F);
    }

    private void callGhasts(ServerLevel world) {
        int attempts = Math.min(200, (int)(getMaxHealth() - getHealth()));
        for (int h = 0; h <= attempts; h++) {
            for (int i = 0; i < 10; i++) {
                if (random.nextInt(100) != 0) continue;
                BlockPos point = blockPosition().offset((16 + random.nextInt(49)) * (random.nextInt(3) - 1), 0,
                        (16 + random.nextInt(49)) * (random.nextInt(3) - 1));
                if (!world.hasChunkAt(point)) continue;
                BlockPos pos = world.getHeightmapPos(Heightmap.Types.MOTION_BLOCKING, point);
                if (!world.getBlockState(pos.below()).isFaceSturdy(world, pos.below(), Direction.UP)
                        || world.getNearestPlayer(pos.getX(), pos.getY(), pos.getZ(), 7, false) != null) continue;
                var ally = FriendlyEntities.GHAST.get().create(world);
                if (ally == null) continue;
                ally.moveTo(pos, 0, 0);
                if (!world.noCollision(ally) || !world.getWorldBorder().isWithinBounds(ally.getBoundingBox())) continue;
                ally.finalizeSpawn(world, world.getCurrentDifficultyAt(pos), MobSpawnType.MOB_SUMMONED, null);
                ally.setBaby(isBaby());
                if (addAlly(world, ally)) break;
            }
        }
    }

    private void advance(ServerLevel world, LivingEntity target) {
        if (++timer <= 0) return;
        if (timer == 10 && attack != Attack.GHASTCALL || attack == Attack.CATCH && timer == 50)
            playSound(SoundEvents.GHAST_WARN, 10, .6F + random.nextFloat() * .4F);
        switch (attack) {
            case REGULAR -> {
                if (timer == 20) {
                    volley(world, target, 1, 0);
                    if (distanceTo(target) <= 10) doHurtTarget(target);
                }
            }
            case PEPPER -> { if (timer > 30 && timer % 10 == 0) volley(world, target, 1, 0); }
            case TRISHOT -> { if (timer % 20 == 0) volley(world, target, 1, 0); }
            case SPREAD -> { if (timer == 40) volley(world, target, 7 + random.nextInt(3), 4); }
            case CATCH -> { if (timer == 40 || timer == 80) volley(world, target, 7, 4); }
            case BOMBARD -> { if (timer > 20 && timer % 3 == 0) volley(world, target, 1, 1); }
            case MACHINEGUN -> { if (timer > 20) volley(world, target, 1, 0); }
            case RANDOM -> { if (timer > 20 && timer % 10 == 0) volley(world, target, 1, 32); }
            case GHASTCALL -> {
                if (timer == 40) playSound(SoundEvents.GHAST_HURT, 10, .6F);
                if (timer == 80) callGhasts(world);
            }
        }
        if (timer >= attack.duration) {
            timer = -attack.cooldown;
            if (attack == Attack.GHASTCALL || attack == Attack.RANDOM) damageTaken = 0;
            choose();
        }
    }

    private void scream(LivingEntity target) {
        if (target != null && distanceToSqr(target) < 2048 && getSpecialAttackTimer() == 0) setSpecialAttackTimer(1200);
        if (getSpecialAttackTimer() <= 1100) return;
        if (tickCount % 10 == 0) playSound(SoundEvents.GHAST_HURT, 10, .75F);
        for (LivingEntity hit : enemies(64)) {
            if (getSpecialAttackTimer() > 1190 && hit instanceof PathfinderMob mob && !(hit instanceof EntityFriendlyCreature)) {
                Vec3 away = mob.position().add(mob.position().subtract(position()).normalize().scale(12));
                mob.getNavigation().moveTo(away.x, away.y, away.z, 1.5);
            }
            hit.hurt(damageSources().indirectMagic(this, this), .25F);
            hit.push(random.nextGaussian() * .05, random.nextGaussian() * .05, random.nextGaussian() * .05);
        }
    }

    @Override public void aiStep() {
        super.aiStep();
        if (!(level() instanceof ServerLevel world) || !isAlive()) return;
        if (!combatReady()) {
            focus(null);
            variant(0);
            return;
        }
        if (resume) {
            resume = false;
            if (tracked != null && world.getEntity(tracked) instanceof LivingEntity saved
                    && validTarget(saved) && distanceToSqr(saved) < 10000) setTarget(saved);
        }
        LivingEntity target = enemy();
        Player owner = getOwner();
        if (target == null && owner != null && tickCount % 10 == 0) {
            double best = 256;
            for (LivingEntity threat : enemies(100)) {
                double d = owner.distanceToSqr(threat);
                if (d <= best && hasLineOfSight(threat)) {
                    best = d;
                    target = threat;
                }
            }
            setTarget(target);
        }
        fly(world, target);
        if (isHero()) scream(target);
        focus(target);
        if (target == null) {
            tracked = null;
            timer = Math.min(timer, 0);
        } else if (distanceToSqr(target) < 10000) {
            if (!target.getUUID().equals(tracked)) {
                tracked = target.getUUID();
                timer = Math.min(timer, 0);
                choose();
            }
            if (tickCount % 10 == 0) tryMelee(target);
            if (hasLineOfSight(target)) {
                advance(world, target);
                if (moraleTicks() > 200 && validTarget(target)) advance(world, target);
            } else if (timer > 0) timer--;
        } else if (timer > 0) timer--;
        variant(timer > 10 || getSpecialAttackTimer() > 1100 ? 1 : 0);
    }

    @Override protected void tickDeath() {
        if (level() instanceof ServerLevel world) {
            if (deathTime == 0) setDeltaMovement(0, 2, 0);
            if (deathTime % 60 == 0) playSound(SoundEvents.GHAST_HURT, 10, .7F);
            world.sendParticles(deathTime >= 300 ? ParticleTypes.EXPLOSION_EMITTER : ParticleTypes.EXPLOSION,
                    getX(), getY() + 4, getZ(), 1, 4, 4, 4, 0);
        }
        super.tickDeath();
    }

    @Override public void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        tag.putInt("ExplosionPower", power);
        tag.putString("Behaviour", attack.name());
        tag.putInt("AttackTimer", timer);
        tag.putInt("ScreamDamage", damageTaken);
        if (tracked != null) tag.putUUID("AttackTarget", tracked);
    }

    @Override public void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        power = tag.contains("ExplosionPower") ? Math.clamp(tag.getInt("ExplosionPower"), 0, 127) : 5;
        attack = Attack.REGULAR;
        for (Attack value : Attack.values()) if (value.name().equals(tag.getString("Behaviour"))) attack = value;
        timer = Math.clamp(tag.getInt("AttackTimer"), -80, attack.duration - 1);
        damageTaken = Math.max(0, tag.getInt("ScreamDamage"));
        tracked = LegacyUuid.read(tag, "AttackTarget");
        resume = tracked != null;
        destination = null;
    }
}
