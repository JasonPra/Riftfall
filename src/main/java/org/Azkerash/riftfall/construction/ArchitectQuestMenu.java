package org.Azkerash.riftfall.construction;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.npc.Villager;
import net.minecraft.world.entity.player.*;
import net.minecraft.world.inventory.*;
import net.minecraft.world.item.ItemStack;

import org.Azkerash.riftfall.association.AssociationReputation;

public final class ArchitectQuestMenu extends AbstractContainerMenu {
    public static final int MAX_ITEMS = 80, HEADER = 21;
    private final ContainerData values = new SimpleContainerData(HEADER + MAX_ITEMS * 6);
    private boolean viewRewards = true;
    private final Mob actor;
    private final net.minecraft.nbt.CompoundTag contract;
    private final Player customer;

    public ArchitectQuestMenu(int id, Inventory inventory) {
        this(id, inventory, null);
    }

    public ArchitectQuestMenu(int id, Inventory inventory, Mob actor) {
        super(ConstructionContent.QUEST.get(), id);
        this.actor = actor;
        contract =
                actor == null
                        ? new net.minecraft.nbt.CompoundTag()
                        : ArchitectProjects.record(actor);
        customer = inventory.player;
        addDataSlots(values);
    }

    public int value(int index) {
        return values.get(index);
    }

    public int stage() {
        return value(2);
    }

    public int count() {
        return Math.min(MAX_ITEMS, value(4));
    }

    public ItemStack item(int row) {
        return new ItemStack(
                net.minecraft.core.registries.BuiltInRegistries.ITEM.byId(value(HEADER + row * 6)));
    }

    public int category(int row) {
        return value(HEADER + row * 6 + 1);
    }

    public boolean foundation(int row) {
        return value(HEADER + row * 6 + 2) == 0;
    }

    public int orderIndex(int row) {
        return value(HEADER + row * 6 + 3);
    }

    public boolean owned(int row) {
        return value(HEADER + row * 6 + 4) == 1;
    }

    public boolean ready(int row) {
        return value(HEADER + row * 6 + 5) == 1;
    }

    public int needed(int row) {
        return value(HEADER + row * 6 + 1);
    }

    public int stored(int row) {
        return value(HEADER + row * 6 + 2);
    }

    @Override
    public boolean stillValid(Player player) {
        return actor == null
                || actor.isAlive()
                        && actor.level() == player.level()
                        && org.Azkerash.riftfall.construction.binding.BlueprintBinding
                                        .distanceSquared(actor, player)
                                < 64
                        && org.Azkerash.riftfall.construction.binding.BlueprintBinding.sight(
                                actor, player)
                        && ArchitectConstruction.isArchitect(actor);
    }

    @Override
    public ItemStack quickMoveStack(Player player, int slot) {
        return ItemStack.EMPTY;
    }

