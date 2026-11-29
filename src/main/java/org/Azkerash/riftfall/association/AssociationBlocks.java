package org.Azkerash.riftfall.association;

import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.neoforged.neoforge.registries.*;

public final class AssociationBlocks {
    public static final DeferredRegister.Blocks BLOCKS = DeferredRegister.createBlocks("riftfall");
    public static final DeferredRegister.Items ITEMS = DeferredRegister.createItems("riftfall");
    public static final DeferredBlock<AssociationNoticeboard> NOTICEBOARD =
            BLOCKS.register(
                    "association_noticeboard",
                    () ->
                            new AssociationNoticeboard(
                                    BlockBehaviour.Properties.of()
                                            .strength(1.5f)
                                            .sound(SoundType.WOOD)
                                            .noOcclusion()));

    public static final DeferredBlock<net.minecraft.world.level.block.Block> LIME_PLASTER =
            BLOCKS.register(
                    "lime_plaster",
                    () ->
                            new net.minecraft.world.level.block.Block(
                                    BlockBehaviour.Properties.of()
                                            .mapColor(
                                                    net.minecraft.world.level.material.MapColor
                                                            .TERRACOTTA_WHITE)
                                            .strength(1.5f)
                                            .sound(SoundType.STONE)));

    static {
        ITEMS.registerSimpleBlockItem(NOTICEBOARD);
        ITEMS.registerSimpleBlockItem(LIME_PLASTER);
    }

    private AssociationBlocks() {}
}
