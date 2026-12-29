package io.github.mcdia1.engender.item;

import io.github.mcdia1.engender.entity.tier6.EntityChaosGuardian;
import io.github.mcdia1.engender.compat.draconicevolution.DraconicCompat;
import io.github.mcdia1.engender.compat.cataclysm.LeviathanCompat;
import io.github.mcdia1.engender.EngenderMod;
import io.github.mcdia1.engender.combat.FriendlyDamage;
import io.github.mcdia1.engender.entity.base.EntityFriendlyCreature;
import io.github.mcdia1.engender.entity.tier1.EntityChicken;
import io.github.mcdia1.engender.entity.tier1.EntityRabbit;
import io.github.mcdia1.engender.entity.tier3.EntitySkeleton;
import io.github.mcdia1.engender.entity.tier3.EntityZombie;
import io.github.mcdia1.engender.entity.tier5.EntityEnderDragon;
import io.github.mcdia1.engender.entity.tier5.EntityWither;
import io.github.mcdia1.engender.entity.tier6.EntityCommandBlockWither;
import io.github.mcdia1.engender.progression.FriendlyTrigger;
import io.github.mcdia1.engender.registry.EngenderSounds;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LightningBolt;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.animal.horse.SkeletonHorse;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.common.Tags;

/** One server transaction per summon, including mounts and all four horsemen. */
public final class SummonItem extends Item {
    private final String family;
    private final String form;
    private final int experience;
    public final int seconds;

    public SummonItem(String family, String form, int seconds, int experience) {
        super(new Properties().stacksTo(16));
        this.family = family;
        this.form = form;
        this.seconds = seconds;
        this.experience = experience;
    }

    static BlockPos placement(UseOnContext context) {
        BlockPos pos = context.getClickedPos().relative(context.getClickedFace());
        Player player = context.getPlayer();
        Level level = context.getLevel();
        if (player == null || player.isSpectator() || !player.isAlive() || !level.hasChunkAt(pos)
                || !level.getWorldBorder().isWithinBounds(pos) || !level.mayInteract(player, pos)
                || !player.mayUseItemAt(pos, context.getClickedFace(), context.getItemInHand())) return null;
        return pos;
    }

