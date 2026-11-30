package org.Azkerash.riftfall.client;

import com.mojang.blaze3d.vertex.*;

import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.*;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.RenderNameTagEvent;

import org.Azkerash.riftfall.quest.*;

import java.util.*;

/** Uses the same nameplate hook for vanilla and Epic Fight renderers, with normal depth testing. */
@EventBusSubscriber(modid = "riftfall", value = Dist.CLIENT)
public final class QuestMarkerRenderer {
    private static final ResourceLocation SHEET =
            ResourceLocation.parse("riftfall:textures/gui/npc_quest_icons.png");
    private static QuestMarkerPayload latest;
    private static long receivedAt;

    public static void accept(QuestMarkerPayload payload) {
        latest = payload;
        var level = Minecraft.getInstance().level;
        receivedAt = level == null ? 0 : level.getGameTime();
    }

    @SubscribeEvent
    public static void render(RenderNameTagEvent event) {
        var mc = Minecraft.getInstance();
        var npc = event.getEntity();
        if (mc.options.hideGui
                || latest == null
                || mc.level == null
                || mc.player == null
                || !npc.isAlive()
                || !latest.dimension().equals(mc.level.dimension().location())
                || mc.level.getGameTime() - receivedAt > 60
                || npc.distanceToSqr(mc.player) > 32 * 32
                || npc.isInvisibleTo(mc.player)) {
            return;
        }
        var entry =
                latest.entries().stream()
                        .filter(e -> e.entityId() == npc.getId() && e.uuid().equals(npc.getUUID()))
                        .findFirst()
                        .orElse(null);
        if (entry == null) {
            return;
        }
        var poses = event.getPoseStack();
        poses.pushPose();
        poses.translate(0, npc.getBbHeight() + .65, 0);
        poses.mulPose(mc.getEntityRenderDispatcher().cameraOrientation());
        poses.scale(.025f, -.025f, .025f);
        var buffer = event.getMultiBufferSource().getBuffer(RenderType.entityCutoutNoCull(SHEET));
        quad(buffer, poses.last(), entry.marker().icon().ordinal(), -8, -16, 16);
        if (entry.marker().attention()) {
            poses.translate(0, 0, .01);
            quad(buffer, poses.last(), QuestMarkers.Icon.AVAILABLE.ordinal(), -11, -18, 8);
        }
        poses.popPose();
    }

    private static void quad(
            VertexConsumer b, PoseStack.Pose pose, int icon, float x, float y, float size) {
        float u0 = icon / 8f, u1 = (icon + 1) / 8f;
        vertex(b, pose, x, y + size, u0, 1);
        vertex(b, pose, x + size, y + size, u1, 1);
        vertex(b, pose, x + size, y, u1, 0);
        vertex(b, pose, x, y, u0, 0);
    }

    private static void vertex(
            VertexConsumer b, PoseStack.Pose pose, float x, float y, float u, float v) {
        b.addVertex(pose, x, y, 0)
                .setColor(255, 255, 255, 255)
                .setUv(u, v)
                .setOverlay(OverlayTexture.NO_OVERLAY)
                .setLight(LightTexture.FULL_BRIGHT)
                .setNormal(pose, 0, 0, 1);
    }

    private QuestMarkerRenderer() {}
}
