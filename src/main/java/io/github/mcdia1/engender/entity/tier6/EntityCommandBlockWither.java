package io.github.mcdia1.engender.entity.tier6;

import io.github.mcdia1.engender.compat.draconicevolution.DraconicCompat;
import io.github.mcdia1.engender.compat.LegacyUuid;
import io.github.mcdia1.engender.entity.ai.FollowLeaderGoal;
import io.github.mcdia1.engender.entity.base.EntityFriendlyCreature;
import io.github.mcdia1.engender.entity.base.FlyingBoss;
import io.github.mcdia1.engender.entity.projectile.StormSkull;
import io.github.mcdia1.engender.entity.tier3.EntitySkeleton;
import io.github.mcdia1.engender.entity.tier4.EntityEnderman;
import io.github.mcdia1.engender.music.BossTheme;
import io.github.mcdia1.engender.registry.EngenderAttributes;
import io.github.mcdia1.engender.registry.EngenderSounds;
import io.github.mcdia1.engender.registry.FriendlyEntities;
import java.nio.charset.StandardCharsets;
import java.util.Objects;
import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.BossEvent;
import net.minecraft.world.DifficultyInstance;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageTypes;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityDimensions;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.Pose;
import net.minecraft.world.entity.SpawnGroupData;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.item.FallingBlockEntity;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.monster.AbstractSkeleton;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.ServerLevelAccessor;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.common.Tags;
import net.neoforged.neoforge.event.EventHooks;

/** EEntity 81. Only the pre-transformation mob lives here. */
public final class EntityCommandBlockWither extends StormBoss {
    private static final int THRESHOLD = 12500;
    private int shotDelay, breakDelay;
    private boolean converting, converted, pending, deathNotified, droppedBlock;
    private boolean verifyReceipt = true;
    private UUID successor;

    public EntityCommandBlockWither(EntityType<? extends EntityCommandBlockWither> type, Level level) {
        super(type, level, 500, .35);
    }

    @Override public SpawnGroupData finalizeSpawn(ServerLevelAccessor level, DifficultyInstance difficulty,
                                                  MobSpawnType reason, SpawnGroupData group) {
        SpawnGroupData result = super.finalizeSpawn(level, difficulty, reason, group);
        getAttribute(EngenderAttributes.STRENGTH).setBaseValue(100);
        getAttribute(EngenderAttributes.STAMINA).setBaseValue(100);
        getAttribute(EngenderAttributes.INTELLIGENCE).setBaseValue(24 + random.nextFloat() * 32);
        getAttribute(EngenderAttributes.DEXTERITY).setBaseValue(48 + random.nextFloat() * 32);
        getAttribute(EngenderAttributes.AGILITY).setBaseValue(48 + random.nextFloat() * 32);
        getAttribute(EngenderAttributes.FITTNESS).setBaseValue(1);
        return result;
    }

    @Override protected void registerGoals() {
        super.registerGoals();
        goalSelector.addGoal(2, new FollowLeaderGoal(this, 3, 64, 12));
    }

    @Override public void setGrowingAge(int ticks) { super.setGrowingAge(Math.max(0, ticks)); }
    @Override public boolean fireImmune() { return true; }
    @Override public boolean isPushable() { return false; }
    @Override protected BossTheme music(Player listener) { return BossTheme.COMMAND_BLOCK_WITHER; }
    @Override protected SoundEvent getAmbientSound() {
        return growth() >= 5000 ? EngenderSounds.COMMAND_BLOCK_WITHER_IDLE.value() : SoundEvents.WITHER_AMBIENT;
    }
    @Override protected SoundEvent getHurtSound(DamageSource source) { return SoundEvents.WITHER_HURT; }
    @Override protected SoundEvent getDeathSound() { return SoundEvents.WITHER_DEATH; }
    public void startSummon() { action(1); }

