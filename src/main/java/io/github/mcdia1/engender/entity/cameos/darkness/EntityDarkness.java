package io.github.mcdia1.engender.entity.cameos.darkness;

import io.github.mcdia1.engender.dialogue.Dialogue;
import io.github.mcdia1.engender.dialogue.Translations;
import io.github.mcdia1.engender.entity.BeamHitbox;
import io.github.mcdia1.engender.entity.base.MultipartBoss;
import io.github.mcdia1.engender.entity.tier6.GuardianDamage;
import io.github.mcdia1.engender.music.BossTheme;
import io.github.mcdia1.engender.registry.EngenderRegistries;
import java.util.ArrayDeque;
import java.util.HashSet;
import java.util.Set;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.util.Mth;
import net.minecraft.world.BossEvent;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.ExperienceOrb;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.MoverType;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.boss.enderdragon.EndCrystal;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.GameRules;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/** Trial (0), rally (1), true form (2) and death (3) share one authoritative health value. */
public final class EntityDarkness extends MultipartBoss implements BeamHitbox.Handler {
    private static final float POWER = 800;
    private final BeamHitbox lesserBeam = new BeamHitbox("bob", 2);
    private final ArrayDeque<Vec3> route = new ArrayDeque<>();
    private final Set<EndCrystal> crystals = new HashSet<>();
    private int healTime = 300, speechDelay = 200, said, moveTicks, lastHit, deathPhase, paidWave;
    private boolean rebuildRoute;

    public EntityDarkness(EntityType<? extends EntityDarkness> type, Level level) {
        super(type, level, 12000, 1.25, 12,12, 12,12, 16,16, 8,8, 8,8, 8,8, 8,8, 8,8);
        noPhysics = true;
        noCulling = true;
        bar.setColor(BossEvent.BossBarColor.PINK);
    }

    public int phase() { return variant(); }
    public int moveSet() { return action(); }
    public BeamHitbox lesserBeam() { return lesserBeam; }
    @Override protected BossTheme music(Player listener) { return BossTheme.darkness(phase()); }
    @Override public boolean fireImmune() { return true; }
    @Override public boolean canBeAffected(MobEffectInstance effect) { return false; }
    @Override protected int bodySlot() { return 2; }
    @Override protected SoundEvent getAmbientSound() { return SoundEvents.ENDER_DRAGON_AMBIENT; }
    @Override protected SoundEvent getHurtSound(DamageSource source) { return SoundEvents.ENDER_DRAGON_HURT; }

    @Override protected float partDamage(int slot, DamageSource source, float amount) {
        if ("infinity".equals(source.getMsgId())) amount = Math.max(amount, 500);
        float adjusted = (amount - 5) * (slot == 0 ? 1 : .25F);
        return adjusted < 2 ? 0 : adjusted;
    }

    @Override protected void actuallyHurt(DamageSource source, float amount) {
        if (source.is(DamageTypeTags.BYPASSES_INVULNERABILITY) || GuardianDamage.bypassesDefense(source)) {
            super.actuallyHurt(source, amount);
            return;
        }
        float factor = Mth.clamp((tickCount - lastHit) / 20F, .1F, 1);
        lastHit = tickCount;
        setHealth(getHealth() - amount * factor);
    }

    @Override protected void afterPartHit(DamageSource source, float lost) {
        if (lost > 0 && source.getEntity() instanceof LivingEntity attacker && validTarget(attacker)) setTarget(attacker);
    }

    private void setPhase(int value) {
        variant(Mth.clamp(value, 0, 3));
        getAttribute(Attributes.MOVEMENT_SPEED).setBaseValue(phase() == 1 ? 0 : phase() == 2 ? 2 : 1.25);
        getAttribute(Attributes.ATTACK_DAMAGE).setBaseValue(phase() == 2 ? 20 : 10);
    }

