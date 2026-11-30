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
 * Native QA tool only. Temporarily compile in the matching source package; run a fresh flat server
 * with -Driftfall.sieveQA=true (optionally -Driftfall.sievePayQA=true). Remove source and clean
 * before packaging.
 */
@EventBusSubscriber(modid = "riftfall")
public class SieveVerification {
    static VillageResident mason, miner;
    static StockChest depot;
    static CompoundTag town;
    static int ticks;
    static boolean hired;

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

    @SubscribeEvent
    public static void setup(ServerStartedEvent e) {
        if (!Boolean.getBoolean("riftfall.sieveQA")) return;
        var l = e.getServer().overworld();
        e.getServer().tickRateManager().setTickRate(100);
        l.setDayTime(6000);
        l.getGameRules()
                .getRule(net.minecraft.world.level.GameRules.RULE_DAYLIGHT)
                .set(false, e.getServer());
        l.getGameRules()
                .getRule(net.minecraft.world.level.GameRules.RULE_DOMOBSPAWNING)
                .set(false, e.getServer());
        for (int x = 4; x <= 7; x++) for (int z = 4; z <= 7; z++) l.setChunkForced(x, z, true);
        for (int x = 70; x <= 115; x++)
            for (int z = 70; z <= 115; z++) {
                l.setBlock(new BlockPos(x, -60, z), Blocks.STONE.defaultBlockState(), 2);
                for (int y = -59; y <= -44; y++)
                    l.setBlock(new BlockPos(x, y, z), Blocks.AIR.defaultBlockState(), 2);
            }
        town = VillageConstructionData.get(l).village(7);
        town.put("Buildings", new CompoundTag());
        town.putLong("Reserve", 1000);
        town.putBoolean("ReserveInitialized", true);
        var origin = new BlockPos(80, -60, 80);
        var id = CivicPlots.Kind.MASON.id("plains");
        var t = l.getStructureManager().getOrCreate(id);
        check(t.getSize().getX() == 21, "Missing workshop asset");
        t.placeInWorld(
                l,
                origin,
                origin,
                new StructurePlaceSettings().setIgnoreEntities(true),
                l.random,
                3);
        var b = building(l, id, origin, "masons_quarry");
        town.getCompound("Buildings").put("masons_quarry", b);
        depot = (StockChest) l.getBlockEntity(origin.offset(9, 1, 3));
        check(depot != null, "Missing storage");
        depot.clearContent();
        depot.setItem(0, new ItemStack(Items.IRON_PICKAXE));
        depot.setItem(
                1,
                new ItemStack(
                        Items.COBBLESTONE, Boolean.getBoolean("riftfall.sievePayQA") ? 16 : 64));
        if (Boolean.getBoolean("riftfall.sievePayQA"))
            depot.setItem(4, new ItemStack(Items.SAND, 48));
        // Four stacks remain construction stock; only the original 16/64 are crushable.
        for (int slot = 5; slot < 9; slot++)
            depot.setItem(slot, new ItemStack(Items.COBBLESTONE, 64));
        depot.setItem(2, new ItemStack(Items.STONE, 32));
        depot.setItem(3, new ItemStack(Items.STONE_BRICKS, 32));
        mason = npc(l, VillagerProfession.MASON, new BlockPos(86, -59, 85), origin.offset(3, 1, 3));
        var worker = npc(l, VillagerProfession.NONE, new BlockPos(91, -59, 95), null);
        worker.setNoAi(false);
        miner = npc(l, GatheringContent.MINER_JOB.get(), new BlockPos(110, -59, 100), null);
        miner.getPersistentData().putLong("WorkerVillage", 7);
        check(ProductionWorkplaces.intact(l, b), "Incomplete workshop");
        check(MasonryGoal.workplace(mason) == depot, "Wrong employer storage");
        check(
                l.getBlockState(QuarryGenerator.at(b, MasonsQuarry.SIEVE))
                        .is(GatheringContent.SIEVE.get()),
                "Missing sieve");
        check(
                l.getBlockState(QuarryGenerator.at(b, MasonsQuarry.CRUSHER)).is(Blocks.ANVIL),
                "Missing crusher");
        check(depot.getItem(0).getDamageValue() == 0, "Used initial tool");
        check(
                WorkerLogistics.visible(mason, depot.getBlockPos()),
                "Stock hidden from starting worker");
        var cargo = new WorkerCargo(worker);
        cargo.setItem(1, new ItemStack(Items.GRAVEL, 16));
        cargo.setChanged();
        check(new WorkerCargo(worker).getItem(1).getCount() == 16, "Cargo reload lost input");
        for (int i = 2; i < 9; i++) cargo.setItem(i, new ItemStack(Items.DIRT, 64));
        cargo.setChanged();
        check(
                !MasonProcessing.sift(cargo, l.random) && cargo.getItem(1).getCount() == 16,
                "Full pack consumed input");
        for (int i = 0; i < 9; i++) cargo.setItem(i, ItemStack.EMPTY);
        cargo.setChanged();
        check(MasonProcessing.output(20, 5, 2).size() == 1, "Rare thresholds too broad");
        check(MasonProcessing.output(19, 4, 1).size() == 4, "Rare thresholds missing");
        System.out.println(
                "SIEVE_SETUP passed=true intactWorkshop=true accessibleStock=true freshTool=true"
                    + " savedCargo=true fullPackRejection=true rarityBoundaries=true");
    }

