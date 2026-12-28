package io.github.mcdia1.engender.item;

import io.github.mcdia1.engender.entity.tier6.EntityChaosGuardian;
import io.github.mcdia1.engender.config.EngenderConfig;
import io.github.mcdia1.engender.entity.EntityPortal;
import io.github.mcdia1.engender.entity.base.EntityFriendlyCreature;
import io.github.mcdia1.engender.entity.cameos.darkness.EntityDarkness;
import io.github.mcdia1.engender.entity.tier5.EntityEnderDragon;
import io.github.mcdia1.engender.entity.tier5.EntityEvoker;
import io.github.mcdia1.engender.entity.tier5.EntityWither;
import io.github.mcdia1.engender.entity.tier6.StormBoss;
import io.github.mcdia1.engender.menu.StatusMenu;
import io.github.mcdia1.engender.registry.EngenderSounds;
import io.github.mcdia1.engender.registry.FriendlyEntities;
import java.util.List;
import java.util.Set;
import net.minecraft.core.BlockPos;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.UseAnim;
import net.minecraft.world.item.component.CustomData;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

public final class OrderItem extends Item {
    public enum Action {
        STATCHECKER(0), HEROMAKER(0), LAST_CHANCE(0), TRAININGSTICK(0),
        MORALHORN(40), ENDERDRAGONSHORN(80), CONVERTINGSTAFF(20), SUMMONINGSTAFF(140),
        COMMANDINGSTAFF(80), PORTALSTAFF(30);

        final int duration;
        Action(int duration) { this.duration = duration; }
    }

    private final Action action;

    public OrderItem(Action action) {
        super(new Properties().stacksTo(1));
        this.action = action;
    }

    public boolean ranked() {
        return switch (action) {
            case CONVERTINGSTAFF, SUMMONINGSTAFF, COMMANDINGSTAFF, PORTALSTAFF -> true;
            default -> false;
        };
    }

    public static ItemStack rankedStack(Item item, int rank) {
        ItemStack stack = new ItemStack(item);
        CompoundTag data = new CompoundTag();
        data.putInt("Rank", rank);
        stack.set(DataComponents.CUSTOM_DATA, CustomData.of(data));
        return stack;
    }

    private static int rank(ItemStack stack) {
        return Math.clamp(stack.getOrDefault(DataComponents.CUSTOM_DATA, CustomData.EMPTY).copyTag().getInt("Rank"), 0, 4);
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> lines, TooltipFlag flag) {
        if (ranked()) lines.add(Component.translatable("tooltip.ageofminecraft.rank", rank(stack) + 1));
    }

    @Override
    public InteractionResult interactLivingEntity(ItemStack stack, Player player, LivingEntity target, InteractionHand hand) {
        if (!(target instanceof EntityFriendlyCreature mob) || !mob.isAlive() || player.isSpectator()) return InteractionResult.FAIL;
        if (action == Action.STATCHECKER) {
            if (player instanceof ServerPlayer viewer) StatusMenu.open(viewer, mob);
        } else {
            if (!mob.isOwner(player) || mob.hasLimitedLife() || mob instanceof EntityPortal
                    || mob instanceof StormBoss || mob instanceof EntityDarkness) return InteractionResult.FAIL;
            if (action == Action.HEROMAKER && EngenderConfig.HEROES.get() && !mob.isHero()) {
                if (!player.level().isClientSide()) {
                    mob.setHero(true);
                    if (mob instanceof EntityWither wither) wither.charge();
                }
            } else if (action != Action.LAST_CHANCE || !mob.grantLastChance()) return InteractionResult.FAIL;
            if (!player.level().isClientSide()) stack.consume(1, player);
        }
        return InteractionResult.sidedSuccess(player.level().isClientSide());
    }

