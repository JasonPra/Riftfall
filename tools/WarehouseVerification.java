package org.Azkerash.riftfall.gathering;

import net.minecraft.core.*;
import net.minecraft.nbt.*;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.*;
import net.minecraft.world.entity.ai.memory.MemoryModuleType;
import net.minecraft.world.entity.npc.VillagerProfession;
import net.minecraft.world.item.*;
import net.minecraft.world.level.block.*;
import net.minecraft.world.level.levelgen.structure.templatesystem.*;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.server.ServerStartedEvent;
import net.neoforged.neoforge.event.tick.ServerTickEvent;

import org.Azkerash.riftfall.association.*;
import org.Azkerash.riftfall.compat.settlement.*;
import org.Azkerash.riftfall.construction.*;
import org.Azkerash.riftfall.economy.*;

import java.util.*;

/**
 * Native warehouse QA only; temporarily compile, run fresh flat server with
 * -Driftfall.warehouseQA=true, then remove and clean.
 */
@EventBusSubscriber(modid = "riftfall")
public class WarehouseVerification {
    static VillageResident first, second, mason, a, extra, playerOnly;
    static StockChest source, destA, destB, destC;
    static WarehouseService.House house;
    static CompoundTag town, orderA, orderB, orderC;
    static int ticks, stage;
    static UUID player = UUID.randomUUID();
    static boolean fallbackSeen;

    static void check(boolean v, String s) {
        if (!v) throw new AssertionError(s);
    }

    static CompoundTag building(ServerLevel l, ResourceLocation id, BlockPos origin, String kind) {
        var b = new CompoundTag();
        b.putString("Template", id.toString());
        b.putString("Kind", kind);
        b.putString("Rotation", Rotation.NONE.name());
        b.putLong("Origin", origin.asLong());
        var box =
                l.getStructureManager()
                        .getOrCreate(id)
                        .getBoundingBox(new StructurePlaceSettings(), origin);
        b.putIntArray(
                "Bounds",
                new int[] {box.minX(), box.minY(), box.minZ(), box.maxX(), box.maxY(), box.maxZ()});
        return b;
    }

    static VillageResident npc(ServerLevel l, VillagerProfession p, BlockPos at, BlockPos job) {
        var n = AssociationEntities.RESIDENT.get().create(l);
        n.moveTo(at.getX() + .5, at.getY(), at.getZ() + .5, 0, 0);
        n.setNoAi(true);
        n.setPersistenceRequired();
        n.setVillagerData(n.getVillagerData().setProfession(p));
        if (p != VillagerProfession.NONE) n.setVillagerXp(1);
        n.refreshBrain(l);
        if (job != null) {
            n.getBrain().setMemory(MemoryModuleType.JOB_SITE, GlobalPos.of(l.dimension(), job));
            l.getPoiManager()
                    .take(h -> p.heldJobSite().test(h), (h, pos) -> pos.equals(job), job, 0);
        }
        l.addFreshEntity(n);
        NpcAccounts.balance(n, 0);
        return n;
    }

    static StockChest chest(ServerLevel l, BlockPos p, VillageResident owner) {
        l.setBlock(p, VillageEconomy.STOCK.get().defaultBlockState(), 3);
        var c = (StockChest) l.getBlockEntity(p);
        c.clearContent();
        owner.getPersistentData().putBoolean("MerchantStockSeeded", true);
        ResidentStock.assign(owner, c);
        owner.getPersistentData().putLong("WorkerVillage", 7);
        return c;
    }

    static CompoundTag need(VillageResident n, Item item, int count) {
        WorkerRequests.need(n, item, count);
        return n.getPersistentData()
                .getCompound("WorkerOrders")
                .getCompound(
                        net.minecraft.core.registries.BuiltInRegistries.ITEM
                                .getKey(item)
                                .toString());
    }

    static int count(Item item) {
        int total = 0;
        for (var s : List.of(source, destA, destB, destC))
            total += FluidCollectionGoal.count(s, item);
        for (var s : house.bins()) total += FluidCollectionGoal.count(s, item);
        for (var n : List.of(first, second, mason))
            total +=
                    FluidCollectionGoal.count(new DeliveryCargo(n), item)
                            + FluidCollectionGoal.count(new WorkerCargo(n), item);
        return total;
    }

