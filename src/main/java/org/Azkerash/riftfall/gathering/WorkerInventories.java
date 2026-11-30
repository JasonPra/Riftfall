package org.Azkerash.riftfall.gathering;

import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.item.ItemEntity;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.living.LivingDropsEvent;

import org.Azkerash.riftfall.association.VillageResident;

@EventBusSubscriber(modid = "riftfall")
public final class WorkerInventories {
    @SubscribeEvent
    public static void drops(LivingDropsEvent event) {
        if (!(event.getEntity() instanceof VillageResident npc)
                || !(npc.level() instanceof ServerLevel level)) return;
        var stock = org.Azkerash.riftfall.economy.ResidentStock.get(npc);
        if (stock != null && GatheringGoal.profession(npc)) stock.claim(null);
        var cargo = new WorkerCargo(npc);
        for (int i = 0; i < cargo.getContainerSize(); i++) {
            var s = cargo.getItem(i);
            if (!s.isEmpty())
                event.getDrops()
                        .add(new ItemEntity(level, npc.getX(), npc.getY(), npc.getZ(), s.copy()));
        }
        npc.getPersistentData().remove("GatherCargo");
        if (npc.getPersistentData().getBoolean("CarryingSurveyor")) {
            event.getDrops()
                    .add(
                            new ItemEntity(
                                    level,
                                    npc.getX(),
                                    npc.getY(),
                                    npc.getZ(),
                                    new net.minecraft.world.item.ItemStack(
                                            GatheringContent.SURVEYOR.get())));
            npc.getPersistentData().remove("CarryingSurveyor");
            npc.getBrain()
                    .getMemory(net.minecraft.world.entity.ai.memory.MemoryModuleType.JOB_SITE)
                    .ifPresent(
                            p -> {
                                Worksites.get(level).site(p.pos()).remove("CarryingMarker");
                                Worksites.get(level).setDirty();
                            });
        }
    }

    private WorkerInventories() {}
}
