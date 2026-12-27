package io.github.mcdia1.engender.entity.tier2;

import io.github.mcdia1.engender.compat.LegacyOffers;
import io.github.mcdia1.engender.compat.LegacyStacks;
import io.github.mcdia1.engender.entity.ai.FarmGoal;
import io.github.mcdia1.engender.entity.ai.FollowLeaderGoal;
import io.github.mcdia1.engender.entity.ai.FriendlyMeleeGoal;
import io.github.mcdia1.engender.entity.base.FriendlySpecies;
import io.github.mcdia1.engender.entity.tier4.EntityWitch;
import io.github.mcdia1.engender.registry.FriendlyEntities;
import java.util.EnumSet;
import javax.annotation.Nullable;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.NbtOps;
import net.minecraft.nbt.Tag;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.DifficultyInstance;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.ExperienceOrb;
import net.minecraft.world.entity.LightningBolt;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.SpawnGroupData;
import net.minecraft.world.entity.ai.goal.FloatGoal;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.ai.goal.LookAtPlayerGoal;
import net.minecraft.world.entity.ai.goal.MoveTowardsRestrictionGoal;
import net.minecraft.world.entity.ai.goal.RandomStrollGoal;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.MerchantMenu;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.trading.Merchant;
import net.minecraft.world.item.trading.MerchantOffer;
import net.minecraft.world.item.trading.MerchantOffers;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.ServerLevelAccessor;

public final class EntityVillager extends FriendlySpecies implements Merchant {
    private static final EntityDataAccessor<Integer> CAREER =
            SynchedEntityData.defineId(EntityVillager.class, EntityDataSerializers.INT);

    @Override protected void defineSynchedData(SynchedEntityData.Builder builder) {
        super.defineSynchedData(builder);
        builder.define(CAREER, 0);
    }

    public EntityVillager(EntityType<? extends EntityVillager> type, Level level) {
        super(type, level);
        xpReward = 5;
        setCanPickUpLoot(true);
    }

