package org.Azkerash.riftfall.gathering;

import net.minecraft.core.*;
import net.minecraft.nbt.*;
import net.minecraft.world.*;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.ItemStack;

import org.Azkerash.riftfall.association.VillageResident;

/** Slot zero is the actual equipped tool; remaining slots are finite carried goods. */
final class WorkerCargo extends SimpleContainer {
    final VillageResident npc;
    private boolean loading = true;

    WorkerCargo(VillageResident npc) {
        super(9);
        this.npc = npc;
        var items = NonNullList.withSize(9, ItemStack.EMPTY);
        ContainerHelper.loadAllItems(
                npc.getPersistentData().getCompound("GatherCargo"), items, npc.registryAccess());
        for (int i = 0; i < 9; i++) setItem(i, items.get(i));
        loading = false;
    }

    @Override
    public void setChanged() {
        super.setChanged();
        if (loading) return;
        var items = NonNullList.withSize(9, ItemStack.EMPTY);
        for (int i = 0; i < 9; i++) items.set(i, getItem(i));
        var tag = new CompoundTag();
        ContainerHelper.saveAllItems(tag, items, npc.registryAccess());
        npc.getPersistentData().put("GatherCargo", tag);
        npc.setItemSlot(EquipmentSlot.MAINHAND, getItem(0).copy());
        npc.setDropChance(EquipmentSlot.MAINHAND, -100);
    }
}
