package io.github.mcdia1.engender.block;

import io.github.mcdia1.engender.compat.LegacyStacks;
import io.github.mcdia1.engender.compat.draconicevolution.DraconicCompat;
import io.github.mcdia1.engender.config.EngenderConfig;
import io.github.mcdia1.engender.entity.effect.ManaOrb;
import io.github.mcdia1.engender.item.ManaCollector;
import io.github.mcdia1.engender.registry.EngenderBlocks;
import io.github.mcdia1.engender.registry.EngenderItems;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.NonNullList;
import net.minecraft.core.component.DataComponentMap;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.Container;
import net.minecraft.world.ContainerHelper;
import net.minecraft.world.Containers;
import net.minecraft.world.MenuProvider;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.ContainerData;
import net.minecraft.world.inventory.SimpleContainerData;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.CustomData;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;

public final class FusionBlockEntity extends BlockEntity implements Container, MenuProvider {
    public static final int MAX_MANA = 2000000;
    public static final int MAX_ENTROPY = 20000;
    private final NonNullList<ItemStack> stacks = NonNullList.withSize(3, ItemStack.EMPTY);
    public static final int POWER_CAPACITY = FusionPower.CAPACITY;
    public static final int POWER_INPUT_LIMIT = FusionPower.INPUT_LIMIT;
    private final FusionPower power = new FusionPower();
    private int mana, entropy, progress, duration;
    private FusionMenu.Status status = FusionMenu.Status.IDLE;
    private ResourceLocation activeInput;
    private Component customName;
    private Tag unreadItems;
    private boolean dropped;

    public FusionBlockEntity(BlockPos pos, BlockState state) {
        super(EngenderBlocks.MACHINE.get(), pos, state);
    }

    private int powerCost() {
        return DraconicCompat.loaded() ? EngenderConfig.FUSION_POWER_COST.get() : 0;
    }

    public int storedPower() { return power.stored(); }

    public boolean canAcceptPower() {
        return level instanceof ServerLevel world && !dropped && !isRemoved() && unreadItems == null
                && world.hasChunkAt(worldPosition) && world.getBlockEntity(worldPosition) == this && powerCost() > 0;
    }

    public long receivePower(long offered, boolean simulate) {
        if (!canAcceptPower()) return 0;
        long accepted = power.receive(offered, simulate, level.getGameTime());
        if (!simulate && accepted > 0) setChanged();
        return accepted;
    }

    @Override public boolean stillValid(Player player) {
        return player.isAlive() && !player.isSpectator() && !isRemoved() && !dropped && unreadItems == null && level == player.level() && level.getBlockEntity(worldPosition) == this
                && player.distanceToSqr(Vec3.atCenterOf(worldPosition)) <= 64;
    }
    @Override public int getContainerSize() { return stacks.size(); }
    @Override public boolean isEmpty() { return stacks.stream().allMatch(ItemStack::isEmpty); }
    @Override public ItemStack getItem(int slot) { return stacks.get(slot); }
    @Override public void clearContent() { stacks.clear(); setChanged(); }
    @Override public void setItem(int slot, ItemStack stack) {
        if (unreadItems != null) return;
        stack.limitSize(getMaxStackSize(stack));
        stacks.set(slot, stack);
        setChanged();
    }
    @Override public ItemStack removeItem(int slot, int count) {
        ItemStack removed = ContainerHelper.removeItem(stacks, slot, count);
        if (!removed.isEmpty()) setChanged();
        return removed;
    }
    @Override public ItemStack removeItemNoUpdate(int slot) { return ContainerHelper.takeItem(stacks, slot); }
    @Override public boolean canPlaceItem(int slot, ItemStack stack) {
        if (unreadItems != null) return false;
        return slot == 0 && FusionRecipes.find(stack) != null || slot == 1 && stack.getItem() instanceof ManaCollector;
    }

