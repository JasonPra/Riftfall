package org.Azkerash.riftfall.gathering;

import net.minecraft.core.*;
import net.minecraft.nbt.*;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.*;
import net.minecraft.world.entity.ai.memory.MemoryModuleType;
import net.minecraft.world.item.*;
import net.minecraft.world.level.block.*;
import net.minecraft.world.level.levelgen.structure.templatesystem.*;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.server.ServerStartedEvent;
import net.neoforged.neoforge.event.tick.ServerTickEvent;

import org.Azkerash.riftfall.association.*;
import org.Azkerash.riftfall.construction.*;
import org.Azkerash.riftfall.economy.StockChest;
import org.Azkerash.riftfall.quest.*;

import java.util.*;

/** Native bootstrap checks. Temporary subscriber; never package. */
@EventBusSubscriber(modid = "riftfall")
public class TreeChopVerification {
    static VillageResident npc;
    static StockChest stock;
    static int ticks, phase;
    static boolean sawChopped;
    static BlockPos second = new BlockPos(104, -59, 100);
    static BlockPos root = new BlockPos(100, -59, 100), station = new BlockPos(83, -59, 83);

    static void check(boolean v, String m) {
        if (!v) throw new AssertionError(m);
    }

    static void tree(ServerLevel l, BlockPos p) {
        l.setBlock(p.below(), Blocks.GRASS_BLOCK.defaultBlockState(), 2);
        for (int i = 0; i < 8; i++) l.setBlock(p.above(i), Blocks.OAK_LOG.defaultBlockState(), 2);
        for (int x = -1; x <= 1; x++)
            for (int z = -1; z <= 1; z++)
                l.setBlock(
                        p.offset(x, 8, z),
                        Blocks.OAK_LEAVES.defaultBlockState().setValue(LeavesBlock.DISTANCE, 1),
                        2);
    }

