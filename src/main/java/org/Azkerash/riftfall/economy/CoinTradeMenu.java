package org.Azkerash.riftfall.economy;

import dev.kubas.playersystem.quest.QuestApi;

import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.stats.Stats;
import net.minecraft.world.SimpleMenuProvider;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.npc.ClientSideMerchant;
import net.minecraft.world.entity.player.*;
import net.minecraft.world.inventory.*;
import net.minecraft.world.item.*;
import net.minecraft.world.item.trading.*;

import org.Azkerash.riftfall.association.VillageResident;
import org.Azkerash.riftfall.inventory.InventoryTransactions;

import java.util.*;

/** Native offers and progression, settled atomically against wallet and real stock. */
public final class CoinTradeMenu extends MerchantMenu {
    public static final int MAX_OFFERS = 128;
    private final Merchant merchant;
    private final Player customer;
    private final ContainerData values = new SimpleContainerData(8 + MAX_OFFERS * 3);

    public CoinTradeMenu(int id, Inventory inventory) {
        this(id, inventory, new ClientSideMerchant(inventory.player));
    }

    public CoinTradeMenu(int id, Inventory inventory, Merchant merchant) {
        super(id, inventory, merchant);
        this.merchant = merchant;
        customer = inventory.player;
        // Keep normal inventory synchronization, but the ledger has no draggable payment/inventory
        // slots.
        for (int i = 0; i < slots.size(); i++) {
            var original = slots.get(i);
            var hidden =
                    new Slot(
                            original.container,
                            original.getContainerSlot(),
                            original.x,
                            original.y) {
                        @Override
                        public boolean isActive() {
                            return false;
                        }

                        @Override
                        public boolean mayPlace(ItemStack stack) {
                            return false;
                        }

                        @Override
                        public boolean mayPickup(Player player) {
                            return false;
                        }
                    };
            hidden.index = i;
            slots.set(i, hidden);
        }
        addDataSlots(values);
    }

    @Override
    public MenuType<?> getType() {
        return VillageEconomy.TRADE.get();
    }

    public static void open(Merchant merchant, Player player, Component title, int level) {
        if (!(player instanceof ServerPlayer server)) {
            return;
        }
        if (merchant instanceof VillageResident resident) {
            if (StockTheft.wanted(resident, player)) {
                player.sendSystemMessage(Component.translatable("message.riftfall.trade_wanted"));
                merchant.setTradingPlayer(null);
                return;
            }
            org.Azkerash.riftfall.gathering.Smithing.offers(resident);
            if (ResidentStock.ensure(resident) == null) {
                player.sendSystemMessage(Component.translatable("message.riftfall.no_stockroom"));
                merchant.setTradingPlayer(null);
                return;
            }
        }
        var id =
                player.openMenu(
                        new SimpleMenuProvider(
                                (menuId, inventory, who) ->
                                        new CoinTradeMenu(menuId, inventory, merchant),
                                title));
        if (id.isPresent()) {
            server.sendMerchantOffers(
                    id.getAsInt(),
                    merchant.getOffers(),
                    level,
                    merchant.getVillagerXp(),
                    merchant.showProgressBar(),
                    merchant.canRestock());
        }
    }

    @Override
    public boolean stillValid(Player player) {
        return player.level().isClientSide
                || super.stillValid(player)
                        && merchant instanceof Entity entity
                        && entity.isAlive()
                        && player.distanceToSqr(entity) < 64;
    }

    // This menu transacts from the inventory directly. Never expose native emerald payment slots to
    // forged slot packets.
    @Override
    public void clicked(int slot, int button, ClickType type, Player player) {}

    @Override
    public ItemStack quickMoveStack(Player player, int slot) {
        return ItemStack.EMPTY;
    }

    @Override
    public void tryMoveItems(int index) {}

    public long wallet() {
        return number(0);
    }

    public long purse() {
        return number(4);
    }

    private long number(int start) {
        long value = 0;
        for (int i = 0; i < 4; i++) {
            value |= (values.get(start + i) & 65535L) << (i * 16);
        }
        return value;
    }

    private void number(int start, long value) {
        for (int i = 0; i < 4; i++) {
            values.set(start + i, (int) (value >>> (i * 16) & 65535));
        }
    }

    public int price(int index) {
        return values.get(8 + index * 3);
    }

    public int stock(int index) {
        return values.get(9 + index * 3);
    }