    @Override public int getUseDuration(ItemStack stack, LivingEntity user) { return action.duration; }
    @Override public UseAnim getUseAnimation(ItemStack stack) { return ranked() ? UseAnim.BOW : UseAnim.TOOT_HORN; }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        if (player.isSpectator()) return InteractionResultHolder.fail(stack);
        if (action == Action.COMMANDINGSTAFF && rank(stack) < 4) {
            if (!level.isClientSide()) player.displayClientMessage(Component.translatable("message.ageofminecraft.no_takeover"), true);
            return InteractionResultHolder.fail(stack);
        }
        if (action == Action.TRAININGSTICK) {
            if (!level.isClientSide()) {
                for (EntityFriendlyCreature mob : nearby(player, 32)) {
                    if (!mob.isOwner(player)) continue;
                    mob.setFakeHealth(player.isCrouching() ? 0 : 2 * mob.getMaxHealth());
                    mob.setTarget(null);
                    mob.getNavigation().stop();
                }
            }
            return InteractionResultHolder.sidedSuccess(stack, level.isClientSide());
        }
        if (action.duration == 0) return InteractionResultHolder.pass(stack);
        player.startUsingItem(hand);
        return InteractionResultHolder.consume(stack);
    }

    private static List<EntityFriendlyCreature> nearby(Player player, double range) {
        return player.level().getEntitiesOfClass(EntityFriendlyCreature.class, player.getBoundingBox().inflate(range),
                mob -> mob.isAlive() && !mob.isSpectator());
    }

    @Override
    public ItemStack finishUsingItem(ItemStack stack, Level level, LivingEntity user) {
        if (!(level instanceof ServerLevel world) || !(user instanceof Player player) || !player.isAlive()
                || player.isSpectator() || player.getCooldowns().isOnCooldown(this)) return stack;
        int rank = rank(stack);
        switch (action) {
            case MORALHORN, ENDERDRAGONSHORN -> soundHorn(world, player, action == Action.ENDERDRAGONSHORN);
            case CONVERTINGSTAFF, COMMANDINGSTAFF -> {
                boolean command = action == Action.COMMANDINGSTAFF;
                boolean recruited = false;
                int index = 0;
                for (EntityFriendlyCreature mob : nearby(player, command ? 32 : 10 * (1 + rank))) {
                    if (!mob.isWild() || mob.hasLimitedLife() || mob instanceof EntityPortal) continue;
                    int threshold = EntityEvoker.threshold(mob);
                    if (threshold == Integer.MAX_VALUE) continue;
                    if (command) {
                        if (!mob.isHero() && rank == 4 && index++ < rank * world.random.nextInt(4 * rank)) {
                            mob.setOwnerId(player.getUUID());
                            recruited = true;
                            mob.setTarget(null);
                            mob.addEffect(new MobEffectInstance(MobEffects.CONFUSION, 40));
                        }
                    } else {
                        for (int i = 0; i <= rank && mob.isWild(); i++) mob.convertStep(player, threshold);
                    }
                }
                if (recruited) world.playSound(null, player.blockPosition(), EngenderSounds.CHAOS.value(), SoundSource.PLAYERS, 5, 1);
                if (!command) player.getCooldowns().addCooldown(this, 20);
            }
            case SUMMONINGSTAFF -> recall(world, player, rank);
            case PORTALSTAFF -> {
                BlockPos pos = player.blockPosition();
                if (!player.mayBuild() || !world.mayInteract(player, pos)) return stack;
                EntityPortal portal = FriendlyEntities.PORTAL.get().create(world);
                if (portal == null) return stack;
                portal.moveTo(Vec3.atBottomCenterOf(pos));
                portal.configure(rank);
                portal.setOwnerId(player.getUUID());
                if (!world.getWorldBorder().isWithinBounds(portal.getBoundingBox()) || !world.addFreshEntity(portal)) return stack;
                player.getCooldowns().addCooldown(this, 600 + rank * 200);
                stack.shrink(1);
            }
        }
        return stack;
    }

    private void recall(ServerLevel world, Player player, int rank) {
        Iterable<? extends Entity> candidates = rank == 4 ? world.getAllEntities() : nearby(player, 64 + rank * 32);
        int count = 0;
        for (Entity entity : candidates) {
            if (!(entity instanceof EntityFriendlyCreature mob) || !mob.isAlive() || mob.isPassenger()
                    || mob.isVehicle() || mob.hasLimitedLife() || mob instanceof EntityDarkness
                    || (mob instanceof EntityPortal || mob instanceof StormBoss) && rank < 3
                    || rank == 0 && ELITES.contains(BuiltInRegistries.ENTITY_TYPE.getKey(mob.getType()).getPath())) continue;
            if (mob instanceof EntityChaosGuardian guardian) {
                if (rank >= 3 && guardian.recall(player)) count++;
                continue;
            }
            if (!mob.isOwner(player) && !(rank > 1 && mob.isWild())) continue;
            if (!world.noCollision(mob, mob.getBoundingBox().move(player.position().subtract(mob.position())))) continue;
            if (mob.isWild()) mob.setOwnerId(player.getUUID());
            mob.setTarget(null);
            mob.getNavigation().stop();
            mob.teleportTo(player.getX(), player.getY(), player.getZ());
            count++;
        }
        if (count > 0) player.getCooldowns().addCooldown(this, 1200 + count);
    }

    private static final Set<String> ELITES = Set.of("abomniablesnowmanhelpful", "elderguardianhelpful",
            "eversourcehelpful", "evokerhelpful", "gianthelpful", "icegolemhelpful", "illusionerhelpful",
            "villagergolemhelpful", "magmagolemhelpful", "prisongolemhelpful",
            "witherbosshelpful", "enderdragonhelpful", "ghastherhelpful");

    private static void soundHorn(ServerLevel world, Player player, boolean dragon) {
        if (dragon) {
            for (EntityEnderDragon ally : world.getEntitiesOfClass(EntityEnderDragon.class, player.getBoundingBox().inflate(512),
                    mob -> mob.isAlive() && mob.isOwner(player))) {
                ally.recall();
                ally.playAmbientSound();
            }
        }
        if (dragon) {
            for (Monster enemy : world.getEntitiesOfClass(Monster.class, player.getBoundingBox().inflate(512),
                    mob -> mob.isAlive() && !mob.isAlliedTo(player) && mob.canAttack(player))) {
                enemy.setTarget(player);
                enemy.getNavigation().moveTo(player, 1.2);
                if (enemy.distanceToSqr(player) <= 64) enemy.hurt(player.damageSources().playerAttack(player), 50);
            }
        }
        for (EntityFriendlyCreature mob : nearby(player, 256)) {
            if (dragon ? mob.isOwner(player) : mob.isAlliedTo(player)) mob.setMorale(600);
        }
        player.addEffect(new MobEffectInstance(MobEffects.DAMAGE_BOOST, 600));
        player.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SPEED, 600, 1));
        world.playSound(null, player.blockPosition(), EngenderSounds.BATTLECRY.value(), SoundSource.PLAYERS, 5, 1);
        world.playSound(null, player.blockPosition(), (dragon ? EngenderSounds.HORN_DRAGON :
                EngenderSounds.HORN_MORALLITY).value(), SoundSource.PLAYERS, 5, 1);
    }
}