    private void phaseTick(ServerLevel world) {
        if (phase() == 1) {
            if (healTime > 0) {
                heal(POWER * .0025F);
                healTime--;
            } else {
                said &= ~0b11100;
                setPhase(2);
                speak(world, 8, "phase2.start", true);
            }
        } else {
            String prefix = phase() == 0 ? "phase1." : "phase2.";
            if (getHealth() < POWER * .25F) speak(world, 4, prefix + "criticalhealth", true);
            else if (getHealth() < POWER * .5F) speak(world, 3, prefix + "lowhealth", true);
            else if (getHealth() < POWER * .75F) speak(world, 2, prefix + "mediumhealth", true);
            if (phase() == 0 && getHealth() < POWER * .35F) {
                setPhase(1);
                speak(world, 7, "phase2", true);
                for (ServerPlayer player : world.getServer().getPlayerList().getPlayers())
                    new Dialogue(Component.empty(), Component.translatable("message.ageofminecraft.rallying", getName()), false,
                            Dialogue.TEXT_ENEMY, Dialogue.BACKGROUND_NORMAL).sendTo(player);
            }
        }
    }

    private void speak(ServerLevel world, int id, String suffix, boolean once) {
        if (isSilent() || once && (said & (1 << id)) != 0 || !once && speechDelay > 0) return;
        if (once) said |= 1 << id;
        speechDelay = 200 + random.nextInt(800);
        String key = Translations.variant("entity.darkness.dialog." + suffix, id <= 1 ? 10 : 5,
                java.util.random.RandomGenerator.getDefault());
        playSound(SoundEvents.ENDER_DRAGON_GROWL, 30, .7F + random.nextFloat() * .1F);
        Component enemy = getTarget() == null ? Component.empty() : Component.literal(" ").append(getTarget().getName());
        for (ServerPlayer player : world.getServer().getPlayerList().getPlayers())
            new Dialogue(getName(), Component.translatable(key, player.getName(), enemy),
                    once, Dialogue.TEXT_ENEMY, Dialogue.BACKGROUND_NORMAL).sendTo(player);
    }

    private void changeMove(LivingEntity target, int... choices) {
        action(choices[random.nextInt(choices.length)]);
        moveTicks = 0;
        lesserBeam.resetPosition();
        planRoute(target);
    }

    private void planRoute(LivingEntity target) {
        route.clear();
        rebuildRoute = false;
        if (moveSet() == 1 || moveSet() == 2) {
            if (target != null) for (int i = 0; i < 2; i++)
                route.add(target.position().add(random.nextInt(16) - random.nextInt(16), 50,
                        random.nextInt(16) - random.nextInt(16)));
        } else if (moveSet() == 3) {
            if (target != null) route.add(target.position().add(0, -16, 0));
        } else {
            for (int i = 0; i < 20; i++)
                route.add(new Vec3(random.nextInt(150) - random.nextInt(150), 80 + random.nextInt(40),
                        random.nextInt(150) - random.nextInt(150)));
        }
    }

    private void moveTick(ServerLevel world, LivingEntity target) {
        if (rebuildRoute) planRoute(target);
        Vec3 origin = parts[0].position();
        switch (moveSet()) {
            case 1 -> {
                if (target == null || moveTicks > 60) changeMove(target, 0);
                else lesserBeam.setPosition(origin, target.position()).tick(world, this);
            }
            case 2, 5 -> {
                if (target != null) {
                    if (moveSet() == 2 && moveTicks % 20 == 0)
                        EntityDarkProjectile.launch(world, this, origin, target, phase() > 1 ? 1 : 0);
                    if (moveTicks % 2 == 0 && (moveSet() == 5 || random.nextInt(5) == 0))
                        EntityDarkProjectile.launch(world, this, origin, target, 2);
                }
                if (target == null || moveTicks > 60) changeMove(target, 0, moveSet() == 2 ? 5 : 2);
            }
            case 3 -> {
                if (route.isEmpty() || moveTicks > 200) changeMove(target, 0, 1, 2, 5);
            }
            default -> {
                if (moveTicks > 200) changeMove(target, 1, 2, 3, 5);
            }
        }
        moveTicks++;
        if (phase() == 1) setDeltaMovement(Vec3.ZERO);
        else if (!route.isEmpty()) {
            Vec3 to = route.peek();
            if (position().distanceToSqr(to) <= 16 || !world.hasChunkAt(BlockPos.containing(to))) route.removeFirst();
            else {
                getNavigation().stop();
                flyTo(to, phase() == 2 ? 2 : 1.25, .12);
                Vec3 delta = to.subtract(position());
                setYRot((float) Math.atan2(delta.x, -delta.z) * Mth.RAD_TO_DEG);
                yBodyRot = getYRot();
            }
        }
    }

