package org.Azkerash.riftfall.quest;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.*;
import net.minecraft.world.inventory.*;
import net.minecraft.world.item.*;

public final class QuestLedgerMenu extends AbstractContainerMenu {
    public static final int ROWS = 80;
    private final ContainerData data = new SimpleContainerData(4 + ROWS * 5);
    private final CompoundTag locator;
    private final Player viewer;

    public QuestLedgerMenu(int id, Inventory inv) {
        this(id, inv, new CompoundTag());
    }

    public QuestLedgerMenu(int id, Inventory inv, CompoundTag locator) {
        super(QuestContent.LEDGER_MENU.get(), id);
        viewer = inv.player;
        this.locator = locator.copy();
        // Keep the visible hotbar/backpack synchronized with the inventory used by progress.
        // The ledger is a checklist, so these slots are neither drawn nor interactive.
        for (int i = 0; i < 36; i++) {
            addSlot(
                    new Slot(inv, i, -10000, -10000) {
                        @Override
                        public boolean isActive() {
                            return false;
                        }

                        @Override
                        public boolean mayPlace(ItemStack stack) {
                            return false;
                        }

                        @Override
                        public boolean mayPickup(Player player) {
                            return false;
                        }
                    });
        }
        addDataSlots(data);
    }

    public int value(int i) {
        return data.get(i);
    }

    public ItemStack item(int i) {
        return new ItemStack(
                net.minecraft.core.registries.BuiltInRegistries.ITEM.byId(value(4 + i * 5)));
    }

    public boolean isDurability(int row) {
        return value(7 + row * 5) == 1;
    }

    public boolean isEquipment(int row) {
        return value(7 + row * 5) == 3;
    }

    public boolean isTool(int row) {
        return value(7 + row * 5) == 2;
    }

    public int minimumToolDurability(int row) {
        return value(8 + row * 5);
    }

    @Override
    public void broadcastChanges() {
        if (viewer instanceof ServerPlayer player) {
            var task = QuestProviders.resolve(QuestActor.player(player), locator);
            data.set(0, task == null ? 0 : 1);
            if (task != null) {
                var needs = task.requirements();
                data.set(1, Math.min(ROWS, needs.size()));
                for (int i = 0; i < Math.min(ROWS, needs.size()); i++) {
                    var n = needs.get(i);
                    data.set(
                            4 + i * 5,
                            net.minecraft.core.registries.BuiltInRegistries.ITEM.getId(n.icon()));
                    data.set(
                            7 + i * 5,
                            n instanceof QuestRequirement.Durability
                                    ? 1
                                    : n instanceof QuestRequirement.Tool
                                            ? 2
                                            : n instanceof QuestRequirement.Equipment ? 3 : 0);
                    data.set(
                            8 + i * 5,
                            n instanceof QuestRequirement.Tool tool
                                    ? tool.minimumDurability()
                                    : n instanceof QuestRequirement.Equipment equipment
                                            ? equipment.minimumDurability()
                                            : 0);
                    data.set(5 + i * 5, Math.min(32767, n.required()));
                    data.set(
                            6 + i * 5,
                            Math.min(32767, n.current(player.getInventory(), task.progress())));
                }
                data.set(
                        2,
                        QuestRequirement.complete(needs, player.getInventory(), task.progress())
                                ? 1
                                : 0);
                data.set(3, task.canSubmit(QuestActor.player(player)) ? 1 : 0);
            }
        }
        super.broadcastChanges();
    }

    @Override
    public boolean clickMenuButton(Player player, int button) {
        if (!(player instanceof ServerPlayer server)) {
            return false;
        }
        var task = QuestProviders.resolve(QuestActor.player(server), locator);
        if (task == null) {
            if (button != 1) {
                return false;
            }
            discardLedger(server);
            server.closeContainer();
            return true;
        }
        boolean accepted =
                button == 1
                        ? task.release(QuestActor.player(server))
                        : button == 0
                                && task.canSubmit(QuestActor.player(server))
                                && task.submit(QuestActor.player(server));
        if (accepted) {
            if (button == 1) {
                discardLedger(server);
            }
            server.closeContainer();
        }
        return accepted;
    }

    private void discardLedger(ServerPlayer server) {
        for (int i = 0; i < server.getInventory().getContainerSize(); i++) {
            var stack = server.getInventory().getItem(i);
            if (stack.is(QuestContent.LEDGER.get())
                    && stack.getOrDefault(
                                    net.minecraft.core.component.DataComponents.CUSTOM_DATA,
                                    net.minecraft.world.item.component.CustomData.EMPTY)
                            .copyTag()
                            .equals(locator)) {
                stack.setCount(0);
            }
        }
        server.getInventory().setChanged();
    }

    @Override
    public boolean stillValid(Player player) {
        return true;
    }

    @Override
    public ItemStack quickMoveStack(Player player, int index) {
        return ItemStack.EMPTY;
    }
}
