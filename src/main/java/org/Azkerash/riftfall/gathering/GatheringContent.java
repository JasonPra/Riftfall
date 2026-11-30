package org.Azkerash.riftfall.gathering;

import com.google.common.collect.ImmutableSet;

import net.minecraft.core.registries.Registries;
import net.minecraft.resources.*;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.ai.village.poi.PoiType;
import net.minecraft.world.entity.npc.VillagerProfession;
import net.minecraft.world.item.*;
import net.minecraft.world.level.block.*;
import net.neoforged.neoforge.registries.DeferredRegister;

import java.util.function.Supplier;

public final class GatheringContent {
    static final DeferredRegister.Blocks BLOCKS = DeferredRegister.createBlocks("riftfall");
    static final DeferredRegister.Items ITEMS = DeferredRegister.createItems("riftfall");
    static final DeferredRegister<PoiType> POIS =
            DeferredRegister.create(Registries.POINT_OF_INTEREST_TYPE, "riftfall");
    static final DeferredRegister<VillagerProfession> JOBS =
            DeferredRegister.create(Registries.VILLAGER_PROFESSION, "riftfall");
    public static final Supplier<Block> FORESTER =
            BLOCKS.register(
                    "forester_workbench",
                    () ->
                            new WorkerWorkbench(
                                    net.minecraft.world.level.block.state.BlockBehaviour.Properties
                                            .ofFullCopy(Blocks.OAK_PLANKS)));
    public static final Supplier<Block> SURVEYOR =
            BLOCKS.register(
                    "forestry_surveyor",
                    () ->
                            new Block(
                                    net.minecraft.world.level.block.state.BlockBehaviour.Properties
                                            .ofFullCopy(Blocks.OAK_PLANKS)
                                            .noOcclusion()));
    public static final ResourceKey<PoiType> FOREST_SITE =
            ResourceKey.create(
                    Registries.POINT_OF_INTEREST_TYPE, ResourceLocation.parse("riftfall:forester"));
    static final Supplier<PoiType> FOREST_POI =
            POIS.register(
                    "forester",
                    () ->
                            new PoiType(
                                    ImmutableSet.copyOf(
                                            FORESTER.get()
                                                    .getStateDefinition()
                                                    .getPossibleStates()),
                                    1,
                                    1));
    public static final Supplier<VillagerProfession> FORESTER_JOB =
            JOBS.register(
                    "forester",
                    () ->
                            new VillagerProfession(
                                    "riftfall.forester",
                                    h -> h.is(FOREST_SITE),
                                    h -> h.is(FOREST_SITE),
                                    ImmutableSet.of(),
                                    ImmutableSet.of(),
                                    SoundEvents.VILLAGER_WORK_FLETCHER));

    public static final Supplier<Block> MINER =
            BLOCKS.register(
                    "miners_bench",
                    () ->
                            new WorkerWorkbench(
                                    net.minecraft.world.level.block.state.BlockBehaviour.Properties
                                            .ofFullCopy(Blocks.SMITHING_TABLE),
                                    "mining"));
    public static final ResourceKey<PoiType> MINE_SITE =
            ResourceKey.create(
                    Registries.POINT_OF_INTEREST_TYPE, ResourceLocation.parse("riftfall:miner"));
    static final Supplier<PoiType> MINE_POI =
            POIS.register(
                    "miner",
                    () ->
                            new PoiType(
                                    ImmutableSet.copyOf(
                                            MINER.get().getStateDefinition().getPossibleStates()),
                                    1,
                                    1));
    public static final Supplier<VillagerProfession> MINER_JOB =
            JOBS.register(
                    "miner",
                    () ->
                            new VillagerProfession(
                                    "riftfall.miner",
                                    h -> h.is(MINE_SITE),
                                    h -> h.is(MINE_SITE),
                                    ImmutableSet.of(),
                                    ImmutableSet.of(),
                                    SoundEvents.VILLAGER_WORK_TOOLSMITH));

    public static final Supplier<Block> COURIER =
            BLOCKS.register(
                    "courier_dispatch_desk",
                    () ->
                            new WorkerWorkbench(
                                    net.minecraft.world.level.block.state.BlockBehaviour.Properties
                                            .ofFullCopy(Blocks.CARTOGRAPHY_TABLE),
                                    "courier"));
    public static final ResourceKey<PoiType> COURIER_SITE =
            ResourceKey.create(
                    Registries.POINT_OF_INTEREST_TYPE, ResourceLocation.parse("riftfall:courier"));
    static final Supplier<PoiType> COURIER_POI =
            POIS.register(
                    "courier",
                    () ->
                            new PoiType(
                                    ImmutableSet.copyOf(
                                            COURIER.get().getStateDefinition().getPossibleStates()),
                                    1,
                                    1));
    public static final Supplier<VillagerProfession> COURIER_JOB =
            JOBS.register(
                    "courier",
                    () ->
                            new VillagerProfession(
                                    "riftfall.courier",
                                    h -> h.is(COURIER_SITE),
                                    h -> h.is(COURIER_SITE),
                                    ImmutableSet.of(),
                                    ImmutableSet.of(),
                                    SoundEvents.VILLAGER_WORK_CARTOGRAPHER));

    public static final Supplier<Block> SIEVE =
            BLOCKS.register(
                    "gravel_sieve",
                    () ->
                            new GravelSieveBlock(
                                    net.minecraft.world.level.block.state.BlockBehaviour.Properties
                                            .ofFullCopy(Blocks.OAK_PLANKS)
                                            .noOcclusion()));

    static {
        ITEMS.registerSimpleBlockItem("courier_dispatch_desk", COURIER);
        ITEMS.registerSimpleBlockItem("gravel_sieve", SIEVE);
        ITEMS.registerSimpleBlockItem("forester_workbench", FORESTER);
        ITEMS.registerSimpleBlockItem("miners_bench", MINER);
        ITEMS.registerSimpleBlockItem("forestry_surveyor", SURVEYOR);
    }

    public static void register(net.neoforged.bus.api.IEventBus bus) {
        WarehouseService.register();
        BLOCKS.register(bus);
        ITEMS.register(bus);
        POIS.register(bus);
        JOBS.register(bus);
        org.Azkerash.riftfall.quest.QuestProviders.register(
                WorkerRequests.ID, new WorkerRequests());
    }

    private GatheringContent() {}
}
