package org.Azkerash.riftfall.gathering;

import net.minecraft.core.*;
import net.minecraft.nbt.*;
import net.minecraft.server.level.*;
import net.minecraft.world.entity.ai.memory.MemoryModuleType;
import net.minecraft.world.entity.npc.VillagerProfession;
import net.minecraft.world.item.*;
import net.minecraft.world.level.GameRules;
import net.minecraft.world.level.block.*;
import net.minecraft.world.level.block.entity.AbstractFurnaceBlockEntity;
import net.minecraft.world.level.levelgen.structure.templatesystem.*;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.server.ServerStartedEvent;
import net.neoforged.neoforge.event.tick.ServerTickEvent;

import org.Azkerash.riftfall.association.*;
import org.Azkerash.riftfall.compat.settlement.*;
import org.Azkerash.riftfall.construction.*;

import java.util.*;

/** Fresh-world native QA; temporarily compile, remove before release. */
@EventBusSubscriber(modid = "riftfall")
public class SmithingVerification {
    static VillageResident smith, tool, armor;
    static CompoundTag building;
    static int ticks, phase;
    static boolean smelted;
    static Smithing.House house;

    static void check(boolean value, String text) {
        if (!value) throw new AssertionError(text);
    }

    static VillageResident worker(ServerLevel l, int role) {
        var n = AssociationEntities.RESIDENT.get().create(l);
        var p =
                new VillagerProfession[] {
                            VillagerProfession.WEAPONSMITH,
                            VillagerProfession.TOOLSMITH,
                            VillagerProfession.ARMORER
                        }
                        [role];
        var job = ArchitectProjects.worldPosition(building, SmithingWorkshop.STATIONS.get(role));
        n.moveTo(88.5 + role * 3, -59, 90.5, 0, 0);
        n.setNoAi(true);
        n.setPersistenceRequired();
        n.setVillagerData(n.getVillagerData().setProfession(p));
        n.setVillagerXp(1);
        n.refreshBrain(l);
        n.getBrain().setMemory(MemoryModuleType.JOB_SITE, GlobalPos.of(l.dimension(), job));
        l.getPoiManager().take(p.heldJobSite(), (h, pos) -> pos.equals(job), job, 0);
        l.addFreshEntity(n);
        return n;
    }

    @SubscribeEvent
    public static void setup(ServerStartedEvent event) {
        if (!Boolean.getBoolean("riftfall.smithQA")) return;
        var l = event.getServer().overworld();
        event.getServer().tickRateManager().setTickRate(100);
        l.setDayTime(6000);
        l.getGameRules().getRule(GameRules.RULE_DAYLIGHT).set(false, event.getServer());
        l.getGameRules().getRule(GameRules.RULE_DOMOBSPAWNING).set(false, event.getServer());
        for (int x = 4; x <= 7; x++) for (int z = 4; z <= 7; z++) l.setChunkForced(x, z, true);
        if (Boolean.getBoolean("riftfall.smithResumeQA")) return;
        VillageSurface.authorized(
                () -> {
                    for (int x = 70; x <= 115; x++)
                        for (int z = 70; z <= 115; z++) {
                            for (int y = -63; y <= -60; y++)
                                l.setBlock(
                                        new BlockPos(x, y, z), Blocks.DIRT.defaultBlockState(), 2);
                            for (int y = -59; y <= -45; y++)
                                l.setBlock(
                                        new BlockPos(x, y, z), Blocks.AIR.defaultBlockState(), 2);
                        }
                    var id = CivicPlots.Kind.SMITHY.id("plains");
                    var t = l.getStructureManager().getOrCreate(id);
                    check(
                            t.getSize().equals(new Vec3i(21, 11, 25)),
                            "Bad workshop bounds " + t.getSize());
                    var origin = new BlockPos(80, -60, 80);
                    t.placeInWorld(
                            l,
                            origin,
                            origin,
                            new StructurePlaceSettings().setIgnoreEntities(true),
                            l.random,
                            3);
                    building = new CompoundTag();
                    building.putString("Template", id.toString());
                    building.putString("Kind", "smithing_workshop");
                    building.putString("Rotation", Rotation.NONE.name());
                    building.putLong("Origin", origin.asLong());
                    building.putIntArray("Bounds", new int[] {80, -60, 80, 100, -50, 104});
                    var root = VillageConstructionData.get(l).village(818);
                    root.getCompound("Buildings").put("smithing_workshop", building);
                    if (!root.contains("Buildings")) {
                        var bs = new CompoundTag();
                        bs.put("smithing_workshop", building);
                        root.put("Buildings", bs);
                    }
                    root.putLong("Reserve", 1000);
                    root.putBoolean("ReserveInitialized", true);
                    return true;
                });
        check(ProductionWorkplaces.intact(l, building), "Incomplete native template");
        var partial =
                new net.minecraft.world.SimpleContainer(
                        new ItemStack(Items.COBBLESTONE, 3),
                        new ItemStack(Items.STICK),
                        new ItemStack(Items.BIRCH_PLANKS, 2));
        var prerequisite = Smithing.recipe(l, partial, Items.STONE_PICKAXE, new HashSet<>(), 0);
        check(
                prerequisite != null
                        && prerequisite
                                .recipe()
                                .value()
                                .getResultItem(l.registryAccess())
                                .is(Items.STICK),
                "Partial stick stock prevented prerequisite crafting");
        check(
                partial.getItem(1).getCount() == 1 && partial.getItem(2).getCount() == 2,
                "Prerequisite planning consumed real ingredients");
        smith = worker(l, 0);
        tool = worker(l, 1);
        armor = worker(l, 2);
        house = Smithing.workplace(tool);
        check(
                house != null
                        && Smithing.workplace(smith) != null
                        && Smithing.workplace(armor) != null,
                "Missing profession workrooms");
        check(
                house.room().bins().size() == 8 && house.room().view().getContainerSize() == 432,
                "Storage room size");
        for (var n : List.of(smith, tool, armor))
            check(Smithing.workplace(n).sales().isEmpty(), "Fabricated opening stock");
        check(
                Smithing.workplace(smith).sales() != house.sales()
                        && Smithing.workplace(armor).sales() != house.sales(),
                "Shared private sales");
        var intake = house.room().bins().getFirst();
        intake.setItem(0, new ItemStack(Items.COBBLESTONE, 64));
        intake.setItem(1, new ItemStack(Items.BIRCH_LOG, 32));
        intake.setItem(2, new ItemStack(Items.FLINT, 5));
        check(
                !Smithing.request(tool, Items.NETHERITE_PICKAXE, 1),
                "Unsupported smithing-table upgrade queued");
        System.out.println(
                "SMITH_SETUP passed=true intact=true sharedSlots=432 privateSales=3"
                        + " openingStock=0");
    }

