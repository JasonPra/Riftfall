package org.Azkerash.riftfall.economy;

import net.minecraft.core.*;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.world.*;
import net.minecraft.world.entity.player.*;
import net.minecraft.world.inventory.*;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.entity.BaseContainerBlockEntity;
import net.minecraft.world.level.block.state.BlockState;

import org.Azkerash.riftfall.inventory.InventoryTransactions;

import java.util.*;

public class StockChest extends BaseContainerBlockEntity implements WorldlyContainer {
    private NonNullList<ItemStack> items = NonNullList.withSize(54, ItemStack.EMPTY);
    private UUID owner;

    public StockChest(BlockPos pos, BlockState state) {
        this(VillageEconomy.STOCK_ENTITY.get(), pos, state);
    }

    protected StockChest(
            net.minecraft.world.level.block.entity.BlockEntityType<?> type,
            BlockPos pos,
            BlockState state) {
        super(type, pos, state);
    }

    public UUID owner() {
        return owner;
    }

    public void claim(UUID id) {
        owner = id;
        setChanged();
    }

    @Override
    public int getContainerSize() {
        return items.size();
    }

    @Override
    protected NonNullList<ItemStack> getItems() {
        return items;
    }

    @Override
    protected void setItems(NonNullList<ItemStack> items) {
        this.items = items;
    }

    @Override
    protected Component getDefaultName() {
        return Component.translatable("container.riftfall.private_stock");
    }

    @Override
    protected AbstractContainerMenu createMenu(int id, Inventory inventory) {
        return new StockMenu(id, inventory, this);
    }

    @Override
    protected void saveAdditional(CompoundTag tag, HolderLookup.Provider lookup) {
        super.saveAdditional(tag, lookup);
        ContainerHelper.saveAllItems(tag, items, lookup);
        if (owner != null) {
            tag.putUUID("StockOwner", owner);
        }
    }

    @Override
    protected void loadAdditional(CompoundTag tag, HolderLookup.Provider lookup) {
        super.loadAdditional(tag, lookup);
        items = NonNullList.withSize(54, ItemStack.EMPTY);
        ContainerHelper.loadAllItems(tag, items, lookup);
        owner = tag.hasUUID("StockOwner") ? tag.getUUID("StockOwner") : null;
    }

    @Override
    public int[] getSlotsForFace(Direction side) {
        return new int[0];
    }

    @Override
    public boolean canPlaceItemThroughFace(int slot, ItemStack stack, Direction side) {
        return false;
    }

    @Override
    public boolean canTakeItemThroughFace(int slot, ItemStack stack, Direction side) {
        return false;
    }

    private static final class StockMenu extends ChestMenu {
        private final StockChest stock;

        StockMenu(int id, Inventory inventory, StockChest stock) {
            super(MenuType.GENERIC_9x6, id, inventory, stock, 6);
            this.stock = stock;
        }

        @Override
        public void clicked(int slot, int button, ClickType type, Player player) {
            var before = InventoryTransactions.copy(stock, stock.getContainerSize());
            super.clicked(slot, button, type, player);
            if (!player.level().isClientSide && !player.isCreative() && !player.isSpectator()) {
                var after = InventoryTransactions.copy(stock, stock.getContainerSize());
                for (var stack : before) {
                    if (!stack.isEmpty()) {
                        int old =
                                before.stream()
                                        .filter(s -> ItemStack.isSameItemSameComponents(s, stack))
                                        .mapToInt(ItemStack::getCount)
                                        .sum();
                        int now =
                                after.stream()
                                        .filter(s -> ItemStack.isSameItemSameComponents(s, stack))
                                        .mapToInt(ItemStack::getCount)
                                        .sum();
                        if (now < old) {
                            StockTheft.alert(stock, player);
                            break;
                        }
                    }
                }
            }
        }
    }
}