    @Override protected EntityDimensions getDefaultDimensions(Pose pose) {
        EntityDimensions size = super.getDefaultDimensions(pose);
        return growth() >= 1000 ? size.scale(2, 4F / 3.3F).withEyeHeight(size.eyeHeight()) : size;
    }

    @Override public AABB getBoundingBoxForCulling() {
        // Include the back clusters, juvenile arm and, once active, the 128-block tractor beam.
        return getBoundingBox().inflate((growth() >= 6000 ? 132 : 5) * getFittness());
    }

    public double skullHeight() { return 23 / 8D * getFittness() * (isHero() ? 1.05 : 1); }

    private void setGrowth(int value) {
        boolean large = growth() >= 1000;
        variant(Math.max(0, value));
        xpReward = growth();
        getAttribute(Attributes.MAX_HEALTH).setBaseValue(Math.max(300, growth()));
        if (large != (growth() >= 1000)) refreshDimensions();
    }

    private void absorb(int value, float health) {
        if (pending || converting || converted || !isAlive()) return;
        setGrowth(growth() + value);
        heal(health);
        if (growth() >= THRESHOLD) pending = true;
    }

    private boolean canBreak(ServerLevel world, BlockPos pos, BlockState state) {
        return !state.isAir() && !state.hasBlockEntity() && !state.is(Blocks.END_PORTAL_FRAME)
                && state.getDestroySpeed(world, pos) >= 0 && state.canEntityDestroy(world, pos, this)
                && EventHooks.onEntityDestroyBlock(this, pos, state);
    }

    private int offset() { return (2 + random.nextInt(23)) * (random.nextInt(3) - 1); }

    private void terrain(ServerLevel world) {
        boolean breakNow = breakDelay > 0 && --breakDelay == 0;
        if (!EventHooks.canEntityGrief(world, this)) return;
        if (breakNow) {
            boolean broke = false;
            for (BlockPos pos : BlockPos.betweenClosed(blockPosition().offset(-1, 0, -1), blockPosition().offset(1, 3, 1))) {
                if (world.hasChunkAt(pos) && canBreak(world, pos, world.getBlockState(pos)))
                    broke |= world.destroyBlock(pos, true, this);
            }
            if (broke) world.levelEvent(1022, blockPosition(), 0);
        }
        for (int i = 0; i <= Math.min(1500, growth()) && !pending; i++) {
            if (random.nextInt(50) != 0) continue;
            BlockPos pos = blockPosition().offset(offset(), 1 + offset(), offset());
            if (world.isOutsideBuildHeight(pos) || !world.hasChunkAt(pos)
                    || !world.getWorldBorder().isWithinBounds(pos) || !world.canSeeSky(pos.above())) continue;
            BlockState state = world.getBlockState(pos);
            if (!canBreak(world, pos, state)) continue;
            if (state.getFluidState().isEmpty()) {
                FallingBlockEntity falling = FallingBlockEntity.fall(world, pos, state);
                if (falling.isRemoved()) continue;
            } else if (!world.setBlockAndUpdate(pos, Blocks.AIR.defaultBlockState())) continue;
            absorb(3, 3);
        }
    }

    private void pull(Entity entity, double inertia) {
        Vec3 toward = position().add(0, 1.5, 0).subtract(entity.position()).normalize();
        entity.setDeltaMovement(entity.getDeltaMovement().add(toward.scale(inertia)).scale(inertia));
        entity.hurtMarked = true;
    }

    private void debris(ServerLevel world) {
        AABB body = getBoundingBox();
        for (FallingBlockEntity block : world.getEntitiesOfClass(FallingBlockEntity.class, body.inflate(64))) {
            if (pending) return;
            if (block.isRemoved()) continue;
            if (body.intersects(block.getBoundingBox())) {
                block.discard();
                absorb(3, 3);
            } else {
                pull(block, .5);
                for (LivingEntity hit : world.getEntitiesOfClass(LivingEntity.class, block.getBoundingBox(), this::validTarget))
                    hit.hurt(damageSources().inWall(), 1);
            }
        }
        for (ItemEntity drop : world.getEntitiesOfClass(ItemEntity.class, body.inflate(256))) {
            if (pending) return;
            if (drop.isRemoved() || drop.getItem().isEmpty()) continue;
            if (body.intersects(drop.getBoundingBox())) {
                int value = 1 + drop.getItem().getCount();
                drop.discard();
                absorb(value, value);
            } else pull(drop, .6);
        }
    }

