package io.github.mcdia1.engender.compat.cataclysm;

import io.github.mcdia1.engender.EngenderMod;
import io.github.mcdia1.engender.compat.draconicevolution.DraconicCompat;
import io.github.mcdia1.engender.entity.base.EntityFriendlyCreature;
import io.github.mcdia1.engender.entity.tier6.StormPart;
import java.util.List;
import java.util.UUID;
import java.util.function.Supplier;
import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.core.UUIDUtil;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.OwnableEntity;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Explosion;
import net.minecraft.world.level.Level;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.ModList;
import net.neoforged.neoforge.attachment.AttachmentType;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.entity.PartEntity;
import net.neoforged.neoforge.event.entity.living.LivingChangeTargetEvent;
import net.neoforged.neoforge.event.level.ExplosionEvent;
import net.neoforged.neoforge.registries.DeferredRegister;
import net.neoforged.neoforge.registries.NeoForgeRegistries;

public final class LeviathanCompat {
    public static final ResourceLocation ID = ResourceLocation.fromNamespaceAndPath("cataclysm", "the_leviathan");

    private static final class Attachments {
        private static final DeferredRegister<AttachmentType<?>> TYPES =
                DeferredRegister.create(NeoForgeRegistries.ATTACHMENT_TYPES, EngenderMod.MOD_ID);
        private static final Supplier<AttachmentType<LeviathanBond>> BOND = TYPES.register("leviathan_bond",
                () -> AttachmentType.<LeviathanBond>builder(() -> { throw new IllegalStateException("Missing bond"); })
                        .serialize(LeviathanBond.CODEC)
                        // Observers also need to distinguish the saddle position from a grabbed victim.
                        .sync((holder, viewer) -> holder instanceof LeviathanHooks, LeviathanBond.STREAM_CODEC)
                        .build());
        // The native rift also predicts player motion locally. Sync only the permitted players.
        private static final Supplier<AttachmentType<List<UUID>>> PULL = TYPES.register("leviathan_pull",
                () -> AttachmentType.<List<UUID>>builder(() -> List.of())
                        .sync(UUIDUtil.STREAM_CODEC.apply(ByteBufCodecs.list())).build());
    }

    private static final ThreadLocal<Entity> EXPLODING = new ThreadLocal<>();
    private static boolean loaded;

    private LeviathanCompat() {}

    public static void initialize(IEventBus bus) {
        loaded = ModList.get().isLoaded(ID.getNamespace());
        if (loaded) {
            Attachments.TYPES.register(bus);
            NeoForge.EVENT_BUS.addListener(EventPriority.LOWEST, LeviathanCompat::changeTarget);
            NeoForge.EVENT_BUS.addListener(EventPriority.LOWEST, LeviathanCompat::detonate);
        }
    }

    public static boolean available() {
        return loaded && BuiltInRegistries.ENTITY_TYPE.containsKey(ID);
    }

    public static boolean summon(ServerLevel level, BlockPos pos, Player player) {
        if (!available() || level.isOutsideBuildHeight(pos)) return false;
        var type = BuiltInRegistries.ENTITY_TYPE.getOptional(ID).orElseThrow();
        if (!(type.create(level) instanceof Mob boss) || !(boss instanceof LeviathanHooks)) return false;
        boss.moveTo(pos.getX() + .5, pos.getY(), pos.getZ() + .5, level.random.nextFloat() * 360, 0);
        boss.finalizeSpawn(level, level.getCurrentDifficultyAt(pos), MobSpawnType.MOB_SUMMONED, null);
        if (!level.noCollision(boss) || !level.getWorldBorder().isWithinBounds(boss.getBoundingBox())) return false;
        boss.setData(Attachments.BOND, new LeviathanBond(boss.getUUID(), player.getUUID()));
        return level.addFreshEntity(boss);
    }

    private static Entity body(Entity entity) {
        if (entity instanceof StormPart storm) return storm.parent();
        return entity instanceof PartEntity<?> part ? part.getParent() : entity;
    }

    @Nullable
    private static LeviathanBond bond(Entity entity) {
        return loaded && entity != null && !entity.level().isClientSide ? entity.getExistingDataOrNull(Attachments.BOND) : null;
    }

    /** The client copy is used only for seating and interaction prediction. */
    @Nullable
    public static UUID ownerId(Entity entity) {
        if (!loaded || !(entity instanceof LeviathanHooks)) return null;
        LeviathanBond link = entity.getExistingDataOrNull(Attachments.BOND);
        return link != null && link.caster().equals(entity.getUUID()) ? link.owner() : null;
    }

    public static boolean isPilot(Entity boss, Entity passenger) {
        return passenger instanceof Player && passenger.getUUID().equals(ownerId(boss));
    }

    public static boolean bound(Entity entity) {
        Entity boss = body(entity);
        return boss instanceof LeviathanHooks && bond(boss) != null;
    }

    public static Entity inherit(Entity source, Entity effect) {
        LeviathanBond link = bond(source);
        if (link != null && !(effect instanceof LeviathanHooks)) effect.setData(Attachments.BOND, link);
        return effect;
    }

    public static boolean isCaster(Entity effect, Entity candidate) {
        LeviathanBond link = bond(effect);
        return link != null && link.caster().equals(candidate.getUUID());
    }