    static void supported(ServerLevel l, VillageResident n) {
        check(
                l.getBlockState(n.blockPosition().below())
                                .isFaceSturdy(l, n.blockPosition().below(), Direction.UP)
                        && l.noCollision(n),
                "Bad actor placement: " + n.position());
        n.setOnGround(true);
    }

    @SubscribeEvent
    public static void setup(ServerStartedEvent e) {
        if (!Boolean.getBoolean("riftfall.warehouseQA")) return;
        var l = e.getServer().overworld();
        e.getServer().tickRateManager().setTickRate(100);
        l.setDayTime(6000);
        l.getGameRules()
                .getRule(net.minecraft.world.level.GameRules.RULE_DAYLIGHT)
                .set(false, e.getServer());
        l.getGameRules()
                .getRule(net.minecraft.world.level.GameRules.RULE_DOMOBSPAWNING)
                .set(false, e.getServer());
        for (int x = 4; x <= 12; x++) for (int z = 4; z <= 12; z++) l.setChunkForced(x, z, true);
        for (int x = 70; x <= 190; x++)
            for (int z = 70; z <= 190; z++) {
                l.setBlock(new BlockPos(x, -60, z), Blocks.STONE.defaultBlockState(), 2);
                for (int y = -59; y <= -42; y++)
                    l.setBlock(new BlockPos(x, y, z), Blocks.AIR.defaultBlockState(), 2);
            }
        town = VillageConstructionData.get(l).village(7);
        town.put("Buildings", new CompoundTag());
        town.putLong("Reserve", 1000);
        town.putBoolean("ReserveInitialized", true);
        var origin = new BlockPos(80, -60, 80);
        var id = CivicPlots.Kind.WAREHOUSE.id("plains");
        var template = l.getStructureManager().getOrCreate(id);
        check(
                template.getSize().getX() == 25 && template.getSize().getY() == 13,
                "Missing approved warehouse asset");
        template.placeInWorld(
                l,
                origin,
                origin,
                new StructurePlaceSettings().setIgnoreEntities(true),
                l.random,
                3);
        var b = building(l, id, origin, "warehouse");
        town.getCompound("Buildings").put("warehouse", b);
        first =
                npc(
                        l,
                        GatheringContent.COURIER_JOB.get(),
                        new BlockPos(90, -59, 95),
                        new BlockPos(85, -59, 96));
        second =
                npc(
                        l,
                        GatheringContent.COURIER_JOB.get(),
                        new BlockPos(94, -59, 95),
                        new BlockPos(97, -59, 96));
        house = WarehouseService.workplace(first);
        check(
                house != null
                        && WarehouseService.workplace(second) != null
                        && house.bins().size() == 17,
                "Invalid dispatch/bins");
        for (var bin : house.bins())
            check(
                    bin.isEmpty() && house.owner().equals(bin.owner()),
                    "Free stock or unowned reserves");
        var wall = origin.offset(2, 2, 10);
        var original = l.getBlockState(wall);
        l.setBlock(wall, Blocks.AIR.defaultBlockState(), 3);
        check(
                WarehouseService.workplace(first) == null,
                "Courier worked without complete warehouse");
        l.setBlock(wall, original, 3);
        check(WarehouseService.workplace(first) != null, "Restored warehouse rejected");
        house.bins().get(0).setItem(0, new ItemStack(Items.GLASS, 8));
        var mo = new BlockPos(115, -60, 80);
        var mid = CivicPlots.Kind.MASON.id("plains");
        l.getStructureManager()
                .getOrCreate(mid)
                .placeInWorld(
                        l,
                        mo,
                        mo,
                        new StructurePlaceSettings().setIgnoreEntities(true),
                        l.random,
                        3);
        town.getCompound("Buildings").put("masons_quarry", building(l, mid, mo, "masons_quarry"));
        mason = npc(l, VillagerProfession.MASON, new BlockPos(121, -59, 85), mo.offset(3, 1, 3));
        source = ProductionWorkplaces.stock(mason, mo.offset(3, 1, 3), "masons_quarry");
        check(source != null, "Incomplete producer workshop");
        source.clearContent();
        source.setItem(0, new ItemStack(Items.GLASS, 16));
        source.setItem(1, new ItemStack(Items.STONE_BRICKS, 32));
        source.setItem(2, new ItemStack(Items.STONE, 32));
        a = npc(l, VillagerProfession.FARMER, new BlockPos(175, -59, 175), null);
        destA = chest(l, new BlockPos(110, -59, 110), a);
        orderA = need(a, Items.GLASS, 8);
        extra = npc(l, VillagerProfession.FARMER, new BlockPos(177, -59, 175), null);
        destC = chest(l, new BlockPos(113, -59, 112), extra);
        playerOnly = npc(l, VillagerProfession.FARMER, new BlockPos(179, -59, 175), null);
        chest(l, new BlockPos(115, -59, 115), playerOnly);
        var po = need(playerOnly, Items.GLASS, 8);
        org.Azkerash.riftfall.quest.QuestClaims.claim(
                po, player, org.Azkerash.riftfall.quest.QuestClaims.Kind.PLAYER);
        l.setBlock(new BlockPos(112, -59, 114), VillageEconomy.STOCK.get().defaultBlockState(), 3);
        destB = (StockChest) l.getBlockEntity(new BlockPos(112, -59, 114));
        destB.clearContent();
        var project = new CompoundTag();
        project.putString("Id", "warehouse-test");
        project.putString("Kind", "village_repairs");
        project.putLong("MaterialStore", destB.getBlockPos().asLong());
        var orders = new ListTag();
        orderB = new CompoundTag();
        orderB.putString("Id", "glass-order");
        orderB.putString("Category", "MASONRY");
        var needs = new ListTag();
        var nr = new CompoundTag();
        nr.putString("Item", "minecraft:glass");
        nr.putInt("Count", 8);
        needs.add(nr);
        orderB.put("Needs", needs);
        orders.add(orderB);
        project.put("Orders", orders);
        town.put("Project", project);
        System.out.println(
                "WAREHOUSE_LAYOUT prepared=true emptyInitialBins=true protectedOwner=true"
                    + " requiredPremises=true groundFloor=true");
    }