    public int status(int index) {
        return values.get(10 + index * 3);
    }

    private long merchantCoins() {
        return org.Azkerash.riftfall.construction.NpcAccounts.balance(
                (net.minecraft.world.entity.Mob) merchant);
    }

    private void merchantCoins(long coins) {
        org.Azkerash.riftfall.construction.NpcAccounts.balance(
                (net.minecraft.world.entity.Mob) merchant, coins);
    }

    @Override
    public void broadcastChanges() {
        if (customer instanceof ServerPlayer player) {
            number(0, QuestApi.currency(player));
            number(4, merchantCoins());
            var offers = merchant.getOffers();
            for (int i = 0; i < Math.min(MAX_OFFERS, offers.size()); i++) {
                var quote = plan(player, offers.get(i));
                values.set(8 + i * 3, quote.price);
                values.set(9 + i * 3, quote.stock);
                values.set(10 + i * 3, quote.status);
            }
        }
        super.broadcastChanges();
    }

    @Override
    public boolean clickMenuButton(Player player, int index) {
        if (!(player instanceof ServerPlayer server)
                || !stillValid(player)
                || index < 0
                || index >= Math.min(MAX_OFFERS, merchant.getOffers().size())) {
            return false;
        }
        var offer = merchant.getOffers().get(index);
        var plan = plan(server, offer);
        if (plan.status == 9 || plan.status == 10)
            return merchant instanceof VillageResident n
                    && org.Azkerash.riftfall.gathering.Smithing.request(
                            n, offer.getResult().getItem(), offer.getResult().getCount());
        if (plan.status != 0) {
            return false;
        }
        if (plan.debit > 0 && !QuestApi.spendCurrency(server, plan.debit)) {
            return false;
        }
        InventoryTransactions.commit(player.getInventory(), plan.inventory);
        if (plan.chest != null) {
            InventoryTransactions.commit(plan.chest, plan.storage);
        }
        if (plan.credit > 0) {
            QuestApi.addCurrency(server, plan.credit);
        }
        merchantCoins(
                merchantCoins()
                        + plan.debit
                        - plan.credit
                        - org.Azkerash.riftfall.construction.NpcAccounts.levy(
                                (net.minecraft.world.entity.Mob) merchant, plan.debit));
        org.Azkerash.riftfall.construction.NpcAccounts.worked(
                (net.minecraft.world.entity.Mob) merchant);
        merchant.notifyTrade(offer);
        player.awardStat(Stats.TRADED_WITH_VILLAGER);
        if (!offer.getResult().is(Items.EMERALD)) {
            offer.getResult().onCraftedBy(player.level(), player, offer.getResult().getCount());
        }
        server.sendMerchantOffers(
                containerId,
                merchant.getOffers(),
                merchant instanceof VillageResident resident
                        ? resident.getVillagerData().getLevel()
                        : 1,
                merchant.getVillagerXp(),
                merchant.showProgressBar(),
                merchant.canRestock());
        broadcastChanges();
        return true;
    }

    private record Plan(
            int price,
            int stock,
            int status,
            long debit,
            long credit,
            List<ItemStack> inventory,
            StockChest chest,
            List<ItemStack> storage) {}