    public static boolean alliedTo(EntityFriendlyCreature ally, Entity other) {
        Entity boss = body(other);
        LeviathanBond link = bond(boss);
        if (link == null) return false;
        Player owner = ally.getOwner();
        if (owner == null || ally.isAlliedTo(boss.getTeam()) || link.owner().equals(ally.getOwnerUUID()) || owner.isAlliedTo(boss)) return true;
        Player summoner = boss.level().getPlayerByUUID(link.owner());
        return summoner == null || !canFight(link, summoner, owner)
                || (owner.getLastHurtByMob() != boss && owner.getLastHurtMob() != boss);
    }

    private static boolean canFight(LeviathanBond link, Player owner, Player other) {
        return other.isAlive() && !other.isSpectator() && !other.getAbilities().invulnerable
                && link.permitsPlayer(other.getUUID(), owner.isAlliedTo(other),
                        owner.getServer().isPvpAllowed(), owner.canHarmPlayer(other));
    }

    private static boolean engaged(Player owner, Mob boss, Entity target) {
        return owner.getLastHurtMob() == target || owner.getLastHurtByMob() == target || boss.getLastHurtByMob() == target;
    }

    public static boolean enemy(Mob boss, LivingEntity target) {
        return target != null && target.isAlive() && !target.isSpectator() && boss.level() == target.level()
                && boss.canAttackType(target.getType()) && boss.canAttack(target) && !boss.isAlliedTo(target)
                && DraconicCompat.canAssistAgainst(target);
    }

    public static boolean protectedFrom(Entity source, Entity victim) {
        LeviathanBond link = bond(source);
        if (link == null) return false;
        ServerLevel level = (ServerLevel) source.level();
        Entity caster = source instanceof LeviathanHooks ? source : level.getEntity(link.caster());
        if (!(caster instanceof Mob boss) || !(boss instanceof LeviathanHooks)
                || !boss.getUUID().equals(link.caster()) || !link.equals(bond(boss))) return true;
        Player owner = level.getPlayerByUUID(link.owner());
        if (owner == null || !owner.isAlive() || owner.isSpectator()) return true;

        Entity target = body(victim);
        // Delegate derived hits to the native team/tag check, which also calls our body hook.
        if (source != boss) return target == null || boss.isAlliedTo(target);
        if (target == null || target == owner || target instanceof LeviathanHooks || owner.isAlliedTo(target)
                || boss.isAlliedTo(target.getTeam())) return true;
        if (!(target instanceof LivingEntity living)) return false;
        if (!living.isAlive() || living.isSpectator()) return true;
        if (living instanceof Player player) return !canFight(link, owner, player) || !engaged(owner, boss, player);

        UUID master = living instanceof EntityFriendlyCreature friendly ? friendly.getOwnerUUID()
                : living instanceof OwnableEntity pet ? pet.getOwnerUUID() : null;
        if (master != null) {
            Player other = level.getPlayerByUUID(master);
            return other == null || !canFight(link, owner, other) || !engaged(owner, boss, living);
        }
        return !(living instanceof Enemy) && !engaged(owner, boss, living);
    }

    private static void changeTarget(LivingChangeTargetEvent event) {
        LivingEntity target = event.getNewAboutToBeSetTarget();
        if (target != null && event.getEntity() instanceof Mob boss && bound(boss) && !enemy(boss, target)) {
            event.setNewAboutToBeSetTarget(null);
        }
    }

    public static void updatePull(Entity rift) {
        if (bond(rift) == null) return;
        List<UUID> allowed = rift.level().players().stream()
                .filter(player -> !protectedFrom(rift, player)).map(Entity::getUUID).toList();
        if (!allowed.equals(rift.getExistingDataOrNull(Attachments.PULL))) rift.setData(Attachments.PULL, allowed);
    }

    public static boolean blockPull(Entity rift, Entity target) {
        if (!rift.level().isClientSide) return protectedFrom(rift, target);
        List<UUID> allowed = rift.getExistingDataOrNull(Attachments.PULL);
        return allowed != null && target instanceof Player && !allowed.contains(target.getUUID());
    }

    // Orb and rift pass the (possibly missing) owner to Level.explode. Preserve the
    // original damage source and associate just this synchronous detonation with the skill.
    public static Explosion explode(Entity skill, Level level, Entity owner, double x, double y, double z,
                                    float power, boolean fire, Level.ExplosionInteraction mode) {
        if (bond(skill) == null) return level.explode(owner, x, y, z, power, fire, mode);
        Entity previous = EXPLODING.get();
        EXPLODING.set(skill);
        try {
            return level.explode(owner, x, y, z, power, fire, mode);
        } finally {
            if (previous == null) EXPLODING.remove();
            else EXPLODING.set(previous);
        }
    }

    private static void detonate(ExplosionEvent.Detonate event) {
        Entity direct = event.getExplosion().getDirectSourceEntity();
        Entity source = direct == null ? EXPLODING.get() : direct;
        if (bond(source) != null) event.getAffectedEntities().removeIf(target ->
                source instanceof LeviathanHooks ? source.isAlliedTo(target) : protectedFrom(source, target));
    }
}