    private boolean excluded(LivingEntity mob) {
        return DraconicCompat.isDraconicEntity(mob) || mob.getType().is(Tags.EntityTypes.BOSSES) || mob.getType() == EntityType.ENDERMAN
                || mob instanceof EntityEnderman || mob instanceof FlyingBoss;
    }

    private void devour(ServerLevel world, LivingEntity target) {
        if (target != null && validTarget(target)) {
            if (excluded(target) || target instanceof EntityFriendlyCreature ally && ally.isHero()) {
                if (target instanceof Mob mob) mob.setTarget(this);
            } else {
                target.addEffect(new MobEffectInstance(MobEffects.WITHER, MobEffectInstance.INFINITE_DURATION, 1), this);
                pull(target, .5);
            }
        }
        for (Mob victim : world.getEntitiesOfClass(Mob.class, getBoundingBox().inflate(1), this::validTarget)) {
            if (pending) return;
            if (victim instanceof EntityFriendlyCreature || excluded(victim)) continue;
            int height = (int)victim.getBbHeight(), width = (int)victim.getBbWidth();
            int value = 1 + height * height + width * width;
            float health = value + victim.getMaxHealth();
            if (DraconicCompat.protectedEquipment(victim)) {
                // A shield, a totem or a canceled LivingDeathEvent must not feed growth.
                if (!victim.hurt(damageSources().mobAttack(this), victim.getMaxHealth())
                        || !victim.dead || victim.isAlive()) continue;
            } else {
                world.broadcastEntityEvent(victim, (byte)3);
                victim.discard();
            }
            absorb(value, health);
        }
    }

    private void attack(ServerLevel world, LivingEntity target) {
        getLookControl().setLookAt(target, 40, 40);
        Vec3 delta = target.position().subtract(position());
        yBodyRot = (float)Math.toDegrees(Math.atan2(-delta.x, delta.z));
        Vec3 goal = target.position().add(0, growth() < 3000 ? target.getEyeHeight() + 4 : 0, 0);
        if (delta.horizontalDistanceSqr() <= 64) goal = new Vec3(getX(), goal.y, getZ());
        flyTo(goal, .35, moraleTicks() > 200 ? .5 : .6);
        if (shotDelay > 0 || distanceToSqr(target) > 1024 || !hasLineOfSight(target)) return;
        Vec3 origin = position().add(0, skullHeight(), 0);
        Vec3 direction = target.position().add(0, target.getBbHeight() * .75, 0).subtract(origin);
        if (direction.lengthSqr() < 1e-6) return;
        StormSkull skull = StormSkull.aimed(this, origin, direction, (float)getAttributeValue(Attributes.ATTACK_DAMAGE));
        skull.setDangerous(random.nextFloat() < .001F);
        if (world.addFreshEntity(skull)) {
            world.levelEvent(1024, blockPosition(), 0);
            shotDelay = 60;
        }
    }

    private boolean alreadyConverted(ServerLevel world) {
        return converted || StormConversions.get(world).contains(getUUID());
    }

