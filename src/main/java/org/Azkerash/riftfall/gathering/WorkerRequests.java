package org.Azkerash.riftfall.gathering;

import net.minecraft.core.*;
import net.minecraft.core.component.DataComponents;
import net.minecraft.nbt.*;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.*;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.item.*;
import net.minecraft.world.item.component.CustomData;

import org.Azkerash.riftfall.association.*;
import org.Azkerash.riftfall.economy.ResidentStock;
import org.Azkerash.riftfall.quest.*;

import java.util.*;

/** Production owns its needs; shared claims, receipts and hand-in transactions own quests. */
public final class WorkerRequests implements QuestProviders.Provider {
    public static final ResourceLocation ID = ResourceLocation.parse("riftfall:worker_supply");

    private static CompoundTag orders(Mob npc) {
        var d = npc.getPersistentData();
        if (!d.contains("WorkerOrders")) d.put("WorkerOrders", new CompoundTag());
        return d.getCompound("WorkerOrders");
    }

    static void supplied(VillageResident npc, Item item) {
        var o =
                orders(npc)
                        .getCompound(
                                net.minecraft.core.registries.BuiltInRegistries.ITEM
                                        .getKey(item)
                                        .toString());
        if (!o.isEmpty()) o.putBoolean("Done", true);
    }

    static void need(VillageResident npc, Item item, int amount) {
        String key = net.minecraft.core.registries.BuiltInRegistries.ITEM.getKey(item).toString();
        var orders = orders(npc);
        var o = orders.getCompound(key);
        if (!o.isEmpty() && !o.getBoolean("Done")) return;
        o = new CompoundTag();
        o.putString("Id", UUID.randomUUID().toString());
        o.putString("Item", key);
        o.putInt("Count", amount);
        orders.put(key, o);
    }

    static void land(VillageResident npc, BlockPos home, CompoundTag permit) {
        var level = (ServerLevel) npc.level();
        if (!permit.contains("Parcel")) {
            for (int r = 1; r <= 5; r++) {
                var p =
                        new BlockPos(
                                ((home.getX() >> 4) + r) * 16 + 8,
                                home.getY(),
                                (home.getZ() >> 4) * 16 + 8);
                if (!level.hasChunkAt(p)) continue;
                p =
                        p.atY(
                                level.getHeight(
                                        net.minecraft.world.level.levelgen.Heightmap.Types
                                                .MOTION_BLOCKING_NO_LEAVES,
                                        p.getX(),
                                        p.getZ()));
                int[] avoid = permit.getIntArray("Avoid");
                if (avoid.length == 6
                        && p.getX() >= avoid[0]
                        && p.getX() <= avoid[3]
                        && p.getZ() >= avoid[2]
                        && p.getZ() <= avoid[5]) continue;
                if (!Worksites.protectedBlock(level, p)) {
                    permit.putLong("Parcel", p.asLong());
                    break;
                }
            }
        }
        if (!permit.contains("Parcel")) return;
        var all = orders(npc);
        var o = all.getCompound("land");
        if (o.isEmpty() || o.getBoolean("Done")) {
            o = new CompoundTag();
            o.putString("Id", UUID.randomUUID().toString());
            o.putLong("Parcel", permit.getLong("Parcel"));
            o.putLong("Station", home.asLong());
            all.put("land", o);
        }
        Worksites.get(level).setDirty();
    }

    private static org.Azkerash.riftfall.economy.StockChest supplyStock(VillageResident npc) {
        if (Smithing.profession(npc)) {
            var h = Smithing.workplace(npc);
            return h == null ? null : h.room().bins().get(0);
        }
        return ResidentStock.get(npc);
    }

    public static boolean interact(VillageResident npc, ServerPlayer player) {
        for (String key : orders(npc).getAllKeys()) {
            var o = orders(npc).getCompound(key);
            if (!QuestClaims.visible(o, player.getUUID(), QuestClaims.Kind.PLAYER)) continue;
            if (!QuestClaims.claim(o, player.getUUID(), QuestClaims.Kind.PLAYER)) continue;
            var loc = new CompoundTag();
            loc.putString("Provider", ID.toString());
            loc.putString("Owner", player.getStringUUID());
            loc.putString("Dimension", npc.level().dimension().location().toString());
            loc.putUUID("Issuer", npc.getUUID());
            loc.putString("Order", o.getString("Id"));
            for (int i = 0; i < player.getInventory().getContainerSize(); i++) {
                var s = player.getInventory().getItem(i);
                if (s.is(QuestContent.LEDGER.get())
                        && s.getOrDefault(DataComponents.CUSTOM_DATA, CustomData.EMPTY)
                                .copyTag()
                                .equals(loc)) return true;
            }
            var stack = new ItemStack(QuestContent.LEDGER.get());
            stack.set(DataComponents.CUSTOM_DATA, CustomData.of(loc));
            stack.set(
                    DataComponents.CUSTOM_NAME,
                    net.minecraft.network.chat.Component.translatable(
                            o.contains("Parcel")
                                    ? "quest.riftfall.prepare_woodland"
                                    : "quest.riftfall.worker_supply"));
            if (o.contains("Parcel")) {
                var at = BlockPos.of(o.getLong("Parcel"));
                stack.set(
                        DataComponents.CUSTOM_NAME,
                        stack.getHoverName()
                                .copy()
                                .append(
                                        " (" + at.getX() + ", " + at.getY() + ", " + at.getZ()
                                                + ")"));
            }
            if (!player.getInventory().add(stack)) player.drop(stack, false);
            return true;
        }
        return false;
    }

