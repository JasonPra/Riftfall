package org.Azkerash.riftfall.quest;

import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.Container;
import net.minecraft.world.entity.LivingEntity;

/** NPC callers provide their real inventory/store; players use their personal inventory. */
public record QuestActor(LivingEntity entity, Container inventory, QuestClaims.Kind kind) {
    public static QuestActor player(ServerPlayer player) {
        return new QuestActor(player, player.getInventory(), QuestClaims.Kind.PLAYER);
    }

    public static QuestActor npc(net.minecraft.world.entity.Mob npc, Container inventory) {
        return new QuestActor(npc, inventory, QuestClaims.Kind.NPC);
    }

    /** A carrier is distinct from the material supplier; communal stock is already funded. */
    public net.minecraft.world.entity.Mob materialSupplier() {
        if (!(entity instanceof net.minecraft.world.entity.Mob mob)) return null;
        var d = mob.getPersistentData();
        if (!d.getBoolean("QuestStockTransfer")) return mob;
        return d.hasUUID("QuestMaterialOwner")
                        && entity.level() instanceof net.minecraft.server.level.ServerLevel level
                        && level.getEntity(d.getUUID("QuestMaterialOwner"))
                                instanceof net.minecraft.world.entity.Mob owner
                        && owner.isAlive()
                ? owner
                : null;
    }

    public java.util.UUID materialContributor() {
        if (entity instanceof net.minecraft.world.entity.Mob mob
                && mob.getPersistentData().getBoolean("QuestStockTransfer")
                && mob.getPersistentData().hasUUID("QuestMaterialOwner"))
            return mob.getPersistentData().getUUID("QuestMaterialOwner");
        return id();
    }

    public boolean creditMaterials() {
        return kind == QuestClaims.Kind.PLAYER
                || entity instanceof net.minecraft.world.entity.Mob mob
                        && (!mob.getPersistentData().getBoolean("QuestStockTransfer")
                                || mob.getPersistentData().hasUUID("QuestMaterialOwner"));
    }

    public java.util.UUID id() {
        return entity.getUUID();
    }
}
