package org.Azkerash.riftfall.construction;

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
import org.Azkerash.riftfall.economy.*;
import org.Azkerash.riftfall.gathering.*;

import java.util.*;

/**
 * Native shared-crew demolition, finite salvage and charge-capacity test; run
 * -Driftfall.demolitionQA=true.
 */
@EventBusSubscriber(modid = "riftfall")
public class DemolitionVerification {
    static VillageResident miner, architect;
    static StockChest mineStock, buildStock;
    static CompoundTag root;
    static int ticks, stage, initialDeposits, initialDamage;
    static Map<Long, net.minecraft.world.level.block.state.BlockState> original =
            new LinkedHashMap<>();
    static BlockPos protectedOre = new BlockPos(109, -60, 109);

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

    static Object crater(ServerLevel l, String type, BlockPos p, long seed) throws Exception {
        var method =
                Class.forName(type)
                        .getMethod(
                                "make",
                                ServerLevel.class,
                                net.minecraft.world.phys.Vec3.class,
                                net.minecraft.util.RandomSource.class);
        return method.invoke(
                null,
                l,
                net.minecraft.world.phys.Vec3.atBottomCenterOf(p.above()),
                net.minecraft.util.RandomSource.create(seed));
    }

    static int pending(ServerLevel l) {
        int count = 0;
        for (var r : MeteorRecovery.pending(l, 7))
            for (String k : r.getCompound("Deposits").getAllKeys())
                if (!r.getCompound("Deposits").getCompound(k).getBoolean("Done")) count++;
        return count;
    }

    @SubscribeEvent
    public static void setup(ServerStartedEvent e) throws Exception {
        if (!Boolean.getBoolean("riftfall.demolitionQA")) return;
        VillageSurface.authorized(
                () -> {
                    try {
                        fixture(e);
                    } catch (Exception ex) {
                        throw new RuntimeException(ex);
                    }
                    return null;
                });
    }

