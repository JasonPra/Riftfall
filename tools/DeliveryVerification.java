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
 * Native supply delivery verification; temporarily compile in this package, run a fresh flat server
 * with -Driftfall.deliveryQA=true and optionally -Driftfall.deliveryRecoveryQA=true. Remove source
 * and clean before packaging.
 */
@EventBusSubscriber(modid = "riftfall")
public class DeliveryVerification {
    static VillageResident one, two, a, c, playerOnly;
    static StockChest source1, source2, destA, destB, destC;
    static CompoundTag town, orderA, orderB, orderC, playerOrder;
    static int ticks, stage;
    static VillageResident recoveryCarrier;
    static long paidReserve;
    static boolean fullSeen;
    static UUID player = UUID.randomUUID();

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
        var stock = (StockChest) l.getBlockEntity(p);
        stock.clearContent();
        owner.getPersistentData().putBoolean("MerchantStockSeeded", true);
        ResidentStock.assign(owner, stock);
        owner.getPersistentData().putLong("WorkerVillage", 7);
        return stock;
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

    static VillageResident supplier(ServerLevel l, BlockPos origin, boolean mason) {
        var kind = mason ? "masons_quarry" : "foresters_hut";
        var id = (mason ? CivicPlots.Kind.MASON : CivicPlots.Kind.FORESTER).id("plains");
        var t = l.getStructureManager().getOrCreate(id);
        check(t.getSize().getX() > 0, "Missing workshop");
        t.placeInWorld(
                l,
                origin,
                origin,
                new StructurePlaceSettings().setIgnoreEntities(true),
                l.random,
                3);
        var b = building(l, id, origin, kind);
        town.getCompound("Buildings").put(kind, b);
        var n =
                npc(
                        l,
                        mason ? VillagerProfession.MASON : GatheringContent.FORESTER_JOB.get(),
                        origin.offset(6, 1, 5),
                        origin.offset(3, 1, 3));
        var s = ProductionWorkplaces.stock(n, origin.offset(3, 1, 3), kind);
        check(s != null, "Invalid source workplace");
        s.clearContent();
        s.setItem(0, new ItemStack(Items.STONE, 32));
        s.setItem(1, new ItemStack(Items.STONE_BRICKS, 32));
        s.setItem(2, new ItemStack(Items.GLASS, 32));
        return n;
    }

