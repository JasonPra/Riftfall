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
                            new ForesterWorkbench(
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

    static {
        ITEMS.registerSimpleBlockItem("forester_workbench", FORESTER);
        ITEMS.registerSimpleBlockItem("forestry_surveyor", SURVEYOR);
    }

    public static void register(net.neoforged.bus.api.IEventBus bus) {
        BLOCKS.register(bus);
        ITEMS.register(bus);
        POIS.register(bus);
        JOBS.register(bus);
        org.Azkerash.riftfall.quest.QuestProviders.register(
                WorkerRequests.ID, new WorkerRequests());
    }

    private GatheringContent() {}
}
