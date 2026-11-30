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
public final class EvidenceVault extends BlockEntity
        implements net.minecraft.world.level.block.entity.LidBlockEntity,
                net.minecraft.world.MenuProvider {
    private CompoundTag records = new CompoundTag();
    private final net.minecraft.world.level.block.entity.ChestLidController lid =
            new net.minecraft.world.level.block.entity.ChestLidController();
    private boolean repairedConnections;
    private final net.minecraft.world.level.block.entity.ContainerOpenersCounter openers =
            new net.minecraft.world.level.block.entity.ContainerOpenersCounter() {
                protected void onOpen(net.minecraft.world.level.Level l, BlockPos p, BlockState s) {
                    sound(net.minecraft.sounds.SoundEvents.CHEST_OPEN);
                }

                protected void onClose(
                        net.minecraft.world.level.Level l, BlockPos p, BlockState s) {
                    sound(net.minecraft.sounds.SoundEvents.CHEST_CLOSE);
                }

                protected void openerCountChanged(
                        net.minecraft.world.level.Level l,
                        BlockPos p,
                        BlockState s,
                        int before,
                        int after) {
                    l.blockEvent(p, s.getBlock(), 1, after);
                }

                protected boolean isOwnContainer(Player player) {
                    return player.containerMenu
                                    instanceof net.minecraft.world.inventory.ChestMenu menu
                            && menu.getContainer() instanceof EvidenceInventory inv
                            && inv.vault == EvidenceVault.this;
                }
            };

    private void sound(net.minecraft.sounds.SoundEvent sound) {
        level.playSound(
                null,
                worldPosition,
                sound,
                net.minecraft.sounds.SoundSource.BLOCKS,
                .5f,
                .9f + level.random.nextFloat() * .1f);
    }

    public void tickLid() {
        lid.tickLid();
    }

    public float getOpenNess(float partial) {
        return lid.getOpenness(partial);
    }

    @Override
    public boolean triggerEvent(int id, int value) {
        if (id == 1) {
            lid.shouldBeOpen(value > 0);
            return true;
        }
        return super.triggerEvent(id, value);
    }

    public void recheckOpeners() {
        if (level != null && !level.isClientSide)
            openers.recheckOpeners(level, worldPosition, getBlockState());
    }

    public void repairConnections() {
        if (level.getGameTime() % 20 != 0) return;
        if (!getBlockState().getValue(EvidenceVaultBlock.WALL_SIDE)
                && level.getGameTime() % 200 == 0
                && migrateLayout()) return;
        if (repairedConnections) return;
        var center = local(0, 0);
        for (int x = -10; x <= 10; x++)
            for (int z = -12; z <= 13; z++) if (!level.hasChunkAt(center.offset(x, 0, z))) return;
        for (var p : BlockPos.betweenClosed(center.offset(-10, 0, -12), center.offset(10, 4, 13))) {
            var state = level.getBlockState(p);
            if (state.getBlock() instanceof net.minecraft.world.level.block.CrossCollisionBlock) {
                var fixed =
                        net.minecraft.world.level.block.Block.updateFromNeighbourShapes(
                                state, level, p);
                if (!state.equals(fixed)) level.setBlock(p, fixed, 3);
            }
        }
        repairedConnections = true;
    }

    /** Move existing registered jail evidence without emptying it or stranding saved sentences. */
    public boolean migrateLayout() {
        if (!(level instanceof ServerLevel l)
                || openers.getOpenerCount() > 0
                || getBlockState().getValue(EvidenceVaultBlock.WALL_SIDE)) return false;
        for (var root :
                org.Azkerash.riftfall
                        .construction
                        .VillageConstructionData
                        .get(l)
                        .records()
                        .values()) {
            for (String key : root.getCompound("Buildings").getAllKeys()) {
                var building = root.getCompound("Buildings").getCompound(key);
                if (!building.getString("Kind").equals("jailhouse")) continue;
                var center =
                        org.Azkerash.riftfall.construction.ArchitectProjects.worldPosition(
                                building, new BlockPos(10, 1, 12));
                if (!center.equals(worldPosition)) continue;
                var target =
                        org.Azkerash.riftfall.construction.ArchitectProjects.worldPosition(
                                building, new BlockPos(16, 1, 13));
                if (!l.hasChunkAt(target)) return false;
                boolean place = l.getBlockState(target).isAir();
                if (!place
                        && (!(l.getBlockEntity(target) instanceof EvidenceVault next)
                                || !next.records.isEmpty()
                                || next.openers.getOpenerCount() > 0
                                || !next.getBlockState().getValue(EvidenceVaultBlock.WALL_SIDE)
                                || next.getBlockState().getValue(EvidenceVaultBlock.FACING)
                                        != getBlockState().getValue(EvidenceVaultBlock.FACING)))
                    return false;
                return org.Azkerash.riftfall.construction.VillageSurface.authorized(
                        () -> {
                            var state =
                                    getBlockState().setValue(EvidenceVaultBlock.WALL_SIDE, true);
                            if (place && !l.setBlock(target, state, 3)) return false;
                            if (!(l.getBlockEntity(target) instanceof EvidenceVault next)) {
                                l.removeBlock(target, false);
                                return false;
                            }
                            next.loadWithComponents(
                                    saveWithoutMetadata(l.registryAccess()), l.registryAccess());
                            next.setChanged();
                            if (!l.removeBlock(worldPosition, false)) {
                                next.records = new CompoundTag();
                                next.setChanged();
                                if (place) l.removeBlock(target, false);
                                return false;
                            }
                            JailLocations.get(l).moved(worldPosition, target);
                            JailService.register(l, target);
                            org.Azkerash.riftfall.construction.VillageSurface.adopt(
                                    l, worldPosition);
                            org.Azkerash.riftfall.construction.VillageSurface.adopt(l, target);
                            return true;
                        });
            }
        }
        return false;
    }

    public boolean accessible(ServerPlayer player) {
        return !JailService.inCustody(player)
                && records.getCompound(player.getStringUUID()).getLong("Until")
                        <= player.server.overworld().getGameTime();
    }

    public void open(ServerPlayer player) {
        if (!accessible(player)) {
            player.sendSystemMessage(Component.translatable("message.riftfall.evidence_locked"));
            return;
        }
        if (level.getBlockState(worldPosition.above())
                .isRedstoneConductor(level, worldPosition.above())) return;
        player.openMenu(this);
    }

    @Override
    public Component getDisplayName() {
        return Component.translatable("container.riftfall.belongings");
    }

    @Override
    public net.minecraft.world.inventory.AbstractContainerMenu createMenu(
            int id, net.minecraft.world.entity.player.Inventory inventory, Player player) {
        return player instanceof ServerPlayer server && accessible(server)
                ? menu(id, inventory)
                : null;
    }

    public net.minecraft.world.inventory.ChestMenu menu(
            int id, net.minecraft.world.entity.player.Inventory inventory) {
        if (!(inventory.player instanceof ServerPlayer owner))
            throw new IllegalStateException("Server inventory required");
        return new EvidenceMenu(id, inventory, inventory(owner));
    }

    public net.minecraft.world.Container inventory(ServerPlayer player) {
        if (!accessible(player)) throw new IllegalStateException("Evidence is still locked");
        return new EvidenceInventory(player);
    }

    private final class EvidenceMenu extends net.minecraft.world.inventory.ChestMenu {
        EvidenceMenu(
                int id,
                net.minecraft.world.entity.player.Inventory player,
                net.minecraft.world.Container goods) {
            super(net.minecraft.world.inventory.MenuType.GENERIC_9x6, id, player, goods, 6);
        }

        @Override
        protected net.minecraft.world.inventory.Slot addSlot(
                net.minecraft.world.inventory.Slot slot) {
            if (slot.container instanceof EvidenceInventory)
                return super.addSlot(
                        new net.minecraft.world.inventory.Slot(
                                slot.container, slot.getContainerSlot(), slot.x, slot.y) {
                            @Override
                            public boolean mayPlace(ItemStack stack) {
                                return false;
                            }
                        });
            return super.addSlot(slot);
        }
    }

    private final class EvidenceInventory extends net.minecraft.world.SimpleContainer {
        final EvidenceVault vault = EvidenceVault.this;
        final ServerPlayer owner;
        final ListTag original;
        boolean loading = true;

        EvidenceInventory(ServerPlayer player) {
            super(54);
            owner = player;
            original =
                    records.getCompound(player.getStringUUID())
                            .getList("Goods", Tag.TAG_COMPOUND)
                            .copy();
            for (int i = 0; i < Math.min(54, original.size()); i++)
                setItem(
                        i,
                        ItemStack.parseOptional(
                                level.registryAccess(),
                                original.getCompound(i).getCompound("Stack")));
            loading = false;
        }

        @Override
        public boolean canPlaceItem(int slot, ItemStack stack) {
            return false;
        }

        @Override
        public boolean stillValid(Player player) {
            return player == owner
                    && level.getBlockEntity(worldPosition) == vault
                    && player.distanceToSqr(
                                    worldPosition.getX() + .5,
                                    worldPosition.getY() + .5,
                                    worldPosition.getZ() + .5)
                            <= 64
                    && accessible(owner);
        }

        @Override
        public void startOpen(Player player) {
            if (!player.isSpectator())
                openers.incrementOpeners(player, level, worldPosition, getBlockState());
        }

        @Override
        public void stopOpen(Player player) {
            setChanged();
            if (original.size() > 54 && records.contains(owner.getStringUUID()))
                owner.displayClientMessage(
                        Component.translatable("message.riftfall.evidence_more"), true);
            if (!player.isSpectator() && openers.getOpenerCount() > 0)
                openers.decrementOpeners(player, level, worldPosition, getBlockState());
        }

        @Override
        public void setChanged() {
            super.setChanged();
            if (loading) return;
            var remaining = new ListTag();
            for (int i = 0; i < original.size(); i++) {
                var entry = original.getCompound(i).copy();
                if (i < 54) {
                    var item = getItem(i);
                    if (item.isEmpty()) continue;
                    entry.put("Stack", item.save(level.registryAccess()));
                }
                remaining.add(entry);
            }
            if (remaining.isEmpty()) records.remove(owner.getStringUUID());
            else records.getCompound(owner.getStringUUID()).put("Goods", remaining);
            EvidenceVault.this.setChanged();
        }
    }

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
        boolean side = getBlockState().getValue(EvidenceVaultBlock.WALL_SIDE);
        return worldPosition
                .relative(right, x - (side ? 6 : 0))
                .relative(forward, z - (side ? 1 : 0));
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
