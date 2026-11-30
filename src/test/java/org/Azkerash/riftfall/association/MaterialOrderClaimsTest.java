package org.Azkerash.riftfall.association;

import static org.junit.jupiter.api.Assertions.*;

import net.minecraft.nbt.CompoundTag;

import org.Azkerash.riftfall.construction.MaterialOrders;
import org.junit.jupiter.api.Test;

import java.util.UUID;

class MaterialOrderClaimsTest {
    @Test
    void npcAndPlayerCompeteForOneExclusiveOrder() {
        var order = new CompoundTag();
        var npc = UUID.randomUUID();
        var player = UUID.randomUUID();
        assertTrue(MaterialOrders.claim(order, npc, true));
        assertFalse(MaterialOrders.claim(order, player, false));
        assertFalse(MaterialOrders.visible(order, player));
        assertTrue(MaterialOrders.claim(order, npc, true));
        assertFalse(MaterialOrders.claim(order, npc, false));
    }

    @Test
    void playersCannotSeeSomeoneElsesClaimAndCompletionLocksIt() {
        var order = new CompoundTag();
        var a = UUID.randomUUID();
        var b = UUID.randomUUID();
        assertTrue(MaterialOrders.visible(order, a));
        assertTrue(MaterialOrders.claim(order, a, false));
        assertTrue(MaterialOrders.visible(order, a));
        assertFalse(MaterialOrders.visible(order, b));
        var saved = order.copy();
        assertFalse(MaterialOrders.claim(saved, b, false));
        saved.putBoolean("Done", true);
        assertFalse(MaterialOrders.claim(saved, a, false));
        assertFalse(MaterialOrders.visible(saved, a));
    }
}
