package org.Azkerash.riftfall.construction;

import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.*;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.*;
import net.minecraft.world.Container;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.*;
import net.minecraft.world.level.block.*;

import org.Azkerash.riftfall.quest.*;

import java.util.*;

/** Exclusive, persisted orders shared by player and future NPC suppliers. No partial hand-in. */
public final class MaterialOrders {
    public enum Category {
        WOOD,
        MASONRY,
        METAL,
        FURNISHINGS,
        TOOLS
    }

    public static Category category(Item item) {
        var stack = new ItemStack(item);
        String id = BuiltInRegistries.ITEM.getKey(item).getPath();
        if (stack.is(ItemTags.LOGS)
                || stack.is(ItemTags.PLANKS)
                || id.matches(
                        ".*(wood|plank|log|spruce|oak|birch|acacia|mangrove|cherry|bamboo|crimson|warped|sign|barrel|chest|bookshelf|lectern|crafting_table|cartography_table|drafting_table).*")) {
            return Category.WOOD;
        }
        if (id.matches(".*(iron|copper|gold|chain|anvil|lantern).*")) {
            return Category.METAL;
        }
        if (id.matches(
                ".*(stone|brick|glass|clay|quartz|basalt|obsidian|prismarine|purpur|amethyst|concrete|sand|dirt|grass|path|gravel|plaster|calcite|deepslate|granite|andesite|diorite|terracotta).*")) {
            return Category.MASONRY;
        }
        return Category.FURNISHINGS;
    }

    static ListTag needs(Map<Item, Integer> counts) {
        var list = new ListTag();
        for (var e : counts.entrySet()) {
            var n = new CompoundTag();
            n.putString("Item", BuiltInRegistries.ITEM.getKey(e.getKey()).toString());
            n.putInt("Count", e.getValue());
            list.add(n);
        }
        return list;
    }

    public static List<ArchitectProjects.Need> needs(CompoundTag order) {
        var result = new ArrayList<ArchitectProjects.Need>();
        for (var tag : order.getList("Needs", Tag.TAG_COMPOUND)) {
            var n = (CompoundTag) tag;
            var item =
                    BuiltInRegistries.ITEM.get(
                            net.minecraft.resources.ResourceLocation.parse(n.getString("Item")));
            result.add(new ArchitectProjects.Need(item, n.getInt("Count")));
        }
        return result;
    }