    private void transform(ServerLevel world) {
        if (converting || dead || !isAlive() || !pending || !isWild() && getOwnerUUID() == null) return;
        if (alreadyConverted(world)) {
            discard();
            return;
        }
        EntityType<EntityWitherStorm> type = FriendlyEntities.STORM.get();
        converting = true;
        try {
            if (successor == null) successor = UUID.nameUUIDFromBytes(
                    ("ageofminecraft:storm/" + getUUID()).getBytes(StandardCharsets.UTF_8));
            for (ServerLevel dimension : world.getServer().getAllLevels()) {
                Entity existing = dimension.getEntity(successor);
                if (existing == null) continue;
                if (existing.getType() == type && existing instanceof EntityWitherStorm next
                        && Objects.equals(next.getOwnerUUID(), getOwnerUUID())) finish(world);
                return;
            }
            EntityWitherStorm next = type.create(world);
            if (next == null) return;
            next.setUUID(successor);
            next.moveTo(position(), getYRot(), getXRot());
            next.setNoAi(isNoAi());
            next.setOwnerId(getOwnerUUID());
            next.initialize(THRESHOLD, false);
            if (next.growth() != THRESHOLD || next.severed()
                    || !successor.equals(next.getUUID()) || !Objects.equals(getOwnerUUID(), next.getOwnerUUID())
                    || !next.isAlive() || !world.addFreshEntity(next) || next.isRemoved()) return;
            finish(world);
        } finally {
            converting = false;
        }
    }

    private void finish(ServerLevel world) {
        StormConversions.get(world).record(getUUID(), successor);
        converted = true;
        pending = false;
        discard();
    }

    @Override public void tick() {
        // Check a reloaded parent before normal AI, the death clock or any delayed payout.
        if (verifyReceipt && level() instanceof ServerLevel world) {
            verifyReceipt = false;
            if (alreadyConverted(world)) {
                discard();
                return;
            }
        }
        super.tick();
    }

    @Override public void aiStep() {
        super.aiStep();
        if (!isAlive()) return;
        if (!(level() instanceof ServerLevel world)) {
            level().addParticle(action() > 0 ? ParticleTypes.SOUL_FIRE_FLAME : ParticleTypes.SMOKE,
                    getRandomX(.6), getRandomY(), getRandomZ(.6), 0, .06, 0);
            return;
        }
        bar.setColor(growth() >= 12250 && tickCount % 2 == 0 ? BossEvent.BossBarColor.PURPLE : BossEvent.BossBarColor.RED);
        if (pending) {
            focus(null);
            setTarget(null);
            getNavigation().stop();
            setDeltaMovement(Vec3.ZERO);
            if (tickCount == 1 || tickCount % 40 == 0) transform(world);
            return;
        }
        if (action() > 0) {
            action(action() - 1);
            getNavigation().stop();
            heal(1);
            if (action() == 0) {
                blast(7, false);
                playSound(EngenderSounds.COMMAND_BLOCK_WITHER_SPAWN.value(), 10, 1);
                for (ServerPlayer player : world.players())
                    player.displayClientMessage(Component.translatable("message.ageofminecraft.command_wither_spawn",
                            world.dimension().location().toString()), true);
            }
            return;
        }
        if ((tickCount + getId()) % 100 == 0)
            playSound(EngenderSounds.COMMAND_BLOCK_WITHER_HUM.value(), growth() >= 5250 ? .25F : 5, 1);
        if (tickCount % 160 == 0) playSound(EngenderSounds.COMMAND_BLOCK_WITHER_GROW.value(), 2, 1);
        if (growth() > 5000 && tickCount % 30 == 0) playAmbientSound();
        if (growth() > 12000 && tickCount % 60 == 0) playSound(EngenderSounds.WITHER_STORM_FIRST_ROAR.value(), 10, 1);
        if (tickCount % 20 == 0) heal(1);
        if (!combatReady()) {
            focus(null);
            return;
        }
        if (shotDelay > 0) shotDelay--;
        LivingEntity target = enemy();
        focus(target);
        if (target != null) attack(world, target);
        if (getY() < world.getMinBuildHeight() + 4) setDeltaMovement(0, .5, 0);
        terrain(world);
        if (!pending) debris(world);
        if (!pending && growth() >= 6000) devour(world, target);
        if (pending) transform(world);
    }

