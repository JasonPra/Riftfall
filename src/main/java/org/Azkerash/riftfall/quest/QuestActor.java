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

    public java.util.UUID id() {
        return entity.getUUID();
    }
}
