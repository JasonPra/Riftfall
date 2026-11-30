package org.Azkerash.riftfall.gathering;

import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.npc.VillagerProfession;
import net.minecraft.world.item.*;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.server.ServerStartedEvent;

import org.Azkerash.riftfall.association.*;
import org.Azkerash.riftfall.economy.*;
import org.Azkerash.riftfall.quest.*;

import java.util.List;

/** Temporary native verification; never package in release. */
@EventBusSubscriber(modid = "riftfall")
public class CrushingReserveVerification {
    static void check(boolean value, String message) {
        if (!value) throw new AssertionError(message);
    }

    static void fill(StockChest stock, int count) {
        stock.clearContent();
        for (int slot = 0; count > 0; slot++) {
            int amount = Math.min(64, count);
            stock.setItem(slot, new ItemStack(Items.COBBLESTONE, amount));
            count -= amount;
        }
    }

    @SubscribeEvent
    public static void setup(ServerStartedEvent event) {
        if (!Boolean.getBoolean("riftfall.crushingReserveQA")) return;
        var level = event.getServer().overworld();
        var mason = AssociationEntities.RESIDENT.get().create(level);
        mason.setVillagerData(mason.getVillagerData().setProfession(VillagerProfession.MASON));
        mason.getPersistentData().putLong("WorkerVillage", 717);
        var courier = AssociationEntities.RESIDENT.get().create(level);
        courier.getPersistentData().putLong("WorkerVillage", 717);
        var stock =
                new StockChest(
                        new BlockPos(0, -59, 0), VillageEconomy.STOCK.get().defaultBlockState());
        stock.setLevel(level);
        stock.claim(mason.getUUID());
        for (int amount : new int[] {0, 64, 255, 256}) {
            fill(stock, amount);
            check(MasonCrushing.crushable(mason, stock) == 0, "Crushed reserve at " + amount);
        }
        fill(stock, 257);
        check(MasonCrushing.crushable(mason, stock) == 1, "First excess block unavailable");
        fill(stock, 321);
        check(
                HaulReservations.reserve(
                        courier,
                        stock,
                        List.of(new QuestRequirement.ItemsOf(Items.COBBLESTONE, 64))),
                "Courier reservation failed");
        check(MasonCrushing.crushable(mason, stock) == 1, "Reserved load counted as excess");
        stock.removeItem(5, 1);
        check(
                MasonCrushing.crushable(mason, stock) == 0,
                "Withdrawal did not protect 256 plus 64 reserved");
        check(
                HaulReservations.pickup(courier, stock, new DeliveryCargo(courier)),
                "Protected courier pickup failed");
        check(
                FluidCollectionGoal.count(stock, Items.COBBLESTONE) == 256,
                "Courier quantity mismatch");
        check(MasonCrushing.crushable(mason, stock) == 0, "Reserve consumed after pickup");
        fill(stock, 320);
        check(
                HaulReservations.reserve(
                        courier,
                        stock,
                        List.of(new QuestRequirement.ItemsOf(Items.COBBLESTONE, 64))),
                "Second reservation failed");
        HaulReservations.release(courier);
        check(MasonCrushing.crushable(mason, stock) == 64, "Released promise still withheld");
        check(
                FluidCollectionGoal.count(stock, Items.COBBLESTONE) == 320,
                "Planning consumed inventory");
        System.out.println(
                "CRUSHING_RESERVE_RESULT passed=true reserve=256 reservedCourier=64"
                    + " actualPickup=true release=true nonMutating=true");
        event.getServer().halt(false);
    }
}