    @SubscribeEvent
    public static void setup(ServerStartedEvent e) {
        if (!Boolean.getBoolean("riftfall.treechopQA")) return;
        var l = e.getServer().overworld();
        l.setDayTime(6000);
        l.getGameRules()
                .getRule(net.minecraft.world.level.GameRules.RULE_DAYLIGHT)
                .set(false, e.getServer());
        l.getGameRules()
                .getRule(net.minecraft.world.level.GameRules.RULE_DOMOBSPAWNING)
                .set(false, e.getServer());
        e.getServer().tickRateManager().setTickRate(100);
        for (int x = 4; x <= 8; x++) for (int z = 4; z <= 8; z++) l.setChunkForced(x, z, true);
        // Explicitly supported ground, including both tree approaches. The default flat
        // preset differs from the workshop floor height and is not a valid route fixture.
        VillageSurface.authorized(
                () -> {
                    for (int x = 70; x <= 120; x++)
                        for (int z = 70; z <= 120; z++) {
                            for (int y = -63; y <= -60; y++)
                                l.setBlock(
                                        new BlockPos(x, y, z), Blocks.DIRT.defaultBlockState(), 2);
                            for (int y = -59; y <= -45; y++)
                                l.setBlock(
                                        new BlockPos(x, y, z), Blocks.AIR.defaultBlockState(), 2);
                        }
                    return true;
                });
        var origin = new BlockPos(80, -60, 80);
        var id = ResourceLocation.parse("riftfall:village/plains/foresters_hut");
        var t = l.getStructureManager().getOrCreate(id);
        t.placeInWorld(
                l,
                origin,
                origin,
                new StructurePlaceSettings().setIgnoreEntities(true),
                l.random,
                3);
        var b = new CompoundTag();
        b.putString("Template", id.toString());
        b.putString("Kind", "foresters_hut");
        b.putLong("Origin", origin.asLong());
        b.putString("Rotation", "NONE");
        var box = t.getBoundingBox(new StructurePlaceSettings(), origin);
        b.putIntArray(
                "Bounds",
                new int[] {box.minX(), box.minY(), box.minZ(), box.maxX(), box.maxY(), box.maxZ()});
        var town = VillageConstructionData.get(l).village(11);
        var buildings = new CompoundTag();
        buildings.put("foresters_hut", b);
        town.put("Buildings", buildings);
        town.putBoolean("ReserveInitialized", true);
        town.putLong("Reserve", 1000);
        npc = AssociationEntities.RESIDENT.get().create(l);
        npc.setNoAi(true);
        npc.setPersistenceRequired();
        npc.moveTo(86.5, -59, 85.5, 0, 0);
        npc.setVillagerData(
                npc.getVillagerData().setProfession(GatheringContent.FORESTER_JOB.get()));
        npc.setVillagerXp(1);
        npc.refreshBrain(l);
        npc.getBrain().setMemory(MemoryModuleType.JOB_SITE, GlobalPos.of(l.dimension(), station));
        l.addFreshEntity(npc);
        stock = ProductionWorkplaces.stock(npc, station, "foresters_hut");
        check(stock != null, "No real completed forestry hut");
        stock.clearContent();
        stock.setItem(0, new ItemStack(Items.OAK_SAPLING, 2));
        var cargo = new WorkerCargo(npc);
        cargo.setItem(0, new ItemStack(Items.WOODEN_PICKAXE));
        npc.moveTo(103.5, -59, 100.5, 0, 0);
        var stone = new BlockPos(104, -59, 100);
        l.setBlock(stone, Blocks.STONE.defaultBlockState(), 2);
        check(Mining.harvest(npc, stone, cargo), "Wood pick cannot bootstrap cobblestone");
        l.setBlock(stone, Blocks.IRON_ORE.defaultBlockState(), 2);
        check(
                !Mining.harvest(npc, stone, cargo) && l.getBlockState(stone).is(Blocks.IRON_ORE),
                "Wood pick harvested iron");
        cargo.setItem(0, new ItemStack(Items.STONE_PICKAXE));
        check(Mining.harvest(npc, stone, cargo), "Stone pick cannot harvest iron");
        l.setBlock(stone, Blocks.DIAMOND_ORE.defaultBlockState(), 2);
        check(!Mining.harvest(npc, stone, cargo), "Stone pick harvested diamond");
        l.setBlock(stone, Blocks.AIR.defaultBlockState(), 2);
        var source = new net.minecraft.world.SimpleContainer(new ItemStack(Items.IRON_PICKAXE));
        var target = new net.minecraft.world.SimpleContainer(3);
        var order = new QuestRequirement.Equipment(Items.STONE_PICKAXE, 16);
        var transfer =
                QuestHandIns.plan(List.of(order), source, target, new CompoundTag(), s -> 1)
                        .orElseThrow();
        check(
                transfer.commit() && source.isEmpty() && target.getItem(0).is(Items.IRON_PICKAXE),
                "Better-tier supply not transferred exactly");
        check(
                !new QuestRequirement.Equipment(Items.IRON_PICKAXE, 16)
                        .accepts(new ItemStack(Items.STONE_PICKAXE)),
                "Downgrade accepted for required iron tier");
        // Preserve all test-mined goods in the physical chest before running the actual forester
        // AI.
        for (int i = 0; i < 9; i++) {
            var s = cargo.removeItemNoUpdate(i);
            if (!s.isEmpty()) {
                var items =
                        org.Azkerash.riftfall.inventory.InventoryTransactions.copy(
                                stock, stock.getContainerSize());
                check(
                        org.Azkerash.riftfall.inventory.InventoryTransactions.add(items, s),
                        "Fixture storage full");
                org.Azkerash.riftfall.inventory.InventoryTransactions.commit(stock, items);
            }
        }
        cargo.setChanged();
        stock.setItem(10, ItemStack.EMPTY); // No axe is supplied anywhere.
        var marker = new BlockPos(104, -59, 104);
        l.setBlock(marker, GatheringContent.SURVEYOR.get().defaultBlockState(), 3);
        var permit = Worksites.get(l).site(station);
        permit.putLong("Marker", marker.asLong());
        tree(l, root);
        npc.moveTo(86.5, -59, 85.5, 0, 0);
        check(
                l.noCollision(npc)
                        && l.getBlockState(npc.blockPosition().below())
                                .isFaceSturdy(l, npc.blockPosition().below(), Direction.UP),
                "Unsupported start");
        boolean expected = Boolean.getBoolean("riftfall.expectTreeChop");
        check(
                org.Azkerash.riftfall.compat.treechop.TreeChopCompat.active() == expected,
                "Optional API presence mismatch");
        var area = Worksites.get(l).area(permit, l).orElseThrow();
        permit.putInt(
                "ScanStart",
                (station.getZ() - area.minZ()) * area.width() + station.getX() - area.minX());
        permit.putInt("NearCursor", 0);
        var natural = Forestry.tree(l, root, area, permit);
        check(natural != null, "Invalid fixture tree");
        cargo.setItem(1, stock.removeItem(0, 1));
        for (int i = 2; i < 9; i++) cargo.setItem(i, new ItemStack(Items.DIRT, 64));
        if (expected)
            check(
                    Forestry.chop(npc, cargo, natural, area, permit)
                            == org.Azkerash.riftfall.compat.treechop.TreeChopCompat.Result.BLOCKED,
                    "Full cargo chopped tree");
        check(l.getBlockState(root).is(Blocks.OAK_LOG), "Rejected chop changed tree");
        stock.getItem(0).grow(cargo.getItem(1).getCount());
        stock.setChanged();
        for (int i = 1; i < 9; i++) cargo.setItem(i, ItemStack.EMPTY);
        cargo.setChanged();
        System.out.println(
                "TREECHOP_SETUP passed=true physicalHut=true woodToStone=true stoneToIron=true"
                        + " wrongTierRejected=true upgradedSupplyExact=true axeAbsent=true");
    }

