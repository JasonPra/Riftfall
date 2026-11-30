package org.Azkerash.riftfall.construction;

import com.google.common.collect.ImmutableSet;

import net.minecraft.core.registries.Registries;
import net.minecraft.resources.*;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.ai.village.poi.*;
import net.minecraft.world.entity.npc.VillagerProfession;
import net.minecraft.world.flag.FeatureFlags;
import net.minecraft.world.inventory.MenuType;
import net.minecraft.world.level.block.*;
import net.neoforged.neoforge.registries.DeferredRegister;

import java.util.function.Supplier;

public final class ConstructionContent {
    public static final DeferredRegister.Blocks BLOCKS = DeferredRegister.createBlocks("riftfall");
    public static final DeferredRegister.Items ITEMS = DeferredRegister.createItems("riftfall");
    public static final DeferredRegister<PoiType> POIS =
            DeferredRegister.create(Registries.POINT_OF_INTEREST_TYPE, "riftfall");
    public static final DeferredRegister<VillagerProfession> PROFESSIONS =
            DeferredRegister.create(Registries.VILLAGER_PROFESSION, "riftfall");
    public static final DeferredRegister<MenuType<?>> MENUS =
            DeferredRegister.create(Registries.MENU, "riftfall");
    // NPC-owned temporary access equipment: no item form and no loot table.
    public static final Supplier<Block> SCAFFOLD =
            BLOCKS.register(
                    "construction_scaffold",
                    () ->
                            new Block(
                                    net.minecraft.world.level.block.state.BlockBehaviour.Properties
                                            .ofFullCopy(Blocks.OAK_PLANKS)
                                            .noOcclusion()
                                            .noLootTable()
                                            .sound(SoundType.SCAFFOLDING)));
    public static final Supplier<Block> DEMOLITION_TNT =
            BLOCKS.register(
                    "demolition_tnt",
                    () ->
                            new Block(
                                    net.minecraft.world.level.block.state.BlockBehaviour.Properties
                                            .ofFullCopy(Blocks.TNT)));
    public static final Supplier<DraftingTable> TABLE =
            BLOCKS.register(
                    "drafting_table",
                    () ->
                            new DraftingTable(
                                    net.minecraft.world.level.block.state.BlockBehaviour.Properties
                                            .ofFullCopy(Blocks.CARTOGRAPHY_TABLE)));
    public static final ResourceKey<PoiType> SITE_KEY =
            ResourceKey.create(
                    Registries.POINT_OF_INTEREST_TYPE,
                    ResourceLocation.parse("riftfall:architect"));
    public static final Supplier<PoiType> SITE =
            POIS.register(
                    "architect",
                    () ->
                            new PoiType(
                                    ImmutableSet.copyOf(
                                            TABLE.get().getStateDefinition().getPossibleStates()),
                                    1,
                                    1));
    public static final Supplier<VillagerProfession> ARCHITECT =
            PROFESSIONS.register(
                    "architect",
                    () ->
                            new VillagerProfession(
                                    "riftfall.architect",
                                    h -> h.is(SITE_KEY),
                                    h -> h.is(SITE_KEY),
                                    ImmutableSet.of(),
                                    ImmutableSet.of(),
                                    SoundEvents.VILLAGER_WORK_CARTOGRAPHER));
    public static final Supplier<MenuType<ArchitectQuestMenu>> QUEST =
            MENUS.register(
                    "architect_quest",
                    () -> new MenuType<>(ArchitectQuestMenu::new, FeatureFlags.DEFAULT_FLAGS));
    public static final Supplier<RecommendationLetter> LETTER =
            ITEMS.register(
                    "recommendation_letter",
                    () ->
                            new RecommendationLetter(
                                    new net.minecraft.world.item.Item.Properties().stacksTo(1)));

    static {
        ITEMS.registerSimpleBlockItem("drafting_table", TABLE);
        ITEMS.registerSimpleBlockItem("demolition_tnt", DEMOLITION_TNT);
    }

    public static void register(net.neoforged.bus.api.IEventBus bus) {
        org.Azkerash.riftfall.quest.QuestProviders.register(
                ConstructionQuestProvider.ID, new ConstructionQuestProvider());
        BLOCKS.register(bus);
        ITEMS.register(bus);
        POIS.register(bus);
        PROFESSIONS.register(bus);
        MENUS.register(bus);
    }

    private ConstructionContent() {}
}
