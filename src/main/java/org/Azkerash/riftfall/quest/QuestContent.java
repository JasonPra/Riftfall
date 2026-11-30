package org.Azkerash.riftfall.quest;

import net.minecraft.core.registries.Registries;
import net.minecraft.world.flag.FeatureFlags;
import net.minecraft.world.inventory.MenuType;
import net.neoforged.neoforge.registries.DeferredRegister;

import java.util.function.Supplier;

public final class QuestContent {
    public static final DeferredRegister.Items ITEMS = DeferredRegister.createItems("riftfall");
    public static final DeferredRegister<MenuType<?>> MENUS =
            DeferredRegister.create(Registries.MENU, "riftfall");
    public static final Supplier<QuestLedger> LEDGER =
            ITEMS.register(
                    "material_ledger",
                    () ->
                            new QuestLedger(
                                    new net.minecraft.world.item.Item.Properties().stacksTo(1)));
    public static final Supplier<MenuType<QuestLedgerMenu>> LEDGER_MENU =
            MENUS.register(
                    "material_ledger",
                    () -> new MenuType<>(QuestLedgerMenu::new, FeatureFlags.DEFAULT_FLAGS));

    public static void register(net.neoforged.bus.api.IEventBus bus) {
        ITEMS.register(bus);
        MENUS.register(bus);
    }

    private QuestContent() {}
}