    @Override
    public InteractionResult useOn(UseOnContext context) {
        if (form.equals("chaosguardian") && !DraconicCompat.loaded()) return InteractionResult.FAIL;
        if (form.equals("the_leviathan") && !LeviathanCompat.available()) return InteractionResult.FAIL;
        BlockPos pos = placement(context);
        if (pos == null) return InteractionResult.FAIL;
        if (!(context.getLevel() instanceof ServerLevel world)) return InteractionResult.SUCCESS;
        Player player = context.getPlayer();
        if (form.equals("the_leviathan")) {
            if (!LeviathanCompat.summon(world, pos, player)) return InteractionResult.FAIL;
            context.getItemInHand().consume(1, player);
            return InteractionResult.CONSUME;
        }
        if (form.equals("chaosguardian")) {
            pos = pos.above(8);
            if (world.isOutsideBuildHeight(pos) || !world.hasChunkAt(pos) || !world.mayInteract(player, pos)
                    || !player.mayUseItemAt(pos, context.getClickedFace(), context.getItemInHand())) return InteractionResult.FAIL;
        }
        List<Mob> group = new ArrayList<>();
        boolean trap = form.equals("skeletontrap");
        for (int i = 0; i < (trap ? 4 : 1); i++) {
            Mob mount = null;
            EntityFriendlyCreature rider = create(world, pos, player, family);
            if (rider == null) return InteractionResult.FAIL;
            if (trap) {
                SkeletonHorse horse = EntityType.SKELETON_HORSE.create(world);
                if (horse == null) return InteractionResult.FAIL;
                horse.moveTo(rider.position());
                horse.setTamed(true);
                horse.setBaby(false);
                horse.getAttribute(Attributes.MAX_HEALTH).setBaseValue(53);
                horse.getAttribute(Attributes.ARMOR).setBaseValue(12);
                horse.getAttribute(Attributes.MOVEMENT_SPEED).setBaseValue(.3375);
                horse.setHealth(53);
                rider.setItemSlot(EquipmentSlot.HEAD, new ItemStack(Items.IRON_HELMET));
                mount = horse;
            } else if (form.equals("chickenjockey")) {
                if (!(create(world, pos, player, "chickenhelpful") instanceof EntityChicken chicken)) return InteractionResult.FAIL;
                chicken.setChickenJockey(true);
                rider.setGrowingAge(-48000);
                mount = chicken;
            } else if (form.equals("spiderjockey")) {
                mount = rider;
                rider = create(world, pos, player, "skeletonhelpful");
                if (rider == null) return InteractionResult.FAIL;
            }
            if (mount != null) {
                if (!rider.startRiding(mount, true)) return InteractionResult.FAIL;
                mount.positionRider(rider);
                group.add(mount);
            }
            group.add(rider);
        }
        for (Mob mob : group) {
            if (mob instanceof EntityChaosGuardian guardian && !guardian.fits(world, guardian.position())) return InteractionResult.FAIL;
            if (!world.noCollision(mob) || !world.getWorldBorder().isWithinBounds(mob.getBoundingBox())) return InteractionResult.FAIL;
        }
        List<Mob> added = new ArrayList<>();
        for (Mob mob : group) {
            if (!world.addFreshEntity(mob)) {
                added.forEach(Entity::discard);
                return InteractionResult.FAIL;
            }
            added.add(mob);
        }
        if (trap) {
            LightningBolt bolt = EntityType.LIGHTNING_BOLT.create(world);
            if (bolt != null) {
                bolt.setVisualOnly(true);
                bolt.moveTo(Vec3.atCenterOf(pos));
                world.addFreshEntity(bolt);
            }
        }
        if (player instanceof ServerPlayer summoner) {
            for (Mob member : added) {
                if (member instanceof EntityFriendlyCreature friendly) FriendlyTrigger.summoned(summoner, friendly);
            }
        }
        context.getItemInHand().consume(1, player);
        FriendlyDamage.awardSummonExperience(world, group.getFirst().getEyePosition(), experience);
        boolean boss = group.stream().anyMatch(member -> member.getType().is(Tags.EntityTypes.BOSSES));
        group.getFirst().playSound((boss ? EngenderSounds.BOSS_BIRTH : EngenderSounds.SPAWN_MOB).value(), 5, 1);
        return InteractionResult.CONSUME;
    }

    private EntityFriendlyCreature create(ServerLevel world, BlockPos pos, Player player, String path) {
        var key = ResourceLocation.fromNamespaceAndPath(EngenderMod.MOD_ID, path);
        EntityType<?> type = BuiltInRegistries.ENTITY_TYPE.getOptional(key).orElse(null);
        if (type == null || !(type.create(world) instanceof EntityFriendlyCreature mob)) return null;
        if (mob instanceof EntityEnderDragon dragon) {
            pos = pos.above(60);
            if (world.isOutsideBuildHeight(pos)) return null;
            dragon.recall();
        }
        mob.moveTo(pos.getX() + .5, pos.getY(), pos.getZ() + .5, world.random.nextFloat() * 360, 0);
        mob.finalizeSpawn(world, world.getCurrentDifficultyAt(pos), MobSpawnType.MOB_SUMMONED, null);
        if (mob instanceof EntityRabbit rabbit && form.equals("killerbunny")) rabbit.makeKiller();
        if (mob instanceof EntitySkeleton skeleton) {
            skeleton.configureVariant(form.equals("stray") ? 2 : form.equals("witherskeleton") ? 1 : 0);
            if (skeleton.variant() == 1 && world.random.nextBoolean()) {
                skeleton.setItemSlot(EquipmentSlot.OFFHAND, new ItemStack(Items.STONE_SWORD));
            }
        }
        if (mob instanceof EntityZombie zombie) zombie.configureVariant(form.equals("husk") ? 1 : form.equals("prisonzombie") ? 2 : 0);
        if (mob instanceof EntityWither wither) wither.charge();
        if (mob instanceof EntityCommandBlockWither command) command.startSummon();
        mob.setOwnerId(player.getUUID());
        return mob;
    }
}
