package org.Azkerash.riftfall.association;

import com.google.common.collect.ImmutableSet;

import net.minecraft.core.registries.Registries;
import net.minecraft.resources.*;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.ai.village.poi.PoiType;
import net.minecraft.world.entity.npc.VillagerProfession;
import net.minecraft.world.item.*;
import net.minecraft.world.level.block.*;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.neoforged.neoforge.registries.DeferredRegister;

import java.util.function.Supplier;

public final class GuardStations {
    static final DeferredRegister.Blocks BLOCKS = DeferredRegister.createBlocks("riftfall");
    static final DeferredRegister.Items ITEMS = DeferredRegister.createItems("riftfall");
    static final DeferredRegister<BlockEntityType<?>> ENTITIES =
            DeferredRegister.create(Registries.BLOCK_ENTITY_TYPE, "riftfall");
    static final DeferredRegister<PoiType> POIS =
            DeferredRegister.create(Registries.POINT_OF_INTEREST_TYPE, "riftfall");
    static final DeferredRegister<VillagerProfession> JOBS =
            DeferredRegister.create(Registries.VILLAGER_PROFESSION, "riftfall");
    public static final Supplier<GuardPostBlock> POST =
            BLOCKS.register(
                    "guard_post",
                    () ->
                            new GuardPostBlock(
                                    net.minecraft.world.level.block.state.BlockBehaviour.Properties
                                            .ofFullCopy(Blocks.BARREL)));
    public static final Supplier<BlockEntityType<GuardArmory>> ARMORY =
            ENTITIES.register(
                    "guard_post",
                    () -> BlockEntityType.Builder.of(GuardArmory::new, POST.get()).build(null));
    public static final ResourceKey<PoiType> SITE =
            ResourceKey.create(
                    Registries.POINT_OF_INTEREST_TYPE,
                    ResourceLocation.parse("riftfall:guard_post"));
    static final Supplier<PoiType> POI =
            POIS.register(
                    "guard_post",
                    () ->
                            new PoiType(
                                    ImmutableSet.copyOf(
                                            POST.get().getStateDefinition().getPossibleStates()),
                                    1,
                                    1));
    public static final Supplier<VillagerProfession> RECRUIT =
            JOBS.register(
                    "guard_recruit",
                    () ->
                            new VillagerProfession(
                                    "riftfall.guard_recruit",
                                    h -> h.is(SITE),
                                    h -> h.is(SITE),
                                    ImmutableSet.of(),
                                    ImmutableSet.of(),
                                    SoundEvents.VILLAGER_WORK_WEAPONSMITH));
    public static final Supplier<ShieldItem> KITE =
            ITEMS.register(
                    "guard_kite_shield",
                    () -> new ShieldItem(new Item.Properties().durability(672)));

    static {
        ITEMS.register(
                "guard_post",
                () ->
                        new BlockItem(POST.get(), new Item.Properties()) {
                            @Override
                            public void appendHoverText(
                                    ItemStack stack,
                                    Item.TooltipContext context,
                                    java.util.List<net.minecraft.network.chat.Component> lines,
                                    TooltipFlag flags) {
                                super.appendHoverText(stack, context, lines, flags);
                                lines.add(
                                        net.minecraft.network.chat.Component.translatable(
                                                "tooltip.riftfall.guard_post_place"));
                                lines.add(
                                        net.minecraft.network.chat.Component.translatable(
                                                "tooltip.riftfall.guard_post_kit"));
                            }
                        });
    }

    public static void register(net.neoforged.bus.api.IEventBus bus) {
        BLOCKS.register(bus);
        ITEMS.register(bus);
        ENTITIES.register(bus);
        POIS.register(bus);
        JOBS.register(bus);
    }

    private GuardStations() {}
}