    private void broadcastContract() {
        if (actor != null && customer instanceof ServerPlayer player) {
            var r = ArchitectProjects.record(actor);
            var p = r.getCompound("Project");
            int stage =
                    !ArchitectProjects.pending(actor, player).isEmpty() && viewRewards
                            ? 3
                            : r.contains("Project")
                                    ? (p.getBoolean("Approved") ? 2 : r.contains("Quest") ? 1 : 0)
                                    : r.contains("NextKind") ? 5 : 4;
            values.set(0, ArchitectProjects.pending(actor, player).isEmpty() ? 0 : 1);
            values.set(1, p.getBoolean("Renovation") ? 1 : 0);
            values.set(2, stage);
            values.set(
                    3,
                    switch (p.getString("Kind")) {
                        case "association" -> 1;
                        case "jailhouse" -> 2;
                        case "village_repairs" -> 3;
                        case "foresters_hut" -> 4;
                        default -> 0;
                    });
            if (Demolition.active(p)) {
                values.set(3, 6);
                values.set(20, Demolition.teardown(p) ? 0 : 1);
            } else if (RelocationJobs.active(p)) {
                values.set(3, 5);
                values.set(
                        20,
                        switch (RelocationJobs.phase(p)) {
                            case "channel" -> 1;
                            case "transport" -> 2;
                            case "restore" -> 3;
                            default -> 0;
                        });
            } else values.set(20, 0);
            if (player.tickCount % 10 == 0 || values.get(4) == 0) {
                var bill =
                        r.contains("Project")
                                ? ArchitectProjects.bill(actor)
                                : new ArchitectProjects.Bill(java.util.List.of(), 0, false);
                var chest = ArchitectProjects.supplies(actor);
                var orders = MaterialOrders.visible(actor, player);
                values.set(4, Math.min(MAX_ITEMS, orders.size()));
                for (int i = 0; i < Math.min(MAX_ITEMS, orders.size()); i++) {
                    var order = MaterialOrders.order(actor, orders.get(i));
                    values.set(
                            HEADER + i * 6,
                            net.minecraft.core.registries.BuiltInRegistries.ITEM.getId(
                                    MaterialOrders.icon(order)));
                    values.set(
                            HEADER + i * 6 + 1,
                            MaterialOrders.Category.valueOf(order.getString("Category")).ordinal());
                    values.set(HEADER + i * 6 + 2, order.getInt("Phase"));
                    values.set(HEADER + i * 6 + 3, orders.get(i));
                    values.set(HEADER + i * 6 + 4, order.hasUUID("Claimant") ? 1 : 0);
                    values.set(
                            HEADER + i * 6 + 5,
                            MaterialOrders.completeInventory(order, player.getInventory()) ? 1 : 0);
                }
                values.set(7, Math.min(32767, ArchitectProjects.tools(chest)));
                values.set(8, Math.min(32767, bill.tools()));
                values.set(19, r.contains("Project") && ArchitectProjects.canBegin(actor) ? 1 : 0);
            }
            values.set(
                    5,
                    Demolition.active(p)
                            ? java.util.BitSet.valueOf(p.getLongArray("WorkDone")).cardinality()
                            : p.getInt("Cursor"));
            values.set(
                    6,
                    r.contains("Project")
                            ? ArchitectConstruction.blocks(ArchitectProjects.template(actor, p))
                                    .size()
                            : 0);
            if (RelocationJobs.active(p) && values.get(20) == 1) {
                values.set(5, p.getCompound("Relocation").getInt("Channel"));
                values.set(6, 60);
            } else if (RelocationJobs.active(p) && values.get(20) == 2) {
                var move = p.getCompound("Relocation");
                values.set(5, move.getInt("Progress"));
                values.set(
                        6,
                        move.getBoolean("Ritual")
                                ? 80
                                : Math.max(
                                        160,
                                        (int)
                                                Math.ceil(
                                                        Math.sqrt(
                                                                        BlockPos.of(
                                                                                        move
                                                                                                .getLong(
                                                                                                        "SourceAnchor"))
                                                                                .distSqr(
                                                                                        BlockPos.of(
                                                                                                move
                                                                                                        .getLong(
                                                                                                                "DestinationAnchor"))))
                                                                * 10)));
            }
            var reward = ArchitectProjects.reward(actor, player);
            values.set(9, (int) Math.min(32767, reward.coins()));
            values.set(10, reward.faction());
            values.set(11, reward.branch());
            values.set(12, (int) Math.min(32767, NpcAccounts.balance(actor)));
            values.set(13, Math.min(32767, AssociationReputation.main(player)));
            values.set(
                    14,
                    Math.min(
                            32767,
                            AssociationReputation.points(
                                    player, AssociationReputation.Branch.ARCHITECTS)));
            values.set(
                    15,
                    Math.min(
                            32767,
                            AssociationReputation.points(
                                    player, AssociationReputation.Branch.HUNTING)));
            values.set(
                    16,
                    Math.min(
                            32767,
                            AssociationReputation.points(
                                    player, AssociationReputation.Branch.APPRAISAL)));
            values.set(17, (int) Math.min(32767, NpcAccounts.reserve(actor)));
            values.set(18, p.getString("Missing").startsWith("empty") ? 1 : 0);
            values.set(19, ArchitectProjects.pending(actor, player).getBoolean("Partial") ? 1 : 0);
        }
    }

    @Override
    public void broadcastChanges() {
        if (actor != null)
            ConstructionSites.withRecord(
                    actor,
                    contract,
                    () -> {
                        broadcastContract();
                        return null;
                    });
        super.broadcastChanges();
    }

    @Override
    public boolean clickMenuButton(Player player, int button) {
        return actor != null
                && ConstructionSites.withRecord(
                        actor, contract, () -> clickContract(player, button));
    }

    private boolean clickContract(Player player, int button) {
        if (actor == null
                || !(player instanceof ServerPlayer server)
                || !stillValid(player)
                || !ArchitectProjects.link(actor)) {
            return false;
        }
        if (button == 7) {
            viewRewards = !viewRewards;
            broadcastChanges();
            return true;
        }
        if (button >= 100 && button < 300) {
            boolean result = MaterialOrders.click(actor, server, button - 100);
            broadcastChanges();
            return result;
        }
        boolean result =
                switch (button) {
                    case 0 -> ArchitectProjects.accept(actor, server);
                    case 1 -> ArchitectProjects.donate(actor, server);
                    case 2 -> ArchitectProjects.begin(actor, server);
                    case 3 -> ArchitectProjects.claim(actor, server, null);
                    case 5 ->
                            ArchitectProjects.claim(
                                    actor, server, AssociationReputation.Branch.HUNTING);
                    case 6 ->
                            ArchitectProjects.claim(
                                    actor, server, AssociationReputation.Branch.APPRAISAL);
                    default -> false;
                };
        broadcastChanges();
        return result;
    }

    @Override
    public void removed(Player player) {
        super.removed(player);
        if (actor instanceof Villager villager && villager.getTradingPlayer() == player) {
            villager.setTradingPlayer(null);
        }
    }
}