    public static void ensure(Mob npc) {
        var r = ArchitectProjects.record(npc);
        if (!r.contains("Project")) {
            return;
        }
        var p = r.getCompound("Project");
        if (p.contains("Orders")) {
            WorkstationMoves.plan(npc, p);
            ensureToolOrder(npc, p);
            if (!p.getBoolean("Approved")
                    && (r.contains("Quest") || p.getString("Kind").equals("village_repairs"))
                    && ArchitectProjects.canBegin(npc)) {
                p.putBoolean("Approved", true);
                ArchitectProjects.dirty(npc);
            }
            return;
        }
        if (!p.contains("Id")) p.putString("Id", UUID.randomUUID().toString());
        WorkstationMoves.plan(npc, p);
        var grouped = new TreeMap<Integer, LinkedHashMap<Item, Integer>>();
        var t = ArchitectProjects.template(npc, p);
        for (var e : ArchitectConstruction.blocks(t)) {
            var pos = ArchitectProjects.position(p, e.pos());
            var state = e.state();
            if (!npc.level().hasChunkAt(pos)) {
                return;
            }
            if ((!p.getBoolean("Renovation") && state.isAir())
                    || ArchitectProjects.matches(npc, p, e, pos)) {
                continue;
            }
            var material = ConstructionMaterials.material(state);
            int phase = e.pos().getY() == 0 ? 0 : 1;
            if (!material.isEmpty() && !WorkstationMoves.credit(p, pos)) {
                grouped.computeIfAbsent(
                                phase * 10 + category(material.getItem()).ordinal(),
                                i -> new LinkedHashMap<>())
                        .merge(material.getItem(), material.getCount(), Integer::sum);
            }
            if (phase == 0 && !state.isAir()) {
                var below = pos.below();
                int depth = 0;
                while (npc.level().getBlockState(below).isAir() && depth++ < 8) {
                    grouped.computeIfAbsent(Category.MASONRY.ordinal(), i -> new LinkedHashMap<>())
                            .merge(Items.COBBLESTONE, 1, Integer::sum);
                    below = below.below();
                }
            }
        }
        var stock = ArchitectProjects.supplies(npc);
        var available = new HashMap<Item, Integer>();
        var orders = new ListTag();
        for (var group : grouped.entrySet()) {
            var page = new LinkedHashMap<Item, Integer>();
            int stacks = 0;
            for (var e : group.getValue().entrySet()) {
                int
                        have =
                                available.computeIfAbsent(
                                        e.getKey(), i -> ArchitectProjects.count(stock, i)),
                        covered = Math.min(have, e.getValue());
                available.put(e.getKey(), have - covered);
                int count = e.getValue() - covered;
                while (count > 0) {
                    int capacity = (28 - stacks) * Math.max(1, e.getKey().getDefaultMaxStackSize());
                    if (capacity == 0) {
                        add(
                                orders,
                                page,
                                group.getKey() / 10,
                                Category.values()[group.getKey() % 10]);
                        page = new LinkedHashMap<>();
                        stacks = 0;
                        continue;
                    }
                    int moved = Math.min(count, capacity);
                    page.merge(e.getKey(), moved, Integer::sum);
                    count -= moved;
                    stacks +=
                            (moved + e.getKey().getDefaultMaxStackSize() - 1)
                                    / e.getKey().getDefaultMaxStackSize();
                }
            }
            if (!page.isEmpty()) {
                add(orders, page, group.getKey() / 10, Category.values()[group.getKey() % 10]);
            }
        }
        p.put("Orders", orders);
        ensureToolOrder(npc, p);
        ArchitectProjects.dirty(npc);
    }

    public static final int TOOL_LOW_DURABILITY = 32;

    /** Keep one replacement request active; preserve existing claims during migration. */
    static void ensureToolOrder(Mob npc, CompoundTag project) {
        if (Demolition.teardown(project) && Demolition.tool(npc)) return;
        var orders = project.getList("Orders", Tag.TAG_COMPOUND);
        CompoundTag active = null;
        boolean changed = false;
        for (var tag : orders) {
            var order = (CompoundTag) tag;
            if (!order.getString("Category").equals(Category.TOOLS.name())
                    || order.getBoolean("Done")) {
                continue;
            }
            if (active != null) {
                order.putBoolean("Done", true);
                changed = true;
                continue;
            }
            active = order;
            if (order.contains("Durability") || !order.getBoolean("ReplacementTool")) {
                order.remove("Durability");
                order.putBoolean("ReplacementTool", true);
                changed = true;
            }
        }
        if (active == null
                && ArchitectProjects.tools(ArchitectProjects.supplies(npc))
                        <= TOOL_LOW_DURABILITY) {
            var order = new CompoundTag();
            order.putString("Id", UUID.randomUUID().toString());
            order.putString("Category", Category.TOOLS.name());
            order.putInt("Phase", 0);
            order.putBoolean("ReplacementTool", true);
            orders.add(order);
            changed = true;
        }
        if (changed) {
            ArchitectProjects.dirty(npc);
        }
    }

    static void add(ListTag orders, Map<Item, Integer> counts, int phase, Category category) {
        var order = new CompoundTag();
        order.putString("Id", UUID.randomUUID().toString());
        order.putString("Category", category.name());
        order.putInt("Phase", phase);
        order.put("Needs", needs(counts));
        orders.add(order);
    }

    public static boolean claim(CompoundTag order, UUID claimant, boolean npc) {
        return QuestClaims.claim(
                order, claimant, npc ? QuestClaims.Kind.NPC : QuestClaims.Kind.PLAYER);
    }

