package org.Azkerash.riftfall.compat;

import static org.junit.jupiter.api.Assertions.*;

import io.netty.buffer.Unpooled;

import net.minecraft.core.RegistryAccess;
import net.minecraft.network.RegistryFriendlyByteBuf;

import org.junit.jupiter.api.Test;

import java.util.UUID;

class NativeOrcCastPayloadTest {
    @Test
    void preservesExplicitCommitmentAndClearsItOnReleaseOrCancel() {
        var id = UUID.randomUUID();
        var states =
                java.util.List.of(
                        new NativeOrcCastPayload(1, id, 40, 40, false),
                        new NativeOrcCastPayload(1, id, 2, 40, true),
                        new NativeOrcCastPayload(1, id, 16, 0, false),
                        new NativeOrcCastPayload(1, id, 0, 0, false));
        var buffer =
                new RegistryFriendlyByteBuf(
                        Unpooled.buffer(),
                        RegistryAccess.EMPTY,
                        net.neoforged.neoforge.network.connection.ConnectionType.NEOFORGE);
        try {
            for (var state : states) {
                NativeOrcCastPayload.CODEC.encode(buffer, state);
            }
            for (var state : states) {
                assertEquals(state, NativeOrcCastPayload.CODEC.decode(buffer));
            }
            assertEquals(0, buffer.readableBytes());
        } finally {
            buffer.release();
        }
    }
}
