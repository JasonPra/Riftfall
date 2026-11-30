package org.Azkerash.riftfall.justice;

import net.minecraft.core.*;
import net.minecraft.nbt.*;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.*;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;

import top.theillusivec4.curios.api.CuriosApi;

import java.util.*;

/**
 * Per-prisoner evidence records survive unloads. Restitution removes only successfully returned
 * stacks.
 */
public final class EvidenceVault extends BlockEntity {
    private CompoundTag records = new CompoundTag();

    public EvidenceVault(BlockPos p, BlockState s) {
        super(JusticeContent.VAULT_ENTITY.get(), p, s);
    }

    @Override
    public void onLoad() {
        super.onLoad();
        if (level instanceof ServerLevel server) {
            JailService.register(server, worldPosition);
        }
    }

    @Override
    public void setRemoved() {
        if (level instanceof ServerLevel server) {
            JailService.unregister(server, worldPosition);
        }
        super.setRemoved();
    }

    @Override
    protected void saveAdditional(CompoundTag tag, HolderLookup.Provider access) {
        super.saveAdditional(tag, access);
        tag.put("Evidence", records.copy());
    }

    @Override
    protected void loadAdditional(CompoundTag tag, HolderLookup.Provider access) {
        super.loadAdditional(tag, access);
        records = tag.getCompound("Evidence").copy();
    }

    public int freeCell(long now) {
        for (int cell = 0; cell < 2; cell++) {
            boolean occupied = false;
            for (String key : records.getAllKeys()) {
                var r = records.getCompound(key);
                if (r.getLong("Until") > now && r.getInt("Cell") == cell) {
                    occupied = true;
                    break;
                }
            }
            if (!occupied) {
                return cell;
            }
        }
        return -1;
    }

    public BlockPos local(int x, int z) {
        var forward = getBlockState().getValue(EvidenceVaultBlock.FACING);
        var right = forward.getCounterClockWise();
        return worldPosition.relative(right, x).relative(forward, z);
    }

    public BlockPos cell(int index) {
        return local(index == 0 ? -5 : 5, -6);
    }

    public BlockPos exit() {
        return local(0, 10);
    }

    public boolean hasEvidence(Player player) {
        return records.contains(player.getStringUUID());
    }

    public void confiscate(ServerPlayer player, int cell, long until) {
        if (hasEvidence(player)) {
            throw new IllegalStateException(
                    "Unclaimed evidence must be collected before another arrest");
        }
        var goods = new ListTag();
        capture(goods, player.containerMenu.getCarried(), "", -1, false);
        player.containerMenu.setCarried(ItemStack.EMPTY);
        player.closeContainer();
        for (int i = 1; i <= 4; i++) {
            var slot = player.inventoryMenu.getSlot(i);
            capture(goods, slot.getItem(), "", -1, false);
            slot.set(ItemStack.EMPTY);
        }
        for (int i = 0; i < player.getInventory().getContainerSize(); i++) {
            capture(goods, player.getInventory().getItem(i), "", i, false);
            player.getInventory().setItem(i, ItemStack.EMPTY);
        }
        CuriosApi.getCuriosInventory(player)
                .ifPresent(
                        inv -> {
                            for (var entry : new ArrayList<>(inv.getCurios().entrySet())) {
                                for (boolean cosmetic : new boolean[] {false, true}) {
                                    var stacks =
                                            cosmetic
                                                    ? entry.getValue().getCosmeticStacks()
                                                    : entry.getValue().getStacks();
                                    for (int i = 0; i < stacks.getSlots(); i++) {
                                        capture(
                                                goods,
                                                stacks.getStackInSlot(i),
                                                entry.getKey(),
                                                i,
                                                cosmetic);
                                        stacks.setStackInSlot(i, ItemStack.EMPTY);
                                    }
                                }
                            }
                        });
        var record = new CompoundTag();
        record.put("Goods", goods);
        record.putInt("Cell", cell);
        record.putLong("Until", until);
        records.put(player.getStringUUID(), record);
        setChanged();
        player.getInventory().setChanged();
        player.inventoryMenu.broadcastChanges();
    }

    private void capture(ListTag list, ItemStack stack, String curio, int slot, boolean cosmetic) {
        if (stack.isEmpty()) {
            return;
        }
        var tag = new CompoundTag();
        tag.put("Stack", stack.save(level.registryAccess()));
        tag.putString("Curio", curio);
        tag.putInt("Slot", slot);
        tag.putBoolean("Cosmetic", cosmetic);
        list.add(tag);
    }

    public void returnItems(ServerPlayer player) {
        var record = records.getCompound(player.getStringUUID());
        if (!hasEvidence(player)) {
            player.sendSystemMessage(Component.translatable("message.riftfall.evidence_empty"));
            return;
        }
        if (JailService.inCustody(player)
                || record.getLong("Until") > player.server.overworld().getGameTime()) {
            player.sendSystemMessage(Component.translatable("message.riftfall.evidence_locked"));
            return;
        }
        var remaining = new ListTag();
        for (var raw : record.getList("Goods", Tag.TAG_COMPOUND)) {
            var tag = (CompoundTag) raw;
            var stack = ItemStack.parseOptional(level.registryAccess(), tag.getCompound("Stack"));
            if (stack.isEmpty()) {
                continue;
            }
            String curio = tag.getString("Curio");
            int slot = tag.getInt("Slot");
            if (!curio.isEmpty()) {
                CuriosApi.getCuriosInventory(player)
                        .flatMap(inv -> inv.getStacksHandler(curio))
                        .ifPresent(
                                handler -> {
                                    var stacks =
                                            tag.getBoolean("Cosmetic")
                                                    ? handler.getCosmeticStacks()
                                                    : handler.getStacks();
                                    if (slot >= 0
                                            && slot < stacks.getSlots()
                                            && stacks.getStackInSlot(slot).isEmpty()) {
                                        stacks.setStackInSlot(slot, stack.copy());
                                        stack.setCount(0);
                                    }
                                });
            } else if (slot >= 0
                    && slot < player.getInventory().getContainerSize()
                    && player.getInventory().getItem(slot).isEmpty()) {
                player.getInventory().setItem(slot, stack.copy());
                stack.setCount(0);
            }
            if (!stack.isEmpty()) {
                player.getInventory().add(stack);
            }
            if (!stack.isEmpty()) {
                var saved = tag.copy();
                saved.put("Stack", stack.save(level.registryAccess()));
                remaining.add(saved);
            }
        }
        if (remaining.isEmpty()) {
            records.remove(player.getStringUUID());
        } else {
            record.put("Goods", remaining);
        }
        setChanged();
        player.getInventory().setChanged();
        player.inventoryMenu.broadcastChanges();
        player.sendSystemMessage(
                Component.translatable(
                        remaining.isEmpty()
                                ? "message.riftfall.evidence_returned"
                                : "message.riftfall.evidence_overflow"));
    }
}
