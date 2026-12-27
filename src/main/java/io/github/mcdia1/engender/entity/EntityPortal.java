package io.github.mcdia1.engender.entity;

import io.github.mcdia1.engender.EngenderMod;
import io.github.mcdia1.engender.entity.ai.FriendlyTargetGoal;
import io.github.mcdia1.engender.entity.base.FriendlySpecies;
import io.github.mcdia1.engender.entity.base.FriendlyTeleporter;
import io.github.mcdia1.engender.entity.effect.EffectRay;
import io.github.mcdia1.engender.entity.tier1.EntityRabbit;
import io.github.mcdia1.engender.entity.tier3.EntitySkeleton;
import io.github.mcdia1.engender.entity.tier3.EntityZombie;
import io.github.mcdia1.engender.item.OrderItem;
import io.github.mcdia1.engender.registry.EngenderItems;
import io.github.mcdia1.engender.registry.EngenderProjectiles;
import io.github.mcdia1.engender.registry.EngenderSounds;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageTypes;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityDimensions;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.Pose;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.GameRules;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.entity.PartEntity;

/** The portal's nine hit boxes share one health pool and a single save record. */
public final class EntityPortal extends FriendlySpecies {
    private static final List<EntityDataAccessor<Integer>> TARGETS = List.of(
            targetKey(), targetKey(), targetKey(), targetKey());
    private static final String[][] POOLS = {
        {"bat", "chicken", "cow", "mushroomcow", "ozelot", "pig", "rabbit", "sheep", "parrot"},
        {"endermite", "silverfish", "snowman", "squid", "villager", "wolf", "llama"},
        {"creeper", "lavaslime", "skeleton", "slime", "spider", "zombie", "vex"},
        {"blaze", "cavespider", "enderman", "ghast", "guardian", "pigzombie", "killerbunny",
                "witherskeleton", "shulker", "witch", "husk", "stray"},
        {"elderguardian", "giant", "villagergolem", "witherboss", "evoker", "illusioner"}
    };
    private final PortalPart[] parts = new PortalPart[9];
    private final int[] nextShot = new int[4];
    private boolean returned;

    private static EntityDataAccessor<Integer> targetKey() {
        return SynchedEntityData.defineId(EntityPortal.class, EntityDataSerializers.INT);
    }

    public EntityPortal(EntityType<? extends EntityPortal> type, Level level) {
        super(type, level);
        for (int i = 0; i < parts.length; i++) parts[i] = new PortalPart(this, i);
        setId(ENTITY_COUNTER.getAndAdd(parts.length + 1) + 1);
        startingLevel(300);
        xpReward = 6000;
    }

    @Override public boolean isMultipartEntity() { return true; }
    @Override public PortalPart[] getParts() { return parts; }
    @Override public boolean isPickable() { return false; }
    @Override public boolean isPushable() { return false; }
    @Override public boolean fireImmune() { return true; }
    @Override public void setGrowingAge(int ticks) { super.setGrowingAge(Math.max(0, ticks)); }
    @Override public boolean combatReady() { return tickCount > 80 && super.combatReady(); }

    @Override
    public void setId(int id) {
        super.setId(id);
        if (parts != null) for (int i = 0; i < parts.length; ++i) parts[i].setId(id + i + 1);
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        super.defineSynchedData(builder);
        TARGETS.forEach(key -> builder.define(key, -1));
    }

    public void configure(int rank) {
        variant(Math.clamp(rank, 0, 4));
        getAttribute(Attributes.MAX_HEALTH).setBaseValue(1000 + 500 * variant());
        getAttribute(Attributes.ATTACK_DAMAGE).setBaseValue(20 + 5 * variant());
        setHealth(getMaxHealth());
        xpReward = 6000 * (1 + variant());
    }

    @Override
    protected void registerGoals() {
        // Towers track independent targets. No pathfinding, retaliation pursuit or door goals.
        targetSelector.addGoal(0, new FriendlyTargetGoal(this, FriendlyTargetGoal.Trigger.RETALIATE));
    }

    @Override
    public boolean hurt(DamageSource source, float damage) {
        if (source.is(DamageTypeTags.IS_EXPLOSION)) return false;
        return super.hurt(source, source.is(DamageTypes.GENERIC_KILL) ? damage : Math.min(100, damage));
    }

    @Override
    public boolean causeFallDamage(float distance, float multiplier, DamageSource source) {
        int power = Mth.ceil((distance - 6) * multiplier);
        if (power > 0 && level() instanceof ServerLevel world && isAlive()) {
            playSound(EngenderSounds.GOLEM_SMASH.value(), 10, .75F);
            for (LivingEntity enemy : world.getEntitiesOfClass(LivingEntity.class,
                    getBoundingBox().inflate(4 + power, 2, 4 + power), this::validTarget)) {
                enemy.push(0, 1 + power * .05, 0);
                enemy.hurt(damageSources().explosion(this, this), 5 + power);
            }
        }
        return false;
    }