    public static boolean visible(CompoundTag order, UUID viewer) {
        return QuestClaims.visible(order, viewer, QuestClaims.Kind.PLAYER);
    }

    public static List<Integer> visible(Mob npc, Player player) {
        ensure(npc);
        var list =
                ArchitectProjects.record(npc)
                        .getCompound("Project")
                        .getList("Orders", Tag.TAG_COMPOUND);
        var result = new ArrayList<Integer>();
        for (int i = 0; i < list.size(); i++) {
            if (visible(list.getCompound(i), player.getUUID())) {
                result.add(i);
            }
        }
        return result;
    }

    public static CompoundTag order(Mob npc, int index) {
        var list =
                ArchitectProjects.record(npc)
                        .getCompound("Project")
                        .getList("Orders", Tag.TAG_COMPOUND);
        return index >= 0 && index < list.size() ? list.getCompound(index) : new CompoundTag();
    }

    public static List<QuestRequirement> requirements(CompoundTag order) {
        var result = new ArrayList<QuestRequirement>();
        for (var n : needs(order)) {
            result.add(new QuestRequirement.ItemsOf(n.item(), n.required()));
        }
        if (order.getBoolean("ReplacementTool") || order.getInt("Durability") > 0) {
            result.add(new QuestRequirement.Tool(TOOL_LOW_DURABILITY + 1));
        }
        return List.copyOf(result);
    }

    public static boolean completeInventory(CompoundTag order, Container inventory) {
        return QuestRequirement.complete(requirements(order), inventory, new CompoundTag());
    }

    public static boolean click(Mob npc, ServerPlayer player, int index) {
        ensure(npc);
        var order = order(npc, index);
        if (order.isEmpty()
                || !visible(order, player.getUUID())
                || !ArchitectProjects.accept(npc, player)) {
            return false;
        }
        if (order.hasUUID("Claimant")
                && completeInventory(order, player.getInventory())
                && fulfill(npc, player, order)) {
            return true;
        }
        if (!claim(order, player.getUUID(), false)) {
            return false;
        }
        ArchitectProjects.dirty(npc);
        issue(npc, player, order);
        return true;
    }

    private static void issue(Mob npc, ServerPlayer player, CompoundTag order) {
        var p = ArchitectProjects.record(npc).getCompound("Project");
        var locator = new CompoundTag();
        locator.putString("Provider", ConstructionQuestProvider.ID.toString());
        locator.putLong("Village", npc.getPersistentData().getLong("BuilderVillage"));
        locator.putString("Dimension", npc.level().dimension().location().toString());
        locator.putString("Project", p.getString("Id"));
        locator.putString("Order", order.getString("Id"));
        locator.putString("Owner", player.getStringUUID());
        locator.putString("Category", order.getString("Category"));
        locator.putInt("Phase", order.getInt("Phase"));
        for (int i = 0; i < player.getInventory().getContainerSize(); i++) {
            var s = player.getInventory().getItem(i);
            if (s.is(QuestContent.LEDGER.get())
                    && s.getOrDefault(
                                    net.minecraft.core.component.DataComponents.CUSTOM_DATA,
                                    net.minecraft.world.item.component.CustomData.EMPTY)
                            .copyTag()
                            .equals(locator)) {
                return;
            }
        }
        var stack = new ItemStack(QuestContent.LEDGER.get());
        var label =
                net.minecraft.network.chat.Component.translatable(
                        "order.riftfall." + order.getString("Category").toLowerCase());
        if (order.getInt("Phase") == 0) {
            label =
                    net.minecraft.network.chat.Component.translatable(
                            "gui.riftfall.architect.foundation_order", label);
        }
        stack.set(
                net.minecraft.core.component.DataComponents.CUSTOM_NAME,
                net.minecraft.network.chat.Component.translatable(
                        "item.riftfall.material_ledger", label));
        stack.set(
                net.minecraft.core.component.DataComponents.CUSTOM_DATA,
                net.minecraft.world.item.component.CustomData.of(locator));
        stack.set(
                net.minecraft.core.component.DataComponents.CUSTOM_MODEL_DATA,
                new net.minecraft.world.item.component.CustomModelData(
                        Category.valueOf(order.getString("Category")).ordinal() + 1));
        if (!player.getInventory().add(stack)) {
            player.drop(stack, false);
        }
    }