    @Override public void onBlockCollision(BlockPos pos) {
        if (tickCount % 2 == 0 && level() instanceof ServerLevel world)
            world.explode(this, pos.getX(), pos.getY(), pos.getZ(), 10, Level.ExplosionInteraction.NONE);
    }

    @Override public void onEntityCollision(Entity entity) {
        if (tickCount % 2 != 0 || !(entity instanceof LivingEntity target) || !validTarget(target)) return;
        boolean player = entity instanceof Player;
        if (!player && tickCount % 4 == 0)
            level().explode(this, entity.getX(), entity.getY(), entity.getZ(), 1, Level.ExplosionInteraction.NONE);
        float power = phase() > 1 ? 2 : 1;
        DarkDamage.hit(target, this, this, phase() > 1, power, power, !player);
    }

    private void locateParts() {
        double size = 2.5 * getFittness();
        Vec3 front = Vec3.directionFromRotation(0, getYRot() + 180).scale(size);
        Vec3 side = new Vec3(front.z, 0, -front.x);
        Vec3 p = position();
        place(0, p.add(front.scale(6.5)).add(0, size, 0));
        place(1, p.add(front.scale(5.5)).add(0, size, 0));
        place(2, p.add(front.scale(.5)));
        for (int i = 0; i < 3; i++) place(i + 3, p.add(front.scale(-3.5 - 2 * i)).add(0, 1.5 * size, 0));
        place(6, p.add(side.scale(4.5)).add(0, 2 * size, 0));
        place(7, p.add(side.scale(-4.5)).add(0, 2 * size, 0));
    }

    private void contact(ServerLevel world) {
        Set<LivingEntity> hit = new HashSet<>();
        for (int i : new int[]{0,1,2,6,7}) {
            AABB area = parts[i].getBoundingBox().inflate(1);
            if (i >= 6) area = area.move(0, -2, 0);
            for (LivingEntity target : world.getEntitiesOfClass(LivingEntity.class, area, this::validTarget)) {
                if (i < 3 && hit.add(target)) target.hurt(damageSources().mobAttack(this), phase() > 1 ? 50 : 15);
                if (i == 2 || i >= 6) {
                    Vec3 d = target.position().subtract(position()).multiply(1, 0, 1);
                    target.push(d.x * 4 / Math.max(1, d.lengthSqr()), .2, d.z * 4 / Math.max(1, d.lengthSqr()));
                }
            }
        }
    }

    public Iterable<EndCrystal> visibleCrystals() { return crystals; }

    // The server alone heals and damages. Only tracked crystals can have a visible link.
    private void clientEffects() {
        if (tickCount % 10 == 0) {
            crystals.clear();
            crystals.addAll(level().getEntitiesOfClass(EndCrystal.class, getBoundingBox().inflate(256)));
        }
        if (phase() == 1) {
            for (int i = 0; i < 4; i++) level().addParticle(EngenderRegistries.POWER_UP.get(),
                    getX(), getY() + 3, getZ(), random.nextGaussian() * 8, random.nextGaussian() * 6,
                    random.nextGaussian() * 8);
        }
    }

    private void crystals(ServerLevel world) {
        for (EndCrystal crystal : Set.copyOf(crystals)) {
            if (crystal.isRemoved()) {
                crystals.remove(crystal);
                if (crystal.getRemovalReason() == RemovalReason.KILLED)
                    parts[0].hurt(damageSources().explosion(crystal, null), 100);
            } else if (crystal.tickCount % 10 == 0 && isAlive()) heal(5);
        }
        if (random.nextInt(10) == 0 && isAlive()) {
            crystals.clear();
            crystals.addAll(world.getEntitiesOfClass(EndCrystal.class, getBoundingBox().inflate(256)));
        }
    }

