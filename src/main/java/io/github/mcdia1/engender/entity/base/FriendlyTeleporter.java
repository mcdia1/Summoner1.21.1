package io.github.mcdia1.engender.entity.base;

import io.github.mcdia1.engender.entity.tier2.EntityEndermite;
import io.github.mcdia1.engender.entity.tier3.EntityCreeper;
import io.github.mcdia1.engender.entity.tier4.EntityIcyEnderCreeper;
import io.github.mcdia1.engender.registry.FriendlyEntities;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.EndPortalBlock;
import net.minecraft.world.level.portal.DimensionTransition;
import net.neoforged.neoforge.common.Tags;

public abstract class FriendlyTeleporter extends FriendlyMount {
    protected FriendlyTeleporter(EntityType<? extends FriendlyTeleporter> type, Level level) {
        super(type, level);
        getAttribute(Attributes.FOLLOW_RANGE).setBaseValue(64);
    }

    @Override protected double jumpStrength() { return getFittness() * (andrea() ? 25 : 1); }

    @Override
    protected InteractionResult mobInteract(Player player, InteractionHand hand) {
        if (!player.getItemInHand(hand).is(Items.ENDER_EYE) || !isOwner(player)) return super.mobInteract(player, hand);
        return travelToEnd(this, player);
    }

    public static InteractionResult travelToEnd(EntityFriendlyCreature source, Player player) {
        if (!source.isOwner(player) || source.level() != player.level()) return InteractionResult.PASS;
        if (source.level().dimension() == Level.END || source.isVehicle() || source.isPassenger() || player.isPassenger()
                || player.isOnPortalCooldown() || !player.isAlive() || player.isSpectator()) return InteractionResult.PASS;
        if (source.level() instanceof ServerLevel world) {
            DimensionTransition destination = ((EndPortalBlock)Blocks.END_PORTAL)
                    .getPortalDestination(world, player, source.blockPosition());
            if (destination == null || destination.newLevel().dimension() != Level.END
                    || !player.canChangeDimensions(world, destination.newLevel())) return InteractionResult.FAIL;
            var allies = world.getEntitiesOfClass(EntityFriendlyCreature.class, source.getBoundingBox().inflate(256),
                    ally -> ally.isAlive() && ally.isOwner(player) && !ally.isPassenger() && !ally.isVehicle()
                            && ally.canChangeDimensions(world, destination.newLevel()));
            // Move the owner first. A cancelled travel event must not strand the group.
            if (player.changeDimension(destination) == null) return InteractionResult.FAIL;
            for (EntityFriendlyCreature ally : allies) {
                if (ally.isRemoved() || ally.level() != world) continue;
                ally.playSound(SoundEvents.ENDERMAN_TELEPORT, 1, 1);
                ally.changeDimension(destination);
            }
        }
        return InteractionResult.sidedSuccess(source.level().isClientSide());
    }

    protected boolean andrea() { return false; }

    protected final boolean blink(double x, double y, double z) {
        if (!(level() instanceof ServerLevel world) || isPassenger() || !world.hasChunkAt(BlockPos.containing(x, y, z))
                || !world.getWorldBorder().isWithinBounds(BlockPos.containing(x, y, z)) || !randomTeleport(x, y, z, true)) return false;
        playSound(SoundEvents.ENDERMAN_TELEPORT, 1, 1);
        if (random.nextFloat() < .01F) {
            EntityEndermite mite = FriendlyEntities.ENDERMITE.get().create(world);
            if (mite != null) {
                mite.moveTo(position());
                addAlly(world, mite);
            }
        }
        return true;
    }

    protected final boolean evade() {
        return blink(getRandomX(64), getY() + random.nextInt(64) - 32, getRandomZ(64));
    }

    @Override
    public boolean hurt(DamageSource source, float amount) {
        if (!andrea() && isAlive() && !level().isClientSide() && (source.is(DamageTypeTags.IS_PROJECTILE)
                || source.is(DamageTypeTags.IS_EXPLOSION) || source.getEntity() instanceof EntityCreeper
                || source.getEntity() instanceof net.minecraft.world.entity.monster.Creeper)) return evade();
        return super.hurt(source, amount);
    }

    @Override
    public void aiStep() {
        super.aiStep();
        if (!(level() instanceof ServerLevel world) || !isAlive()) return;
        if (!andrea() && isInWaterRainOrBubble() && invulnerableTime <= 10) hurt(damageSources().onFire(), 2);
        LivingEntity target = enemy();
        focus(target);
        action(target == null ? 0 : 1);
        if (target == null) return;
        boolean icy = this instanceof EntityIcyEnderCreeper;
        if (target instanceof Mob mob && !(mob instanceof EntityFriendlyCreature)
                && !mob.getType().is(Tags.EntityTypes.BOSSES) && mob.getBbHeight() <= (icy ? 2.5F : 2.25F)) {
            mob.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 60, 9));
            mob.addEffect(new MobEffectInstance(MobEffects.BLINDNESS, 60));
            mob.setTarget(null);
        }
        if (tickCount % 400 == 0) playSound(SoundEvents.ENDERMAN_STARE, 2.5F, 1);
        if (!isHero() || getSpecialAttackTimer() != 0 || distanceToSqr(target) >= 512) return;
        setSpecialAttackTimer(andrea() ? 20 : 1200);
        for (LivingEntity victim : enemies(128)) {
            if (!combatReady() || !validTarget(victim)) continue;
            blink(victim.getX(), victim.getY(), victim.getZ());
            if (!icy) evade();
            doHurtTarget(victim);
        }
    }
}