    public static boolean fulfill(Mob npc, ServerPlayer player, CompoundTag order) {
        return fulfillActor(npc, QuestActor.player(player), order);
    }

    public static boolean fulfillActor(Mob npc, QuestActor actor, CompoundTag order) {
        if (order.getBoolean("Done")
                || !QuestClaims.owns(order, actor.id(), actor.kind())
                || !ArchitectProjects.acceptActor(npc, actor)) {
            return false;
        }
        var chest = ArchitectProjects.supplies(npc);
        var transfer =
                QuestHandIns.plan(
                        requirements(order),
                        actor.inventory(),
                        chest,
                        ArchitectProjects.record(npc).getCompound("Quest").getCompound("Progress"),
                        stack ->
                                (long) ConstructionMaterials.value(stack) * stack.getCount()
                                        + (stack.getItem() instanceof DiggerItem
                                                ? Math.min(50, QuestRequirement.usable(stack) / 50)
                                                : 0));
        if (transfer.isEmpty() || !transfer.get().commit()) {
            return false;
        }
        order.putBoolean("Done", true);
        if (actor.entity() instanceof ServerPlayer player) {
            String projectId = ArchitectProjects.record(npc).getCompound("Project").getString("Id");
            for (int i = 0; i < player.getInventory().getContainerSize(); i++) {
                var receipt = player.getInventory().getItem(i);
                if (!receipt.is(QuestContent.LEDGER.get())) {
                    continue;
                }
                var token =
                        receipt.getOrDefault(
                                        net.minecraft.core.component.DataComponents.CUSTOM_DATA,
                                        net.minecraft.world.item.component.CustomData.EMPTY)
                                .copyTag();
                if (token.getString("Project").equals(projectId)
                        && token.getString("Order").equals(order.getString("Id"))) {
                    receipt.shrink(1);
                    break;
                }
            }
        }
        var r = ArchitectProjects.record(npc);
        if (actor.creditMaterials())
            QuestChains.contribute(
                    r.getCompound("Quest"),
                    actor.materialContributor(),
                    actor.kind(),
                    transfer.get().effort());
        if (actor.kind() == QuestClaims.Kind.NPC && actor.creditMaterials()) {
            ContributionPayments.employee(
                    (net.minecraft.server.level.ServerLevel) npc.level(),
                    npc.getPersistentData().getLong("BuilderVillage"),
                    actor.materialContributor(),
                    r);
        }
        if (actor.kind() == QuestClaims.Kind.PLAYER
                && ConstructionSites.paused(ConstructionSites.root(npc), r))
            ContributionPayments.pause(npc, r);
        if (!r.getBoolean("CompletedContract"))
            r.getCompound("Project").putBoolean("Approved", ArchitectProjects.canBegin(npc));
        ArchitectProjects.dirty(npc);
        return true;
    }

    public static Optional<CompoundTag> claimForNpc(Mob issuer, Mob supplier, int index) {
        ensure(issuer);
        var order = order(issuer, index);
        if (order.isEmpty() || !claim(order, supplier.getUUID(), true)) {
            return Optional.empty();
        }
        var p = ArchitectProjects.record(issuer).getCompound("Project");
        var token = new CompoundTag();
        token.putString("Provider", ConstructionQuestProvider.ID.toString());
        token.putString("Owner", supplier.getStringUUID());
        token.putString("Dimension", issuer.level().dimension().location().toString());
        token.putLong("Village", issuer.getPersistentData().getLong("BuilderVillage"));
        token.putString("Project", p.getString("Id"));
        token.putString("Order", order.getString("Id"));
        ArchitectProjects.dirty(issuer);
        return Optional.of(token);
    }