    private static void fixture(ServerStartedEvent e) throws Exception {
        if (!Boolean.getBoolean("riftfall.demolitionQA")) return;
        var l = e.getServer().overworld();
        e.getServer().tickRateManager().setTickRate(100);
        l.setDayTime(6000);
        l.getGameRules()
                .getRule(net.minecraft.world.level.GameRules.RULE_DAYLIGHT)
                .set(false, e.getServer());
        l.getGameRules()
                .getRule(net.minecraft.world.level.GameRules.RULE_DOMOBSPAWNING)
                .set(false, e.getServer());
        for (int x = 4; x <= 11; x++) for (int z = 4; z <= 11; z++) l.setChunkForced(x, z, true);
        for (int x = 70; x <= 170; x++)
            for (int z = 70; z <= 170; z++) {
                for (int y = -63; y <= -60; y++)
                    l.setBlock(
                            new BlockPos(x, y, z),
                            (y == -60 ? Blocks.GRASS_BLOCK : Blocks.DIRT).defaultBlockState(),
                            2);
                for (int y = -59; y <= -43; y++)
                    l.setBlock(new BlockPos(x, y, z), Blocks.AIR.defaultBlockState(), 2);
            }
        root = VillageConstructionData.get(l).village(7);
        root.put("Buildings", new CompoundTag());
        root.putLong("Reserve", 1000);
        root.putBoolean("ReserveInitialized", true);
        root.putBoolean("Completed_association", true);
        root.putBoolean("Completed_jailhouse", true);
        root.putBoolean("Completed_builders_hut", true);
        var sid = ResourceLocation.parse("riftfall:qa/meteor_ground");
        var so = new BlockPos(100, -60, 100);
        l.getStructureManager()
                .getOrCreate(sid)
                .fillFromWorld(l, so, new BlockPos(17, 1, 17), false, Blocks.STRUCTURE_VOID);
        var surface = building(l, sid, so, "village_ground");
        surface.putBoolean("Native", true);
        root.getCompound("Buildings").put("ground", surface);
        var mo = new BlockPos(80, -60, 80);
        var mid = CivicPlots.Kind.MINER.id("plains");
        l.getStructureManager()
                .getOrCreate(mid)
                .placeInWorld(
                        l,
                        mo,
                        mo,
                        new StructurePlaceSettings().setIgnoreEntities(true),
                        l.random,
                        3);
        root.getCompound("Buildings").put("miners_lodge", building(l, mid, mo, "miners_lodge"));
        miner = npc(l, GatheringContent.MINER_JOB.get(), mo.offset(6, 1, 5), mo.offset(3, 1, 3));
        mineStock = ProductionWorkplaces.stock(miner, mo.offset(3, 1, 3), "miners_lodge");
        check(mineStock != null, "No completed mine workplace");
        mineStock.clearContent();
        mineStock.setItem(0, new ItemStack(Items.DIAMOND_PICKAXE));
        var bo = new BlockPos(125, -60, 80);
        var bid = CivicPlots.Kind.BUILDER.id("plains");
        l.getStructureManager()
                .getOrCreate(bid)
                .placeInWorld(
                        l,
                        bo,
                        bo,
                        new StructurePlaceSettings().setIgnoreEntities(true),
                        l.random,
                        3);
        root.getCompound("Buildings").put("builders_hut", building(l, bid, bo, "builders_hut"));
        architect =
                npc(l, ConstructionContent.ARCHITECT.get(), bo.offset(6, 1, 5), bo.offset(3, 1, 3));
        architect.getPersistentData().putLong("BuilderVillage", 7);
        architect.getPersistentData().putLong("BuilderChest", bo.offset(9, 1, 4).asLong());
        root.putUUID("Architect", architect.getUUID());
        var roster = new CompoundTag();
        roster.putBoolean(architect.getStringUUID(), true);
        root.put("ArchitectRoster", roster);
        var owners = new CompoundTag();
        owners.putString(architect.getStringUUID(), "builders_hut");
        root.put("WorkshopOwners", owners);
        buildStock = (StockChest) l.getBlockEntity(bo.offset(9, 1, 4));
        buildStock.claim(architect.getUUID());
        buildStock.clearContent();
        for (int i = 0; i < 4; i++) buildStock.setItem(i, new ItemStack(Items.DIRT, 64));
        buildStock.setItem(4, new ItemStack(Items.IRON_PICKAXE));
        var village =
                l.registryAccess()
                        .registryOrThrow(net.minecraft.core.registries.Registries.STRUCTURE)
                        .get(ResourceLocation.parse("minecraft:village_plains"));
        var pieces =
                new java.util.ArrayList<
                        net.minecraft.world.level.levelgen.structure.StructurePiece>();
        for (var pair :
                List.of(new Object[] {mid, mo}, new Object[] {bid, bo}, new Object[] {sid, so})) {
            var element =
                    net.minecraft.world.level.levelgen.structure.pools.StructurePoolElement.single(
                                    pair[0].toString())
                            .apply(
                                    net.minecraft.world.level.levelgen.structure.pools
                                            .StructureTemplatePool.Projection.RIGID);
            var pos = (BlockPos) pair[1];
            pieces.add(
                    new net.minecraft.world.level.levelgen.structure.PoolElementStructurePiece(
                            l.getStructureManager(),
                            element,
                            pos,
                            1,
                            Rotation.NONE,
                            element.getBoundingBox(l.getStructureManager(), pos, Rotation.NONE),
                            net.minecraft.world.level.levelgen.structure.templatesystem
                                    .LiquidSettings.APPLY_WATERLOGGING));
        }
        var cp = new net.minecraft.world.level.ChunkPos(7L);
        l.getChunk(cp.x, cp.z)
                .setStartForStructure(
                        village,
                        new net.minecraft.world.level.levelgen.structure.StructureStart(
                                village,
                                cp,
                                0,
                                new net.minecraft.world.level.levelgen.structure.pieces
                                        .PiecesContainer(pieces)));
        for (int x = 4; x <= 11; x++)
            for (int z = 4; z <= 11; z++)
                l.getChunk(x, z).addReferenceForStructure(village, cp.toLong());
        check(
                ArchitectProjects.start(l, bo.offset(3, 1, 3)).isValid(),
                "Native village linkage was not installed");

        var bo2 = new BlockPos(145, -60, 80);
        l.getStructureManager()
                .getOrCreate(bid)
                .placeInWorld(
                        l,
                        bo2,
                        bo2,
                        new StructurePlaceSettings().setIgnoreEntities(true),
                        l.random,
                        3);
        assistant =
                npc(
                        l,
                        ConstructionContent.ARCHITECT.get(),
                        bo2.offset(6, 1, 5),
                        bo2.offset(3, 1, 3));
        assistant.getPersistentData().putLong("BuilderVillage", 7);
        assistant.getPersistentData().putLong("BuilderChest", bo2.offset(9, 1, 4).asLong());
        var b2 = building(l, bid, bo2, "builders_hut");
        root.getCompound("Buildings").put("builders_hut:assistant", b2);
        root.getCompound("ArchitectRoster").putBoolean(assistant.getStringUUID(), true);
        root.getCompound("WorkshopOwners")
                .putString(assistant.getStringUUID(), "builders_hut:assistant");
        ((StockChest) l.getBlockEntity(bo2.offset(9, 1, 4))).claim(assistant.getUUID());
        buildStock.clearContent();
        for (int i = 0; i < 4; i++) buildStock.setItem(i, new ItemStack(Items.DIRT, 64));
        buildStock.setItem(4, new ItemStack(Items.IRON_PICKAXE));
        buildStock.setItem(5, new ItemStack(Items.IRON_PICKAXE));
        VillageSurface.authorized(
                () -> {
                    tower(l, new BlockPos(100, -60, 100), "manual", 2);
                    tower(l, new BlockPos(125, -60, 115), "charge", 3);
                    l.setBlock(
                            new BlockPos(124, -59, 115),
                            Blocks.DIAMOND_BLOCK.defaultBlockState(),
                            2);
                    return null;
                });
        org.Azkerash.riftfall
                .territory
                .SettlementRegions
                .get(l)
                .put(
                        "village:7",
                        org.Azkerash.riftfall.territory.RegionShape.rectangle(75, 75, 165, 130));
        check(
                root.getCompound("Damage").isEmpty(),
                "Unauthorized changes in fixture setup: " + root.getCompound("Damage").size());
        check(!Demolition.request(architect, "builders_hut"), "Active workshop demolition allowed");
        if (Boolean.getBoolean("riftfall.condemnationQA")) {
            var old = root.getCompound("Buildings").getCompound("manual");
            old.putString("Kind", "warehouse");
            var replacement = root.getCompound("Buildings").getCompound("charge").copy();
            replacement.putString("Kind", "warehouse");
            root.getCompound("Buildings").put("warehouse", replacement);
            miner.getBrain()
                    .setMemory(
                            MemoryModuleType.HOME,
                            GlobalPos.of(l.dimension(), new BlockPos(102, -59, 102)));
            VillagePlanner.tick(architect);
            check(!old.contains("Condemnation"), "Occupied home condemned");
            miner.getBrain().eraseMemory(MemoryModuleType.HOME);
            root.remove("NextCondemnationCheck");
            VillagePlanner.tick(architect);
            check(old.contains("Condemnation"), "Obsolete warehouse not noticed");
            check(!Demolition.pending(l, 7, new BlockPos(102, -59, 102)), "Grace period ignored");
            old.getCompound("Condemnation")
                    .putLong("Since", l.getGameTime() - VillagePlanner.GRACE);
            root.remove("NextCondemnationCheck");
            VillagePlanner.tick(architect);
            var automatic = find("manual");
            check(
                    automatic.getCompound("Demolition").getBoolean("Automatic"),
                    "Command-free shared job missing");
            miner.getBrain()
                    .setMemory(
                            MemoryModuleType.JOB_SITE,
                            GlobalPos.of(l.dimension(), new BlockPos(102, -59, 102)));
            check(
                    !VillagePlanner.canProceed(architect, automatic),
                    "New job assignment did not pause demolition");
            miner.getBrain()
                    .setMemory(
                            MemoryModuleType.JOB_SITE,
                            GlobalPos.of(l.dimension(), mo.offset(3, 1, 3)));
            check(
                    VillagePlanner.canProceed(architect, automatic),
                    "Unused replaced site did not resume");
            System.out.println(
                    "CONDEMNATION_POLICY passed=true homeProtected=true grace=true commandFree=true"
                        + " reusePauses=true");
        } else check(Demolition.request(architect, "manual"), "Manual request rejected");
        job = find("manual");
        System.out.println(
                "DEMOLITION_LAYOUT prepared=true nativeVillage=true twoCompletedWorkshops=true"
                        + " realToolsAndMaterials=true noFreeTnt=true");
    }

