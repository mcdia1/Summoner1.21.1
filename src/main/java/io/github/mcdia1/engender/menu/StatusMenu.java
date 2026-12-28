package io.github.mcdia1.engender.menu;

import io.github.mcdia1.engender.entity.base.EntityFriendlyCreature;
import io.github.mcdia1.engender.entity.base.FriendlySpecies;
import io.github.mcdia1.engender.entity.tier4.EntityEnderman;
import io.github.mcdia1.engender.entity.tier6.EntityWitherStorm;
import io.github.mcdia1.engender.entity.tier6.StormBoss;
import io.github.mcdia1.engender.registry.EngenderAttributes;
import io.github.mcdia1.engender.registry.EngenderBlocks;
import io.github.mcdia1.engender.registry.EngenderItems;
import javax.annotation.Nullable;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Mth;
import net.minecraft.world.SimpleMenuProvider;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ContainerData;
import net.minecraft.world.inventory.SimpleContainerData;
import net.minecraft.world.item.ItemStack;

/** A read-only view bound to the original server entity, never to a client-supplied entity ID. */
public final class StatusMenu extends AbstractContainerMenu {
    private static final int FIELDS = 18;
    private final ContainerData data = new SimpleContainerData(FIELDS * 2);
    private final EntityFriendlyCreature mob;

    public StatusMenu(int id, Inventory inventory) {
        this(id, inventory, null);
    }

    private StatusMenu(int id, Inventory inventory, @Nullable EntityFriendlyCreature mob) {
        super(EngenderBlocks.STATUS.get(), id);
        this.mob = mob;
        addDataSlots(data);
        update();
    }

    public static void open(ServerPlayer viewer, EntityFriendlyCreature mob) {
        if (!canView(viewer, mob)) return;
        Component title = mob.getDisplayName().copy().append("  ").append(mob.isWild()
                ? Component.translatable("gui.ageofminecraft.wild")
                : mob.getOwner() != null ? mob.getOwner().getDisplayName()
                : Component.translatable("gui.ageofminecraft.offline"));
        viewer.openMenu(new SimpleMenuProvider((id, inventory, player) ->
                canView(player, mob) ? new StatusMenu(id, inventory, mob) : null, title));
    }

    private static boolean canView(Player viewer, EntityFriendlyCreature mob) {
        return viewer.isAlive() && !viewer.isSpectator() && mob.isAlive() && !mob.isRemoved()
                && viewer.level() == mob.level() && viewer.distanceToSqr(mob) <= 64
                && viewer.isHolding(EngenderItems.get("statchecker"));
    }

    @Override public boolean stillValid(Player player) {
        return mob == null ? player.level().isClientSide() : canView(player, mob);
    }

    @Override public ItemStack quickMoveStack(Player player, int slot) {
        // There are no movable slots in the inspection screen.
        return ItemStack.EMPTY;
    }

    private void set(int index, int value) {
        data.set(index * 2, value & 65535);
        data.set(index * 2 + 1, value >>> 16);
    }

    public int value(int index) {
        return (data.get(index * 2) & 65535) | (data.get(index * 2 + 1) << 16);
    }

    private void update() {
        if (mob == null) return;
        set(0, mob.getLevelIndex() + 1);
        set(1, (int) mob.getEXP());
        set(2, (int) mob.getNextLevelRequirement());
        set(3, (int) mob.getTotalEXP());
        set(4, Mth.ceil(mob instanceof StormBoss storm ? storm.totalHealth() : mob.getHealth()));
        set(5, mob instanceof StormBoss storm ? (mob instanceof EntityWitherStorm body && body.severed()
                ? 1000 : storm.growth()) : Mth.ceil(mob.getMaxHealth()));
        set(6, (int) mob.getEnergy());
        set(7, mob.getArmorValue());
        set(8, (int) mob.getAttributeValue(Attributes.ARMOR_TOUGHNESS));
        set(9, (int) mob.getAttributeValue(EngenderAttributes.STRENGTH));
        set(10, (int) mob.getAttributeValue(EngenderAttributes.STAMINA));
        set(11, (int) mob.getAttributeValue(EngenderAttributes.INTELLIGENCE));
        set(12, (int) mob.getAttributeValue(EngenderAttributes.DEXTERITY));
        set(13, (int) mob.getAttributeValue(EngenderAttributes.AGILITY));
        set(14, mob.isHero() ? 1 : 0);
        set(15, mob.getSpecialAttackTimer());
        set(16, tier());
        set(17, mob.getId());
    }

    @Override public void broadcastChanges() {
        update();
        super.broadcastChanges();
    }

    private int tier() {
        int variant = mob instanceof FriendlySpecies species ? species.variant() : 0;
        return switch (BuiltInRegistries.ENTITY_TYPE.getKey(mob.getType()).getPath()) {
            case "rabbithelpful" -> variant == 99 ? 4 : 1;
            case "zombiehelpful", "pigzombiehelpful", "skeletonhelpful" -> variant != 0 ? 4 : 3;
            case "endermanhelpful" -> mob instanceof EntityEnderman enderman && enderman.enhanced() ? 6 : 4;
            case "bathelpful", "chickenhelpful", "cowhelpful", "mushroomcowhelpful",
                    "parrothelpful", "pighelpful", "sheephelpful", "ozelothelpful",
                    "llamahelpful", "polarbearhelpful", "vexhelpful", "vindicatorhelpful",
                    "illusionerhelpful" -> 1;
            case "squidhelpful", "villagerhelpful", "snowmanhelpful", "silverfishhelpful",
                    "endermitehelpful", "wolfhelpful" -> 2;
            case "spiderhelpful", "creeperhelpful", "slimehelpful", "lavaslimehelpful",
                    "prisonslimehelpful" -> 3;
            case "blazehelpful", "cavespiderhelpful", "creederhelpful", "ghasthelpful",
                    "guardianhelpful", "icespiderhelpful", "icyendercreeperhelpful", "prisonspiderhelpful",
                    "shulkerhelpful", "witchhelpful" -> 4;
            case "abomniablesnowmanhelpful", "elderguardianhelpful", "enderdragonhelpful", "eversourcehelpful",
                    "evokerhelpful", "ghastherhelpful", "gianthelpful", "icegolemhelpful",
                    "villagergolemhelpful", "magmagolemhelpful", "prisongolemhelpful", "witherbosshelpful", "guardian_wither" -> 5;
            case "portal", "chaosguardianhelpful", "witherbosscommandblockhelpful", "witherstormbosshelpful" -> 6;
            case "darkness" -> 7;
            default -> 1;
        };
    }
}
