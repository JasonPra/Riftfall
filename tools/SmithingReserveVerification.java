package org.Azkerash.riftfall.gathering;

import net.minecraft.world.item.*;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.server.ServerStartedEvent;
import net.neoforged.neoforge.event.tick.ServerTickEvent;

import org.Azkerash.riftfall.association.*;
import org.Azkerash.riftfall.quest.QuestRequirement;

import java.util.*;

/** Run after the saved smithing/restart fixture with -Driftfall.smithReserveQA=true. */
@EventBusSubscriber(modid = "riftfall")
public class SmithingReserveVerification {
    static VillageResident smith, tool, armor, courier;
    static Smithing.House h;
    static int ticks, phase;

    static void check(boolean v, String s) {
        if (!v) throw new AssertionError(s);
    }

    static int free(VillageResident n) {
        int count = 0;
        for (var bin : h.room().bins())
            count += Smithing.count(HaulReservations.available(n, bin), Items.IRON_INGOT);
        return count;
    }

    @SubscribeEvent
    public static void setup(ServerStartedEvent event) {
        if (!Boolean.getBoolean("riftfall.smithReserveQA")) return;
        var l = event.getServer().overworld();
        event.getServer().tickRateManager().setTickRate(100);
        l.setDayTime(6000);
        for (int x = 4; x <= 7; x++) for (int z = 4; z <= 7; z++) l.setChunkForced(x, z, true);
    }

    @SubscribeEvent
    public static void tick(ServerTickEvent.Post event) {
        if (!Boolean.getBoolean("riftfall.smithReserveQA")) return;
        ticks++;
        var l = event.getServer().overworld();
        if (h == null) {
            if (ticks < 100) return;
            for (var e : l.getAllEntities())
                if (e instanceof VillageResident n) {
                    if (Smithing.role(n) == 0) smith = n;
                    if (Smithing.role(n) == 1) tool = n;
                    if (Smithing.role(n) == 2) armor = n;
                }
            check(smith != null && tool != null && armor != null, "Saved workers not loaded");
            for (var n : List.of(smith, tool, armor)) n.setNoAi(true);
            h = Smithing.workplace(tool);
            check(h != null, "Workshop unavailable");
            for (var bin : h.room().bins()) bin.clearContent();
            int[] counts = {64, 40, 36};
            for (int i = 0; i < 3; i++)
                h.room().bins().get(i).setItem(0, new ItemStack(Items.IRON_INGOT, counts[i]));
            h.room().bins().getFirst().setItem(1, new ItemStack(Items.STICK, 8));
            courier = AssociationEntities.RESIDENT.get().create(l);
            courier.getPersistentData().putLong("WorkerVillage", 818);
            check(
                    free(courier) == 12,
                    "Reserve duplicated across bins or exportable " + free(courier));
            for (var n : List.of(smith, tool, armor)) {
                int usable = 0;
                for (var bin : h.room().bins())
                    usable +=
                            Smithing.count(
                                    HaulReservations.productionAvailable(n, bin), Items.IRON_INGOT);
                check(usable == 140, "One smith profession cannot use shared reserve");
                check(free(n) == 12, "Smith's courier fallback could export protected iron");
            }
            var last = h.room().bins().get(2);
            check(
                    !HaulReservations.reserve(
                            courier,
                            last,
                            List.of(new QuestRequirement.ItemsOf(Items.IRON_INGOT, 13))),
                    "Over-reserved iron");
            check(
                    HaulReservations.reserve(
                            courier,
                            last,
                            List.of(new QuestRequirement.ItemsOf(Items.IRON_INGOT, 12))),
                    "Excess iron not exportable");
            last.removeItem(0, 1);
            check(
                    !HaulReservations.pickup(courier, last, new DeliveryCargo(courier)),
                    "Stale load dipped into reserve");
            check(h.room().count(Items.IRON_INGOT) == 139, "Rejected pickup changed inventory");
            HaulReservations.release(courier);
            check(
                    HaulReservations.reserve(
                            courier,
                            last,
                            List.of(new QuestRequirement.ItemsOf(Items.IRON_INGOT, 11))),
                    "New excess unavailable");
            check(
                    HaulReservations.pickup(courier, last, new DeliveryCargo(courier)),
                    "Real excess pickup failed");
            check(
                    h.room().count(Items.IRON_INGOT) == 128 && free(courier) == 0,
                    "Pickup drained reserve");
            check(
                    Smithing.count(new DeliveryCargo(courier), Items.IRON_INGOT) == 11,
                    "Courier load mismatch");
            check(Smithing.request(tool, Items.IRON_PICKAXE, 2), "Production request rejected");
            tool.setNoAi(false);
            phase = 1;
            System.out.println(
                    "SMITH_RESERVE_SETUP passed=true sharedReserve=128 bins=8 professions=3"
                        + " excessOnly=true stalePickupProtected=true");
        }
        if (phase == 1
                && Smithing.count(h.sales(), Items.IRON_PICKAXE) == 2
                && !SmithingGoal.busy(tool)) {
            tool.setNoAi(true);
            check(
                    h.room().count(Items.IRON_INGOT) == 125 && free(courier) == 0,
                    "Smith could not consume protected iron exactly");
            var first = h.room().bins().getFirst();
            first.setItem(10, new ItemStack(Items.RAW_IRON, 3));
            first.setItem(11, new ItemStack(Items.COAL));
            smith.setNoAi(false);
            phase = 2;
            System.out.println(
                    "SMITH_RESERVE_CRAFT passed=true protectedIronUsed=3 outsidersAvailable=0");
        }
        if (phase == 2 && h.room().count(Items.IRON_INGOT) == 128 && !SmithingGoal.busy(smith)) {
            check(
                    h.room().count(Items.RAW_IRON) == 0 && free(courier) == 0,
                    "Replenishment duplicated or leaked iron");
            System.out.println(
                    "SMITH_RESERVE_RESULT passed=true target=128 realCraft=true"
                        + " realSmeltingReplenishment=true noExternalDrain=true");
            event.getServer().halt(false);
            return;
        }
        if (ticks % 1000 == 0)
            System.out.println(
                    "SMITH_RESERVE_PROGRESS t="
                            + ticks
                            + " phase="
                            + phase
                            + " iron="
                            + h.room().count(Items.IRON_INGOT)
                            + " tool="
                            + tool.getPersistentData()
                            + " smith="
                            + smith.getPersistentData());
        if (ticks > 12000) throw new AssertionError("Reserve production stalled");
    }
}
