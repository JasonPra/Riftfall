package org.Azkerash.riftfall.economy;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.entity.ai.memory.MemoryModuleType;
import net.minecraft.world.entity.npc.VillagerProfession;
import net.minecraft.world.item.*;
import net.minecraft.world.item.crafting.*;

import org.Azkerash.riftfall.association.VillageResident;
import org.Azkerash.riftfall.inventory.InventoryTransactions;

import java.util.*;

/**
 * Each resident owns one physical stockroom; neither reloads nor a broken chest mint replacement
 * goods.
 */
public final class ResidentStock {
    public static StockChest get(VillageResident resident) {
        if (!(resident.level() instanceof ServerLevel level)) {
            return null;
        }
        var tag = resident.getPersistentData();
        if (!tag.contains("MerchantStockPos")) {
            return null;
        }
        var pos = BlockPos.of(tag.getLong("MerchantStockPos"));
        if (!level.hasChunkAt(pos)) {
            return null;
        }
        return level.getBlockEntity(pos) instanceof StockChest chest
                        && resident.getUUID().equals(chest.owner())
                ? chest
                : null;
    }

    public static void assign(VillageResident resident, StockChest chest) {
        if (chest.owner() != null && !chest.owner().equals(resident.getUUID())) {
            return;
        }
        chest.claim(resident.getUUID());
        resident.getPersistentData().putLong("MerchantStockPos", chest.getBlockPos().asLong());
        if (!resident.getPersistentData().getBoolean("MerchantStockSeeded")) {
            // A finite opening inventory, granted once in this resident's lifetime.
            var stacks = InventoryTransactions.copy(chest, chest.getContainerSize());
            for (var offer : resident.getOffers()) {
                if (!offer.getResult().is(Items.EMERALD)) {
                    var candidate = new ArrayList<ItemStack>();
                    for (var s : stacks) {
                        candidate.add(s.copy());
                    }
                    if (InventoryTransactions.add(
                            candidate,
                            offer.getResult()
                                    .copyWithCount(
                                            Math.min(
                                                    offer.getResult().getMaxStackSize(),
                                                    offer.getResult().getCount() * 2)))) {
                        stacks = candidate;
                    }
                }
            }
            InventoryTransactions.commit(chest, stacks);
            resident.getPersistentData().putBoolean("MerchantStockSeeded", true);
        }
    }

    public static StockChest ensure(VillageResident resident) {
        if (org.Azkerash.riftfall.gathering.Smithing.profession(resident)) {
            var h = org.Azkerash.riftfall.gathering.Smithing.workplace(resident);
            return h == null ? null : h.sales();
        }
        var chest = get(resident);
        if (chest != null) {
            return chest;
        }
        if (resident.getPersistentData().contains("MerchantStockPos")
                || resident.isBaby()
                || resident.getVillagerData().getProfession() == VillagerProfession.NONE
                || resident.getVillagerData().getProfession() == VillagerProfession.NITWIT) {
            return null;
        }
        if (resident.getVillagerData().getProfession() == VillagerProfession.FISHERMAN) {
            var existing = org.Azkerash.riftfall.gathering.FishingWorkplace.claimChest(resident);
            if (existing != null) return existing;
        }
        var level = (ServerLevel) resident.level();
        for (var memory : List.of(MemoryModuleType.HOME, MemoryModuleType.JOB_SITE)) {
            var home = resident.getBrain().getMemory(memory);
            if (home.isEmpty() || home.get().dimension() != level.dimension()) {
                continue;
            }
            var anchor = home.get().pos();
            if (!level.hasChunkAt(anchor) || level.canSeeSky(anchor)) {
                continue;
            }
            // Conceal beneath the building's floor, replacing only natural earth/stone, never
            // furniture or an existing container.
            for (int depth = 2; depth <= 3; depth++) {
                for (int dx = -1; dx <= 1; dx++) {
                    for (int dz = -1; dz <= 1; dz++) {
                        var pos = anchor.offset(dx, -depth, dz);
                        var state = level.getBlockState(pos);
                        if (level.getBlockEntity(pos) != null
                                || !state.getFluidState().isEmpty()
                                || !(state.is(BlockTags.DIRT)
                                        || state.is(BlockTags.BASE_STONE_OVERWORLD))) {
                            continue;
                        }
                        if (!level.getBlockState(pos.above()).isSolidRender(level, pos.above())
                                || !level.getBlockState(pos.below())
                                        .isSolidRender(level, pos.below())) {
                            continue;
                        }
                        level.setBlock(pos, VillageEconomy.STOCK.get().defaultBlockState(), 3);
                        if (level.getBlockEntity(pos) instanceof StockChest placed) {
                            assign(resident, placed);
                            return placed;
                        }
                    }
                }
            }
        }
        return null;
    }

    public static void tick(VillageResident resident) {
        if (resident.level().isClientSide || resident.tickCount % 100 != 0) {
            return;
        }
        var chest = ensure(resident);
        if (chest == null) {
            return;
        }
        var work = resident.getBrain().getMemory(MemoryModuleType.LAST_WORKED_AT_POI);
        if (work.isEmpty()
                || work.get() <= resident.getPersistentData().getLong("MerchantStockWorked")) {
            return;
        }
        resident.getPersistentData().putLong("MerchantStockWorked", work.get());
        var stock = InventoryTransactions.copy(chest, chest.getContainerSize());
        // Actual harvested/picked-up material enters the same stockroom used for trading.
        for (int i = 0; i < resident.getInventory().getContainerSize(); i++) {
            var item = resident.getInventory().getItem(i);
            if (item.isEmpty() || item.getCount() <= 8) {
                continue;
            }
            var trial = copy(stock);
            int amount = item.getCount() - 8;
            if (InventoryTransactions.add(trial, item.copyWithCount(amount))) {
                stock = trial;
                item.shrink(amount);
                resident.getInventory().setChanged();
            }
        }
        var offers = resident.getOffers();
        if (!offers.isEmpty()) {
            int cursor = resident.getPersistentData().getInt("MerchantStockCraft");
            resident.getPersistentData().putInt("MerchantStockCraft", cursor + 1);
            var output = offers.get(Math.floorMod(cursor, offers.size())).getResult();
            if (!output.is(Items.EMERALD)
                    && stock.stream()
                                    .filter(s -> ItemStack.isSameItemSameComponents(s, output))
                                    .mapToInt(ItemStack::getCount)
                                    .sum()
                            < output.getCount() * 4) {
                for (var holder :
                        resident.level().getRecipeManager().getAllRecipesFor(RecipeType.CRAFTING)) {
                    var recipe = holder.value();
                    var result = recipe.getResultItem(resident.registryAccess());
                    if (!result.is(output.getItem()) || recipe.getIngredients().isEmpty()) {
                        continue;
                    }
                    var trial = copy(stock);
                    boolean valid = true;
                    for (var ingredient : recipe.getIngredients()) {
                        if (ingredient.isEmpty()) {
                            continue;
                        }
                        var found =
                                trial.stream()
                                        .filter(s -> !s.isEmpty() && ingredient.test(s))
                                        .findFirst();
                        if (found.isEmpty()) {
                            valid = false;
                            break;
                        }
                        found.get().shrink(1);
                    }
                    if (valid
                            && InventoryTransactions.add(
                                    trial, output.copyWithCount(result.getCount()))) {
                        stock = trial;
                        break;
                    }
                }
            }
        }
        InventoryTransactions.commit(chest, stock);
    }

    private static List<ItemStack> copy(List<ItemStack> stock) {
        return new ArrayList<>(stock.stream().map(ItemStack::copy).toList());
    }

    private ResidentStock() {}
}