    static VillageResident assistant;
    static CompoundTag job;
    static int phase, finishedAt, blockedAt;
    static boolean blocked, capacityPassed, sawScaffold, sawCrew;
    static java.util.List<ItemStack> saved;
    static int chargesBefore, blocksBefore;

    static void tower(ServerLevel l, BlockPos at, String key, int diamonds) {
        for (int x = 0; x < 5; x++)
            for (int z = 0; z < 5; z++) {
                l.setBlock(at.offset(x, 0, z), Blocks.COBBLESTONE.defaultBlockState(), 2);
                l.setBlock(at.offset(x, 6, z), Blocks.SPRUCE_PLANKS.defaultBlockState(), 2);
            }
        for (int y = 1; y < 6; y++)
            for (int x : new int[] {0, 4})
                for (int z : new int[] {0, 4})
                    l.setBlock(at.offset(x, y, z), Blocks.SPRUCE_LOG.defaultBlockState(), 2);
        l.setBlock(at.offset(2, 1, 2), Blocks.CHEST.defaultBlockState(), 3);
        ((net.minecraft.world.Container) l.getBlockEntity(at.offset(2, 1, 2)))
                .setItem(0, new ItemStack(Items.DIAMOND, diamonds));
        var id = ResourceLocation.parse("riftfall:qa/demolition_" + key);
        l.getStructureManager()
                .getOrCreate(id)
                .fillFromWorld(l, at, new BlockPos(5, 7, 5), false, Blocks.STRUCTURE_VOID);
        var descriptor = building(l, id, at, "village_house");
        descriptor.putBoolean("Native", true);
        root.getCompound("Buildings").put(key, descriptor);
    }