    @SubscribeEvent
    public static void tick(ServerTickEvent.Post e) {
        if (!Boolean.getBoolean("riftfall.treechopQA") || npc == null) return;
        ticks++;
        var l = e.getServer().overworld();
        if (ticks == 40) {
            l.getPoiManager().take(h -> true, (h, p) -> p.equals(station), station, 0);
            npc.setOnGround(true);
            check(
                    l.getBlockState(root.east().below())
                            .isFaceSturdy(l, root.east().below(), Direction.UP),
                    "Tree approach lacks support");
            check(
                    npc.getNavigation().createPath(root.east(), 0) != null,
                    "No route to tree approach");
            npc.setNoAi(false);
        }
        int logs = 0;
        for (int i = 0; i < stock.getContainerSize(); i++)
            if (stock.getItem(i).is(Items.OAK_LOG)) logs += stock.getItem(i).getCount();
        sawChopped |= org.Azkerash.riftfall.compat.treechop.TreeChopCompat.chopped(l, root);
        boolean installed = Boolean.getBoolean("riftfall.expectTreeChop");
        check(logs <= 16, "Duplicated tree drops: " + logs);
        if (phase == 0 && logs >= 8) {
            check(
                    logs == 8 && l.getBlockState(root).is(Blocks.OAK_SAPLING),
                    "First tree output/replant mismatch");
            check(
                    ticks >= (installed ? 120 : SmithingPolicy.treeWorkTicks(8, false)),
                    "Bare hand felling too fast");
            check(
                    !installed || sawChopped,
                    "TreeChop never produced a progressive chopped-log block");
            tree(l, second);
            var nextPermit = Worksites.get(l).site(station);
            check(
                    Forestry.tree(
                                    l,
                                    second,
                                    Worksites.get(l).area(nextPermit, l).orElseThrow(),
                                    nextPermit)
                            != null,
                    "Second fixture tree is not a valid natural tree");
            Worksites.get(l).site(station).putInt("NearCursor", 0);
            stock.setItem(10, new ItemStack(Items.IRON_AXE));
            npc.getPersistentData().putLong("ForesterToolCheck", 0);
            phase = 1;
            System.out.println(
                    "TREECHOP_HAND passed=true installed="
                            + installed
                            + " actualDrops=8 replanted=true progressive="
                            + sawChopped);
        }
        if (phase == 1 && logs == 16) {
            check(l.getBlockState(second).is(Blocks.OAK_SAPLING), "Axe tree did not replant");
            var held = new WorkerCargo(npc).getItem(0);
            check(held.is(Items.IRON_AXE) && held.getDamageValue() > 0, "Actual axe did not wear");
            System.out.println(
                    "TREECHOP_RESULT passed=true installed="
                            + installed
                            + " handAndAxe=true actualLogs=16 replant=true realToolWear="
                            + held.getDamageValue()
                            + " finiteCargo=true");
            e.getServer().halt(false);
            return;
        }
        if (ticks % 500 == 0)
            System.out.println(
                    "TREECHOP_PROGRESS t="
                            + ticks
                            + " pos="
                            + npc.position()
                            + " status="
                            + npc.getPersistentData().getString("GatherStatus"));
        if (ticks > 12000) throw new AssertionError("Barehand forestry stalled");
    }
}