    void dropInventory(Level level, BlockPos pos) {
        if (dropped) return;
        dropped = true;
        power.load(0);
        if (level instanceof ServerLevel world) {
            int storedMana = mana, storedEntropy = entropy;
            mana = entropy = 0;
            ManaOrb.spawn(world, Vec3.atCenterOf(pos), storedMana, false);
            ManaOrb.spawn(world, Vec3.atCenterOf(pos), storedEntropy, true);
        }
        Containers.dropContents(level, pos, this);
        stacks.clear();
    }

    @Override public FusionMenu createMenu(int id, Inventory inventory, Player player) {
        if (!stillValid(player)) return null;
        // Each observer has its own change tracker. Only the block entity owns the balances.
        ContainerData data = new SimpleContainerData(FusionMenu.FIELD_COUNT) {
            @Override public int get(int field) {
                return switch (field) {
                    case 0 -> progress;
                    case 1 -> duration;
                    case 2 -> mana & 65535;
                    case 3 -> mana >>> 16;
                    case 4 -> entropy;
                    case 5 -> power.stored() & 65535;
                    case 6 -> powerCost() == 0 ? -1 : power.stored() >>> 16;
                    case 7 -> status.ordinal();
                    default -> throw new IndexOutOfBoundsException(field);
                };
            }
        };
        return new FusionMenu(id, inventory, this, data);
    }

    @Override public Component getDisplayName() {
        return customName == null ? Component.translatable("block.ageofminecraft.mob_spawner_spc") : customName;
    }

    @Override protected void saveAdditional(CompoundTag tag, HolderLookup.Provider lookup) {
        super.saveAdditional(tag, lookup);
        if (unreadItems == null) ContainerHelper.saveAllItems(tag, stacks, lookup);
        else tag.put("Items", unreadItems.copy());
        tag.putInt("Mana", mana);
        tag.putInt("Entropy", entropy);
        if (power.stored() > 0) tag.putInt("DraconicPower", power.stored());
        if (activeInput != null) tag.putString("RecipeInput", activeInput.toString());
        tag.putInt("CookTime", progress);
        tag.putInt("CookTimeTotal", duration);
        if (customName != null) tag.putString("CustomName", Component.Serializer.toJson(customName, lookup));
    }

    private void readBalances(CompoundTag tag) {
        // 1.12 narrowed a non-negative balance to a short. Only its low 16 bits survived.
        mana = tag.contains("Mana", Tag.TAG_SHORT) ? Short.toUnsignedInt(tag.getShort("Mana"))
                : Math.clamp(tag.getInt("Mana"), 0, MAX_MANA);
        entropy = Math.clamp(tag.getInt("Entropy"), 0, MAX_ENTROPY);
    }

    // Publish the inventory only after the entire list is decoded. Don't let a hopper overwrite a failed import.
    private void loadStacks(Tag items, HolderLookup.Provider lookup) {
        unreadItems = items == null ? null : items.copy();
        if (!(items instanceof ListTag list) || list.size() > stacks.size()) return;
        NonNullList<ItemStack> decoded = NonNullList.withSize(stacks.size(), ItemStack.EMPTY);
        for (Tag entry : list) {
            if (!(entry instanceof CompoundTag stack) || !stack.contains("Slot", Tag.TAG_ANY_NUMERIC)) return;
            int slot = stack.getInt("Slot");
            if (slot < 0 || slot >= stacks.size() || !decoded.get(slot).isEmpty()) return;
            ItemStack value = LegacyStacks.read(lookup, stack);
            if (value.isEmpty()) return;
            decoded.set(slot, value);
        }
        for (int i = 0; i < decoded.size(); i++) stacks.set(i, decoded.get(i));
        unreadItems = null;
    }