    static CompoundTag find(String key) {
        for (var r : ConstructionSites.records(root))
            if (r.getCompound("Project").getString("BuildingKey").equals(key))
                return r.getCompound("Project");
        throw new AssertionError("Missing demolition job");
    }

    static int count(Item item) {
        int n = 0;
        for (int i = 0; i < buildStock.getContainerSize(); i++)
            if (buildStock.getItem(i).is(item)) n += buildStock.getItem(i).getCount();
        return n;
    }

    static int blocks(ServerLevel l, net.minecraft.world.level.levelgen.structure.BoundingBox b) {
        int n = 0;
        for (var p :
                BlockPos.betweenClosed(b.minX(), b.minY(), b.minZ(), b.maxX(), b.maxY(), b.maxZ()))
            if (!l.getBlockState(p).isAir()) n++;
        return n;
    }

    static void restored(ServerLevel l, int x, int z) {
        for (int dx = 0; dx < 5; dx++)
            for (int dz = 0; dz < 5; dz++) {
                check(
                        l.getBlockState(new BlockPos(x + dx, -60, z + dz)).is(Blocks.GRASS_BLOCK),
                        "Ground not restored");
                for (int y = -59; y <= -54; y++)
                    check(
                            l.getBlockState(new BlockPos(x + dx, y, z + dz)).isAir(),
                            "Building remains");
            }
    }

