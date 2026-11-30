package org.Azkerash.riftfall.construction;

import net.minecraft.nbt.*;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.*;
import net.minecraft.world.entity.Mob;

import org.Azkerash.riftfall.association.AssociationReputation;
import org.Azkerash.riftfall.quest.*;

import java.util.*;

/** Cumulative valuation prevents splitting orders or pausing a project from multiplying pay. */
@net.neoforged.fml.common.EventBusSubscriber(modid = "riftfall")
public final class ContributionPayments {
    public static long employeeTotal(long effort) {
        return effort <= 0 ? 0 : (long) Math.ceil(Math.pow(Math.min(25000, effort), 1.15) * .18);
    }

    public static long playerTotal(long effort) {
        return Math.round(employeeTotal(effort) * .9);
    }

    public static AssociationReputation.Reward reward(
            CompoundTag receipt, int faction, int branch) {
        long from = receipt.getLong("FromEffort"), to = receipt.getLong("ToEffort");
        var after =
                AssociationReputation.reward(
                        to, receipt.getBoolean("HallBenefit"), faction, branch);
        var before =
                from <= 0
                        ? new AssociationReputation.Reward(0, 0, 0)
                        : AssociationReputation.reward(
                                from, receipt.getBoolean("BeforeHall"), faction, branch);
        return new AssociationReputation.Reward(
                Math.max(0, playerTotal(to) - playerTotal(from)),
                Math.max(0, after.faction() - before.faction()),
                Math.max(0, after.branch() - before.branch()));
    }

    static void employee(Mob supplier, CompoundTag record) {
        employee(
                (ServerLevel) supplier.level(),
                supplier.getPersistentData().getLong("WorkerVillage"),
                supplier.getUUID(),
                record);
    }

    static void employee(
            ServerLevel level, long village, java.util.UUID supplier, CompoundTag record) {
        var q = record.getCompound("Quest");
        long effort = q.getCompound("Members").getLong(supplier.toString());
        var booked = q.getCompound("EmployeeBooked");
        long previous = booked.getLong(supplier.toString());
        NpcAccounts.credit(
                level,
                village,
                supplier,
                Math.max(0, employeeTotal(effort) - employeeTotal(previous)));
        booked.putLong(supplier.toString(), effort);
        q.put("EmployeeBooked", booked);
    }

    static void book(
            ServerLevel level,
            CompoundTag root,
            CompoundTag record,
            Mob fallback,
            boolean partial) {
        ConstructionSites.bindQuest(root, record);
        var q = record.getCompound("Quest");
        if (q.isEmpty()) return;
        var settled = q.getCompound("SettledEffort");
        var members = q.getCompound("Members");
        var pending = ConstructionSites.shared(root, "PendingRewards");
        UUID issuer =
                q.hasUUID("Issuer")
                        ? q.getUUID("Issuer")
                        : fallback == null ? null : fallback.getUUID();
        String name = q.getString("IssuerName");
        if (name.isEmpty())
            name = fallback == null ? "the architect" : fallback.getName().getString();
        for (String member : members.getAllKeys()) {
            if (q.getCompound("ActorKinds").getString(member).equals("NPC")) continue;
            long total = members.getLong(member), before = settled.getLong(member);
            boolean hall = !partial && q.getBoolean("HallBenefit");
            var hallSettled = q.getCompound("HallSettled");
            if (total <= 0 || total <= before && (!hall || hallSettled.getBoolean(member)))
                continue;
            var receipt = new CompoundTag();
            receipt.putString(
                    "Id",
                    q.getString("Id") + ":" + member + ":" + before + ":" + total + ":" + hall);
            receipt.putString("Definition", q.getString("Definition"));
            receipt.put("Chain", q.copy());
            receipt.putLong("Effort", Math.max(0, total - before));
            receipt.putLong("FromEffort", before);
            receipt.putLong("ToEffort", total);
            receipt.putBoolean("HallBenefit", hall);
            receipt.putBoolean("BeforeHall", hall && hallSettled.getBoolean(member));
            receipt.putBoolean("Partial", partial);
            if (issuer != null) receipt.putUUID("Issuer", issuer);
            receipt.putString("IssuerName", name);
            var list = pending.getList(member, Tag.TAG_COMPOUND);
            list.add(receipt);
            pending.put(member, list);
            settled.putLong(member, total);
            if (hall) {
                hallSettled.putBoolean(member, true);
                q.put("HallSettled", hallSettled);
            }
            var player = level.getServer().getPlayerList().getPlayer(UUID.fromString(member));
            if (player != null && partial) {
                notify(player, receipt);
                receipt.putBoolean("Notified", true);
            }
        }
        q.put("SettledEffort", settled);
        record.put("PendingRewards", pending);
        VillageConstructionData.get(level).setDirty();
    }

    static void pause(Mob npc, CompoundTag record) {
        book((ServerLevel) npc.level(), ConstructionSites.root(npc), record, npc, true);
    }

    static void finish(Mob npc, CompoundTag record) {
        book((ServerLevel) npc.level(), ConstructionSites.root(npc), record, npc, false);
    }

    static void notify(ServerPlayer player, CompoundTag receipt) {
        player.sendSystemMessage(
                Component.translatable(
                        "message.riftfall.architect_reassigned", receipt.getString("IssuerName")));
    }

    @net.neoforged.bus.api.SubscribeEvent
    public static void login(
            net.neoforged.neoforge.event.entity.player.PlayerEvent.PlayerLoggedInEvent event) {
        if (!(event.getEntity() instanceof ServerPlayer player)) return;
        for (var level : player.getServer().getAllLevels())
            for (var root : VillageConstructionData.get(level).records().values()) {
                for (var tag :
                        root.getCompound("PendingRewards")
                                .getList(player.getStringUUID(), Tag.TAG_COMPOUND)) {
                    var receipt = (CompoundTag) tag;
                    if (receipt.getBoolean("Partial") && !receipt.getBoolean("Notified")) {
                        notify(player, receipt);
                        receipt.putBoolean("Notified", true);
                        VillageConstructionData.get(level).setDirty();
                    }
                }
            }
    }

    private ContributionPayments() {}
}