    /** A receipt can be delivered directly to its physical stockroom while its issuer is away. */
    public static boolean fulfillAtStock(
            net.minecraft.server.level.ServerLevel level,
            CompoundTag root,
            CompoundTag record,
            QuestActor actor,
            CompoundTag order,
            org.Azkerash.riftfall.economy.StockChest chest,
            Mob issuer) {
        if (order.getBoolean("Done") || !QuestClaims.owns(order, actor.id(), actor.kind()))
            return false;
        ConstructionSites.bindQuest(root, record);
        if (!record.contains("Quest")) {
            var q =
                    QuestChains.create(
                            net.minecraft.resources.ResourceLocation.parse(
                                    "riftfall:architect_project"),
                            java.util.List.of(
                                    record.getCompound("Project").getString("Kind"), "return"),
                            actor.id());
            if (issuer != null) {
                q.putUUID("Issuer", issuer.getUUID());
                q.putString("IssuerName", issuer.getName().getString());
            }
            record.put("Quest", q);
        }
        var transfer =
                QuestHandIns.plan(
                        requirements(order),
                        actor.inventory(),
                        chest,
                        record.getCompound("Quest").getCompound("Progress"),
                        stack ->
                                (long) ConstructionMaterials.value(stack) * stack.getCount()
                                        + (stack.getItem() instanceof DiggerItem
                                                ? Math.min(50, QuestRequirement.usable(stack) / 50)
                                                : 0));
        if (transfer.isEmpty() || !transfer.get().commit()) return false;
        order.putBoolean("Done", true);
        if (actor.creditMaterials())
            QuestChains.contribute(
                    record.getCompound("Quest"),
                    actor.materialContributor(),
                    actor.kind(),
                    transfer.get().effort());
        if (actor.kind() == QuestClaims.Kind.NPC && actor.creditMaterials())
            ContributionPayments.employee(
                    level,
                    actor.entity().getPersistentData().getLong("WorkerVillage"),
                    actor.materialContributor(),
                    record);
        if (actor.kind() == QuestClaims.Kind.PLAYER && ConstructionSites.paused(root, record))
            ContributionPayments.book(level, root, record, issuer, true);
        if (actor.entity() instanceof ServerPlayer player) {
            for (int i = 0; i < player.getInventory().getContainerSize(); i++) {
                var receipt = player.getInventory().getItem(i);
                var token =
                        receipt.getOrDefault(
                                        net.minecraft.core.component.DataComponents.CUSTOM_DATA,
                                        net.minecraft.world.item.component.CustomData.EMPTY)
                                .copyTag();
                if (receipt.is(QuestContent.LEDGER.get())
                        && token.getString("Project")
                                .equals(record.getCompound("Project").getString("Id"))
                        && token.getString("Order").equals(order.getString("Id"))) {
                    receipt.shrink(1);
                    break;
                }
            }
        }
        VillageConstructionData.get(level).setDirty();
        return true;
    }

    public static boolean fulfillAll(Mob npc, ServerPlayer player) {
        boolean done = false;
        for (int i : visible(npc, player)) {
            var order = order(npc, i);
            if (order.hasUUID("Claimant") && completeInventory(order, player.getInventory())) {
                done |= fulfill(npc, player, order);
            }
        }
        return done;
    }

    public static Item icon(CompoundTag order) {
        return switch (Category.valueOf(order.getString("Category"))) {
            case WOOD -> Items.OAK_PLANKS;
            case MASONRY -> Items.STONE_BRICKS;
            case METAL -> Items.IRON_INGOT;
            case FURNISHINGS -> Items.LANTERN;
            case TOOLS -> Items.IRON_PICKAXE;
        };
    }

    private MaterialOrders() {}
}
