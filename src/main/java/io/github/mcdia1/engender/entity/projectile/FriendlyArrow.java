package io.github.mcdia1.engender.entity.projectile;

import io.github.mcdia1.engender.compat.LegacyUuid;
import io.github.mcdia1.engender.entity.base.EntityFriendlyCreature;
import io.github.mcdia1.engender.entity.tier3.EntityCreeper;
import io.github.mcdia1.engender.entity.tier3.EntitySkeleton;
import io.github.mcdia1.engender.registry.EngenderProjectiles;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.tags.EntityTypeTags;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.monster.Creeper;
import net.minecraft.world.entity.projectile.AbstractArrow;
import net.minecraft.world.entity.projectile.Arrow;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.GameRules;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.EntityHitResult;

public final class FriendlyArrow extends Arrow {
    private final Set<UUID> struck = new HashSet<>();

    public FriendlyArrow(EntityType<? extends FriendlyArrow> type, Level level) {
        super(type, level);
        pickup = AbstractArrow.Pickup.DISALLOWED;
    }

    public FriendlyArrow(EntityFriendlyCreature shooter, ItemStack ammo) {
        this(EngenderProjectiles.ARROW.get(), shooter.level());
        setOwner(shooter);
        setPos(shooter.getX(), shooter.getEyeY() - .1, shooter.getZ());
        setPickupItemStack(ammo.copyWithCount(1));
    }

    @Override public void tick() {
        if (!ShotTargets.expired(this, 1200)) super.tick();
    }

    @Override protected boolean canHitEntity(Entity hit) {
        return super.canHitEntity(hit) && ShotTargets.eligible(this, hit)
                && !struck.contains(ShotTargets.resolve(hit).getUUID());
    }

    @Override protected void onHitEntity(EntityHitResult hit) {
        if (isRemoved() || level().isClientSide() || !canHitEntity(hit.getEntity())) return;
        EntityFriendlyCreature shooter = (EntityFriendlyCreature)getOwner();
        LivingEntity target = ShotTargets.resolve(hit.getEntity());
        if (!struck.add(target.getUUID())) return;
        int amount = Mth.ceil(getDeltaMovement().length() * getBaseDamage());
        if (isCritArrow()) amount += random.nextInt(amount / 2 + 2);
        if (amount > 0 && hit.getEntity().hurt(damageSources().arrow(this, shooter), amount)) {
            doPostHurtEffects(target);
            if (!target.isAlive() && shooter instanceof EntitySkeleton && !shooter.getType().is(EntityTypeTags.SKELETONS)
                    && (target instanceof EntityCreeper || target instanceof Creeper)
                    && level().getGameRules().getBoolean(GameRules.RULE_DOMOBLOOT)) {
                target.spawnAtLocation(RECORDS.get(random.nextInt(RECORDS.size())));
            }
        }
        if (shooter.isHero() && getBaseDamage() > .5) setBaseDamage(getBaseDamage() - .5);
        else discard();
    }

    // A data pack can put this shooter in the vanilla skeleton tag, in which case the loot table handles discs.
    private static final List<Item> RECORDS = List.of(Items.MUSIC_DISC_13, Items.MUSIC_DISC_CAT, Items.MUSIC_DISC_BLOCKS,
            Items.MUSIC_DISC_CHIRP, Items.MUSIC_DISC_FAR, Items.MUSIC_DISC_MALL, Items.MUSIC_DISC_MELLOHI,
            Items.MUSIC_DISC_STAL, Items.MUSIC_DISC_STRAD, Items.MUSIC_DISC_WARD, Items.MUSIC_DISC_11, Items.MUSIC_DISC_WAIT);

    @Override protected void onHitBlock(BlockHitResult hit) {
        if (!level().isClientSide()) {
            playSound(SoundEvents.ARROW_HIT, 1, 1);
            discard();
        }
    }

    @Override public void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        ListTag hits = new ListTag();
        for (UUID id : struck) {
            CompoundTag entry = new CompoundTag();
            entry.putUUID("Target", id);
            hits.add(entry);
        }
        tag.put("Struck", hits);
    }

    @Override public void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        struck.clear();
        ListTag hits = tag.getList("Struck", Tag.TAG_COMPOUND);
        for (int i = 0; i < hits.size(); i++) {
            CompoundTag entry = hits.getCompound(i);
            UUID target = LegacyUuid.read(entry, "Target");
            if (target != null) struck.add(target);
        }
    }
}