    @Override
    public void aiStep() {
        super.aiStep();
        setDeltaMovement(0, Math.min(0, getDeltaMovement().y), 0);
        double r = 2.75 + .25 * Math.cos(tickCount * .05);
        parts[0].place(0, 0, 0);
        for (int i = 0; i < 4; i++) {
            parts[i + 1].place(i < 2 ? r : -r, .325, i == 0 || i == 3 ? r : -r);
            double offset = (i % 2 == 0 ? 2.5 : -2.5);
            parts[i + 5].place(i < 2 ? offset : 0, .5, i < 2 ? 0 : offset);
        }
        if (!isAlive()) return;
        if (!(level() instanceof ServerLevel world)) {
            level().addParticle(ParticleTypes.PORTAL, getRandomX(1), getY() + 1, getRandomZ(1), 0, .2, 0);
            for (int i = 0; i < 4; i++) {
                Entity target = level().getEntity(entityData.get(TARGETS.get(i)));
                if (target != null && target.isAlive()) {
                    Vec3 at = parts[i + 1].position().add(0, 4, 0).lerp(target.getEyePosition(), random.nextDouble());
                    level().addParticle(ParticleTypes.ELECTRIC_SPARK, at.x, at.y, at.z, 0, 0, 0);
                }
            }
            return;
        }
        if (tickCount == 1) playSound(EngenderSounds.PORTAL_CREATION.value(), 10, 1);
        if (isNoAi() || !isWild() && getOwner() == null) {
            TARGETS.forEach(key -> entityData.set(key, -1));
            return;
        }
        if (world.getGameRules().getBoolean(GameRules.RULE_MOBGRIEFING)) {
            for (BlockPos pos : BlockPos.betweenClosed(blockPosition().offset(-3, 0, -3), blockPosition().offset(3, 3, 3))) {
                if (!world.hasChunkAt(pos)) continue;
                BlockState state = world.getBlockState(pos);
                if (!state.isAir() && state.getDestroySpeed(world, pos) >= 0 && state.canEntityDestroy(world, pos, this)) {
                    world.destroyBlock(pos, true, this);
                }
            }
        }
        if (variant() > 0 && tickCount % 20 == 1) {
            int amplifier = variant() > 2 ? 1 : 0;
            addEffect(new MobEffectInstance(MobEffects.DAMAGE_RESISTANCE, 40, amplifier));
            addEffect(new MobEffectInstance(MobEffects.DAMAGE_BOOST, 40, amplifier));
        }
        int clock = tickCount + getId();
        if (clock % 670 == 0) playSound(EngenderSounds.PORTAL_AMBIENT.value(), 5, 1);
        if (clock > 60 && clock % (variant() > 2 ? 50 : 100) == 0 && random.nextInt(10) == 0) summon(world);
        if (combatReady()) for (int i = 0; i < 4; ++i) tower(world, i);
    }

    private boolean inRange(LivingEntity entity) {
        return validTarget(entity) && distanceToSqr(entity) <= 96 * 96 && hasLineOfSight(entity);
    }

    private void tower(ServerLevel world, int i) {
        var key = TARGETS.get(i);
        Entity current = world.getEntity(entityData.get(key));
        LivingEntity target = current instanceof LivingEntity living && inRange(living) ? living : null;
        LivingEntity attacker = getLastHurtByMob();
        if (attacker != null && inRange(attacker)) target = attacker;
        if (target == null) {
            entityData.set(key, -1);
            if (tickCount < nextShot[i]) return;
            var candidates = world.getEntitiesOfClass(LivingEntity.class, getBoundingBox().inflate(96), this::inRange);
            nextShot[i] = tickCount + 1;
            if (!candidates.isEmpty()) entityData.set(key, candidates.get(random.nextInt(candidates.size())).getId());
            return;
        }
        entityData.set(key, target.getId());
        if (tickCount < nextShot[i]) return;
        nextShot[i] = tickCount + (moraleTicks() > 200 ? 1 : variant() > 1 ? 30 : 60);
        EffectRay.cast(EngenderProjectiles.LIGHTNING.get(), this, target, parts[i + 1].position().add(0, 4, 0));
    }

