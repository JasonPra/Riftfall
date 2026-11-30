package org.Azkerash.riftfall.quest;

import net.minecraft.nbt.CompoundTag;

import java.util.UUID;

/** One authoritative reservation for a task, regardless of whether a player or NPC accepts it. */
public final class QuestClaims {
    public enum Kind {
        PLAYER,
        NPC
    }

    public static boolean claim(CompoundTag task, UUID actor, Kind kind) {
        if (task.getBoolean("Done")) {
            return false;
        }
        if (task.hasUUID("Claimant")) {
            return owns(task, actor, kind);
        }
        task.putUUID("Claimant", actor);
        task.putBoolean("Npc", kind == Kind.NPC);
        return true;
    }

    public static boolean owns(CompoundTag task, UUID actor, Kind kind) {
        return task.hasUUID("Claimant")
                && task.getUUID("Claimant").equals(actor)
                && task.getBoolean("Npc") == (kind == Kind.NPC);
    }

    public static boolean visible(CompoundTag task, UUID actor, Kind kind) {
        return !task.getBoolean("Done") && (!task.hasUUID("Claimant") || owns(task, actor, kind));
    }

    public static boolean release(CompoundTag task, UUID actor, Kind kind) {
        if (task.getBoolean("Done") || !owns(task, actor, kind)) {
            return false;
        }
        task.remove("Claimant");
        task.remove("Npc");
        return true;
    }

    private QuestClaims() {}
}
