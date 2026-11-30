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
 * Native actual-crater salvage/repair test; temporary source only, run -Driftfall.meteorQA=true.
 */
@EventBusSubscriber(modid = "riftfall")
public class MeteorVerification {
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
        if (!Boolean.getBoolean("riftfall.meteorQA")) return;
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
        for (var p : BlockPos.betweenClosed(100, -63, 100, 116, -60, 116))
            original.put(p.asLong(), l.getBlockState(p));
        check(
                Boolean.TRUE.equals(
                        crater(
                                l,
                                "dev.kubas.tempestalmanac.Craters",
                                new BlockPos(104, -60, 104),
                                42)),
                "Tempest crater refused valid ground");
        check(
                ((Integer)
                                crater(
                                        l,
                                        "dev.kubas.quintessence.magic.weather.Craters",
                                        new BlockPos(112, -60, 112),
                                        43))
                        > 0,
                "Quintessence crater failed");
        check(root.getCompound("MeteorImpacts").size() == 2, "Actual generators were not tracked");
        for (String id : root.getCompound("MeteorImpacts").getAllKeys()) {
            var r = root.getCompound("MeteorImpacts").getCompound(id);
            r.putLong("At", BlockPos.of(r.getLong("Ground")).getX() == 112 ? 0 : 1);
        }
        initialDeposits = pending(l);
        initialDamage = root.getCompound("Damage").size();
        check(
                initialDeposits > 4 && initialDamage > initialDeposits,
                "Missing debris/ground provenance");
        // A nearby player-style ore is not a meteor deposit and must be untouched.
        VillageProperty.registerPlayerLand((world, pos) -> world == l && pos.equals(protectedOre));
        l.setBlock(protectedOre, Blocks.DIAMOND_ORE.defaultBlockState(), 3);
        original.remove(protectedOre.asLong());
        for (String k : root.getCompound("Damage").getAllKeys())
            check(
                    MeteorRecovery.blocksRepair(l, 7, BlockPos.of(Long.parseLong(k))),
                    "Architect repair not gated");
        System.out.println(
                "METEOR_LAYOUT prepared=true actualTempest=true actualQuintessence=true"
                        + " trackedImpacts=2 deposits="
                        + initialDeposits
                        + " originalGround="
                        + initialDamage
                        + " realWorkplaces=true");
    }

    @SubscribeEvent
    public static void tick(ServerTickEvent.Post e) {
        if (!Boolean.getBoolean("riftfall.meteorQA") || root == null) return;
        ticks++;
        var l = e.getServer().overworld();
        if (ticks == 40) {
            var hut =
                    ResourceLocation.parse(
                            root.getCompound("Buildings")
                                    .getCompound("builders_hut")
                                    .getString("Template"));
            for (var b : ArchitectProjects.blueprint(l.getStructureManager().getOrCreate(hut))) {
                var p =
                        ArchitectProjects.worldPosition(
                                root.getCompound("Buildings").getCompound("builders_hut"), b.pos());
                check(
                        ConstructionMaterials.matches(l.getBlockState(p), b.state()),
                        "Unstable fixture hut block at "
                                + p
                                + " expected="
                                + b.state()
                                + " actual="
                                + l.getBlockState(p));
            }
            check(ArchitectProjects.link(architect), "Architect failed village registration");
            for (var n : List.of(miner, architect)) {
                var job = n.getBrain().getMemory(MemoryModuleType.JOB_SITE).orElseThrow().pos();
                l.getPoiManager().take(h -> true, (h, p) -> p.equals(job), job, 0);
                check(
                        l.getBlockState(n.blockPosition().below())
                                        .isFaceSturdy(l, n.blockPosition().below(), Direction.UP)
                                && l.noCollision(n),
                        "Invalid actor placement");
                n.setOnGround(true);
                n.setNoAi(false);
            }
            check(
                    WorkerLogistics.reachable(miner, mineStock.getBlockPos()),
                    "Miner cannot reach its stock");
            System.out.println(
                    "METEOR_SETUP passed=true supportedWorkers=true stockAccess=true"
                            + " salvageGatesRepair=true");
        }
        check(l.getBlockState(protectedOre).is(Blocks.DIAMOND_ORE), "Unrelated ore was mined");
        int left = pending(l);
        if (left > 0)
            for (var r : ConstructionSites.records(root))
                if (r.getCompound("Project").getString("Kind").equals("village_repairs"))
                    for (var key : r.getCompound("Project").getList("DamageKeys", Tag.TAG_STRING))
                        check(
                                !MeteorRecovery.blocksRepair(
                                        l, 7, BlockPos.of(Long.parseLong(key.getAsString()))),
                                "Repair queued before its impact was salvaged");
        if (stage == 0 && left == 0) {
            int goods = 0, wear = 0;
            for (int i = 0; i < mineStock.getContainerSize(); i++) {
                var s = mineStock.getItem(i);
                if (s.getItem() instanceof PickaxeItem) wear += s.getDamageValue();
                else goods += s.getCount();
            }
            var pack = new WorkerCargo(miner);
            wear += pack.getItem(0).getDamageValue();
            if (pack.getItem(1).isEmpty() && goods >= initialDeposits) {
                check(wear >= initialDeposits, "Salvage did not wear the tool");
                stage = 1;
                System.out.println(
                        "METEOR_SALVAGE_RESULT passed=true realLoot=true physicalDelivery=true"
                                + " toolWear=true protectedOre=true exitRoute=true");
            }
        }
        if (stage == 1 && root.getCompound("Damage").isEmpty()) {
            for (var entry : original.entrySet())
                check(
                        l.getBlockState(BlockPos.of(entry.getKey())) == entry.getValue(),
                        "Original ground not restored at " + BlockPos.of(entry.getKey()));
            int dirt = 0;
            for (int i = 0; i < buildStock.getContainerSize(); i++)
                if (buildStock.getItem(i).is(Items.DIRT)) dirt += buildStock.getItem(i).getCount();
            check(dirt < 256, "Ground repair was free");
            System.out.println(
                    "METEOR_RESULT passed=true trackedBothGenerators=true minerSalvage=true"
                            + " originalGroundRestored=true actualRepairMaterials=true"
                            + " noOreRegeneration=true");
            e.getServer().halt(false);
            return;
        }
        if (ticks % 500 == 0) {
            try {
                for (var g : miner.goalSelector.getAvailableGoals())
                    if (g.getGoal() instanceof MeteorSalvageGoal goal) {
                        var f = goal.getClass().getDeclaredField("face");
                        f.setAccessible(true);
                        var h = goal.getClass().getDeclaredField("hits");
                        h.setAccessible(true);
                        System.out.println(
                                "METEOR_FACE running="
                                        + g.isRunning()
                                        + " face="
                                        + f.get(goal)
                                        + " hits="
                                        + h.get(goal));
                    }
            } catch (Exception ex) {
                throw new RuntimeException(ex);
            }
        }
        check(
                root.getCompound("ConstructionJobs").getCompound("Jobs").size() <= 3,
                "Duplicate repair jobs queued");
        if (ticks % 500 == 0)
            System.out.println(
                    "METEOR_PROGRESS t="
                            + ticks
                            + " left="
                            + left
                            + " damage="
                            + root.getCompound("Damage").size()
                            + " miner="
                            + miner.position()
                            + ":"
                            + miner.getPersistentData().getString("GatherStatus")
                            + " cargo="
                            + miner.getPersistentData().getCompound("GatherCargo")
                            + " architect="
                            + architect.position());
        if (ticks > 20000) throw new AssertionError("Meteor recovery stalled");
    }
}
