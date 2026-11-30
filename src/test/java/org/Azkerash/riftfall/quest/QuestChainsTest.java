package org.Azkerash.riftfall.quest;

import static org.junit.jupiter.api.Assertions.*;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceLocation;

import org.junit.jupiter.api.Test;

import java.util.*;

class QuestChainsTest {
    @Test
    void stagesPersistAndCannotAdvanceTwice() {
        var id = UUID.randomUUID();
        var q =
                QuestChains.create(
                        ResourceLocation.parse("test:delivery"), List.of("collect", "return"), id);
        assertFalse(QuestChains.advance(q, "return"));
        assertTrue(QuestChains.advance(q, "collect"));
        assertFalse(QuestChains.advance(q, "collect"));
        var reloaded = q.copy();
        assertEquals("return", QuestChains.stage(reloaded));
        assertTrue(QuestChains.advance(reloaded, "return"));
        assertEquals("", QuestChains.stage(reloaded));
    }

    @Test
    void npcAndPlayerProgressUseSameStorage() {
        var player = UUID.randomUUID();
        var npc = UUID.randomUUID();
        var q =
                QuestChains.create(
                        ResourceLocation.parse("test:hunt"), List.of("hunt", "return"), player);
        QuestChains.contribute(q, player, QuestClaims.Kind.PLAYER, 12);
        QuestChains.contribute(q, npc, QuestClaims.Kind.NPC, 20);
        QuestChains.progress(q, "skeletons", 3);
        assertEquals(12, q.getCompound("Members").getLong(player.toString()));
        assertEquals("NPC", q.getCompound("ActorKinds").getString(npc.toString()));
        assertEquals(3, q.getCompound("Progress").getInt("skeletons"));
    }

    @Test
    void rewardReceiptIsWrittenOnlyAfterSuccessfulGrant() {
        var receipts = new CompoundTag();
        var count = new java.util.concurrent.atomic.AtomicInteger();
        assertFalse(
                QuestRewards.grantOnce(
                        receipts,
                        "one",
                        new QuestRewards.Grant() {
                            public boolean canGrant() {
                                return false;
                            }

                            public void grant() {
                                fail();
                            }
                        }));
        var grant =
                new QuestRewards.Grant() {
                    public boolean canGrant() {
                        return true;
                    }

                    public void grant() {
                        count.incrementAndGet();
                    }
                };
        assertTrue(QuestRewards.grantOnce(receipts, "one", grant));
        assertFalse(QuestRewards.grantOnce(receipts.copy(), "one", grant));
        assertEquals(1, count.get());
    }
}
