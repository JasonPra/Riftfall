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
 * Native actual-crater salvage/repair test; temporary source only, run -Driftfall.surfaceQA=true.
 */
@EventBusSubscriber(modid = "riftfall")
public class SurfaceVerification {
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
        if (!Boolean.getBoolean("riftfall.surfaceQA")) return;
        var l = e.getServer().overworld();
        if (Boolean.getBoolean("riftfall.surfaceReload")) {
            var treasury = VillageConstructionData.get(l).village(999);
            var payer =
                    net.neoforged.neoforge.common.util.FakePlayerFactory.get(
                            l,
                            new com.mojang.authlib.GameProfile(UUID.randomUUID(), "FirstFineQA"));
            payer.setGameMode(net.minecraft.world.level.GameType.SURVIVAL);
            dev.kubas.playersystem.quest.QuestApi.addCurrency(payer, 1);
            PublicWorksFines.issue(payer, 999);
            check(
                    treasury.getBoolean("ReserveInitialized")
                            && treasury.getLong("Reserve") == 2501,
                    "First fine was lost when initializing treasury");

            var c = l.getChunkAt(new BlockPos(104, -59, 104));
            check(c.hasData(VillageSurface.SURFACE.get()), "Chunk blueprint not persisted");
            var data = c.getData(VillageSurface.SURFACE.get());
            check(
                    data.getCompound("Stations")
                            .contains(Long.toString(new BlockPos(104, -59, 104).asLong())),
                    "Station exemption not persisted");
            check(
                    data.getCompound("Cells")
                            .getCompound(Long.toString(new BlockPos(106, -60, 103).asLong()))
                            .getString("Name")
                            .equals("minecraft:dirt_path"),
                    "NPC terrain target not persisted");
            System.out.println(
                    "SURFACE_RELOAD passed=true chunkAttachment=true stationExemption=true"
                            + " npcTarget=true");
            e.getServer().halt(false);
            return;
        }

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
        buildStock.setItem(5, new ItemStack(Items.SPRUCE_PLANKS, 64));
        buildStock.setItem(6, new ItemStack(Items.SPRUCE_LOG, 64));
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