    @Override public boolean hurt(DamageSource source, float amount) {
        if (converting || converted || !isAlive()) return false;
        if (!source.is(DamageTypeTags.BYPASSES_INVULNERABILITY)) {
            if (action() > 0 || source.is(DamageTypeTags.IS_EXPLOSION) || source.is(DamageTypes.DROWN)) return false;
            if (growth() >= 1000 && (source.is(DamageTypeTags.IS_PROJECTILE)
                    || source.getEntity() instanceof AbstractSkeleton || source.getEntity() instanceof EntitySkeleton)) return false;
            if (source.is(DamageTypes.MAGIC) || source.is(DamageTypes.INDIRECT_MAGIC)) {
                if (growth() >= 5250) return false;
                if (growth() < 5000) amount = Math.min(Float.MAX_VALUE, amount * 100);
            }
        }
        boolean damaged = super.hurt(source, amount);
        if (damaged && breakDelay == 0) breakDelay = 20;
        return damaged;
    }

    @Override protected boolean shouldDropLoot() {
        return !converting && !converted && super.shouldDropLoot();
    }

    @Override public void die(DamageSource source) {
        if (converting || converted || dead || isRemoved()) return;
        if (level() instanceof ServerLevel world && alreadyConverted(world)) {
            discard();
            return;
        }
        super.die(source);
        if (dead) {
            pending = false;
            reserve = 0;
        }
    }

    @Override protected void dropCustomDeathLoot(ServerLevel world, DamageSource source, boolean recentlyHit) {
        if (droppedBlock || !shouldDropLoot()) return;
        droppedBlock = true;
        super.dropCustomDeathLoot(world, source, recentlyHit);
        // entities/command_block_wither supplies the block through the normal loot pass.
    }

    @Override protected void tickDeath() {
        if (level() instanceof ServerLevel world && !deathNotified) {
            deathNotified = true;
            if (getOwner() instanceof ServerPlayer owner) {
                for (ServerPlayer player : world.players()) {
                    for (float pitch : new float[]{1.1F, 1, .9F}) player.playNotifySound(SoundEvents.WITHER_DEATH, getSoundSource(), 1, pitch);
                    player.displayClientMessage(Component.translatable("message.ageofminecraft.command_wither_death",
                            owner.getDisplayName()), true);
                }
                owner.sendSystemMessage(Component.translatable("message.ageofminecraft.command_wither_lost"));
            }
        }
        super.tickDeath();
    }

    @Override public void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        tag.putInt("Invul", action());
        tag.putInt("ShotDelay", shotDelay);
        tag.putInt("BreakDelay", breakDelay);
        // Growth is authoritative for pending conversion. Only successful transfers have a receipt.
        tag.putBoolean("Converted", converted);
        if (successor != null) tag.putUUID("StormSuccessor", successor);
        tag.putBoolean("DeathNotified", deathNotified);
        tag.putBoolean("DroppedCommandBlock", droppedBlock);
    }

    @Override public void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        if (!tag.contains("TotalEXP") && !tag.contains("Level")) startingLevel(300);
        action(Math.clamp(tag.getInt("Invul"), 0, 220));
        setGrowth(tag.getInt("Growth"));
        restoreHealth(tag);
        shotDelay = Math.clamp(tag.getInt("ShotDelay"), 0, 60);
        breakDelay = Math.clamp(tag.getInt("BreakDelay"), 0, 20);
        verifyReceipt = true;
        converted = tag.getBoolean("Converted");
        pending = !dead && !converted && growth() >= THRESHOLD;
        successor = LegacyUuid.read(tag, "StormSuccessor");
        boolean oldCorpse = dead && tag.getInt("EngenderDataVersion") < 1;
        deathNotified = oldCorpse || tag.getBoolean("DeathNotified");
        droppedBlock = dead || tag.getBoolean("DroppedCommandBlock");
    }
}