    @Override public void aiStep() {
        super.aiStep();
        locateParts();
        if (level().isClientSide() && isAlive()) clientEffects();
        if (!(level() instanceof ServerLevel world) || !isAlive()) return;
        if ((said & (1 << 5)) == 0) speak(world, 5, phase() == 0 ? "phase1.spawn" : "phase2.spawn", true);
        phaseTick(world);
        if (speechDelay > 0) speechDelay--;
        if (speechDelay == 0 && phase() != 1) {
            boolean idle = enemy() == null;
            speak(world, idle ? 0 : 1, (phase() == 0 ? "phase1." : "phase2.") + (idle ? "idle" : "incombat"), false);
        }
        if (!combatReady()) {
            lesserBeam.resetPosition();
            focus(null);
            return;
        }
        crystals(world);
        if (!isAlive()) return;
        LivingEntity victim = enemy();
        focus(victim);
        moveTick(world, victim);
        if (hurtTime == 0) contact(world);
    }

    @Override public void die(DamageSource source) {
        if (dead || isRemoved()) return;
        super.die(source);
        if (!dead) return;
        deathPhase = phase();
        setPhase(3);
        clearCombat();
    }

    private void clearCombat() {
        lesserBeam.resetPosition();
        crystals.clear();
        route.clear();
    }

    @Override public void onRemovedFromLevel() {
        clearCombat();
        bar.removeAllPlayers();
        super.onRemovedFromLevel();
    }

    @Override protected int experienceTick() { return 200; }
    @Override protected int getBaseExperienceReward() { return 2400; }
    @Override protected int corpseDuration() { return 200; }

    @Override protected void tickDeath() {
        setNoGravity(true);
        setDeltaMovement(Vec3.ZERO);
        if (level() instanceof ServerLevel world) {
            int age = deathTime + 1;
            if (age == 1) {
                speak(world, 9, deathPhase == 0 ? "phase1.dying" : deathPhase == 1 ? "phase2.prematuredeath" : "phase2.dying", true);
                world.levelEvent(1028, blockPosition(), 0);
            }
            move(MoverType.SELF, new Vec3(0, .1, 0));
            setYRot(getYRot() + 20);
            yBodyRot = getYRot();
            if (age >= 180) world.sendParticles(ParticleTypes.EXPLOSION_EMITTER, getX(), getY() + 2, getZ(), 1, 4, 2, 4, 0);
            if (age > 150 && age <= 200 && age % 5 == 0 && age > paidWave) {
                paidWave = age;
                if (shouldDropLoot() && world.getGameRules().getBoolean(GameRules.RULE_DOMOBLOOT))
                    ExperienceOrb.award(world, position(), 960);
            }
            if (age == 200) speak(world, 10, deathPhase == 0 ? "phase1.death" : "phase2.death", true);
        }
        locateParts();
        super.tickDeath();
    }

    @Override public void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        tag.putFloat("dragonHealth", getHealth());
        tag.putInt("dragonPhase", phase());
        tag.putInt("dragonMove", moveSet());
        tag.putInt("MoveTicks", moveTicks);
        tag.putInt("Rally", healTime);
        tag.putInt("Said", said);
        tag.putInt("SpeechDelay", speechDelay);
        tag.putInt("DeathPhase", deathPhase);
        tag.putInt("PaidWave", paidWave);
    }

    @Override public void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        clearCombat();
        if (tag.contains("dragonHealth") && Float.isFinite(tag.getFloat("dragonHealth")))
            setHealth(Mth.clamp(tag.getFloat("dragonHealth"), 0, POWER));
        int phase = Mth.clamp(tag.getInt("dragonPhase"), 0, 3);
        setPhase(getHealth() <= 0 ? 3 : Math.min(phase, 2));
        action(Mth.clamp(tag.getInt("dragonMove"), 0, 5));
        moveTicks = Mth.clamp(tag.getInt("MoveTicks"), 0, 201);
        healTime = tag.contains("Rally") ? Mth.clamp(tag.getInt("Rally"), 0, 300) : 300;
        said = tag.getInt("Said");
        speechDelay = Mth.clamp(tag.getInt("SpeechDelay"), 0, 999);
        deathPhase = Mth.clamp(tag.contains("DeathPhase") ? tag.getInt("DeathPhase") : phase, 0, 2);
        paidWave = Mth.clamp(tag.getInt("PaidWave"), 0, 200);
        rebuildRoute = true;
    }
}