    @Override protected void loadAdditional(CompoundTag tag, HolderLookup.Provider lookup) {
        super.loadAdditional(tag, lookup);
        stacks.clear();
        loadStacks(tag.get("Items"), lookup);
        readBalances(tag);
        power.load(tag.getInt("DraconicPower"));
        activeInput = tag.contains("RecipeInput") ? ResourceLocation.tryParse(tag.getString("RecipeInput"))
                : stacks.get(0).isEmpty() ? null : BuiltInRegistries.ITEM.getKey(stacks.get(0).getItem());
        duration = Math.clamp(tag.getInt("CookTimeTotal"), 0, 24000);
        progress = Math.clamp(tag.getInt("CookTime"), 0, Math.max(0, duration - 1));
        String name = tag.getString("CustomName");
        boolean plainName = tag.contains("CookTime", Tag.TAG_SHORT) || tag.contains("Mana", Tag.TAG_SHORT);
        customName = name.isEmpty() ? null : plainName ? Component.literal(name) : parseCustomNameSafe(name, lookup);
    }

    @Override protected void collectImplicitComponents(DataComponentMap.Builder builder) {
        super.collectImplicitComponents(builder);
        if (customName != null) builder.set(DataComponents.CUSTOM_NAME, customName);
    }

    @Override protected void applyImplicitComponents(DataComponentInput input) {
        super.applyImplicitComponents(input);
        customName = input.get(DataComponents.CUSTOM_NAME);
        readBalances(input.getOrDefault(DataComponents.CUSTOM_DATA, CustomData.EMPTY).copyTag());
    }

    static int transferLimit(int stored, int capacity, int available, int rate, int required) {
        int request = required > stored ? required - stored : available > rate + 1 ? rate : 1;
        return Math.min(request, Math.min(available, capacity - stored));
    }

    void serverTick() {
        if (dropped || isRemoved() || unreadItems != null) return;
        ItemStack input = stacks.get(0);
        ItemStack output = stacks.get(2);
        FusionRecipes.Match recipe = FusionRecipes.find(input);
        ItemStack source = stacks.get(1);
        if (source.getItem() instanceof ManaCollector collector) {
            // The guardian's 500k cost would otherwise sit at zero for over two minutes,
            // even with a full collector. Transfer only what the machine can actually store.
            boolean guardian = recipe != null && input.is(EngenderItems.get("fusionchaosguardian"));
            int m = collector.drain(source, false, transferLimit(mana, MAX_MANA, collector.balance(source, false),
                    200, guardian ? recipe.input().mana : 0));
            int e = collector.drain(source, true, transferLimit(entropy, MAX_ENTROPY, collector.balance(source, true),
                    50, guardian ? recipe.input().entropy : 0));
            mana += m;
            entropy += e;
            if (m + e > 0) setChanged();
        }
        if (recipe == null) {
            status = input.isEmpty() ? FusionMenu.Status.IDLE : FusionMenu.Status.UNAVAILABLE;
            decay();
            return;
        }
        ResourceLocation key = BuiltInRegistries.ITEM.getKey(recipe.input());
        if (!key.equals(activeInput) || recipe.duration() != duration) {
            activeInput = key;
            duration = recipe.duration();
            progress = 0;
            setChanged();
        }
        status = recipe.status(output, mana, entropy);
        // Keep completed work across a blocked output. Switching recipes still resets progress.
        if (status != FusionMenu.Status.RUNNING) return;
        // Server-only commit. No second affordability check after deducting the exact cost.
        progress += power.advance(duration - progress, powerCost());
        if (progress >= duration) {
            progress = 0;
            input.shrink(1);
            mana -= recipe.input().mana;
            entropy -= recipe.input().entropy;
            if (output.isEmpty()) stacks.set(2, new ItemStack(recipe.output()));
            else output.grow(1);
            level.playSound(null, worldPosition, SoundEvents.END_PORTAL_SPAWN, SoundSource.BLOCKS, 1, 2);
        }
        setChanged();
    }

    private void decay() {
        if (progress > 0) {
            progress--;
            setChanged();
        }
    }
}
