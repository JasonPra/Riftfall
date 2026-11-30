package org.Azkerash.riftfall.economy;

import net.minecraft.core.registries.Registries;
import net.minecraft.world.flag.FeatureFlags;
import net.minecraft.world.inventory.MenuType;
import net.neoforged.neoforge.registries.DeferredRegister;

public final class VillageEconomy {
    public static final DeferredRegister<MenuType<?>> MENUS =
            DeferredRegister.create(Registries.MENU, "riftfall");
    public static final java.util.function.Supplier<MenuType<CoinTradeMenu>> TRADE =
            MENUS.register(
                    "coin_trade",
                    () -> new MenuType<>(CoinTradeMenu::new, FeatureFlags.DEFAULT_FLAGS));
    public static final net.neoforged.neoforge.registries.DeferredRegister.Blocks BLOCKS =
            DeferredRegister.createBlocks("riftfall");
    public static final net.neoforged.neoforge.registries.DeferredRegister.Items ITEMS =
            DeferredRegister.createItems("riftfall");
    public static final java.util.function.Supplier<StockChestBlock> STOCK =
            BLOCKS.register(
                    "merchant_stock_chest",
                    () ->
                            new StockChestBlock(
                                    net.minecraft.world.level.block.state.BlockBehaviour.Properties
                                            .ofFullCopy(
                                                    net.minecraft.world.level.block.Blocks
                                                            .BARREL)));
    public static final DeferredRegister<net.minecraft.world.level.block.entity.BlockEntityType<?>>
            ENTITIES = DeferredRegister.create(Registries.BLOCK_ENTITY_TYPE, "riftfall");
    public static final java.util.function.Supplier<
                    net.minecraft.world.level.block.entity.BlockEntityType<StockChest>>
            STOCK_ENTITY =
                    ENTITIES.register(
                            "merchant_stock_chest",
                            () ->
                                    net.minecraft.world.level.block.entity.BlockEntityType.Builder
                                            .of(StockChest::new, STOCK.get())
                                            .build(null));

    static {
        ITEMS.registerSimpleBlockItem("merchant_stock_chest", STOCK);
    }

    public static void register(net.neoforged.bus.api.IEventBus bus) {
        BLOCKS.register(bus);
        ITEMS.register(bus);
        ENTITIES.register(bus);
        MENUS.register(bus);
    }

    private VillageEconomy() {}
}