    static List<QuestRequirement> requirements(CompoundTag order) {
        if (order.contains("Parcel"))
            return List.of(new QuestRequirement.Counter(Items.GRASS_BLOCK, "Prepared", 1));
        var item =
                net.minecraft.core.registries.BuiltInRegistries.ITEM.get(
                        ResourceLocation.parse(order.getString("Item")));
        return List.of(
                item instanceof DiggerItem
                        ? new QuestRequirement.Equipment(item, item instanceof AxeItem ? 32 : 16)
                        : new QuestRequirement.ItemsOf(item, order.getInt("Count")));
    }

    @Override
    public List<QuestProviders.SupplyOffer> supplies(QuestActor actor, long village) {
        if (!(actor.entity().level() instanceof ServerLevel level)) return List.of();
        var out = new ArrayList<QuestProviders.SupplyOffer>();
        for (var entity : level.getAllEntities())
            if (entity instanceof VillageResident npc
                    && npc.isAlive()
                    && npc != actor.entity()
                    && npc.getPersistentData().contains("WorkerVillage")
                    && npc.getPersistentData().getLong("WorkerVillage") == village) {
                var stock = supplyStock(npc);
                if (stock == null) continue;
                for (String key : orders(npc).getAllKeys()) {
                    var order = orders(npc).getCompound(key);
                    if (order.getBoolean("Done")
                            || order.hasUUID("Claimant")
                            || order.contains("Parcel")) continue;
                    var token = new CompoundTag();
                    token.putString("Provider", ID.toString());
                    token.putString("Owner", actor.id().toString());
                    token.putString("Dimension", level.dimension().location().toString());
                    token.putUUID("Issuer", npc.getUUID());
                    token.putString("Order", order.getString("Id"));
                    out.add(
                            new QuestProviders.SupplyOffer(
                                    token,
                                    stock.getBlockPos(),
                                    requirements(order),
                                    () ->
                                            QuestClaims.claim(
                                                    order, actor.id(), QuestClaims.Kind.NPC)));
                }
            }
        return out;
    }

    @Override
    public QuestMarkers.Marker marker(Mob npc, ServerPlayer viewer) {
        if (!npc.getPersistentData().contains("WorkerOrders")) return null;
        for (String key : orders(npc).getAllKeys()) {
            var o = orders(npc).getCompound(key);
            if (!QuestClaims.visible(o, viewer.getUUID(), QuestClaims.Kind.PLAYER)) continue;
            return new QuestMarkers.Marker(
                    o.hasUUID("Claimant") ? supplyIcon(o) : QuestMarkers.Icon.AVAILABLE,
                    o.hasUUID("Claimant"));
        }
        return null;
    }

    private static QuestMarkers.Icon supplyIcon(CompoundTag order) {
        if (order.contains("Parcel")) return QuestMarkers.Icon.WOOD;
        var id = ResourceLocation.tryParse(order.getString("Item"));
        if (id == null) return QuestMarkers.Icon.FURNISHINGS;
        var item = net.minecraft.core.registries.BuiltInRegistries.ITEM.get(id);
        if (item instanceof DiggerItem) return QuestMarkers.Icon.TOOL;
        return switch (org.Azkerash.riftfall.construction.MaterialOrders.category(item)) {
            case WOOD -> QuestMarkers.Icon.WOOD;
            case MASONRY -> QuestMarkers.Icon.STONE;
            case METAL -> QuestMarkers.Icon.METAL;
            case TOOLS -> QuestMarkers.Icon.TOOL;
            default -> QuestMarkers.Icon.FURNISHINGS;
        };
    }