    @SubscribeEvent
    public static void tick(ServerTickEvent.Post e) {
        if (!Boolean.getBoolean("riftfall.sieveQA") || town == null) return;
        ticks++;
        var l = e.getServer().overworld();
        if (ticks == 40) {
            var job = mason.getBrain().getMemory(MemoryModuleType.JOB_SITE).orElseThrow().pos();
            l.getPoiManager().take(h -> true, (h, p) -> p.equals(job), job, 0);
            check(
                    l.getBlockState(mason.blockPosition().below())
                                    .isFaceSturdy(l, mason.blockPosition().below(), Direction.UP)
                            && l.noCollision(mason),
                    "Invalid worker placement: "
                            + mason.position()
                            + " below="
                            + l.getBlockState(mason.blockPosition().below()));
            mason.setOnGround(true);
            check(
                    mason.getNavigation()
                                    .createPath(
                                            QuarryGenerator.at(
                                                            MasonryGoal.building(mason),
                                                            MasonsQuarry.SIEVE)
                                                    .south(),
                                            0)
                            != null,
                    "No sieve route after world initialization");
            System.out.println(
                    "SIEVE_ROUTES passed=true supportedPlacement=true reachableSieve=true");
            mason.setNoAi(false);
        }
        int total =
                FluidCollectionGoal.count(depot, Items.COBBLESTONE)
                        + FluidCollectionGoal.count(depot, Items.GRAVEL)
                        + FluidCollectionGoal.count(depot, Items.SAND);
        int sand = FluidCollectionGoal.count(depot, Items.SAND),
                gravel = FluidCollectionGoal.count(depot, Items.GRAVEL),
                wear = 0,
                crew = 0;
        for (int i = 0; i < depot.getContainerSize(); i++)
            if (depot.getItem(i).is(Items.IRON_PICKAXE)) wear += depot.getItem(i).getDamageValue();
        for (var entity : l.getAllEntities())
            if (entity instanceof VillageResident n) {
                var c = new WorkerCargo(n);
                total +=
                        FluidCollectionGoal.count(c, Items.COBBLESTONE)
                                + FluidCollectionGoal.count(c, Items.GRAVEL)
                                + FluidCollectionGoal.count(c, Items.SAND);
                if (c.getItem(0).is(Items.IRON_PICKAXE)) wear += c.getItem(0).getDamageValue();
                if (QuarryStaff.sieving(n)) {
                    hired = true;
                    crew++;
                }
            }
        check(total == 320, "Production duplicated or lost material: " + total);
        check(crew <= 1, "Hired duplicate sieve assistants");
        if (sand >= 64
                && hired
                && wear == (Boolean.getBoolean("riftfall.sievePayQA") ? 16 : 64)
                && crew == 0) {
            check(town.getLong("Reserve") < 1000, "No finite assistant pay");
            if (Boolean.getBoolean("riftfall.sievePayQA")) {
                check(
                        town.getLong("Reserve") == 995,
                        "Wrong final contribution pay: " + town.getLong("Reserve"));
                for (var entity : l.getAllEntities())
                    if (entity instanceof VillageResident n && n != mason && n != miner)
                        check(
                                NpcAccounts.balance(n) == 1
                                        && n.getPersistentData().getInt("SieveWork") == 0,
                                "Assistant final contribution was not settled");
                System.out.println(
                        "SIEVE_PAY_RESULT passed=true finiteTreasury=995 finalAssistantPay=1"
                            + " returnCompleted=true");
            }
            System.out.println(
                    "SIEVE_RESULT passed=true input="
                            + (Boolean.getBoolean("riftfall.sievePayQA") ? 16 : 64)
                            + " finalSand=64 toolWear="
                            + wear
                            + " assistant=true finitePay=true conservation=true");
            e.getServer().halt(false);
            return;
        }
        if (ticks % 1000 == 0)
            System.out.println(
                    "SIEVE_PROGRESS t="
                            + ticks
                            + " sand="
                            + sand
                            + " gravel="
                            + gravel
                            + " wear="
                            + wear
                            + " crew="
                            + crew
                            + " mason="
                            + mason.position()
                            + ":"
                            + mason.getPersistentData().getString("GatherStatus"));
        if (ticks > 20000) throw new AssertionError("Sieve loop stalled");
    }
}