        org.Azkerash.riftfall
                .territory
                .SettlementRegions
                .get(l)
                .put(
                        "village:7",
                        org.Azkerash.riftfall.territory.RegionShape.rectangle(80, 80, 145, 130));
        VillageSurface.authorized(
                () -> {
                    l.setBlock(
                            new BlockPos(102, -60, 102), Blocks.DIRT_PATH.defaultBlockState(), 2);
                    return null;
                });
        for (int x = 5; x <= 9; x++)
            for (int z = 5; z <= 8; z++) VillageSurface.snapshot(l, l.getChunk(x, z), 7);
        check(
                VillageSurface.workstation(l, ConstructionContent.TABLE.get().defaultBlockState()),
                "Drafting table not exempt");
        check(
                VillageSurface.workstation(l, Blocks.COMPOSTER.defaultBlockState())
                        && VillageSurface.workstation(l, Blocks.STONECUTTER.defaultBlockState()),
                "Vanilla workstations not exempt");
        check(
                !VillageSurface.workstation(l, Blocks.BELL.defaultBlockState())
                        && !VillageSurface.workstation(l, Blocks.WHITE_BED.defaultBlockState()),
                "Meeting/sleeping POI wrongly exempt");
        var p =
                net.neoforged.neoforge.common.util.FakePlayerFactory.get(
                        l, new com.mojang.authlib.GameProfile(UUID.randomUUID(), "SurfaceQA"));
        player = p;
        p.setGameMode(net.minecraft.world.level.GameType.SURVIVAL);
        dev.kubas.playersystem.quest.QuestApi.addCurrency(p, 10);
        VillageProperty.registerPlayerLand(
                (world, pos) -> world == l && pos.getX() == 115 && pos.getZ() == 115);
        var station = new BlockPos(104, -59, 104);
        place(l, p, station, ConstructionContent.TABLE.get().defaultBlockState());
        check(dev.kubas.playersystem.quest.QuestApi.currency(p) == 10, "Workstation was fined");
        check(
                !root.getCompound("Damage").contains(Long.toString(station.asLong())),
                "Workstation removal queued");
        place(l, p, new BlockPos(103, -59, 103), Blocks.DIAMOND_BLOCK.defaultBlockState());
        check(dev.kubas.playersystem.quest.QuestApi.currency(p) == 9, "Missing one-coin fine");
        place(l, p, new BlockPos(115, -59, 115), Blocks.GOLD_BLOCK.defaultBlockState());
        check(dev.kubas.playersystem.quest.QuestApi.currency(p) == 9, "Player plot was fined");
        dev.kubas.playersystem.quest.QuestApi.spendCurrency(p, 9);
        place(l, p, new BlockPos(103, -59, 104), Blocks.IRON_BLOCK.defaultBlockState());
        check(
                !p.getPersistentData().getCompound("VillagePlacementFines").isEmpty(),
                "Unpaid fine lost");
        dev.kubas.playersystem.quest.QuestApi.addCurrency(p, 9);
        p.tickCount = 100;
        PublicWorksFines.tick(new net.neoforged.neoforge.event.tick.PlayerTickEvent.Post(p));
        check(
                dev.kubas.playersystem.quest.QuestApi.currency(p) == 8
                        && p.getPersistentData().getCompound("VillagePlacementFines").isEmpty(),
                "Unpaid fine not settled exactly once");
        var removable = new BlockPos(105, -59, 104);
        place(l, p, removable, Blocks.COMPOSTER.defaultBlockState());
        l.removeBlock(removable, false);
        check(
                !root.getCompound("Damage").contains(Long.toString(removable.asLong())),
                "Removed recruitment station resurrected");
        // Authorized NPC grading becomes the new target immediately.
        VillageSurface.npcTick(
                architect,
                () ->
                        l.setBlock(
                                new BlockPos(106, -60, 103),
                                Blocks.DIRT_PATH.defaultBlockState(),
                                2));
        check(
                !root.getCompound("Damage")
                        .contains(Long.toString(new BlockPos(106, -60, 103).asLong())),
                "NPC road grading marked as damage");
        for (int y = -62; y <= -60; y++) l.removeBlock(new BlockPos(108, y, 108), false);
        l.removeBlock(new BlockPos(102, -60, 102), false);
        var wall = bo.offset(1, 2, 6);
        check(!l.getBlockState(wall).isAir(), "Selected wall fixture is empty");
        wallState = l.getBlockState(wall);
        buildStock.setItem(7, new ItemStack(wallState.getBlock().asItem(), 8));
        wallPos = wall;
        l.removeBlock(wall, false);
        // An Enderman-style removal and ordinary crater damage must both have real restore targets.
        check(
                root.getCompound("Damage").contains(Long.toString(wall.asLong())),
                "Structure removal was not tracked");
        check(root.getCompound("Damage").size() >= 6, "Ground/path/placement changes missing");
        System.out.println(
                "SURFACE_LAYOUT prepared=true nativeVillage=true realWorkshop=true"
                        + " actualMaterials=true stockAccess=true workstationsExempt=true"
                        + " ownedLandExempt=true oneCoinFine=true npcGradingAccepted=true");
    }

    static ServerPlayer player;
    static BlockPos wallPos;
    static net.minecraft.world.level.block.state.BlockState wallState;

    static void place(
            ServerLevel l,
            ServerPlayer p,
            BlockPos pos,
            net.minecraft.world.level.block.state.BlockState state) {
        var snap = net.neoforged.neoforge.common.util.BlockSnapshot.create(l.dimension(), l, pos);
        l.setBlock(pos, state, 2);
        net.neoforged.neoforge.common.NeoForge.EVENT_BUS.post(
                new net.neoforged.neoforge.event.level.BlockEvent.EntityPlaceEvent(
                        snap, l.getBlockState(pos.below()), p));
    }

    @SubscribeEvent
    public static void tick(ServerTickEvent.Post e) {
        if (!Boolean.getBoolean("riftfall.surfaceQA") || root == null) return;
        ticks++;
        var l = e.getServer().overworld();
        if (ticks == 40) {
            check(ArchitectProjects.link(architect), "Architect village link invalid");
            check(
                    l.noCollision(architect)
                            && l.getBlockState(architect.blockPosition().below())
                                    .isFaceSturdy(
                                            l, architect.blockPosition().below(), Direction.UP),
                    "Invalid supported architect start");
            architect.setOnGround(true);
            architect.setNoAi(false);
            System.out.println("SURFACE_SETUP passed=true");
        }
        if (ticks > 40) {
            check(
                    l.getBlockState(new BlockPos(104, -59, 104))
                            .is(ConstructionContent.TABLE.get()),
                    "Exempt workstation demolished");
            check(
                    l.getBlockState(new BlockPos(115, -59, 115)).is(Blocks.GOLD_BLOCK),
                    "Owned-land placement removed");
            check(
                    l.getBlockState(new BlockPos(106, -60, 103)).is(Blocks.DIRT_PATH),
                    "Authorized NPC grading reverted");
        }
        if (ticks > 40 && root.getCompound("Damage").isEmpty()) {
            check(
                    l.getBlockState(new BlockPos(103, -59, 103)).isAir(),
                    "Unauthorized placement not removed");
            check(
                    l.getBlockState(new BlockPos(102, -60, 102)).is(Blocks.DIRT_PATH),
                    "Road not restored");
            for (int y = -62; y <= -60; y++)
                check(
                        l.getBlockState(new BlockPos(108, y, 108))
                                .is(y == -60 ? Blocks.GRASS_BLOCK : Blocks.DIRT),
                        "Hole not filled");
            check(l.getBlockState(wallPos) == wallState, "Wall not restored");
            check(
                    dev.kubas.playersystem.quest.QuestApi.currency(player) == 8
                            && root.getLong("Reserve")
                                            + NpcAccounts.balance(architect)
                                            + NpcAccounts.balance(miner)
                                    == 1002,
                    "Fine was not conserved");
            int dirt = 0;
            for (int i = 0; i < buildStock.getContainerSize(); i++)
                if (buildStock.getItem(i).is(Items.DIRT)) dirt += buildStock.getItem(i).getCount();
            check(dirt < 256, "Free terrain repairs");
            System.out.println(
                    "SURFACE_RESULT passed=true blockRemoval=true groundAndPathRepair=true"
                            + " structureRepair=true actualMaterials=true"
                            + " exemptions=true finiteFine=true");
            e.getServer().halt(false);
            return;
        }
        if (ticks % 500 == 0)
            System.out.println(
                    "SURFACE_PROGRESS ticks="
                            + ticks
                            + " damage="
                            + root.getCompound("Damage").size()
                            + " architect="
                            + architect.position());
        if (ticks > 12000) throw new AssertionError("Surface repair stalled");
    }
}