    @Override
    public QuestProviders.Task resolve(QuestActor actor, CompoundTag locator) {
        if (!(actor.entity().level() instanceof ServerLevel level)
                || !level.dimension().location().toString().equals(locator.getString("Dimension"))
                || !locator.hasUUID("Issuer")
                || !(level.getEntity(locator.getUUID("Issuer")) instanceof VillageResident npc))
            return null;
        for (String key : orders(npc).getAllKeys()) {
            var o = orders(npc).getCompound(key);
            if (!o.getString("Id").equals(locator.getString("Order"))
                    || o.getBoolean("Done")
                    || !QuestClaims.owns(o, actor.id(), actor.kind())) continue;
            return new QuestProviders.Task() {
                public BlockPos destination() {
                    var stock = supplyStock(npc);
                    return stock == null ? null : stock.getBlockPos();
                }

                private boolean nearStock(QuestActor a) {
                    var chest = supplyStock(npc);
                    if (chest == null
                            || a.entity().level() != level
                            || a.entity()
                                            .distanceToSqr(
                                                    net.minecraft.world.phys.Vec3.atCenterOf(
                                                            chest.getBlockPos()))
                                    > 12.25) return false;
                    var hit =
                            level.clip(
                                    new net.minecraft.world.level.ClipContext(
                                            a.entity().getEyePosition(),
                                            net.minecraft.world.phys.Vec3.atCenterOf(
                                                    chest.getBlockPos()),
                                            net.minecraft.world.level.ClipContext.Block.COLLIDER,
                                            net.minecraft.world.level.ClipContext.Fluid.NONE,
                                            a.entity()));
                    return hit.getType() == net.minecraft.world.phys.HitResult.Type.MISS
                            || hit.getBlockPos().equals(chest.getBlockPos());
                }

                public List<QuestRequirement> requirements() {
                    return WorkerRequests.requirements(o);
                }

                public CompoundTag progress() {
                    var p = new CompoundTag();
                    if (o.contains("Parcel")
                            && ForestrySurvey.suitable(level, BlockPos.of(o.getLong("Parcel"))))
                        p.putInt("Prepared", 1);
                    return p;
                }

                public boolean canSubmit(QuestActor a) {
                    return !o.getBoolean("Done")
                            && QuestClaims.owns(o, a.id(), a.kind())
                            && npc.isAlive()
                            && a.entity().level() == level
                            && (nearStock(a)
                                    || a.kind() == QuestClaims.Kind.PLAYER
                                            && org.Azkerash.riftfall.construction.binding
                                                            .BlueprintBinding.distanceSquared(
                                                            npc, a.entity())
                                                    < 64
                                            && org.Azkerash.riftfall.construction.binding
                                                    .BlueprintBinding.sight(npc, a.entity()));
                }

                public boolean submit(QuestActor a) {
                    if (!canSubmit(a)) return false;
                    var chest = supplyStock(npc);
                    if (chest == null) return false;
                    var transfer =
                            QuestHandIns.plan(
                                    requirements(),
                                    a.inventory(),
                                    chest,
                                    progress(),
                                    s ->
                                            (long)
                                                            org.Azkerash.riftfall.construction
                                                                    .ConstructionMaterials.value(s)
                                                    * s.getCount());
                    if (transfer.isEmpty() || !transfer.get().commit()) return false;
                    o.putBoolean("Done", true);
                    if (o.contains("Parcel")) {
                        var site = Worksites.get(level).site(BlockPos.of(o.getLong("Station")));
                        site.putLong("Destination", o.getLong("Parcel"));
                        site.remove("Parcel");
                        Worksites.get(level).setDirty();
                    }
                    if (a.kind() == QuestClaims.Kind.NPC && a.creditMaterials()) {
                        long value = transfer.get().effort();
                        org.Azkerash.riftfall.construction.NpcAccounts.credit(
                                level,
                                npc.getPersistentData().getLong("WorkerVillage"),
                                a.materialContributor(),
                                org.Azkerash.riftfall.construction.ContributionPayments
                                        .employeeTotal(value));
                    }
                    if (a.entity() instanceof ServerPlayer player) {
                        long coins =
                                Math.min(
                                        o.contains("Parcel")
                                                ? 8
                                                : org.Azkerash.riftfall.construction
                                                        .ContributionPayments.playerTotal(
                                                        transfer.get().effort()),
                                        org.Azkerash.riftfall.construction.NpcAccounts.balance(
                                                npc));
                        if (AssociationReputation.award(
                                player,
                                "worker:" + o.getString("Id"),
                                MasonryGoal.profession(npc)
                                        ? AssociationReputation.Branch.MASONRY
                                        : MiningGoal.profession(npc)
                                                ? AssociationReputation.Branch.MINING
                                                : AssociationReputation.Branch.FORESTRY,
                                new AssociationReputation.Reward(coins, 1, 1)))
                            org.Azkerash.riftfall.construction.NpcAccounts.balance(
                                    npc,
                                    org.Azkerash.riftfall.construction.NpcAccounts.balance(npc)
                                            - coins);
                    }
                    npc.getPersistentData().remove("GatherRetry");
                    return true;
                }

                public boolean release(QuestActor a) {
                    return QuestClaims.release(o, a.id(), a.kind());
                }
            };
        }
        return null;
    }
}
