package org.Azkerash.riftfall.justice;

import net.minecraft.core.registries.Registries;
import net.minecraft.world.flag.FeatureFlags;
import net.minecraft.world.inventory.MenuType;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.neoforged.neoforge.registries.DeferredRegister;

import java.util.function.Supplier;

public final class JusticeContent {
    public static final DeferredRegister.Blocks BLOCKS = DeferredRegister.createBlocks("riftfall");
    public static final DeferredRegister<BlockEntityType<?>> ENTITIES =
            DeferredRegister.create(Registries.BLOCK_ENTITY_TYPE, "riftfall");
    public static final DeferredRegister<MenuType<?>> MENUS =
            DeferredRegister.create(Registries.MENU, "riftfall");
    public static final Supplier<EvidenceVaultBlock> VAULT =
            BLOCKS.register(
                    "jail_evidence_chest",
                    () ->
                            new EvidenceVaultBlock(
                                    net.minecraft.world.level.block.state.BlockBehaviour.Properties
                                            .ofFullCopy(
                                                    net.minecraft.world.level.block.Blocks.BARREL)
                                            .noOcclusion()
                                            .strength(-1, 3600000)));
    public static final Supplier<PrisonBunk> BUNK =
            BLOCKS.register(
                    "prison_bunk",
                    () ->
                            new PrisonBunk(
                                    net.minecraft.world.level.block.state.BlockBehaviour.Properties
                                            .ofFullCopy(
                                                    net.minecraft.world.level.block.Blocks.GRAY_BED)
                                            .strength(-1, 3600000)));
    public static final Supplier<BlockEntityType<EvidenceVault>> VAULT_ENTITY =
            ENTITIES.register(
                    "jail_evidence_chest",
                    () -> BlockEntityType.Builder.of(EvidenceVault::new, VAULT.get()).build(null));
    public static final Supplier<MenuType<SurrenderMenu>> SURRENDER =
            MENUS.register(
                    "surrender",
                    () -> new MenuType<>(SurrenderMenu::new, FeatureFlags.DEFAULT_FLAGS));
    public static final Supplier<MenuType<PrisonRestMenu>> REST =
            MENUS.register(
                    "prison_rest",
                    () -> new MenuType<>(PrisonRestMenu::new, FeatureFlags.DEFAULT_FLAGS));

    public static void register(net.neoforged.bus.api.IEventBus bus) {
        BLOCKS.register(bus);
        ENTITIES.register(bus);
        MENUS.register(bus);
    }

    private JusticeContent() {}
}
