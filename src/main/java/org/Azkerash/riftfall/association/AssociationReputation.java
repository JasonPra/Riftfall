package org.Azkerash.riftfall.association;

import dev.kubas.playersystem.quest.QuestApi;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;

/**
 * Parent faction and independent offices. All payouts are authoritative, persistent and idempotent.
 */
@EventBusSubscriber(modid = "riftfall")
public final class AssociationReputation {
    public static final String FACTION = "riftfall:adventurers_association";

    public enum Branch {
        ARCHITECTS,
        FORESTRY,
        HUNTING,
        APPRAISAL,
        MINING,
        MASONRY
    }

    public record Reward(long coins, int faction, int branch) {}

    private static CompoundTag data(Player player) {
        var root = player.getPersistentData();
        if (!root.contains(Player.PERSISTED_NBT_TAG)) {
            root.put(Player.PERSISTED_NBT_TAG, new CompoundTag());
        }
        var persisted = root.getCompound(Player.PERSISTED_NBT_TAG);
        if (!persisted.contains("AssociationReputation")) {
            persisted.put("AssociationReputation", new CompoundTag());
        }
        return persisted.getCompound("AssociationReputation");
    }

    public static int main(Player player) {
        return data(player).getInt("Main");
    }

    public static int points(Player player, Branch branch) {
        return data(player).getInt(branch.name());
    }

    public static String standing(int points) {
        return points >= 150
                ? "esteemed"
                : points >= 75
                        ? "trusted"
                        : points >= 25
                                ? "recognized"
                                : points <= -50 ? "hostile" : points < 0 ? "unwelcome" : "neutral";
    }

    public static void damage(ServerPlayer player, int severity) {
        var tag = data(player);
        tag.putInt("Main", Math.max(-100000, main(player) - Math.clamp(severity, 1, 25)));
        tag.putInt(
                Branch.ARCHITECTS.name(),
                Math.max(
                        -100000,
                        points(player, Branch.ARCHITECTS) - Math.clamp(severity / 2, 1, 10)));
    }

    public static Reward reward(long effort, boolean hall, int faction, int branch) {
        long score = Math.clamp(effort, 1, 25000);
        double bonus =
                1
                        + Math.min(.10, Math.max(0, faction) * .0002)
                        + Math.min(.20, Math.max(0, branch) * .002);
        long coins = Math.round((50 + Math.pow(score, 1.15) * .18) * bonus);
        int guild = 1 + (int) Math.min(19, Math.sqrt(score) / 12);
        return new Reward(coins, hall ? guild * 3 + 2 : Math.max(1, guild / 2), guild);
    }

    public static boolean award(ServerPlayer player, String claim, Branch branch, Reward reward) {
        var ledger = data(player);
        var claims = ledger.getCompound("Claims");
        boolean granted =
                org.Azkerash.riftfall.quest.QuestRewards.grantOnce(
                        claims,
                        claim,
                        new org.Azkerash.riftfall.quest.QuestRewards.Grant() {
                            public boolean canGrant() {
                                return reward.coins() >= 0
                                        && Long.MAX_VALUE - QuestApi.currency(player)
                                                >= reward.coins();
                            }

                            public void grant() {
                                QuestApi.addCurrency(player, reward.coins());
                                ledger.putInt(
                                        "Main",
                                        (int)
                                                Math.min(
                                                        Integer.MAX_VALUE,
                                                        (long) main(player) + reward.faction()));
                                ledger.putInt(
                                        branch.name(),
                                        (int)
                                                Math.min(
                                                        Integer.MAX_VALUE,
                                                        (long) points(player, branch)
                                                                + reward.branch()));
                            }
                        });
        if (granted) {
            ledger.put("Claims", claims);
        }
        return granted;
    }

    @SubscribeEvent
    public static void clone(PlayerEvent.Clone event) {
        var old = event.getOriginal().getPersistentData();
        if (old.contains(Player.PERSISTED_NBT_TAG)) {
            event.getEntity()
                    .getPersistentData()
                    .put(
                            Player.PERSISTED_NBT_TAG,
                            old.getCompound(Player.PERSISTED_NBT_TAG).copy());
        }
    }

    private AssociationReputation() {}
}