    @Override
    protected void registerGoals() {
        super.registerGoals();
        goalSelector.addGoal(0, new FloatGoal(this));
        goalSelector.addGoal(3, new FollowLeaderGoal(this, 1.5, 24.0F, 9.0F));
        goalSelector.addGoal(5, new MoveTowardsRestrictionGoal(this, 1.0));
        goalSelector.addGoal(2, new FriendlyMeleeGoal(this, 1.5));
        goalSelector.addGoal(7, new RandomStrollGoal(this, 1.0, 80));
        goalSelector.addGoal(10, new LookAtPlayerGoal(this, LivingEntity.class, 8.0F));
        goalSelector.addGoal(6, new FarmGoal(this));
        goalSelector.addGoal(1, new Goal() {
            { setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK, Flag.JUMP)); }
            @Override public boolean canUse() { return customer != null && mayTrade(customer); }
            @Override public void start() { getNavigation().stop(); }
            @Override public void tick() { if (customer != null) getLookControl().setLookAt(customer, 10, 40); }
        });
    }

    @Override
    public void thunderHit(ServerLevel world, LightningBolt bolt) {
        if (!isAlive()) return;
        EntityWitch witch = FriendlyEntities.WITCH.get().create(world);
        if (witch == null) return;
        witch.moveTo(position(), getYRot(), getXRot());
        witch.setNoAi(isNoAi());
        witch.setCustomName(getCustomName());
        if (addAlly(world, witch)) discard();
    }

    private final SimpleContainer inventory = new SimpleContainer(8);
    private MerchantOffers offers;
    private Tag unreadOffers, unreadInventory;
    private Player customer;
    private int riches, careerLevel, reset, xp;
    private boolean willing;

    @Override
    public SpawnGroupData finalizeSpawn(ServerLevelAccessor world, DifficultyInstance difficulty,
            MobSpawnType reason, @Nullable SpawnGroupData group) {
        SpawnGroupData result = super.finalizeSpawn(world, difficulty, reason, group);
        variant(random.nextInt(5));
        return result;
    }

    public int career() { return entityData.get(CAREER); }
    public void setProfession(int profession) { variant(profession); }

    private boolean mayTrade(Player player) {
        return isAlive() && !isBaby() && !isNoAi() && player.isAlive() && !player.isSpectator()
                && player.level() == level() && isAlliedTo(player) && distanceToSqr(player) <= 16;
    }

    @Override
    protected InteractionResult mobInteract(Player player, InteractionHand hand) {
        if (hand == InteractionHand.MAIN_HAND && !player.isCrouching() && mayTrade(player)) {
            if (!isClientSide() && customer == null && !getOffers().isEmpty()) {
                customer = player;
                getNavigation().stop();
                openTradingScreen(player, getDisplayName(), careerLevel);
                if (!(player.containerMenu instanceof MerchantMenu)) customer = null;
            }
            return InteractionResult.sidedSuccess(isClientSide());
        }
        return super.mobInteract(player, hand);
    }

    @Override
    public void tick() {
        super.tick();
        if (isClientSide()) return;
        if (customer != null && (!mayTrade(customer) || !onGround() || isInWater() || hurtTime > 0
                || !(customer.containerMenu instanceof MerchantMenu))) {
            Player previous = customer;
            customer = null;
            if (previous.containerMenu instanceof MerchantMenu) previous.closeContainer();
        }
        if (customer == null && reset > 0 && --reset == 0 && isAlive()) {
            if (offers != null) offers.forEach(MerchantOffer::resetUses);
            careerLevel++;
            addEffect(new MobEffectInstance(MobEffects.REGENERATION, 200, 1));
        }
    }

    @Override
    public MerchantOffers getOffers() {
        if (offers == null) {
            if (isClientSide() || unreadOffers != null) return new MerchantOffers();
            offers = new VillageOffers().create(level(), random);
            entityData.set(CAREER, 1);
            careerLevel = 1;
        }
        return offers;
    }

    @Override
    public void notifyTrade(MerchantOffer offer) {
        if (!(level() instanceof ServerLevel world) || customer == null || !mayTrade(customer)) return;
        offer.increaseUses();
        xp += offer.getXp();
        willing = true;
        reset = 40;
        if (offer.getCostA().is(Items.EMERALD)) riches += offer.getCostA().getCount();
        if (offer.shouldRewardExp()) ExperienceOrb.award(world, position(), 8 + random.nextInt(4));
        playSound(getNotifyTradeSound(), 1, 1);
    }

    @Override public void setTradingPlayer(@Nullable Player player) { customer = player; }
    @Override @Nullable public Player getTradingPlayer() { return customer; }
    @Override public void overrideOffers(MerchantOffers value) { offers = value; }
    @Override public int getVillagerXp() { return xp; }
    @Override public void overrideXp(int value) { xp = value; }
    @Override public boolean showProgressBar() { return false; }
    @Override public SoundEvent getNotifyTradeSound() { return SoundEvents.VILLAGER_YES; }
    @Override public boolean isClientSide() { return level().isClientSide(); }
    @Override public void notifyTradeUpdated(ItemStack result) {
        if (customer != null) playSound(result.isEmpty() ? SoundEvents.VILLAGER_NO : SoundEvents.VILLAGER_YES, 1, 1);
    }

    private static boolean seedItem(ItemStack s) {
        return s.is(Items.WHEAT_SEEDS) || s.is(Items.BEETROOT_SEEDS) || s.is(Items.CARROT) || s.is(Items.POTATO);
    }

    public ItemStack seed() {
        for (int i = 0; i < inventory.getContainerSize(); i++) {
            if (seedItem(inventory.getItem(i))) return inventory.getItem(i);
        }
        return ItemStack.EMPTY;
    }

    public boolean needsFood() {
        for (int i = 0; i < inventory.getContainerSize(); i++) {
            ItemStack s = inventory.getItem(i);
            if (s.is(Items.BREAD) && s.getCount() >= 15 || s.is(Items.WHEAT) && s.getCount() >= 45
                    || (s.is(Items.CARROT) || s.is(Items.POTATO)) && s.getCount() >= 60) return false;
        }
        return true;
    }

    @Override
    public boolean wantsToPickUp(ItemStack stack) {
        return unreadInventory == null && inventory.canAddItem(stack) && (seedItem(stack) || stack.is(Items.WHEAT)
                || stack.is(Items.BEETROOT) || stack.is(Items.BREAD));
    }

    @Override
    protected void pickUpItem(ItemEntity item) {
        if (!wantsToPickUp(item.getItem())) return;
        int count = item.getItem().getCount();
        ItemStack rest = inventory.addItem(item.getItem());
        take(item, count - rest.getCount());
        if (rest.isEmpty()) item.discard();
        else item.setItem(rest);
    }

    @Override
    public void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        tag.putInt("Profession", variant());
        tag.putInt("Career", career());
        tag.putInt("CareerLevel", careerLevel);
        tag.putInt("Riches", riches);
        tag.putInt("TradeXp", xp);
        tag.putInt("Restock", reset);
        tag.putBoolean("Willing", willing);
        tag.put("Inventory", unreadInventory == null ? inventory.createTag(registryAccess()) : unreadInventory.copy());
        if (unreadOffers != null) tag.put("Offers", unreadOffers.copy());
        else if (offers != null) tag.put("Offers", MerchantOffers.CODEC
                .encodeStart(registryAccess().createSerializationContext(NbtOps.INSTANCE), offers).getOrThrow());
    }

    @Override
    public void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        variant(tag.getInt("Profession"));
        entityData.set(CAREER, tag.getInt("Career"));
        careerLevel = tag.getInt("CareerLevel");
        riches = tag.getInt("Riches");
        xp = tag.getInt("TradeXp");
        reset = Math.clamp(tag.getInt("Restock"), 0, 40);
        willing = tag.getBoolean("Willing");
        inventory.clearContent();
        unreadInventory = tag.contains("Inventory") ? tag.get("Inventory").copy() : null;
        if (unreadInventory instanceof ListTag list && list.size() <= inventory.getContainerSize()) {
            var decoded = new java.util.ArrayList<ItemStack>();
            for (Tag entry : list) {
                if (!(entry instanceof CompoundTag stack)) break;
                ItemStack item = LegacyStacks.read(registryAccess(), stack);
                if (item.isEmpty()) break;
                decoded.add(item);
            }
            if (decoded.size() == list.size()) {
                for (int i = 0; i < decoded.size(); i++) inventory.setItem(i, decoded.get(i));
                unreadInventory = null;
            }
        }
        customer = null;
        unreadOffers = tag.contains("Offers") ? tag.get("Offers").copy() : null;
        if (unreadOffers == null) offers = null;
        else if (unreadOffers instanceof CompoundTag original && LegacyOffers.matches(original)) {
            offers = LegacyOffers.read(level(), original);
        } else {
            offers = MerchantOffers.CODEC.parse(registryAccess().createSerializationContext(NbtOps.INSTANCE),
                    unreadOffers).result().orElse(null);
        }
        if (offers != null) unreadOffers = null;
    }
}