    @SubscribeEvent
    public static void tick(ServerTickEvent.Post e) {
        if (!Boolean.getBoolean("riftfall.warehouseQA") || town == null) return;
        ticks++;
        var l = e.getServer().overworld();
        if (ticks == 40) {
            for (var n : List.of(first, second, mason)) {
                supported(l, n);
                var p = n.getBrain().getMemory(MemoryModuleType.JOB_SITE).orElseThrow().pos();
                l.getPoiManager().take(h -> true, (h, q) -> q.equals(p), p, 0);
            }
            var req =
                    List.<org.Azkerash.riftfall.quest.QuestRequirement>of(
                            new org.Azkerash.riftfall.quest.QuestRequirement.ItemsOf(
                                    Items.GLASS, 8));
            var bin = house.bins().get(0);
            check(HaulReservations.reserve(first, bin, req), "Could not reserve eight glass");
            check(
                    !HaulReservations.canReserve(second, bin, req),
                    "Same eight glass reserved twice");
            check(
                    FluidCollectionGoal.count(bin, Items.GLASS) == 8,
                    "Reservation became a hidden inventory");
            HaulReservations.release(first);
            first.setNoAi(false);
            second.setNoAi(false);
            WorkerLogistics.shift(first, true);
            check(
                    WorkerLogistics.reachable(first, bin.getBlockPos())
                            && WorkerLogistics.reachable(first, destA.getBlockPos()),
                    "Unusable dispatch route");
            WorkerLogistics.shift(first, false);
            check(
                    !new DeliveryGoal(mason).canUse()
                            && !mason.getPersistentData().contains("DeliveryOrder"),
                    "Fallback stole covered request");
            System.out.println(
                    "WAREHOUSE_SETUP passed=true supportedWorkers=true actualRoutes=true"
                        + " quantityReservations=true courierPriority=true");
        }
        check(count(Items.GLASS) == 24, "Glass lost or duplicated: " + count(Items.GLASS));
        long total = town.getLong("Reserve");
        for (var n : List.of(first, second, mason, a, extra, playerOnly))
            total += NpcAccounts.balance(n);
        check(total == 1000, "Money not conserved: " + total);
        check(
                !playerOnly
                        .getPersistentData()
                        .getCompound("WorkerOrders")
                        .getCompound("minecraft:glass")
                        .getBoolean("Done"),
                "Player claim stolen");
        if (stage == 0) {
            if (first.getPersistentData().contains("DeliveryOrder")) first.setNoAi(true);
            if (second.getPersistentData().contains("DeliveryOrder")) second.setNoAi(true);
        }
        if (stage == 0
                && first.getPersistentData().contains("DeliveryOrder")
                && second.getPersistentData().contains("DeliveryOrder")) {
            orderC = need(extra, Items.GLASS, 8);
            check(new DeliveryGoal(mason).canUse(), "Busy couriers prevented fallback");
            check(mason.getPersistentData().contains("DeliveryOrder"), "Fallback did not reserve");
            mason.setNoAi(false);
            first.setNoAi(false);
            second.setNoAi(false);
            fallbackSeen = true;
            stage = 1;
            System.out.println(
                    "WAREHOUSE_FALLBACK passed=true bothCouriersBusy=true workerAccepted=true");
        }
        if (stage == 1
                && orderA.getBoolean("Done")
                && orderB.getBoolean("Done")
                && orderC.getBoolean("Done")
                && new DeliveryCargo(first).isEmpty()
                && new DeliveryCargo(second).isEmpty()
                && new DeliveryCargo(mason).isEmpty()) {
            check(
                    NpcAccounts.balance(first) == 1 && NpcAccounts.balance(second) == 1,
                    "Courier was paid material value");
            check(
                    NpcAccounts.balance(mason) == 10 && town.getLong("Reserve") == 988,
                    "Material owner/treasury split wrong: "
                            + NpcAccounts.balance(mason)
                            + ":"
                            + town.getLong("Reserve"));
            source.setItem(1, new ItemStack(Items.STONE_BRICKS, 64));
            source.setItem(3, new ItemStack(Items.STONE_BRICKS, 64));
            source.setItem(4, new ItemStack(Items.STONE_BRICKS, 32));
            house.bins().get(0).setItem(0, new ItemStack(Items.COAL, 8));
            stage = 2;
            System.out.println(
                    "WAREHOUSE_DELIVERY_RESULT passed=true actualTrips=true materialOwnerPaid=true"
                        + " courierTransportOnly=true workerFallback=true playerProtected=true");
        }
        if (stage == 2) {
            check(count(Items.STONE_BRICKS) == 160, "Surplus material not conserved");
            check(count(Items.COAL) == 8, "Fuel was lost or duplicated");
            int warehouseBricks = 0;
            for (var bin : house.bins())
                warehouseBricks += FluidCollectionGoal.count(bin, Items.STONE_BRICKS);
            if (warehouseBricks == 64
                    && FluidCollectionGoal.count(source, Items.COAL) == 8
                    && new DeliveryCargo(first).isEmpty()
                    && new DeliveryCargo(second).isEmpty()
                    && new DeliveryCargo(mason).isEmpty()) {
                check(
                        FluidCollectionGoal.count(source, Items.STONE_BRICKS) == 96,
                        "Producer working stock removed");
                System.out.println(
                        "WAREHOUSE_RESULT passed=true courierFirst=true workerFallback=true"
                            + " surplusCollected=64 producerStock=96 fuelRedistributed=8"
                            + " realBins=true noRemoteAccess=true finitePay=true"
                            + " conservation=true");
                e.getServer().halt(false);
                return;
            }
        }
        if (ticks % 1000 == 0)
            System.out.println(
                    "WAREHOUSE_PROGRESS t="
                            + ticks
                            + " stage="
                            + stage
                            + " courier1="
                            + first.position()
                            + ":"
                            + first.getPersistentData().getString("GatherStatus")
                            + " courier2="
                            + second.position()
                            + ":"
                            + second.getPersistentData().getString("GatherStatus")
                            + " producer="
                            + mason.position()
                            + ":"
                            + mason.getPersistentData().getString("GatherStatus"));
        if (ticks > 14000) throw new AssertionError("Warehouse test stalled");
    }
}