    private void summon(ServerLevel world) {
        int tier = 0;
        for (int bound : new int[]{2, 3, 6, 12}) if (random.nextInt(bound) == 0) ++tier;
        String[] pool = POOLS[tier];
        String form = pool[random.nextInt(pool.length)];
        String family = switch (form) {
            case "killerbunny" -> "rabbit";
            case "witherskeleton", "stray" -> "skeleton";
            case "husk" -> "zombie";
            default -> form;
        };
        var id = ResourceLocation.fromNamespaceAndPath(EngenderMod.MOD_ID, family + "helpful");
        var type = BuiltInRegistries.ENTITY_TYPE.getOptional(id);
        if (type.isEmpty() || !(type.get().create(world) instanceof FriendlySpecies ally)) return;
        ally.moveTo(getX() + random.nextFloat() * 4 - 2, getY() + 1.5, getZ() + random.nextFloat() * 4 - 2, 0, 0);
        ally.finalizeSpawn(world, world.getCurrentDifficultyAt(ally.blockPosition()), MobSpawnType.MOB_SUMMONED, null);
        if (form.equals("killerbunny") && ally instanceof EntityRabbit rabbit) rabbit.makeKiller();
        if (ally instanceof EntitySkeleton skeleton && (form.equals("witherskeleton") || form.equals("stray"))) {
            skeleton.configureVariant(form.equals("stray") ? 2 : 1);
            if (skeleton.variant() == 1 && random.nextBoolean()) skeleton.setItemSlot(EquipmentSlot.OFFHAND, new ItemStack(Items.STONE_SWORD));
        }
        if (ally instanceof EntityZombie zombie && form.equals("husk")) zombie.configureVariant(1);
        if (addAlly(world, ally)) playSound(EngenderSounds.PORTAL_EXIST.value(), 5, 1);
    }

    @Override
    protected InteractionResult mobInteract(Player player, InteractionHand hand) {
        if (!isAlive() || tickCount <= 40 || !isOwner(player) || !player.getItemInHand(hand).isEmpty()) return InteractionResult.PASS;
        if (player.isCrouching()) return FriendlyTeleporter.travelToEnd(this, player);
        if (!level().isClientSide()) kill();
        return InteractionResult.sidedSuccess(level().isClientSide());
    }

    @Override protected boolean advanceCorpseClock() { return true; }
    @Override protected void tickDeath() {
        super.tickDeath();
        if (level().isClientSide() || isRemoved()) return;
        if (!returned) {
            returned = true;
            playSound(EngenderSounds.BUILDING_DEATH.value(), 10, 1);
            spawnAtLocation(OrderItem.rankedStack(EngenderItems.get("portalstaff"), variant()));
        }
        if (deathTime >= 60) remove(RemovalReason.KILLED);
    }

    @Override
    public void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        tag.putInt("MetaData", variant());
        tag.putBoolean("StaffReturned", returned);
        for (int i = 0; i < 4; i++) tag.putInt("TowerDelay" + i, Math.max(0, nextShot[i] - tickCount));
    }

    @Override
    public void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        variant(Math.clamp(tag.getInt("MetaData"), 0, 4));
        xpReward = 6000 * (1 + variant());
        returned = tag.getBoolean("StaffReturned");
        for (int i = 0; i < 4; i++) nextShot[i] = tickCount + Math.clamp(tag.getInt("TowerDelay" + i), 0, 60);
    }

    public static final class PortalPart extends PartEntity<EntityPortal> {
        private final int slot;

        private PortalPart(EntityPortal parent, int slot) {
            super(parent);
            this.slot = slot;
            refreshDimensions();
        }

        void place(double x, double y, double z) {
            setPos(getParent().position().add(x, y, z));
            if (slot > 4) setBoundingBox(getDimensions(getPose()).makeBoundingBox(position()).inflate(slot >= 7 ? 1.5 : 0, 0, slot < 7 ? 1.5 : 0));
        }

        @Override public EntityDimensions getDimensions(Pose pose) {
            return EntityDimensions.fixed(slot == 0 ? 4 : 1, slot > 0 && slot < 5 ? 4 : 1);
        }
        @Override public boolean isPickable() { return getParent().isAlive(); }
        @Override public boolean is(Entity other) { return other == this || other == getParent(); }
        @Override public boolean hurt(DamageSource source, float amount) { return slot < 5 && getParent().hurt(source, amount); }
        @Override public InteractionResult interact(Player player, InteractionHand hand) { return getParent().interact(player, hand); }
        // NeoForge parts are transient, owned by the parent's spawn packet and save record.
        @Override protected void defineSynchedData(SynchedEntityData.Builder builder) {}
        @Override protected void readAdditionalSaveData(CompoundTag tag) {}
        @Override protected void addAdditionalSaveData(CompoundTag tag) {}
    }
}
