package org.Azkerash.riftfall.construction;

import net.minecraft.core.*;
import net.minecraft.nbt.*;
import net.minecraft.world.*;
import net.minecraft.world.entity.*;
import net.minecraft.world.item.ItemStack;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.living.LivingDropsEvent;

/** Actual equipped tool and eight carried stacks; no inventory is recreated on death. */
@EventBusSubscriber(modid = "riftfall")
public final class DemolitionCargo extends SimpleContainer {
    private final Mob npc;
    private boolean loading = true;

    public DemolitionCargo(Mob npc) {
        super(9);
        this.npc = npc;
        var items = NonNullList.withSize(9, ItemStack.EMPTY);
        ContainerHelper.loadAllItems(
                npc.getPersistentData().getCompound("DemolitionCargo"),
                items,
                npc.registryAccess());
        for (int i = 0; i < 9; i++) setItem(i, items.get(i));
        loading = false;
    }

    @Override
    public void setChanged() {
        super.setChanged();
        if (loading) return;
        var items = NonNullList.withSize(9, ItemStack.EMPTY);
        for (int i = 0; i < 9; i++) items.set(i, getItem(i));
        var n = new CompoundTag();
        ContainerHelper.saveAllItems(n, items, npc.registryAccess());
        npc.getPersistentData().put("DemolitionCargo", n);
        npc.setItemSlot(EquipmentSlot.MAINHAND, getItem(0).copy());
        npc.setDropChance(EquipmentSlot.MAINHAND, -100);
    }

    @SubscribeEvent
    public static void death(LivingDropsEvent event) {
        if (!(event.getEntity() instanceof Mob npc)
                || npc.level().isClientSide
                || !npc.getPersistentData().contains("DemolitionCargo")) return;
        var cargo = new DemolitionCargo(npc);
        for (int i = 0; i < 9; i++) {
            var stack = cargo.removeItemNoUpdate(i);
            if (!stack.isEmpty())
                event.getDrops()
                        .add(
                                new net.minecraft.world.entity.item.ItemEntity(
                                        npc.level(), npc.getX(), npc.getY(), npc.getZ(), stack));
        }
        cargo.setChanged();
    }
}
