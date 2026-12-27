package io.github.mcdia1.engender.entity.tier3;

import io.github.mcdia1.engender.entity.ai.FollowLeaderGoal;
import io.github.mcdia1.engender.entity.base.FriendlySpecies;
import javax.annotation.Nullable;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.DifficultyInstance;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntityDimensions;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.Pose;
import net.minecraft.world.entity.SpawnGroupData;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.ServerLevelAccessor;
import net.minecraft.world.phys.Vec3;

public class EntitySlime extends FriendlySpecies {
    public EntitySlime(EntityType<? extends EntitySlime> type, Level level) {
        super(type, level);
        xpReward = 1;
    }

    @Override
    protected void registerGoals() {
        super.registerGoals();
        goalSelector.addGoal(1, new FollowLeaderGoal(this, 1.1, 32.0F, 6.0F));
    }

    private boolean grounded;
    private int jumpDelay;
    private boolean slammed;
    private boolean split;

    public int size() { return Math.max(1, variant()); }
    protected int extraDamage() { return 0; }
    protected int shell() { return 0; }
    protected int jumpDelay() { return moraleTicks() > 200 ? 5 + random.nextInt(10) : 10 + random.nextInt(20); }

    public void enlarge() { resize(random.nextInt(4) == 0 ? 4 : 2, true); }

    private void resize(int value, boolean heal) {
        variant(Math.clamp(value, 1, 127));
        int size = size();
        getAttribute(Attributes.MAX_HEALTH).setBaseValue(size * size);
        getAttribute(Attributes.MOVEMENT_SPEED).setBaseValue(.35 + .15 * size);
        getAttribute(Attributes.ATTACK_DAMAGE).setBaseValue(size + extraDamage());
        getAttribute(Attributes.ARMOR).setBaseValue(size * shell());
        xpReward = size;
        if (heal) setHealth(getMaxHealth());
        refreshDimensions();
    }

    @Override public float modelScale() { return size(); }
    @Override protected EntityDimensions getDefaultDimensions(Pose pose) { return super.getDefaultDimensions(pose).scale(size()); }
    @Override public boolean causeFallDamage(float distance, float multiplier, DamageSource source) { return false; }

    @Override
    protected InteractionResult mobInteract(Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        if (isAlliedTo(player) && size() < (isHero() ? 16 : 4)
                && stack.is(this instanceof EntityMagmaCube ? Items.MAGMA_CREAM : Items.SLIME_BALL)) {
            if (!level().isClientSide()) {
                stack.consume(1, player);
                resize(size() + 1, true);
            }
            return InteractionResult.sidedSuccess(level().isClientSide());
        }
        return super.mobInteract(player, hand);
    }

    @Override
    public void die(DamageSource source) {
        super.die(source);
        if (!dead || split || size() <= 1 || !(level() instanceof ServerLevel world)) return;
        split = true;
        int count = 2 + random.nextInt(3);
        for (int i = 0; i < count; i++) {
            if (!(getType().create(world) instanceof EntitySlime child)) continue;
            child.resize(size() / 2, true);
            child.moveTo(getX() + (i % 2 - .5) * size() / 4, getY(), getZ() + (i / 2 - .5) * size() / 4,
                    random.nextFloat() * 360, 0);
            addAlly(world, child);
        }
    }

    @Override
    public SpawnGroupData finalizeSpawn(ServerLevelAccessor world, DifficultyInstance difficulty,
            MobSpawnType reason, @Nullable SpawnGroupData group) {
        SpawnGroupData data = super.finalizeSpawn(world, difficulty, reason, group);
        int exponent = random.nextInt(3);
        if (exponent < 2 && random.nextFloat() < .5 * difficulty.getSpecialMultiplier()) exponent++;
        resize(random.nextInt(200) == 0 ? 8 : 1 << exponent, true);
        return data;
    }

    @Override
    public void aiStep() {
        super.aiStep();
        if (!(level() instanceof ServerLevel world) || !isAlive()) return;
        if (!combatReady()) return;
        LivingEntity target = enemy();
        int size = size();
        double d = target == null ? Double.MAX_VALUE : distanceToSqr(target);
        boolean hero = isHero() && getSpecialAttackTimer() == 0;
        if (onGround() && !grounded && slammed) {
            slammed = false;
            if (hero && d < 64 * size) {
                setSpecialAttackTimer(100 * size);
                world.explode(this, getX(), getY() - .5, getZ(), size, Level.ExplosionInteraction.NONE);
                for (LivingEntity victim : enemies(16 * size)) victim.push(0, .75, 0);
                if (d <= 16 && validTarget(target)) doHurtTarget(target);
                hero = false;
            }
        }
        grounded = onGround();
        if (target != null) {
            getLookControl().setLookAt(target, 30, 30);
            getNavigation().moveTo(target, 1);
            tryMelee(target);
        } else if (getNavigation().isDone() && random.nextInt(30) == 0) setYRot(random.nextFloat() * 360);
        if (isInWater() || isInLava()) getJumpControl().jump();
        if (onGround() && --jumpDelay <= 0) {
            jumpDelay = Math.max(1, jumpDelay() / (target == null ? 1 : 3));
            slammed = hero && d < 32 * size;
            Vec3 dir = target != null ? target.position().subtract(position()) : getLookAngle();
            Vec3 move = dir.multiply(1, 0, 1).normalize().scale(getAttributeValue(Attributes.MOVEMENT_SPEED) * .5);
            setDeltaMovement(move.x, getJumpPower() + (slammed ? size * .25 : 0), move.z);
            hasImpulse = true;
        }
    }

    @Override
    public void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        tag.putInt("Size", size() - 1);
        tag.putBoolean("wasOnGround", grounded);
        tag.putBoolean("Split", split);
    }

    @Override
    public void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        resize(Math.clamp(tag.getInt("Size"), 0, 126) + 1, false);
        grounded = tag.getBoolean("wasOnGround");
        split = tag.getBoolean("Split");
    }
}
