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

    static {
        ITEMS.registerSimpleBlockItem(NOTICEBOARD);
    }

    private AssociationBlocks() {}
}
