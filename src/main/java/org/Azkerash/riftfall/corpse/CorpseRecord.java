package org.Azkerash.riftfall.corpse;

import net.minecraft.core.*;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.*;
import net.minecraft.world.item.ItemStack;

import java.util.*;

/** Loot exists here only. Entity/block representations carry an ID and revision, never copies. */
public final class CorpseRecord extends SimpleContainer {
    public final UUID id;
    public final CorpsePlacement placement;
    private final CompoundTag facts;
    private Runnable dirty = () -> {};

    public CorpseRecord(
            UUID id, CompoundTag facts, CorpsePlacement placement, List<ItemStack> loot) {
        super(Math.max(54, ((loot.size() + 53) / 54) * 54));
        this.id = id;
        this.facts = facts.copy();
        this.placement = placement;
        for (int i = 0; i < loot.size(); i++) setItem(i, loot.get(i).copy());
    }

    public CompoundTag facts() {
        return facts.copy();
    }

    public CompoundTag appearance() {
        return facts.getCompound("Appearance").copy();
    }

    public void onChange(Runnable callback) {
        dirty = callback;
    }

    @Override
    public void setChanged() {
        super.setChanged();
        if (dirty != null) dirty.run();
    }

    @Override
    public boolean canPlaceItem(int slot, ItemStack stack) {
        return false;
    }

    public CompoundTag save(HolderLookup.Provider access) {
        var tag = new CompoundTag();
        tag.putUUID("Id", id);
        tag.put("Facts", facts.copy());
        tag.put("Placement", placement.save());
        tag.putInt("Slots", getContainerSize());
        var items = NonNullList.withSize(getContainerSize(), ItemStack.EMPTY);
        for (int i = 0; i < items.size(); i++) items.set(i, getItem(i));
        tag.put("Loot", ContainerHelper.saveAllItems(new CompoundTag(), items, access));
        return tag;
    }

    public static CorpseRecord load(CompoundTag tag, HolderLookup.Provider access) {
        int size = tag.getInt("Slots");
        if (size < 54 || size > 65536)
            throw new IllegalArgumentException("Invalid corpse inventory size");
        var items = NonNullList.withSize(size, ItemStack.EMPTY);
        ContainerHelper.loadAllItems(tag.getCompound("Loot"), items, access);
        return new CorpseRecord(
                tag.getUUID("Id"),
                tag.getCompound("Facts"),
                CorpsePlacement.load(tag.getCompound("Placement")),
                items);
    }
}