    static boolean toolsReady() {
        for (var item : Smithing.defaults(1))
            if (Smithing.standard(item) && Smithing.stockFamily(house.sales(), item) < 5)
                return false;
        return true;
    }

    static VillageResident courier;
    static int resumeTicks, idle;

    static void resume(ServerTickEvent.Post event) {
        resumeTicks++;
        var l = event.getServer().overworld();
        if (house == null) {
            if (resumeTicks < 100) return;
            for (var entity : l.getAllEntities())
                if (entity instanceof VillageResident n) {
                    if (Smithing.role(n) == 0) smith = n;
                    if (Smithing.role(n) == 1) tool = n;
                    if (Smithing.role(n) == 2) armor = n;
                }
            if (smith == null || tool == null || armor == null) {
                check(resumeTicks < 1000, "Saved smiths not loaded");
                return;
            }
            house = Smithing.workplace(tool);
            check(house != null, "Saved shared workshop unavailable");
            check(
                    house.room().count(Items.IRON_INGOT) == 5,
                    "Smelting/crafting iron conservation mismatch "
                            + house.room().count(Items.IRON_INGOT));
            courier = AssociationEntities.RESIDENT.get().create(l);
            courier.getPersistentData().putLong("WorkerVillage", 818);
            check(
                    !HaulReservations.reserve(
                            courier,
                            house.room().bins().getFirst(),
                            List.of(
                                    new org.Azkerash.riftfall.quest.QuestRequirement.ItemsOf(
                                            Items.IRON_INGOT, 3))),
                    "Courier could reserve protected workshop iron");
            check(Smithing.request(tool, Items.IRON_PICKAXE, 1), "Exact iron request failed");
            check(Smithing.request(tool, Items.WOODEN_AXE, 1), "Exact wood request failed");
            phase = 4;
            System.out.println(
                    "SMITH_RESUME savedWorkshop=true ironConserved=5 exactRequests=true"
                            + " protectedWorkshopIron=true");
        }
        if (phase == 4 && resumeTicks >= 600) {
            check(
                    Smithing.count(
                                    HaulReservations.available(
                                            courier, house.room().bins().getFirst()),
                                    Items.IRON_INGOT)
                            == 0,
                    "Courier can export protected iron");
            phase = 5;
        }
        if (phase == 5
                && Smithing.count(house.sales(), Items.IRON_PICKAXE) == 1
                && Smithing.count(house.sales(), Items.WOODEN_AXE) == 1) {
            idle++;
            if (idle >= 1000) {
                check(house.room().count(Items.IRON_INGOT) == 2, "Exact tool consumed wrong iron");
                check(
                        !tool.getPersistentData()
                                .getCompound("SmithRestock")
                                .contains("minecraft:wooden_axe"),
                        "Exact wood request never cleared");
                System.out.println(
                        "SMITH_RESUME_RESULT passed=true restart=true exactMaterials=true"
                                + " reservations=true noOverproduction=true ironConserved=2");
                event.getServer().halt(false);
            }
        }
        if (resumeTicks > 10000)
            throw new AssertionError(
                    "Exact request/protected stock stalled " + tool.getPersistentData());
    }

