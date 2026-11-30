package org.Azkerash.riftfall.gathering;

import net.minecraft.core.NonNullList;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.ContainerHelper;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.item.ItemStack;

import org.Azkerash.riftfall.association.VillageResident;

/** Separate saved delivery pack: never borrow a tool or a production recipe's carried inputs. */
final class DeliveryCargo extends SimpleContainer {
    private final VillageResident npc;
    private boolean loading = true;

    DeliveryCargo(VillageResident npc) {
        super(9);
        this.npc = npc;
        var items = NonNullList.withSize(9, ItemStack.EMPTY);
        ContainerHelper.loadAllItems(
                npc.getPersistentData().getCompound("DeliveryCargo"), items, npc.registryAccess());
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
        npc.getPersistentData().put("DeliveryCargo", tag);
    }
}
