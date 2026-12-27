package io.github.mcdia1.engender.entity.base;

import io.github.mcdia1.engender.registry.EngenderAttributes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.AreaEffectCloud;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LightningBolt;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;

/** One fuse per creature, including the spider hybrid. Positive progress is tracked by the host. */
public final class FriendlyFuse {
    private final FriendlySpecies mob;
    private final boolean hybrid;
    private int duration = 30;
    private int radius = 3;
    private final EntityDataAccessor<Boolean> ignition;
    private boolean powered;

    public FriendlyFuse(FriendlySpecies mob, EntityDataAccessor<Boolean> ignition, boolean hybrid) {
        this.ignition = ignition;
        this.mob = mob;
        this.hybrid = hybrid;
    }

    private boolean isIgnited() { return mob.getEntityData().get(ignition); }

    public void charge() {
        powered = true;
        mob.variant(1);
        mob.getAttribute(Attributes.ATTACK_DAMAGE).setBaseValue(7);
    }

    public void save(CompoundTag tag) {
        tag.putBoolean("powered", powered);
        tag.putBoolean("ignited", isIgnited());
        tag.putShort("Fuse", (short) duration);
        tag.putByte("ExplosionRadius", (byte) radius);
        tag.putInt("FuseProgress", mob.action());
    }

    public void read(CompoundTag tag) {
        powered = tag.getBoolean("powered");
        if (powered) charge();
        else mob.variant(0);
        mob.getEntityData().set(ignition, tag.getBoolean("ignited"));
        if (tag.contains("Fuse")) duration = Math.clamp(tag.getInt("Fuse"), 1, 32767);
        if (tag.contains("ExplosionRadius")) radius = Math.clamp(tag.getInt("ExplosionRadius"), 0, 127);
        mob.action(Math.clamp(tag.getInt("FuseProgress"), 0, duration - 1));
    }

    public InteractionResult light(Player player, InteractionHand hand) {
        if (mob.level() instanceof ServerLevel world && !isIgnited()) {
            if (mob.isOwner(player)) {
                mob.getEntityData().set(ignition, player.isCrouching());
                if (powered) mob.heal(1);
                else if (world.canSeeSky(mob.blockPosition())) {
                    LightningBolt bolt = EntityType.LIGHTNING_BOLT.create(world);
                    if (bolt != null) {
                        bolt.setPos(mob.position());
                        world.addFreshEntity(bolt);
                    }
                } else mob.spawnAnim();
            } else mob.getEntityData().set(ignition, true);
            player.getItemInHand(hand).hurtAndBreak(1, player, LivingEntity.getSlotForHand(hand));
        }
        return InteractionResult.sidedSuccess(mob.level().isClientSide());
    }

    public void tick(ServerLevel world) {
        if (powered) mob.clearFire();
        LivingEntity target = mob.enemy();
        double d = target == null ? Double.MAX_VALUE : mob.distanceToSqr(target);
        boolean special = (!hybrid || target != null) && mob.isHero() && mob.getSpecialAttackTimer() == 0;
        if (special && d < 128) mob.getEntityData().set(ignition, true);
        boolean automatic = mob.getHealth() <= mob.getMaxHealth() / 2 && (d < 9 || mob.action() > 0)
                && d <= 49 && target != null && mob.hasLineOfSight(target);
        if (!isIgnited() && !automatic) {
            mob.action(Math.max(0, mob.action() - 1));
            return;
        }
        if (mob.action() == 0) mob.playSound(SoundEvents.CREEPER_PRIMED, 1, .5F);
        mob.freezeHorizontal();
        mob.action(mob.action() + 1);
        if (mob.action() < duration) return;
        mob.action(0);
        mob.getEntityData().set(ignition, false);
        if (!hybrid && !special && !mob.isWild() && mob.getHealth() <= mob.getMaxHealth()
                * mob.getAttributeValue(EngenderAttributes.INTELLIGENCE) * .01) return;
        float power = (special ? 20 : radius) * (powered ? 2 : 1);
        if (special) mob.setSpecialAttackTimer(800);
        world.explode(mob, mob.getX(), mob.getY() + 1, mob.getZ(), power, Level.ExplosionInteraction.MOB);
        if (hybrid ? !mob.isWild() && mob.getHealth() > mob.getMaxHealth() / 2 : special) return;
        if (!mob.getActiveEffects().isEmpty()) {
            AreaEffectCloud cloud = new AreaEffectCloud(world, mob.getX(), mob.getY(), mob.getZ());
            cloud.setOwner(mob);
            cloud.setRadius(2.5F);
            cloud.setRadiusOnUse(-.5F);
            cloud.setWaitTime(10);
            cloud.setDuration(cloud.getDuration() / 2);
            cloud.setRadiusPerTick(-cloud.getRadius() / cloud.getDuration());
            for (MobEffectInstance effect : mob.getActiveEffects()) cloud.addEffect(new MobEffectInstance(effect));
            world.addFreshEntity(cloud);
        }
        mob.discard();
    }
}