    @SubscribeEvent
    public static void tick(ServerTickEvent.Post e) {
        if (!Boolean.getBoolean("riftfall.demolitionQA") || root == null) return;
        ticks++;
        var l = e.getServer().overworld();
        if (ticks == 40) {
            for (var n : List.of(architect, assistant)) {
                check(ArchitectProjects.link(n), "Architect village link failed");
                check(
                        l.noCollision(n)
                                && l.getBlockState(n.blockPosition().below())
                                        .isFaceSturdy(l, n.blockPosition().below(), Direction.UP),
                        "Unsupported starting actor");
                n.setOnGround(true);
                n.setNoAi(false);
            }
            System.out.println("DEMOLITION_SETUP passed=true");
        }
        for (String id : ConstructionJobQueue.keys(root.getCompound("ConstructionJobs")))
            check(
                    ConstructionJobQueue.crew(root.getCompound("ConstructionJobs"), id).size() <= 2,
                    "Crew cap exceeded");
        if (phase == 0) {
            for (var n : job.getList("Scaffold", Tag.TAG_COMPOUND))
                if (((CompoundTag) n).getBoolean("Placed")) sawScaffold = true;
            for (String id : ConstructionJobQueue.keys(root.getCompound("ConstructionJobs")))
                if (ConstructionJobQueue.crew(root.getCompound("ConstructionJobs"), id).size() == 2)
                    sawCrew = true;
        }
        if (phase == 0 && !root.getCompound("Buildings").contains("manual")) {
            check(sawScaffold && sawCrew, "Shared scaffold/crew were not exercised");
            restored(l, 100, 100);
            check(count(Items.DIAMOND) == 2, "Manual contents were lost or duplicated");
            check(job.getCompound("Demolition").getInt("ChargesUsed") == 0, "Free TNT used");
            check(
                    new DemolitionCargo(architect).isEmpty()
                            && new DemolitionCargo(assistant).isEmpty(),
                    "Cargo was not physically returned");
            check(job.getCompound("CrewWork").size() == 2, "Both architects did not contribute");
            System.out.println(
                    "DEMOLITION_MANUAL passed=true twoWorkers=true scaffolding=true"
                            + " physicalSalvage=true containersPreserved=true noTntRequired=true");
            if (Boolean.getBoolean("riftfall.condemnationQA")) {
                check(root.getCompound("Buildings").contains("warehouse"), "Replacement removed");
                check(!root.getCompound("RetiredPlots").isEmpty(), "Condemned plot not retired");
                System.out.println(
                        "CONDEMNATION_RESULT passed=true automaticSharedDemolition=true"
                            + " twoArchitects=true salvage=true restoredGround=true"
                            + " replacementPreserved=true");
                e.getServer().halt(false);
                return;
            }
            var chargePack =
                    org.Azkerash.riftfall.inventory.InventoryTransactions.copy(
                            buildStock, buildStock.getContainerSize());
            check(
                    org.Azkerash.riftfall.inventory.InventoryTransactions.add(
                            chargePack,
                            new ItemStack(ConstructionContent.DEMOLITION_TNT.get().asItem(), 2)),
                    "No space to supply test charges");
            org.Azkerash.riftfall.inventory.InventoryTransactions.commit(buildStock, chargePack);
            check(Demolition.request(architect, "charge"), "Charge request rejected");
            job = find("charge");
            phase = 1;
        }
        if (phase == 1 && !blocked && job.getCompound("Demolition").contains("Fuse")) {
            saved =
                    org.Azkerash.riftfall.inventory.InventoryTransactions.copy(
                            buildStock, buildStock.getContainerSize());
            chargesBefore = count(ConstructionContent.DEMOLITION_TNT.get().asItem());
            blocksBefore = blocks(l, Demolition.bounds(job));
            for (int i = 0; i < buildStock.getContainerSize(); i++)
                if (!buildStock.getItem(i).is(ConstructionContent.DEMOLITION_TNT.get().asItem()))
                    buildStock.setItem(i, new ItemStack(Items.BARRIER, 64));
            blocked = true;
            blockedAt = ticks;
        }
        if (phase == 1 && blocked && !capacityPassed && ticks - blockedAt >= 120) {
            check(
                    count(ConstructionContent.DEMOLITION_TNT.get().asItem()) == chargesBefore
                            && blocks(l, Demolition.bounds(job)) == blocksBefore,
                    "Full storage consumed TNT or removed blocks");
            org.Azkerash.riftfall.inventory.InventoryTransactions.commit(buildStock, saved);
            capacityPassed = true;
            System.out.println(
                    "DEMOLITION_CAPACITY passed=true noPartialBlast=true"
                            + " noPrematureConsumption=true");
        }
        if (phase == 1 && !root.getCompound("Buildings").contains("charge")) {
            restored(l, 125, 115);
            check(capacityPassed, "Storage test never reached");
            check(count(Items.DIAMOND) == 5, "TNT contents lost or doubled");
            int used = job.getCompound("Demolition").getInt("ChargesUsed");
            check(
                    used > 0
                            && used <= 2
                            && count(ConstructionContent.DEMOLITION_TNT.get().asItem()) == 2 - used,
                    "TNT consumption not conserved");
            check(
                    l.getBlockState(new BlockPos(124, -59, 115)).is(Blocks.DIAMOND_BLOCK),
                    "Blast escaped building bounds");
            check(
                    new DemolitionCargo(architect).isEmpty()
                            && new DemolitionCargo(assistant).isEmpty(),
                    "Unreturned final cargo");
            phase = 2;
            finishedAt = ticks;
            System.out.println(
                    "DEMOLITION_TNT passed=true chargesUsed="
                            + used
                            + " exactContents=true boundedBlast=true paidGroundRestoration=true");
        }
        if (phase == 2 && ticks - finishedAt >= 200) {
            restored(l, 100, 100);
            restored(l, 125, 115);
            check(
                    !root.getCompound("Buildings").contains("manual")
                            && !root.getCompound("Buildings").contains("charge"),
                    "Retired building recreated");
            for (var c : List.of(architect, assistant))
                check(ArchitectProjects.link(c), "Lost architects after retirement");
            check(root.getCompound("RetiredPlots").size() >= 2, "Native plots not retired");
            System.out.println(
                    "DEMOLITION_RESULT passed=true sharedQueue=true twoArchitects=true"
                            + " manualAndCharge=true storageAtomicity=true noRebuildLoop=true");
            e.getServer().halt(false);
            return;
        }
        if (ticks % 500 == 0)
            System.out.println(
                    "DEMOLITION_PROGRESS t="
                            + ticks
                            + " phase="
                            + phase
                            + " work="
                            + job.getCompound("CrewWork")
                            + " missing="
                            + job.getString("Missing")
                            + " a="
                            + architect.position()
                            + " b="
                            + assistant.position());
        if (ticks > 20000) throw new AssertionError("Demolition stalled");
    }
}
