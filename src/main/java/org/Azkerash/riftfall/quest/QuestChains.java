package org.Azkerash.riftfall.quest;

import net.minecraft.nbt.*;
import net.minecraft.resources.ResourceLocation;

import java.util.*;

/** Persistent chain progress independent of NPC type, objective type, faction or world storage. */
public final class QuestChains {
    public static CompoundTag create(
            ResourceLocation definition, List<String> stages, UUID initiator) {
        if (stages.isEmpty()) {
            throw new IllegalArgumentException("A quest needs at least one stage");
        }
        var q = new CompoundTag();
        q.putString("Id", UUID.randomUUID().toString());
        q.putString("Definition", definition.toString());
        var steps = new ListTag();
        stages.forEach(s -> steps.add(StringTag.valueOf(s)));
        q.put("Stages", steps);
        q.putInt("Stage", 0);
        q.put("Members", new CompoundTag());
        q.put("Progress", new CompoundTag());
        join(q, initiator);
        return q;
    }

    public static String stage(CompoundTag q) {
        var stages = q.getList("Stages", Tag.TAG_STRING);
        int i = q.getInt("Stage");
        return i >= 0 && i < stages.size() ? stages.getString(i) : "";
    }

    public static boolean advance(CompoundTag q, String expected) {
        if (!expected.equals(stage(q))) {
            return false;
        }
        q.putInt("Stage", q.getInt("Stage") + 1);
        return true;
    }

    public static void join(CompoundTag q, UUID actor) {
        var members = q.getCompound("Members");
        if (!members.contains(actor.toString())) {
            members.putLong(actor.toString(), 0);
        }
        q.put("Members", members);
    }

    public static void join(CompoundTag q, UUID actor, QuestClaims.Kind kind) {
        join(q, actor);
        var kinds = q.getCompound("ActorKinds");
        kinds.putString(actor.toString(), kind.name());
        q.put("ActorKinds", kinds);
    }

    public static void contribute(CompoundTag q, UUID actor, QuestClaims.Kind kind, long effort) {
        join(q, actor, kind);
        contribute(q, actor, effort);
    }

    public static void contribute(CompoundTag q, UUID actor, long effort) {
        join(q, actor);
        var members = q.getCompound("Members");
        members.putLong(
                actor.toString(),
                Math.clamp(members.getLong(actor.toString()) + Math.max(0, effort), 0, 100000));
    }

    public static void progress(CompoundTag q, String objective, int amount) {
        var p = q.getCompound("Progress");
        p.putInt(
                objective,
                (int) Math.clamp((long) p.getInt(objective) + amount, 0, Integer.MAX_VALUE));
        q.put("Progress", p);
    }

    private QuestChains() {}
}