    @SubscribeEvent
    public static void tick(ServerTickEvent.Post event) {
        if (!Boolean.getBoolean("riftfall.smithQA")) return;
        if (Boolean.getBoolean("riftfall.smithResumeQA")) {
            resume(event);
            return;
        }
        if (house == null) return;
        ticks++;
        var l = event.getServer().overworld();
        if (ticks == 40) {
            check(ProductionWorkplaces.intact(l, building), "Template broke after neighbor ticks");
            tool.setOnGround(true);
            for (var bin : house.room().bins())
                check(
                        tool.getNavigation().createPath(bin.getBlockPos().south(), 0) != null,
                        "No stock route " + bin.getBlockPos());
            check(
                    l.noCollision(tool)
                            && l.getBlockState(tool.blockPosition().below())
                                    .isFaceSturdy(l, tool.blockPosition().below(), Direction.UP),
                    "Invalid spawn");
            tool.setNoAi(false);
            System.out.println("SMITH_ROUTES passed=true bins=8 supportedSpawn=true");
        }
        var furnace =
                (AbstractFurnaceBlockEntity)
                        l.getBlockEntity(
                                ArchitectProjects.worldPosition(
                                        building, SmithingWorkshop.SMELTER));
        if (furnace.getItem(2).is(Items.IRON_INGOT)) smelted = true;
        for (var item : Smithing.defaults(1))
            if (Smithing.standard(item))
                check(Smithing.stockFamily(house.sales(), item) <= 5, "Overproduced " + item);
        if (phase == 0 && Smithing.stockFamily(house.sales(), Items.IRON_PICKAXE) == 5) {
            check(
                    Smithing.count(house.sales(), Items.STONE_PICKAXE) == 5,
                    "No stone bootstrap tools");
            var intake = house.room().bins().getFirst();
            intake.setItem(10, new ItemStack(Items.IRON_INGOT, 64));
            intake.setItem(11, new ItemStack(Items.RAW_IRON, 8));
            intake.setItem(12, new ItemStack(Items.COAL, 4));
            smith.setNoAi(false);
            armor.setNoAi(false);
            phase = 1;
            System.out.println("SMITH_BOOTSTRAP passed=true stonePicks=5 birchRecipe=true");
        }
        if (phase == 1 && toolsReady() && smelted) {
            check(Smithing.workplace(smith).sales().isEmpty(), "Speculative weapons");
            check(Smithing.workplace(armor).sales().isEmpty(), "Speculative armor");
            check(Smithing.request(smith, Items.IRON_SWORD, 1), "Sword demand rejected");
            check(Smithing.request(armor, Items.IRON_HELMET, 1), "Armor demand rejected");
            house.room().bins().getFirst().setItem(13, new ItemStack(Items.DIAMOND, 3));
            check(
                    Smithing.count(house.sales(), Items.DIAMOND_PICKAXE) == 0,
                    "Unrequested diamond use");
            check(Smithing.request(tool, Items.DIAMOND_PICKAXE, 1), "Diamond demand rejected");
            phase = 2;
            System.out.println(
                    "SMITH_STOCK passed=true fiveEach=true shears=true buckets=true smelted=true"
                            + " noSpeculation=true");
        }
        if (phase == 2
                && Smithing.count(Smithing.workplace(smith).sales(), Items.IRON_SWORD) == 1
                && Smithing.count(Smithing.workplace(armor).sales(), Items.IRON_HELMET) == 1
                && Smithing.count(house.sales(), Items.DIAMOND_PICKAXE) == 1) {
            phase = 3;
            ticks = -500;
        }
        if (phase == 3 && ticks == 0) {
            check(
                    Smithing.count(Smithing.workplace(smith).sales(), Items.IRON_SWORD) == 1,
                    "Excess weapon production");
            check(
                    Smithing.count(Smithing.workplace(armor).sales(), Items.IRON_HELMET) == 1,
                    "Excess armor production");
            check(house.room().count(Items.DIAMOND) == 0, "Diamond recipe consumption mismatch");
            System.out.println(
                    "SMITH_RESULT passed=true realFurnace=true threeProfessions=true caps=true"
                            + " demandOnly=true highTierRequest=true");
            event.getServer().halt(false);
            return;
        }
        if (ticks % 1000 == 0)
            for (var n : List.of(smith, tool, armor))
                System.out.println(
                        "SMITH_PROGRESS t="
                                + ticks
                                + " phase="
                                + phase
                                + " role="
                                + Smithing.role(n)
                                + " pos="
                                + n.position()
                                + " status="
                                + n.getPersistentData().getString("GatherStatus")
                                + " workplace="
                                + (Smithing.workplace(n) != null)
                                + " cargo="
                                + new WorkerCargo(n));
        if (ticks > 35000) throw new AssertionError("Smithing stalled phase=" + phase);
    }
}