    private Plan plan(ServerPlayer player, MerchantOffer offer) {
        var chest =
                merchant instanceof VillageResident resident ? ResidentStock.get(resident) : null;
        var storage =
                chest == null
                        ? new ArrayList<ItemStack>()
                        : InventoryTransactions.copy(chest, chest.getContainerSize());
        boolean selling = offer.getResult().is(Items.EMERALD);
        var reference = selling ? offer.getItemCostA() : new ItemCost(offer.getResult().getItem());
        int stock =
                chest == null
                        ? Math.max(0, offer.getMaxUses() - offer.getUses())
                                * offer.getResult().getCount()
                        : selling
                                ? InventoryTransactions.count(storage, reference)
                                : storage.stream()
                                        .filter(
                                                s ->
                                                        ItemStack.isSameItemSameComponents(
                                                                s, offer.getResult()))
                                        .mapToInt(ItemStack::getCount)
                                        .sum();
        int bundle = selling ? offer.getCostA().getCount() : offer.getResult().getCount();
        int emeralds =
                (offer.getCostA().is(Items.EMERALD) ? offer.getCostA().getCount() : 0)
                        + (offer.getCostB().is(Items.EMERALD) ? offer.getCostB().getCount() : 0);
        int price =
                (int)
                        TradePricing.quote(
                                selling ? offer.getResult().getCount() : emeralds,
                                stock,
                                bundle * 4,
                                selling);
        long debit = selling ? (long) emeralds * TradePricing.COINS_PER_EMERALD : price,
                credit = selling ? price : 0;
        var inventory = InventoryTransactions.copy(player.getInventory(), 36);
        int status = 0;
        if (selling
                && offer.getCostA().is(Items.EMERALD)
                && (offer.getCostB().isEmpty() || offer.getCostB().is(Items.EMERALD))) {
            status = 8;
        } else if (offer.isOutOfStock()) {
            status = 1;
        } else if (merchant instanceof VillageResident resident
                && (chest == null || StockTheft.wanted(resident, player))) {
            status = 2;
        } else if (QuestApi.currency(player) < debit) {
            status = 3;
        } else if (merchantCoins() < credit
                || Long.MAX_VALUE - QuestApi.currency(player) < credit
                || Long.MAX_VALUE - merchantCoins() < debit) {
            status = 4;
        }
        if (status == 0) {
            if (!selling && chest != null && !takeExact(storage, offer.getResult())) {
                status = 6;
            }
            if (status == 0
                    && !pay(
                            inventory,
                            storage,
                            offer.getItemCostA(),
                            offer.getCostA().getCount(),
                            chest != null)) {
                status = 5;
            }
            if (status == 0
                    && offer.getItemCostB().isPresent()
                    && !pay(
                            inventory,
                            storage,
                            offer.getItemCostB().get(),
                            offer.getCostB().getCount(),
                            chest != null)) {
                status = 5;
            }
            if (status == 0 && !selling) {
                var output = offer.getResult();
                if (!InventoryTransactions.add(
                        inventory,
                        output,
                        org.Azkerash.riftfall.equipment.player.WeaponEquipment.hotbarWeapon(output)
                                ? 9
                                : 0)) {
                    status = 7;
                }
            }
        }
        if (status == 6
                && merchant instanceof VillageResident n
                && org.Azkerash.riftfall.gathering.Smithing.canMake(n, offer.getResult().getItem())
                && ItemStack.isSameItemSameComponents(
                        offer.getResult(), new ItemStack(offer.getResult().getItem()))
                && player
                        .level()
                        .getRecipeManager()
                        .getAllRecipesFor(net.minecraft.world.item.crafting.RecipeType.CRAFTING)
                        .stream()
                        .anyMatch(
                                r ->
                                        r.value()
                                                .getResultItem(player.registryAccess())
                                                .is(offer.getResult().getItem()))) {
            status =
                    n.getPersistentData()
                                    .getCompound("SmithRestock")
                                    .contains(
                                            net.minecraft.core.registries.BuiltInRegistries.ITEM
                                                    .getKey(offer.getResult().getItem())
                                                    .toString())
                            ? 10
                            : 9;
        }
        return new Plan(price, stock, status, debit, credit, inventory, chest, storage);
    }

    private static boolean takeExact(List<ItemStack> stacks, ItemStack output) {
        int count =
                stacks.stream()
                        .filter(s -> ItemStack.isSameItemSameComponents(s, output))
                        .mapToInt(ItemStack::getCount)
                        .sum();
        if (count < output.getCount()) {
            return false;
        }
        int amount = output.getCount();
        for (var stack : stacks) {
            if (ItemStack.isSameItemSameComponents(stack, output)) {
                int moved = Math.min(amount, stack.getCount());
                stack.shrink(moved);
                amount -= moved;
                if (amount == 0) {
                    break;
                }
            }
        }
        return true;
    }

    private static boolean pay(
            List<ItemStack> inventory,
            List<ItemStack> storage,
            ItemCost cost,
            int count,
            boolean physical) {
        if (cost.itemStack().is(Items.EMERALD)) {
            return true;
        }
        if (InventoryTransactions.count(inventory, cost) < count) {
            return false;
        }
        for (var stack : inventory) {
            if (cost.test(stack)) {
                int moved = Math.min(count, stack.getCount());
                if (physical && !InventoryTransactions.add(storage, stack.copyWithCount(moved))) {
                    return false;
                }
                stack.shrink(moved);
                count -= moved;
                if (count == 0) {
                    break;
                }
            }
        }
        return true;
    }
}