    @SubscribeEvent
    public static void setup(ServerStartedEvent e) {
        if (!Boolean.getBoolean("riftfall.deliveryQA")) return;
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
                for (int y = -59; y <= -44; y++)
                    l.setBlock(new BlockPos(x, y, z), Blocks.AIR.defaultBlockState(), 2);
            }
        town = VillageConstructionData.get(l).village(7);
        town.put("Buildings", new CompoundTag());
        town.putLong("Reserve", 1000);
        town.putBoolean("ReserveInitialized", true);
        one = supplier(l, new BlockPos(80, -60, 80), true);
        source1 = ResidentStock.get(one);
        two = supplier(l, new BlockPos(130, -60, 80), false);
        source2 = ResidentStock.get(two);
        a = npc(l, VillagerProfession.FARMER, new BlockPos(180, -59, 180), null);
        destA = chest(l, new BlockPos(110, -59, 100), a);
        orderA = need(a, Items.GLASS, 8);
        c = npc(l, VillagerProfession.FARMER, new BlockPos(182, -59, 180), null);
        destC = chest(l, new BlockPos(112, -59, 105), c);
        for (int i = 0; i < 54; i++) destC.setItem(i, new ItemStack(Items.DIRT, 64));
        orderC = need(c, Items.GLASS, 8);
        playerOnly = npc(l, VillagerProfession.FARMER, new BlockPos(184, -59, 180), null);
        chest(l, new BlockPos(114, -59, 110), playerOnly);
        playerOrder = need(playerOnly, Items.GLASS, 8);
        org.Azkerash.riftfall.quest.QuestClaims.claim(
                playerOrder, player, org.Azkerash.riftfall.quest.QuestClaims.Kind.PLAYER);
        // This worker request has no available stock and must remain unclaimed.
        need(playerOnly, Items.DIAMOND, 4);
        l.setBlock(new BlockPos(110, -59, 98), VillageEconomy.STOCK.get().defaultBlockState(), 3);
        destB = (StockChest) l.getBlockEntity(new BlockPos(110, -59, 98));
        destB.clearContent();
        var project = new CompoundTag();
        project.putString("Id", "delivery-qa-project");
        project.putString("Kind", "village_repairs");
        project.putLong("MaterialStore", destB.getBlockPos().asLong());
        var orders = new ListTag();
        orderB = new CompoundTag();
        orderB.putString("Id", "construction-glass");
        orderB.putString("Category", "MASONRY");
        var needs = new ListTag();
        var need = new CompoundTag();
        need.putString("Item", "minecraft:glass");
        need.putInt("Count", 8);
        needs.add(need);
        orderB.put("Needs", needs);
        orders.add(orderB);
        project.put("Orders", orders);
        town.put("Project", project);
        // Source descriptors are restored per actor before its workplace is checked in tick.
        System.out.println(
                "DELIVERY_LAYOUT prepared=true stocks=true exclusivePlayerClaim=true"
                        + " finiteTreasury=true");
    }

    @SubscribeEvent
    public static void tick(ServerTickEvent.Post e) {
        if (!Boolean.getBoolean("riftfall.deliveryQA") || town == null) return;
        ticks++;
        var l = e.getServer().overworld();
        if (ticks == 40) {
            for (var n : List.of(one, two)) {
                var job = n.getBrain().getMemory(MemoryModuleType.JOB_SITE).orElseThrow().pos();
                l.getPoiManager().take(h -> true, (h, p) -> p.equals(job), job, 0);
                check(
                        l.getBlockState(n.blockPosition().below())
                                        .isFaceSturdy(l, n.blockPosition().below(), Direction.UP)
                                && l.noCollision(n),
                        "Unsupported source actor");
                n.setOnGround(true);
                check(
                        n.getNavigation().createPath(n.blockPosition().south(), 0) != null,
                        "Invalid source route");
            }
            var ac = org.Azkerash.riftfall.quest.QuestActor.npc(one, new DeliveryCargo(one));
            var offer =
                    org.Azkerash.riftfall.quest.QuestProviders.supplies(ac, 7).stream()
                            .filter(o -> o.destination().equals(destA.getBlockPos()))
                            .findFirst()
                            .orElseThrow();
            check(offer.reserve().getAsBoolean(), "Could not reserve");
            check(
                    !org.Azkerash.riftfall.quest.QuestClaims.claim(
                            orderA,
                            two.getUUID(),
                            org.Azkerash.riftfall.quest.QuestClaims.Kind.NPC),
                    "Duplicate NPC reservation");
            var task = org.Azkerash.riftfall.quest.QuestProviders.resolve(ac, offer.locator());
            check(!task.canSubmit(ac) && !task.submit(ac), "Remote hand-in allowed");
            check(task.release(ac), "Failed release");
            one.setNoAi(false);
            two.setNoAi(false);
            System.out.println(
                    "DELIVERY_SETUP passed=true supportedWorkers=true routes=true"
                            + " noRemoteHandIn=true exclusiveClaims=true");
        }
        int glass =
                FluidCollectionGoal.count(source1, Items.GLASS)
                        + FluidCollectionGoal.count(source2, Items.GLASS)
                        + FluidCollectionGoal.count(destA, Items.GLASS)
                        + FluidCollectionGoal.count(destB, Items.GLASS)
                        + FluidCollectionGoal.count(destC, Items.GLASS);
        int packs = 0;
        long money = town.getLong("Reserve");
        for (var n : List.of(one, two, a, c, playerOnly)) {
            var pack = new DeliveryCargo(n);
            int carried = FluidCollectionGoal.count(pack, Items.GLASS);
            glass += carried;
            packs += carried;
            money += NpcAccounts.balance(n);
        }
        check(glass == 64, "Glass was lost/duplicated: " + glass);
        check(money == 1000, "Coins not conserved: " + money);
        check(
                !playerOrder.getBoolean("Done") && playerOrder.getUUID("Claimant").equals(player),
                "NPC took player request");
        if (orderA.getBoolean("Done") && orderB.getBoolean("Done") && !fullSeen && packs == 8) {
            check(
                    !orderC.getBoolean("Done")
                            && FluidCollectionGoal.count(destC, Items.GLASS) == 0,
                    "Full destination accepted goods");
            destC.setItem(0, ItemStack.EMPTY);
            destC.setChanged();
            fullSeen = true;
        }
        if (stage == 0
                && orderA.getBoolean("Done")
                && orderB.getBoolean("Done")
                && orderC.getBoolean("Done")
                && packs == 0
                && fullSeen) {
            check(
                    FluidCollectionGoal.count(destA, Items.GLASS) == 8
                            && FluidCollectionGoal.count(destB, Items.GLASS) == 8
                            && FluidCollectionGoal.count(destC, Items.GLASS) == 8,
                    "Wrong delivery quantities");
            check(
                    !playerOnly
                            .getPersistentData()
                            .getCompound("WorkerOrders")
                            .getCompound("minecraft:diamond")
                            .hasUUID("Claimant"),
                    "Reserved missing goods");
            check(town.getLong("Reserve") < 1000, "No employee payment");
            System.out.println(
                    "DELIVERY_RESULT passed=true actualTrips=true workerOrders=true"
                        + " constructionOrders=true fullDestination=true playerClaimProtected=true"
                        + " materialConservation=true finitePay=true");
            if (!Boolean.getBoolean("riftfall.deliveryRecoveryQA")) {
                e.getServer().halt(false);
                return;
            }
            paidReserve = town.getLong("Reserve");
            orderC = need(c, Items.GLASS, 8);
            stage = 1;
        }
        if (stage == 1)
            for (var n : List.of(one, two))
                if (n.getPersistentData().getBoolean("DeliveryPicked")
                        && FluidCollectionGoal.count(new DeliveryCargo(n), Items.GLASS) == 8) {
                    var target = destC.getBlockPos();
                    for (int x = -1; x <= 1; x++)
                        for (int z = -1; z <= 1; z++)
                            for (int y = 0; y <= 3; y++)
                                if (x != 0 || z != 0)
                                    l.setBlock(
                                            target.offset(x, y, z),
                                            Blocks.STONE_BRICKS.defaultBlockState(),
                                            3);

                    recoveryCarrier = n;
                    (n == one ? two : one).setNoAi(true);
                    stage = 2;
                    System.out.println("DELIVERY_RECOVERY started=true blockedDestination=true");
                    break;
                }
        if (stage == 2
                && !recoveryCarrier.getPersistentData().contains("DeliveryOrder")
                && FluidCollectionGoal.count(new DeliveryCargo(recoveryCarrier), Items.GLASS)
                        == 0) {
            check(
                    !orderC.getBoolean("Done") && !orderC.hasUUID("Claimant"),
                    "Aborted order did not release");
            check(town.getLong("Reserve") == paidReserve, "Aborted delivery was paid");
            check(
                    FluidCollectionGoal.count(source1, Items.GLASS)
                                    + FluidCollectionGoal.count(source2, Items.GLASS)
                            == 40,
                    "Failed trip did not restore goods");
            System.out.println(
                    "DELIVERY_RECOVERY_RESULT passed=true noThroughWallHandIn=true"
                            + " timedRelease=true goodsReturned=true noPayForFailure=true");
            e.getServer().halt(false);
            return;
        }
        if (ticks % 1000 == 0)
            System.out.println(
                    "DELIVERY_PROGRESS t="
                            + ticks
                            + " done="
                            + orderA.getBoolean("Done")
                            + ":"
                            + orderB.getBoolean("Done")
                            + ":"
                            + orderC.getBoolean("Done")
                            + " packs="
                            + packs
                            + " one="
                            + one.position()
                            + ":"
                            + one.getPersistentData().getString("GatherStatus")
                            + " two="
                            + two.position()
                            + ":"
                            + two.getPersistentData().getString("GatherStatus"));
        if (ticks > 8000) throw new AssertionError("Delivery stalled");
    }
}
